package com.dhammaaudiopro.data.repository

import com.dhammaaudiopro.data.local.AppSettingsEntity
import com.dhammaaudiopro.data.local.CategoryEntity
import com.dhammaaudiopro.data.local.DhammaAudioEntity
import com.dhammaaudiopro.data.local.DhammaDatabase
import com.dhammaaudiopro.data.local.DownloadEntity
import com.dhammaaudiopro.data.local.FavoriteEntity
import com.dhammaaudiopro.data.local.PlaybackProgressEntity
import com.dhammaaudiopro.data.local.PlaylistEntity
import com.dhammaaudiopro.data.local.SayadawEntity
import com.dhammaaudiopro.data.local.SearchHistoryEntity
import com.dhammaaudiopro.data.model.DhammaAudio
import com.dhammaaudiopro.data.model.DhammaCatalogConstants
import com.dhammaaudiopro.data.model.DhammaCategory
import com.dhammaaudiopro.data.model.DownloadRecord
import com.dhammaaudiopro.data.model.FavoriteItem
import com.dhammaaudiopro.data.model.PlaybackProgress
import com.dhammaaudiopro.data.model.Playlist
import com.dhammaaudiopro.data.model.Teacher
import com.dhammaaudiopro.data.model.UserAppSettings
import com.dhammaaudiopro.data.remote.BilingualSearchMap
import com.dhammaaudiopro.data.remote.DhammaDownloadScraper
import com.dhammaaudiopro.data.remote.DhammaWebsiteApi
import com.dhammaaudiopro.data.remote.SyncedFavoriteDoc
import com.dhammaaudiopro.data.remote.SyncedHistoryDoc
import com.dhammaaudiopro.data.remote.SyncedPlaylistDoc
import com.dhammaaudiopro.data.remote.SyncedSettingsDoc
import com.dhammaaudiopro.data.remote.WebsiteAudioDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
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

    private val networkSemaphore = Semaphore(3)

    // ----- Reactive Streams -----

    val categoriesFlow: Flow<List<DhammaCategory>> = combine(
        catalogDao.observeCategories(),
        catalogDao.observeCategoryCounts()
    ) { cats, counts ->
        val countMap = counts.associate { it.categoryId to it.count }
        val base = if (cats.isNotEmpty()) cats.map { it.toModel() } else DhammaCatalogConstants.CANONICAL_CATEGORIES
        base.map { it.copy(audioCount = countMap[it.id] ?: 0) }
    }

    val allSayadawsFlow: Flow<List<Teacher>> =
        catalogDao.observeAllSayadaws().map { list -> list.map { it.toModel() } }

    val featuredSayadawsFlow: Flow<List<Teacher>> =
        catalogDao.observeFeaturedSayadaws(14).map { list -> list.map { it.toModel() } }

    val popularSayadawsFlow: Flow<List<Teacher>> =
        catalogDao.observePopularSayadaws(16).map { list -> list.map { it.toModel() } }

    val latestAudiosFlow: Flow<List<DhammaAudio>> =
        catalogDao.observeLatestAudios(16).map { list -> list.map { it.toModel() } }

    val sayadawCountFlow: Flow<Int> = catalogDao.observeSayadawCount()
    val indexedSayadawCountFlow: Flow<Int> = catalogDao.observeIndexedSayadawCount()
    val sayadawsWithPhotosCountFlow: Flow<Int> = catalogDao.observeSayadawsWithPhotosCount()
    val audioCountFlow: Flow<Int> = catalogDao.observeAudioCount()

    val suttaCountsFlow: Flow<Map<String, Int>> = audioCountFlow.map {
        withContext(Dispatchers.IO) {
            val map = linkedMapOf<String, Int>()
            for (card in DhammaCatalogConstants.HOME_SUTTA_CARDS) {
                val normKw = BilingualSearchMap.normalizeNfc(card.keyword)
                map[card.id] = if (normKw.isNotEmpty()) catalogDao.countKeywordMatches(normKw) else 0
            }
            map
        }
    }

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
                    val webFirstPagesDeferred = (1..6).map { p ->
                        async(Dispatchers.IO) { DhammaWebsiteApi.fetchAudiosPage(page = p, pageSize = 100) }
                    }
                    val mmDirDeferred = async(Dispatchers.IO) {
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
                    val enDirDeferred = async(Dispatchers.IO) {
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
                    val abhidhammaMmDeferred = async(Dispatchers.IO) {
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
                    val abhidhammaEnDeferred = async(Dispatchers.IO) {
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

                    // Insert HTML directory entries FIRST so pageUrl is preserved
                    val allDirEntries = mmDirDeferred.await() +
                        enDirDeferred.await() +
                        abhidhammaMmDeferred.await() +
                        abhidhammaEnDeferred.await()

                    if (allDirEntries.isNotEmpty()) {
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

                    val webSayadaws = webSayadawsDeferred.await()
                    if (webSayadaws.isNotEmpty()) {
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
                                val current = catalogDao.getSayadawById(s.id)
                                if (current != null && current.photoUrl.isBlank()) {
                                    catalogDao.upsertSayadaw(current.copy(photoUrl = s.photoUrl))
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
                    fetchedPages.forEach { pg ->
                        apiTotalPages = maxOf(apiTotalPages, pg.totalPages)
                        if (pg.items.isNotEmpty()) {
                            websiteSyncedCount += persistWebsiteAudios(pg.items)
                        }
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
    suspend fun syncRemainingCatalogBatches(startPage: Int = 7, maxBatchGroups: Int = 65): Int =
        withContext(Dispatchers.IO) {
            var newlyInserted = 0
            try {
                var page = startPage.coerceAtLeast(1)
                var totalPages = startPage + 1
                var groups = 0
                while (page <= totalPages && groups < maxBatchGroups) {
                    val endPage = minOf(page + 3, maxOf(totalPages, page + 3))
                    val batchResults = coroutineScope {
                        (page..endPage).map { p ->
                            async(Dispatchers.IO) {
                                DhammaWebsiteApi.fetchAudiosPage(page = p, pageSize = 100)
                            }
                        }.awaitAll()
                    }
                    var anyData = false
                    for (res in batchResults) {
                        if (res != null) {
                            totalPages = maxOf(totalPages, res.totalPages)
                            if (res.items.isNotEmpty()) {
                                anyData = true
                                newlyInserted += persistWebsiteAudios(res.items)
                            }
                        }
                    }
                    page = endPage + 1
                    groups += 1
                    if (groups % 5 == 0) {
                        catalogDao.refreshSayadawCountsFromAudios()
                    }
                    if (!anyData) break
                    kotlinx.coroutines.delay(80L)
                }

                // Index any remaining directory Sayadaws not covered by Website API
                var safetyRounds = 0
                while (safetyRounds < 25) {
                    val remaining = catalogDao.getTopUnindexedSayadaws(6)
                    if (remaining.isEmpty()) break
                    coroutineScope {
                        val counts = remaining.map { s ->
                            async(Dispatchers.IO) {
                                networkSemaphore.withPermit {
                                    indexSayadawPageInternal(s)
                                }
                            }
                        }.awaitAll()
                        newlyInserted += counts.sum()
                    }
                    safetyRounds += 1
                    kotlinx.coroutines.delay(100L)
                }

                catalogDao.refreshSayadawCountsFromAudios()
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
        catalogDao.insertSayadawsIgnore(missingParents)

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
                publishedDate = if (dto.createdAt > 0L) dto.createdAt else System.currentTimeMillis() - idx * 1000L,
                downloadable = true,
                searchBlob = blob
            )
        }
        val inserted = catalogDao.insertAudiosIgnoreDuplicates(entities)
        return inserted.count { it != -1L }
    }

    // ----- Queries -----

    suspend fun getAudiosForSayadaw(sayadawId: String): List<DhammaAudio> =
        withContext(Dispatchers.IO) {
            catalogDao.getAudiosBySayadaw(sayadawId).map { it.toModel() }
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

        var primaryList = catalogDao.queryAudios(effectiveCat, normQ, sort, limit, offset)
        var primaryTotal = catalogDao.countQueryAudios(effectiveCat, normQ)

        // Hydrate from Website API when local Room has sparse results for first page of a category/query
        if (enableRemoteQueryHydration && offset == 0 && primaryList.size < 10) {
            val (remoteDtos, _) = DhammaWebsiteApi.queryAudios(
                categoryId = effectiveCat,
                query = rawQ,
                page = 1,
                pageSize = limit
            )
            if (remoteDtos.isNotEmpty()) {
                persistWebsiteAudios(remoteDtos)
                primaryList = catalogDao.queryAudios(effectiveCat, normQ, sort, limit, offset)
                primaryTotal = catalogDao.countQueryAudios(effectiveCat, normQ)
            }
        }

        if (primaryList.isNotEmpty() || expanded.expandedTokens.size <= 1 || normQ.isEmpty()) {
            return@withContext primaryList.map { it.toModel() } to primaryTotal
        }

        // Bilingual fallback (e.g. searching "mogok" matches "မိုးကုတ်")
        val merged = linkedMapOf<String, DhammaAudioEntity>()
        for (alias in expanded.expandedTokens.take(6)) {
            if (alias == normQ || alias.length < 2) continue
            for (hit in catalogDao.queryAudios(effectiveCat, alias, sort, limit, 0)) {
                merged.putIfAbsent(hit.id, hit)
                if (merged.size >= limit) break
            }
            if (merged.size >= limit) break
        }
        merged.values.map { it.toModel() } to merged.size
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

    // ----- Cloud Sync Snapshot & Merge Helpers -----

    suspend fun getAllFavoritesOnce(): List<FavoriteItem> = withContext(Dispatchers.IO) {
        favoriteDao.getAllOnce().map { it.toModel() }
    }

    suspend fun getAllPlaylistsOnce(): List<Playlist> = withContext(Dispatchers.IO) {
        playlistDao.getAllOnce().map { it.toModel() }
    }

    suspend fun getAllHistoryOnce(): List<PlaybackProgress> = withContext(Dispatchers.IO) {
        progressDao.getAllOnce().map { it.toModel() }
    }

    suspend fun getAllDownloadsOnce(): List<DownloadRecord> = withContext(Dispatchers.IO) {
        downloadDao.getAllOnce().map { it.toModel() }
    }

    suspend fun getSettingsOnce(): UserAppSettings = withContext(Dispatchers.IO) {
        settingsDao.getOnce()?.toModel() ?: UserAppSettings()
    }

    suspend fun mergeRemoteFavorites(remote: List<SyncedFavoriteDoc>) = withContext(Dispatchers.IO) {
        val existingIds = favoriteDao.getAllOnce().mapTo(hashSetOf()) { it.id }
        for (doc in remote) {
            if (!existingIds.contains(doc.id)) {
                favoriteDao.upsert(
                    FavoriteEntity(
                        id = doc.id,
                        itemType = doc.itemType,
                        itemId = doc.itemId,
                        title = doc.title,
                        subtitle = doc.subtitle,
                        createdAt = doc.createdAtMs
                    )
                )
            }
        }
    }

    suspend fun mergeRemotePlaylists(remote: List<SyncedPlaylistDoc>) = withContext(Dispatchers.IO) {
        for (doc in remote) {
            val local = playlistDao.getById(doc.id)
            if (local == null || doc.updatedAtMs > local.updatedAt) {
                playlistDao.upsert(
                    PlaylistEntity(
                        id = doc.id,
                        name = doc.name,
                        description = doc.description,
                        audioIdsCsv = doc.audioIds.joinToString(","),
                        createdAt = doc.createdAtMs,
                        updatedAt = doc.updatedAtMs
                    )
                )
            }
        }
    }

    suspend fun mergeRemoteHistory(remote: List<SyncedHistoryDoc>) = withContext(Dispatchers.IO) {
        for (doc in remote) {
            val local = progressDao.getById(doc.audioId)
            if (local == null || doc.updatedAtMs > local.updatedAt) {
                progressDao.upsert(
                    PlaybackProgressEntity(
                        audioId = doc.audioId,
                        title = doc.title,
                        teacherId = doc.teacherId,
                        teacherName = doc.teacherName,
                        categoryId = doc.categoryId,
                        categoryName = doc.categoryName,
                        audioUrl = doc.audioUrl,
                        coverUrl = doc.coverUrl,
                        format = doc.format,
                        positionSec = doc.positionSec,
                        durationSec = doc.durationSec,
                        completed = doc.completed,
                        updatedAt = doc.updatedAtMs
                    )
                )
            }
        }
    }

    suspend fun mergeRemoteSettings(remote: SyncedSettingsDoc) = withContext(Dispatchers.IO) {
        val local = settingsDao.getOnce()
        if (local == null || remote.updatedAtMs > local.updatedAt) {
            settingsDao.upsert(
                AppSettingsEntity(
                    id = 1,
                    darkTheme = remote.darkTheme,
                    audioQuality = remote.audioQuality,
                    defaultSpeed = remote.defaultSpeed,
                    wifiOnlyDownload = remote.wifiOnlyDownload,
                    notificationsEnabled = remote.notificationsEnabled,
                    updatedAt = remote.updatedAtMs
                )
            )
        }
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

    private fun AppSettingsEntity.toModel() = UserAppSettings(
        darkTheme = darkTheme, audioQuality = audioQuality, defaultSpeed = defaultSpeed,
        wifiOnlyDownload = wifiOnlyDownload, notificationsEnabled = notificationsEnabled,
        updatedAt = updatedAt
    )
}
