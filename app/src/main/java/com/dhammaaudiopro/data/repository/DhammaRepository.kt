package com.dhammaaudiopro.data.repository

import androidx.room.withTransaction
import com.dhammaaudiopro.data.local.AppSettingsEntity
import com.dhammaaudiopro.data.local.AudioSearchIndexRow
import com.dhammaaudiopro.data.local.CategoryEntity
import com.dhammaaudiopro.data.local.DhammaAudioEntity
import com.dhammaaudiopro.data.local.DhammaDatabase
import com.dhammaaudiopro.data.local.DhammaEventEntity
import com.dhammaaudiopro.data.local.DownloadEntity
import com.dhammaaudiopro.data.local.EventReminderEntity
import com.dhammaaudiopro.data.local.FavoriteEntity
import com.dhammaaudiopro.data.local.PlaybackProgressEntity
import com.dhammaaudiopro.data.local.PlaylistEntity
import com.dhammaaudiopro.data.local.SayadawEntity
import com.dhammaaudiopro.data.local.SearchHistoryEntity
import com.dhammaaudiopro.data.model.DhammaAudio
import com.dhammaaudiopro.data.model.DhammaCatalogConstants
import com.dhammaaudiopro.data.model.DhammaCategory
import com.dhammaaudiopro.data.model.DhammaEvent
import com.dhammaaudiopro.data.model.DownloadRecord
import com.dhammaaudiopro.data.model.EventLifecycleStatus
import com.dhammaaudiopro.data.model.EventSourcePlatform
import com.dhammaaudiopro.data.model.EventVerificationStatus
import com.dhammaaudiopro.data.model.FavoriteItem
import com.dhammaaudiopro.data.model.PlaybackProgress
import com.dhammaaudiopro.data.model.Playlist
import com.dhammaaudiopro.data.model.Teacher
import com.dhammaaudiopro.data.model.UserAppSettings
import com.dhammaaudiopro.data.remote.BilingualSearchMap
import com.dhammaaudiopro.data.remote.DhammaDownloadScraper
import com.dhammaaudiopro.data.remote.DhammaEventProcessor
import com.dhammaaudiopro.data.remote.DhammaEventsApi
import com.dhammaaudiopro.data.remote.DhammaWebsiteApi
import com.dhammaaudiopro.data.remote.WebsiteAudioDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import java.util.UUID

class DhammaRepository(
    private val db: DhammaDatabase,
    private val enableRemoteQueryHydration: Boolean = true
) {
    private val catalogDao = db.catalogDao()
    private val favoriteDao = db.favoriteDao()
    private val playlistDao = db.playlistDao()
    private val downloadDao = db.downloadDao()
    private val progressDao = db.playbackProgressDao()
    private val searchHistoryDao = db.searchHistoryDao()
    private val settingsDao = db.appSettingsDao()
    private val dhammaEventDao = db.dhammaEventDao()

    private val networkSemaphore = Semaphore(3)
    private val searchIndexMutex = Mutex()
    @Volatile
    private var cachedSearchSignature: String = ""
    @Volatile
    private var cachedSearchIndex: List<IndexedAudioEntry> = emptyList()

    private data class IndexedAudioEntry(
        val id: String,
        val categoryId: String,
        val publishedDate: Long,
        val titleNorm: String,
        val titleCompact: String,
        val teacherNorm: String,
        val teacherCompact: String,
        val allNorm: String,
        val allCompact: String
    )

    // ----- Reactive Streams -----

    val categoriesFlow: Flow<List<DhammaCategory>> = combine(
        catalogDao.observeCategories(),
        catalogDao.observeCategoryCounts()
    ) { cats, counts ->
        val countMap = counts.associate { it.categoryId to it.count }
        val base = if (cats.isNotEmpty()) cats.map { it.toModel() } else DhammaCatalogConstants.CANONICAL_CATEGORIES
        base.map { it.copy(audioCount = countMap[it.id] ?: 0) }
    }.distinctUntilChanged()

    val allSayadawsFlow: Flow<List<Teacher>> =
        catalogDao.observeAllSayadaws().map { list -> list.map { it.toModel() } }.distinctUntilChanged()

    val featuredSayadawsFlow: Flow<List<Teacher>> =
        catalogDao.observeFeaturedSayadaws(14).map { list -> list.map { it.toModel() } }.distinctUntilChanged()

    val popularSayadawsFlow: Flow<List<Teacher>> =
        catalogDao.observePopularSayadaws(16).map { list -> list.map { it.toModel() } }.distinctUntilChanged()

    val latestAudiosFlow: Flow<List<DhammaAudio>> =
        catalogDao.observeLatestAudios(16).map { list -> list.map { it.toModel() } }.distinctUntilChanged()

    val sayadawCountFlow: Flow<Int> = catalogDao.observeSayadawCount().distinctUntilChanged()
    val indexedSayadawCountFlow: Flow<Int> = catalogDao.observeIndexedSayadawCount().distinctUntilChanged()
    val sayadawsWithPhotosCountFlow: Flow<Int> = catalogDao.observeSayadawsWithPhotosCount().distinctUntilChanged()
    val audioCountFlow: Flow<Int> = catalogDao.observeAudioCount().distinctUntilChanged()

    val suttaCountsFlow: Flow<Map<String, Int>> = audioCountFlow.map {
        withContext(Dispatchers.IO) {
            val kwById = DhammaCatalogConstants.HOME_SUTTA_CARDS.associate {
                it.id to BilingualSearchMap.normalizeNfc(it.keyword)
            }
            val row = catalogDao.countHomeSuttasSinglePass(
                paritta = kwById["cat-paritta"].orEmpty(),
                mangala = kwById["cat-mangala"].orEmpty(),
                ratana = kwById["cat-ratana"].orEmpty(),
                metta = kwById["cat-metta"].orEmpty(),
                dhammacakka = kwById["cat-dhammacakka"].orEmpty()
            )
            linkedMapOf(
                "cat-paritta" to row.parittaCount,
                "cat-mangala" to row.mangalaCount,
                "cat-ratana" to row.ratanaCount,
                "cat-metta" to row.mettaCount,
                "cat-dhammacakka" to row.dhammacakkaCount
            )
        }
    }.distinctUntilChanged()

    val favoritesFlow: Flow<List<FavoriteItem>> =
        favoriteDao.observeAll().map { list -> list.map { it.toModel() } }

    val playlistsFlow: Flow<List<Playlist>> =
        playlistDao.observeAll().map { list -> list.map { it.toModel() } }

    val downloadsFlow: Flow<List<DownloadRecord>> =
        downloadDao.observeAll().map { list -> list.map { it.toModel() } }

    val continueListeningFlow: Flow<PlaybackProgress?> =
        progressDao.observeContinueListening().map { it?.toModel() }

    val recentlyPlayedFlow: Flow<List<PlaybackProgress>> =
        progressDao.observeRecentlyPlayed().map { list -> list.map { it.toModel() } }

    val searchHistoryFlow: Flow<List<String>> =
        searchHistoryDao.observeRecent().map { list -> list.map { it.query } }

    val settingsFlow: Flow<UserAppSettings> =
        settingsDao.observeSettings().map { it?.toModel() ?: UserAppSettings() }

    val verifiedEventsFlow: Flow<List<DhammaEvent>> = combine(
        dhammaEventDao.observeVerifiedEvents(),
        dhammaEventDao.observeReminders()
    ) { rows, reminders ->
        val reminderIds = reminders.mapTo(hashSetOf()) { it.eventId }
        val nowMs = System.currentTimeMillis()
        val mapped = rows
            .map { entity ->
                val base = entity.toModel(reminderEnabled = entity.id in reminderIds)
                base.copy(lifecycleStatus = DhammaEventProcessor.computeLifecycleStatus(base, nowMs))
            }
        DhammaEventProcessor.deduplicateEvents(
            DhammaEventProcessor.filterPublishedForUsers(mapped)
        )
    }.distinctUntilChanged()

    // ----- Initial Seed & Live Sync -----

    suspend fun ensureCanonicalCategories() = withContext(Dispatchers.IO) {
        catalogDao.upsertCategories(
            DhammaCatalogConstants.CANONICAL_CATEGORIES.map {
                CategoryEntity(
                    id = it.id,
                    name = it.name,
                    slug = it.slug,
                    description = it.description,
                    sortOrder = it.sortOrder
                )
            }
        )
    }

    /**
     * Synchronizes Sayadaw & Talk catalog from both the published Website API
     * (https://dhamma-audio-pro.ai.studio/api/library/...) and dhammadownload.com
     * Myanmar/English/Abhidhamma directories into Room with zero duplicates.
     */
    suspend fun syncDirectoryAndPrioritySayadaws(priorityBatchSize: Int = 10): Result<Int> =
        withContext(Dispatchers.IO) {
            try {
                ensureCanonicalCategories()

                var websiteSyncedCount = 0
                var apiTotalPages = 1
                coroutineScope {
                    val webSayadawsDeferred = async(Dispatchers.IO) { DhammaWebsiteApi.fetchAllSayadaws() }
                    val webOverviewDeferred = async(Dispatchers.IO) { DhammaWebsiteApi.fetchOverviewAudios() }
                    val webFirstPagesDeferred = (1..4).map { p ->
                        async(Dispatchers.IO) { DhammaWebsiteApi.fetchAudiosPage(page = p, pageSize = 100) }
                    }
                    val mmDirDeferred = async(Dispatchers.IO) {
                        networkSemaphore.withPermit {
                            DhammaDownloadScraper.fetchHtml(DhammaDownloadScraper.MYANMAR_DIR_URL)
                                ?.let { (html, finalUrl) ->
                                    DhammaDownloadScraper.parseDirectory(
                                        html = html,
                                        directoryUrl = finalUrl,
                                        sourceId = "dhammadownload-mm",
                                        sourceName = "Dhamma Download (Myanmar)",
                                        language = "my"
                                    )
                                }.orEmpty()
                        }
                    }
                    val enDirDeferred = async(Dispatchers.IO) {
                        networkSemaphore.withPermit {
                            DhammaDownloadScraper.fetchHtml(DhammaDownloadScraper.ENGLISH_DIR_URL)
                                ?.let { (html, finalUrl) ->
                                    DhammaDownloadScraper.parseDirectory(
                                        html = html,
                                        directoryUrl = finalUrl,
                                        sourceId = "dhammadownload-en",
                                        sourceName = "Dhamma Download (English)",
                                        language = "en"
                                    )
                                }.orEmpty()
                        }
                    }
                    val abhidhammaMmDeferred = async(Dispatchers.IO) {
                        networkSemaphore.withPermit {
                            DhammaDownloadScraper.fetchHtml(DhammaDownloadScraper.ABHIDHAMMA_MM_DIR_URL)
                                ?.let { (html, finalUrl) ->
                                    DhammaDownloadScraper.parseDirectory(
                                        html = html,
                                        directoryUrl = finalUrl,
                                        sourceId = "dhammadownload-abhidhamma-mm",
                                        sourceName = "Myanmar Abhidhamma Archive",
                                        language = "my"
                                    )
                                }.orEmpty()
                        }
                    }
                    val abhidhammaEnDeferred = async(Dispatchers.IO) {
                        networkSemaphore.withPermit {
                            DhammaDownloadScraper.fetchHtml(DhammaDownloadScraper.ABHIDHAMMA_EN_DIR_URL)
                                ?.let { (html, finalUrl) ->
                                    DhammaDownloadScraper.parseDirectory(
                                        html = html,
                                        directoryUrl = finalUrl,
                                        sourceId = "dhammadownload-abhidhamma-en",
                                        sourceName = "English Abhidhamma Archive",
                                        language = "en"
                                    )
                                }.orEmpty()
                        }
                    }

                    // Insert HTML directory entries FIRST inside a single transaction so pageUrl is preserved
                    val allDirEntries = mmDirDeferred.await() +
                        enDirDeferred.await() +
                        abhidhammaMmDeferred.await() +
                        abhidhammaEnDeferred.await()

                    if (allDirEntries.isNotEmpty()) {
                        db.withTransaction {
                            catalogDao.insertSayadawsIgnore(
                                allDirEntries.map { e ->
                                    SayadawEntity(
                                        id = e.id,
                                        name = e.name,
                                        englishSlug = e.englishSlug,
                                        pageUrl = e.pageUrl,
                                        featured = e.priorityScore >= 850,
                                        priorityScore = e.priorityScore,
                                        sourceId = e.sourceId,
                                        sourceName = e.sourceName,
                                        language = e.language
                                    )
                                }
                            )
                            for (e in allDirEntries) {
                                if (e.pageUrl.isNotBlank()) {
                                    catalogDao.updateSayadawPageUrlIfBlank(e.id, e.pageUrl)
                                }
                            }
                        }
                    }

                    val webSayadaws = webSayadawsDeferred.await()
                    if (webSayadaws.isNotEmpty()) {
                        db.withTransaction {
                            catalogDao.insertSayadawsIgnore(
                                webSayadaws.map { s ->
                                    SayadawEntity(
                                        id = s.id,
                                        name = s.name,
                                        englishSlug = s.englishSlug,
                                        pageUrl = "",
                                        photoUrl = s.photoUrl,
                                        featured = s.featured,
                                        priorityScore = if (s.featured) 900 else minOf(s.totalAudioCount, 400),
                                        totalAudioCount = s.totalAudioCount,
                                        sourceId = s.sourceId,
                                        sourceName = s.sourceName,
                                        language = s.language,
                                        lastSyncedAt = s.lastSyncedAt
                                    )
                                }
                            )
                            for (s in webSayadaws) {
                                if (s.photoUrl.isNotBlank()) {
                                    catalogDao.updateSayadawPhotoIfBlank(s.id, s.photoUrl)
                                }
                            }
                        }
                        websiteSyncedCount += webSayadaws.size
                    }

                    val webOverviewAudios = webOverviewDeferred.await()
                    if (webOverviewAudios.isNotEmpty()) {
                        websiteSyncedCount += persistWebsiteAudios(webOverviewAudios)
                    }

                    val fetchedPages = webFirstPagesDeferred.awaitAll().filterNotNull()
                    val allFirstPageItems = mutableListOf<WebsiteAudioDto>()
                    fetchedPages.forEach { pg ->
                        apiTotalPages = maxOf(apiTotalPages, pg.totalPages)
                        if (pg.items.isNotEmpty()) {
                            allFirstPageItems.addAll(pg.items)
                        }
                    }
                    if (allFirstPageItems.isNotEmpty()) {
                        websiteSyncedCount += persistWebsiteAudios(allFirstPageItems)
                    }
                }

                val unindexed = catalogDao.getTopUnindexedSayadaws(priorityBatchSize)
                var totalInserted = websiteSyncedCount
                if (unindexed.isNotEmpty()) {
                    coroutineScope {
                        val counts = unindexed.map { s ->
                            async(Dispatchers.IO) {
                                networkSemaphore.withPermit {
                                    indexSayadawPageInternal(s)
                                }
                            }
                        }.awaitAll()
                        totalInserted += counts.sum()
                    }
                }

                catalogDao.refreshSayadawCountsFromAudios()

                val existingAudios = catalogDao.countQueryAudios("all", "")
                val pendingUnindexed = catalogDao.getTopUnindexedSayadaws(1).size
                if (totalInserted == 0 && pendingUnindexed == 0 && existingAudios == 0) {
                    Result.failure(IllegalStateException("Directory ချိတ်ဆက်၍ မရပါ"))
                } else {
                    Result.success(maxOf(totalInserted, apiTotalPages))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /**
     * Quietly pulls all remaining real audio pages from the live catalog API and
     * remaining unindexed Sayadaw pages from dhammadownload.com so the user's
     * Room catalog grows automatically to full archive capacity without any admin button.
     */
    suspend fun syncRemainingCatalogBatches(startPage: Int = 5, maxBatchGroups: Int = 220): Int =
        withContext(Dispatchers.IO) {
            var newlyInserted = 0
            try {
                var page = startPage.coerceAtLeast(1)
                var totalPages = startPage + 1
                var groups = 0
                var insertedSinceRefresh = 0
                while (page <= totalPages && groups < maxBatchGroups) {
                    val endPage = minOf(page + 1, maxOf(totalPages, page + 1))
                    val batchResults = coroutineScope {
                        (page..endPage).map { p ->
                            async(Dispatchers.IO) {
                                DhammaWebsiteApi.fetchAudiosPage(page = p, pageSize = 100)
                            }
                        }.awaitAll()
                    }
                    var anyData = false
                    val batchItems = mutableListOf<WebsiteAudioDto>()
                    for (res in batchResults) {
                        if (res != null) {
                            totalPages = maxOf(totalPages, res.totalPages)
                            if (res.items.isNotEmpty()) {
                                anyData = true
                                batchItems.addAll(res.items)
                            }
                        }
                    }
                    if (batchItems.isNotEmpty()) {
                        val added = persistWebsiteAudios(batchItems)
                        newlyInserted += added
                        insertedSinceRefresh += added
                    }
                    page = endPage + 1
                    groups += 1
                    if (groups % 10 == 0 && insertedSinceRefresh > 0) {
                        catalogDao.refreshSayadawCountsFromAudios()
                        insertedSinceRefresh = 0
                    }
                    if (!anyData) break
                    yield()
                    kotlinx.coroutines.delay(140L)
                }

                // Index any remaining directory Sayadaws not covered by Website API
                var safetyRounds = 0
                while (safetyRounds < 140) {
                    val remaining = catalogDao.getTopUnindexedSayadaws(4)
                    if (remaining.isEmpty()) break
                    coroutineScope {
                        val counts = remaining.map { s ->
                            async(Dispatchers.IO) {
                                networkSemaphore.withPermit {
                                    indexSayadawPageInternal(s)
                                }
                            }
                        }.awaitAll()
                        val roundAdded = counts.sum()
                        newlyInserted += roundAdded
                        insertedSinceRefresh += roundAdded
                    }
                    safetyRounds += 1
                    yield()
                    kotlinx.coroutines.delay(140L)
                }

                if (insertedSinceRefresh > 0 || newlyInserted > 0) {
                    catalogDao.refreshSayadawCountsFromAudios()
                }
            } catch (_: Exception) {
            }
            newlyInserted
        }

    suspend fun indexSayadawIfNeeded(teacherId: String, forceRefresh: Boolean = false): Teacher? =
        withContext(Dispatchers.IO) {
            val entity = catalogDao.getSayadawById(teacherId) ?: return@withContext null
            if (!entity.indexed || forceRefresh) {
                networkSemaphore.withPermit {
                    indexSayadawPageInternal(entity)
                }
            }
            catalogDao.getSayadawById(teacherId)?.toModel()
        }

    private suspend fun indexSayadawPageInternal(entity: SayadawEntity): Int {
        // 1. Try fast Website JSON API cache first so synced talks & newly added Sayadaws match Website
        val (webSayadaw, webAudios) = DhammaWebsiteApi.fetchSayadawAudios(entity.id)
        if (webAudios.isNotEmpty()) {
            val inserted = persistWebsiteAudios(webAudios)
            val count = catalogDao.countAudiosForSayadaw(entity.id)
            val photo = webSayadaw?.photoUrl?.takeIf { it.isNotBlank() } ?: entity.photoUrl
            catalogDao.markSayadawIndexed(
                id = entity.id,
                photoUrl = photo,
                audioCount = count,
                featured = entity.featured || (webSayadaw?.featured == true) || (photo.isNotBlank() && count >= 15),
                syncedAt = System.currentTimeMillis()
            )
            return inserted
        }

        // 2. Direct dhammadownload.com HTML crawl fallback (works even if Website API has not warmed this Sayadaw)
        if (entity.pageUrl.isBlank()) return 0
        val fetched = DhammaDownloadScraper.fetchHtml(entity.pageUrl) ?: return 0
        val (html, finalUrl) = fetched
        val parsed = DhammaDownloadScraper.parseSayadawPage(
            html = html,
            pageUrl = finalUrl,
            fallbackSayadaw = entity.name,
            englishSlug = entity.englishSlug,
            sourceIdHint = entity.sourceId
        )
        val now = System.currentTimeMillis()
        val audioEntities = parsed.links.mapIndexed { idx, link ->
            val blob = BilingualSearchMap.normalizeNfc(
                "${link.title} ${entity.name} ${entity.englishSlug} ${link.section.orEmpty()} ${link.category.name}"
            )
            DhammaAudioEntity(
                id = link.id,
                canonicalUrl = link.canonicalKey,
                title = link.title,
                sayadawId = entity.id,
                sayadawName = entity.name,
                section = link.section,
                audioUrl = link.audioUrl,
                durationSec = 0,
                categoryId = link.category.id,
                categoryName = link.category.name,
                thumbnailUrl = parsed.portraitUrl,
                sourceId = entity.sourceId,
                sourceName = entity.sourceName,
                format = link.format,
                publishedDate = now - idx * 1000L,
                downloadable = true,
                searchBlob = blob
            )
        }
        if (audioEntities.isNotEmpty()) {
            catalogDao.insertAudiosIgnoreDuplicates(audioEntities)
        }
        val count = catalogDao.countAudiosForSayadaw(entity.id)
        catalogDao.markSayadawIndexed(
            id = entity.id,
            photoUrl = parsed.portraitUrl,
            audioCount = count,
            featured = entity.featured || (parsed.portraitUrl.isNotBlank() && count >= 15),
            syncedAt = now
        )
        return audioEntities.size
    }

    private suspend fun persistWebsiteAudios(dtos: List<WebsiteAudioDto>): Int {
        val playableDtos = dtos.filter { DhammaWebsiteApi.isPlayableAudioUrl(it.audioUrl) }
        if (playableDtos.isEmpty()) return 0
        // Guarantee foreign key parent SayadawEntity exists for every DTO
        val missingParents = playableDtos.distinctBy { it.teacherId }.map { dto ->
            SayadawEntity(
                id = dto.teacherId,
                name = dto.teacherName,
                photoUrl = dto.coverUrl,
                sourceId = dto.sourceId,
                sourceName = dto.sourceName
            )
        }

        val now = System.currentTimeMillis()
        val entities = playableDtos.mapIndexed { idx, dto ->
            val canonical = DhammaDownloadScraper.canonicalizeUrl(dto.audioUrl)
            val blob = BilingualSearchMap.normalizeNfc(
                "${dto.title} ${dto.teacherName} ${dto.section.orEmpty()} ${dto.categoryName}"
            )
            DhammaAudioEntity(
                id = dto.id,
                canonicalUrl = canonical,
                title = dto.title,
                sayadawId = dto.teacherId,
                sayadawName = dto.teacherName,
                section = dto.section,
                audioUrl = dto.audioUrl,
                durationSec = dto.durationSec,
                categoryId = dto.categoryId,
                categoryName = dto.categoryName,
                thumbnailUrl = dto.coverUrl,
                sourceId = dto.sourceId,
                sourceName = dto.sourceName,
                format = dto.format,
                publishedDate = if (dto.createdAt > 0L) dto.createdAt else now - idx * 1000L,
                downloadable = true,
                searchBlob = blob
            )
        }
        return db.withTransaction {
            catalogDao.insertSayadawsIgnore(missingParents)
            val inserted = catalogDao.insertAudiosIgnoreDuplicates(entities)
            inserted.count { it != -1L }
        }
    }

    // ----- Queries -----

    suspend fun getAudiosForSayadaw(sayadawId: String): List<DhammaAudio> =
        withContext(Dispatchers.IO) {
            catalogDao.getAudiosBySayadaw(sayadawId).map { it.toModel() }
        }

    private suspend fun getOrBuildSearchIndex(): List<IndexedAudioEntry> {
        val sig = "${catalogDao.getAudioIndexSignature().orEmpty()}|${catalogDao.getSayadawIndexSignature().orEmpty()}"
        val current = cachedSearchIndex
        if (sig == cachedSearchSignature && (current.isNotEmpty() || sig.startsWith("0:"))) {
            return current
        }
        return searchIndexMutex.withLock {
            val latestSig = "${catalogDao.getAudioIndexSignature().orEmpty()}|${catalogDao.getSayadawIndexSignature().orEmpty()}"
            if (latestSig == cachedSearchSignature && (cachedSearchIndex.isNotEmpty() || latestSig.startsWith("0:"))) {
                return@withLock cachedSearchIndex
            }
            val slugsById = catalogDao.loadSayadawSlugs().associate { it.id to it.englishSlug }
            val rows = catalogDao.loadAudioSearchIndexRows()
            val built = rows.map { row ->
                val titleNorm = BilingualSearchMap.normalizeForSearch(row.title)
                val teacherNorm = BilingualSearchMap.normalizeForSearch(row.sayadawName)
                val slug = slugsById[row.sayadawId].orEmpty()
                val allNorm = BilingualSearchMap.normalizeForSearch(
                    "${row.title} ${row.sayadawName} $slug ${row.section.orEmpty()} ${row.categoryName} ${row.sourceName} ${row.searchBlob}"
                )
                IndexedAudioEntry(
                    id = row.id,
                    categoryId = row.categoryId,
                    publishedDate = row.publishedDate,
                    titleNorm = titleNorm,
                    titleCompact = BilingualSearchMap.compactForSearch(titleNorm),
                    teacherNorm = teacherNorm,
                    teacherCompact = BilingualSearchMap.compactForSearch(teacherNorm),
                    allNorm = allNorm,
                    allCompact = BilingualSearchMap.compactForSearch(allNorm)
                )
            }
            cachedSearchSignature = latestSig
            cachedSearchIndex = built
            built
        }
    }

    suspend fun queryAudios(
        categoryId: String,
        query: String,
        sort: String,
        limit: Int,
        offset: Int
    ): Pair<List<DhammaAudio>, Int> = withContext(Dispatchers.IO) {
        val virtualSutta = DhammaCatalogConstants.HOME_SUTTA_CARDS
            .firstOrNull { it.id == categoryId && it.id != "cat-paritta" }
        val effectiveCat = if (virtualSutta != null) "all" else categoryId
        val rawQ = when {
            virtualSutta != null && query.isNotBlank() -> "${virtualSutta.keyword} $query"
            virtualSutta != null -> virtualSutta.keyword
            else -> query
        }
        val expanded = BilingualSearchMap.expandSearchQuery(rawQ)
        val normQ = expanded.normalized

        // Blank browse query: preserve direct SQLite pagination for zero-allocation scrolling
        if (normQ.isEmpty()) {
            val primaryList = catalogDao.queryAudios(effectiveCat, "", sort, limit, offset)
            val primaryTotal = catalogDao.countQueryAudios(effectiveCat, "")
            return@withContext primaryList.map { it.toModel() } to primaryTotal
        }

        val index = getOrBuildSearchIndex()
        val scored = ArrayList<Pair<IndexedAudioEntry, Int>>()
        for (entry in index) {
            if (effectiveCat != "all" && entry.categoryId != effectiveCat) continue
            val s = BilingualSearchMap.scoreAudioMatch(
                expanded = expanded,
                titleNorm = entry.titleNorm,
                titleCompact = entry.titleCompact,
                teacherNorm = entry.teacherNorm,
                teacherCompact = entry.teacherCompact,
                allNorm = entry.allNorm,
                allCompact = entry.allCompact
            )
            if (s > 0) {
                scored.add(entry to s)
            }
        }

        if (scored.isEmpty()) {
            return@withContext emptyList<DhammaAudio>() to 0
        }

        val comparator = when (sort) {
            "title" -> compareBy<Pair<IndexedAudioEntry, Int>> { it.first.titleNorm }
                .thenByDescending { it.second }
                .thenByDescending { it.first.publishedDate }
            "sayadaw" -> compareBy<Pair<IndexedAudioEntry, Int>> { it.first.teacherNorm }
                .thenBy { it.first.titleNorm }
                .thenByDescending { it.second }
            else -> compareByDescending<Pair<IndexedAudioEntry, Int>> { it.second }
                .thenByDescending { it.first.publishedDate }
                .thenBy { it.first.titleNorm }
        }
        scored.sortWith(comparator)

        val total = scored.size
        if (offset >= total || limit <= 0) {
            return@withContext emptyList<DhammaAudio>() to total
        }

        val pageIds = scored
            .subList(offset.coerceAtLeast(0), minOf(total, offset.coerceAtLeast(0) + limit))
            .map { it.first.id }

        val byId = LinkedHashMap<String, DhammaAudio>(pageIds.size)
        for (chunk in pageIds.chunked(450)) {
            for (entity in catalogDao.getAudiosByIds(chunk)) {
                byId[entity.id] = entity.toModel()
            }
        }
        val ordered = pageIds.mapNotNull { byId[it] }
        ordered to total
    }

    /**
     * Background remote catalog hydration for empty-query category browsing only;
     * non-blank search queries NEVER hit remote APIs or scrapers.
     */
    suspend fun hydrateQueryFromRemote(
        categoryId: String,
        query: String,
        limit: Int
    ): Int = withContext(Dispatchers.IO) {
        if (!enableRemoteQueryHydration || query.isNotBlank()) return@withContext 0
        val virtualSutta = DhammaCatalogConstants.HOME_SUTTA_CARDS
            .firstOrNull { it.id == categoryId && it.id != "cat-paritta" }
        val effectiveCat = if (virtualSutta != null) "all" else categoryId
        val rawQ = virtualSutta?.keyword ?: ""
        val (remoteDtos, _) = DhammaWebsiteApi.queryAudios(
            categoryId = effectiveCat,
            query = rawQ,
            page = 1,
            pageSize = limit
        )
        if (remoteDtos.isNotEmpty()) persistWebsiteAudios(remoteDtos) else 0
    }

    suspend fun loadParittaMatches(): Pair<List<DhammaAudio>, Map<String, List<DhammaAudio>>> =
        withContext(Dispatchers.IO) {
            var fullSet = catalogDao.searchByKeyword("ပရိတ်", 24).map { it.toModel() }
            if (enableRemoteQueryHydration && fullSet.isEmpty()) {
                val (remoteParitta, _) = DhammaWebsiteApi.queryAudios("all", "ပရိတ်", 1, 30)
                if (remoteParitta.isNotEmpty()) {
                    persistWebsiteAudios(remoteParitta)
                    fullSet = catalogDao.searchByKeyword("ပရိတ်", 24).map { it.toModel() }
                }
            }
            val bySutta = linkedMapOf<String, List<DhammaAudio>>()
            for (sutta in DhammaCatalogConstants.PARITTA_11_SUTTAS) {
                val collected = linkedMapOf<String, DhammaAudio>()
                for (kw in sutta.matchKeywords) {
                    val hits = catalogDao.searchByKeyword(BilingualSearchMap.normalizeNfc(kw), 10)
                    for (h in hits) {
                        collected.putIfAbsent(h.id, h.toModel())
                    }
                }
                bySutta[sutta.id] = collected.values.toList()
            }
            fullSet to bySutta
        }

    suspend fun reconcileDownloadsWithDisk(hasVerifiedFile: (String) -> Boolean): Int =
        withContext(Dispatchers.IO) {
            var updatedCount = 0
            for (rec in downloadDao.getAllOnce()) {
                when (rec.status) {
                    "downloading" -> {
                        downloadDao.updateState(
                            audioId = rec.audioId,
                            status = "paused",
                            progress = rec.progress,
                            bytes = rec.bytesDownloaded,
                            total = rec.totalBytes,
                            localPath = rec.localFilePath,
                            error = "Download ခေတ္တရပ်နေပါသည် — Resume နှိပ်၍ ဆက်လုပ်ပါ"
                        )
                        updatedCount += 1
                    }
                    "completed" -> {
                        if (!hasVerifiedFile(rec.audioId)) {
                            downloadDao.updateState(
                                audioId = rec.audioId,
                                status = "failed",
                                progress = 0,
                                bytes = 0L,
                                total = rec.totalBytes,
                                localPath = "",
                                error = "Offline ဖိုင် မတွေ့ရှိပါ — ထပ်မံ Download လုပ်ပါ"
                            )
                            updatedCount += 1
                        }
                    }
                }
            }
            updatedCount
        }

    suspend fun getAudiosByIds(ids: List<String>): List<DhammaAudio> =
        withContext(Dispatchers.IO) {
            if (ids.isEmpty()) return@withContext emptyList()
            val map = catalogDao.getAudiosByIds(ids).associateBy { it.id }
            ids.mapNotNull { map[it]?.toModel() }
        }

    suspend fun getAudioById(id: String): DhammaAudio? =
        withContext(Dispatchers.IO) { catalogDao.getAudioById(id)?.toModel() }

    suspend fun updateDurationIfUnknown(audioId: String, durationSec: Int) =
        withContext(Dispatchers.IO) {
            if (durationSec > 0) catalogDao.updateDurationIfUnknown(audioId, durationSec)
        }

    // ----- Local Personal Data CRUD -----

    suspend fun toggleFavoriteAudio(audio: DhammaAudio, currentlyFavorite: Boolean) =
        withContext(Dispatchers.IO) {
            val id = "audio_${audio.id}"
            if (currentlyFavorite) {
                favoriteDao.deleteById(id)
            } else {
                favoriteDao.upsert(
                    FavoriteEntity(
                        id = id,
                        itemType = "audio",
                        itemId = audio.id,
                        title = audio.title,
                        subtitle = audio.teacherName
                    )
                )
            }
        }

    suspend fun toggleFavoriteTeacher(teacher: Teacher, currentlyFavorite: Boolean) =
        withContext(Dispatchers.IO) {
            val id = "teacher_${teacher.id}"
            if (currentlyFavorite) {
                favoriteDao.deleteById(id)
            } else {
                favoriteDao.upsert(
                    FavoriteEntity(
                        id = id,
                        itemType = "teacher",
                        itemId = teacher.id,
                        title = teacher.name,
                        subtitle = "${teacher.audioCount} ပုဒ်"
                    )
                )
            }
        }

    suspend fun createPlaylist(name: String, description: String, initialAudioId: String? = null): Playlist? =
        withContext(Dispatchers.IO) {
            val clean = name.trim().take(120)
            if (clean.isEmpty()) return@withContext null
            val now = System.currentTimeMillis()
            val entity = PlaylistEntity(
                id = "pl_${UUID.randomUUID().toString().take(10)}",
                name = clean,
                description = description.trim().take(400),
                audioIdsCsv = initialAudioId.orEmpty(),
                createdAt = now,
                updatedAt = now
            )
            playlistDao.upsert(entity)
            entity.toModel()
        }

    suspend fun deletePlaylist(playlistId: String) = withContext(Dispatchers.IO) {
        playlistDao.deleteById(playlistId)
    }

    suspend fun addAudioToPlaylist(playlistId: String, audioId: String) = withContext(Dispatchers.IO) {
        val existing = playlistDao.getById(playlistId) ?: return@withContext
        val ids = parseCsv(existing.audioIdsCsv).toMutableList()
        if (!ids.contains(audioId) && ids.size < 150) {
            ids.add(audioId)
            playlistDao.upsert(
                existing.copy(audioIdsCsv = ids.joinToString(","), updatedAt = System.currentTimeMillis())
            )
        }
    }

    suspend fun removeAudioFromPlaylist(playlistId: String, audioId: String) = withContext(Dispatchers.IO) {
        val existing = playlistDao.getById(playlistId) ?: return@withContext
        val ids = parseCsv(existing.audioIdsCsv).filterNot { it == audioId }
        playlistDao.upsert(
            existing.copy(audioIdsCsv = ids.joinToString(","), updatedAt = System.currentTimeMillis())
        )
    }

    suspend fun upsertDownload(record: DownloadRecord) = withContext(Dispatchers.IO) {
        downloadDao.upsert(
            DownloadEntity(
                audioId = record.audioId,
                sayadawId = record.sayadawId,
                title = record.title,
                teacherName = record.teacherName,
                coverUrl = record.coverUrl,
                remoteAudioUrl = record.audioUrl,
                localFilePath = record.localFilePath,
                format = record.format,
                durationSec = record.durationSec,
                status = record.status,
                progress = record.progress,
                bytesDownloaded = record.bytesDownloaded,
                totalBytes = record.totalBytes,
                errorMessage = record.errorMessage,
                downloadedAt = record.downloadedAt
            )
        )
    }

    suspend fun updateDownloadState(
        audioId: String,
        status: String,
        progress: Int,
        bytes: Long,
        total: Long,
        localPath: String = "",
        error: String? = null
    ) = withContext(Dispatchers.IO) {
        downloadDao.updateState(audioId, status, progress, bytes, total, localPath, error)
    }

    suspend fun pauseAllActiveDownloadsInDb() = withContext(Dispatchers.IO) {
        downloadDao.pauseAllActive()
    }

    suspend fun deleteDownloadRecord(audioId: String) = withContext(Dispatchers.IO) {
        downloadDao.deleteById(audioId)
    }

    suspend fun deleteAllDownloadRecords() = withContext(Dispatchers.IO) {
        downloadDao.deleteAll()
    }

    suspend fun savePlaybackProgress(
        audio: DhammaAudio,
        positionSec: Int,
        durationSec: Int,
        completed: Boolean
    ) = withContext(Dispatchers.IO) {
        progressDao.upsert(
            PlaybackProgressEntity(
                audioId = audio.id,
                title = audio.title,
                teacherId = audio.teacherId,
                teacherName = audio.teacherName,
                categoryId = audio.categoryId,
                categoryName = audio.categoryName,
                audioUrl = audio.audioUrl,
                coverUrl = audio.coverUrl,
                format = audio.format,
                positionSec = positionSec,
                durationSec = durationSec,
                completed = completed,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun addSearchHistory(term: String) = withContext(Dispatchers.IO) {
        val clean = term.trim()
        if (clean.length >= 2) {
            searchHistoryDao.upsert(SearchHistoryEntity(query = clean, searchedAt = System.currentTimeMillis()))
        }
    }

    suspend fun clearSearchHistory() = withContext(Dispatchers.IO) {
        searchHistoryDao.clearAll()
    }

    suspend fun saveSettings(settings: UserAppSettings) = withContext(Dispatchers.IO) {
        settingsDao.upsert(
            AppSettingsEntity(
                id = 1,
                darkTheme = settings.darkTheme,
                audioQuality = settings.audioQuality,
                defaultSpeed = settings.defaultSpeed,
                wifiOnlyDownload = settings.wifiOnlyDownload,
                notificationsEnabled = settings.notificationsEnabled,
                updatedAt = settings.updatedAt
            )
        )
    }

    // ----- Mappers -----

    private fun parseCsv(csv: String): List<String> =
        csv.split(',').map { it.trim() }.filter { it.isNotEmpty() }

    private fun CategoryEntity.toModel() = DhammaCategory(
        id = id, name = name, slug = slug, description = description, sortOrder = sortOrder, audioCount = audioCount
    )

    private fun SayadawEntity.toModel() = Teacher(
        id = id, name = name, englishSlug = englishSlug, pageUrl = pageUrl, photoUrl = photoUrl,
        bio = biography, audioCount = totalAudioCount, featured = featured, indexed = indexed,
        verified = verified, sourceId = sourceId, sourceName = sourceName, language = language,
        lastSyncedAt = lastSyncedAt
    )

    private fun DhammaAudioEntity.toModel() = DhammaAudio(
        id = id, title = title, teacherId = sayadawId, teacherName = sayadawName,
        section = section, categoryId = categoryId, categoryName = categoryName,
        audioUrl = audioUrl, coverUrl = thumbnailUrl, durationSec = durationSec,
        format = format, downloadable = downloadable, sourceId = sourceId,
        sourceName = sourceName, publishedAt = publishedDate
    )

    private fun FavoriteEntity.toModel() = FavoriteItem(
        id = id, itemType = itemType, itemId = itemId, title = title, subtitle = subtitle, createdAt = createdAt
    )

    private fun PlaylistEntity.toModel() = Playlist(
        id = id, name = name, description = description, audioIds = parseCsv(audioIdsCsv),
        createdAt = createdAt, updatedAt = updatedAt
    )

    private fun DownloadEntity.toModel() = DownloadRecord(
        audioId = audioId, sayadawId = sayadawId, title = title, teacherName = teacherName,
        coverUrl = coverUrl, audioUrl = remoteAudioUrl, localFilePath = localFilePath,
        format = format, durationSec = durationSec, status = status, progress = progress,
        bytesDownloaded = bytesDownloaded, totalBytes = totalBytes, errorMessage = errorMessage,
        downloadedAt = downloadedAt
    )

    private fun PlaybackProgressEntity.toModel() = PlaybackProgress(
        audioId = audioId, title = title, teacherId = teacherId, teacherName = teacherName,
        categoryId = categoryId, categoryName = categoryName, audioUrl = audioUrl,
        coverUrl = coverUrl, format = format, positionSec = positionSec, durationSec = durationSec,
        completed = completed, updatedAt = updatedAt
    )

    // ----- Dhamma Live & Events -----

    suspend fun syncVerifiedEvents(baseUrl: String = DhammaWebsiteApi.BASE_URL): Result<Int> = withContext(Dispatchers.IO) {
        val remoteResult = DhammaEventsApi.fetchVerifiedEventsResult(baseUrl)
        if (remoteResult.isFailure) {
            return@withContext Result.failure(
                remoteResult.exceptionOrNull() ?: IllegalStateException("Events API unavailable")
            )
        }
        val remoteEvents = remoteResult.getOrDefault(emptyList())
        saveVerifiedRemoteSnapshot(remoteEvents)
        Result.success(remoteEvents.size)
    }

    suspend fun saveEvents(events: List<DhammaEvent>) = withContext(Dispatchers.IO) {
        val deduped = DhammaEventProcessor.deduplicateEvents(events)
        if (deduped.isNotEmpty()) {
            dhammaEventDao.upsertEvents(deduped.map { it.toEntity() })
        }
    }

    private suspend fun saveVerifiedRemoteSnapshot(remoteVerified: List<DhammaEvent>) {
        val clean = DhammaEventProcessor.deduplicateEvents(
            DhammaEventProcessor.filterPublishedForUsers(remoteVerified)
        )
        db.withTransaction {
            if (clean.isEmpty()) {
                // Only clear verified cache if backend explicitly confirmed 0 published events
                dhammaEventDao.deleteVerifiedNotIn(listOf("__empty__"))
            } else {
                dhammaEventDao.upsertEvents(clean.map { it.toEntity() })
                dhammaEventDao.deleteVerifiedNotIn(clean.map { it.id })
            }
        }
    }

    suspend fun setEventReminder(
        eventId: String,
        enabled: Boolean,
        scheduledAtMs: Long = 0L,
        leadMinutes: Int = 30
    ) = withContext(Dispatchers.IO) {
        if (enabled) {
            dhammaEventDao.upsertReminder(
                EventReminderEntity(
                    eventId = eventId,
                    scheduledAtMs = scheduledAtMs,
                    leadMinutes = leadMinutes
                )
            )
        } else {
            dhammaEventDao.deleteReminder(eventId)
        }
    }

    suspend fun pruneOldUnverifiedEvents(retentionDays: Int = 30) = withContext(Dispatchers.IO) {
        val cutoff = System.currentTimeMillis() - retentionDays * 86_400_000L
        dhammaEventDao.pruneUnverifiedOlderThan(cutoff)
    }

    private fun AppSettingsEntity.toModel() = UserAppSettings(
        darkTheme = darkTheme, audioQuality = audioQuality, defaultSpeed = defaultSpeed,
        wifiOnlyDownload = wifiOnlyDownload, notificationsEnabled = notificationsEnabled,
        updatedAt = updatedAt
    )

    private fun DhammaEventEntity.toModel(reminderEnabled: Boolean) = DhammaEvent(
        id = id,
        dedupKey = dedupKey,
        title = title,
        sayadawName = sayadawName,
        eventDateText = eventDateText,
        startTimeEpochMs = startTimeEpochMs,
        endTimeEpochMs = endTimeEpochMs,
        timezoneId = timezoneId,
        location = location,
        organizer = organizer,
        description = description,
        posterUrl = posterUrl,
        sourcePlatform = runCatching { EventSourcePlatform.valueOf(sourcePlatform) }.getOrDefault(EventSourcePlatform.WEBSITE),
        sourcePageName = sourcePageName,
        sourceUrl = sourceUrl,
        liveUrl = liveUrl,
        verificationStatus = runCatching { EventVerificationStatus.valueOf(verificationStatus) }.getOrDefault(EventVerificationStatus.PENDING),
        lifecycleStatus = runCatching { EventLifecycleStatus.valueOf(lifecycleStatus) }.getOrDefault(EventLifecycleStatus.UPCOMING),
        pinned = pinned,
        discoveredAt = discoveredAt,
        updatedAt = updatedAt,
        reminderEnabled = reminderEnabled
    )

    private fun DhammaEvent.toEntity() = DhammaEventEntity(
        id = id,
        dedupKey = dedupKey.ifBlank {
            DhammaEventProcessor.generateDedupKey(
                liveUrl = liveUrl,
                sourceUrl = sourceUrl,
                title = title,
                sayadawName = sayadawName,
                startTimeEpochMs = startTimeEpochMs,
                eventDateText = eventDateText
            )
        },
        title = title,
        sayadawName = sayadawName,
        eventDateText = eventDateText,
        startTimeEpochMs = startTimeEpochMs,
        endTimeEpochMs = endTimeEpochMs,
        timezoneId = timezoneId,
        location = location,
        organizer = organizer,
        description = description,
        posterUrl = posterUrl,
        sourcePlatform = sourcePlatform.name,
        sourcePageName = sourcePageName,
        sourceUrl = sourceUrl,
        liveUrl = liveUrl,
        verificationStatus = verificationStatus.name,
        lifecycleStatus = lifecycleStatus.name,
        pinned = pinned,
        discoveredAt = discoveredAt,
        updatedAt = updatedAt
    )
}
