package com.dhammaaudiopro.data.repository

import androidx.room.withTransaction
import com.dhammaaudiopro.data.cache.MediaCacheBucket
import com.dhammaaudiopro.data.cache.MediaCacheCoordinator
import com.dhammaaudiopro.data.local.AppSettingsEntity
import com.dhammaaudiopro.data.local.AudioSearchIndexRow
import com.dhammaaudiopro.data.local.BookmarkEntity
import com.dhammaaudiopro.data.local.CategoryEntity
import com.dhammaaudiopro.data.local.DhammaAudioEntity
import com.dhammaaudiopro.data.local.DhammaDatabase
import com.dhammaaudiopro.data.local.DhammaEventEntity
import com.dhammaaudiopro.data.local.DiscoveryLogEntity
import com.dhammaaudiopro.data.local.DownloadEntity
import com.dhammaaudiopro.data.local.EventReminderEntity
import com.dhammaaudiopro.data.local.EventSourceEntity
import com.dhammaaudiopro.data.local.EventVerificationEntity
import com.dhammaaudiopro.data.local.FavoriteEntity
import com.dhammaaudiopro.data.local.PlaybackProgressEntity
import com.dhammaaudiopro.data.local.PlaylistEntity
import com.dhammaaudiopro.data.local.SayadawEntity
import com.dhammaaudiopro.data.local.SearchHistoryEntity
import com.dhammaaudiopro.data.model.AdminEventDraft
import com.dhammaaudiopro.data.model.DhammaAudio
import com.dhammaaudiopro.data.model.DhammaBookmark
import com.dhammaaudiopro.data.model.DhammaCatalogConstants
import com.dhammaaudiopro.data.model.DhammaCategory
import com.dhammaaudiopro.data.model.DhammaDisplayFormatter
import com.dhammaaudiopro.data.model.DhammaMediaType
import com.dhammaaudiopro.data.model.DhammaTitleNaturalSort
import com.dhammaaudiopro.data.model.DhammaEvent
import com.dhammaaudiopro.data.model.DiscoveryLogEntry
import com.dhammaaudiopro.data.model.DownloadRecord
import com.dhammaaudiopro.data.model.EventLifecycleStatus
import com.dhammaaudiopro.data.model.EventSourceConfig
import com.dhammaaudiopro.data.model.EventSourcePlatform
import com.dhammaaudiopro.data.model.EventVerificationAuditEntry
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
import com.dhammaaudiopro.data.remote.ParsedMediaLink
import com.dhammaaudiopro.data.remote.WebsiteAudioDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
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
    private val enableRemoteQueryHydration: Boolean = true,
    val cacheCoordinator: MediaCacheCoordinator = MediaCacheCoordinator()
) {
    private val catalogDao = db.catalogDao()
    private val favoriteDao = db.favoriteDao()
    private val playlistDao = db.playlistDao()
    private val downloadDao = db.downloadDao()
    private val progressDao = db.playbackProgressDao()
    private val bookmarkDao = db.bookmarkDao()
    private val searchHistoryDao = db.searchHistoryDao()
    private val settingsDao = db.appSettingsDao()
    private val dhammaEventDao = db.dhammaEventDao()

    private val activeOwnerUidFlow = MutableStateFlow("")

    fun setActiveOwnerUid(uid: String) {
        activeOwnerUidFlow.value = uid
    }

    private val networkSemaphore = Semaphore(3)
    private val searchIndexMutexByType = mapOf(
        DhammaMediaType.AUDIO to Mutex(),
        DhammaMediaType.VIDEO to Mutex(),
        DhammaMediaType.PDF to Mutex()
    )
    private val cachedSearchSignatureByType = java.util.concurrent.ConcurrentHashMap<DhammaMediaType, String>()
    private val cachedSearchIndexByType = java.util.concurrent.ConcurrentHashMap<DhammaMediaType, List<IndexedAudioEntry>>()

    private data class IndexedAudioEntry(
        val id: String,
        val mediaType: DhammaMediaType,
        val title: String,
        val sayadawId: String,
        val sayadawName: String,
        val categoryId: String,
        val publishedDate: Long,
        val partKey: DhammaTitleNaturalSort.NaturalPartKey,
        val titleNorm: String,
        val titleCompact: String,
        val teacherNorm: String,
        val teacherCompact: String,
        val allNorm: String,
        val allCompact: String
    )

    // ----- Reactive Streams -----

    val categoriesFlow: Flow<List<DhammaCategory>> = categoriesForTypeFlow(DhammaMediaType.AUDIO)

    fun categoriesForTypeFlow(mediaType: DhammaMediaType): Flow<List<DhammaCategory>> = combine(
        catalogDao.observeCategories(),
        catalogDao.observeCategoryCountsByType(mediaType.name)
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
        catalogDao.observeLatestAudios(16)
            .map { list ->
                DhammaTitleNaturalSort.sortAudiosPreservingBaseOrder(
                    deduplicateAudiosByCanonicalUrl(list.map { it.toModel() })
                )
            }
            .distinctUntilChanged()

    val sayadawCountFlow: Flow<Int> = catalogDao.observeSayadawCount().distinctUntilChanged()
    val indexedSayadawCountFlow: Flow<Int> = catalogDao.observeIndexedSayadawCount().distinctUntilChanged()
    val sayadawsWithPhotosCountFlow: Flow<Int> = catalogDao.observeSayadawsWithPhotosCount().distinctUntilChanged()
    val audioCountFlow: Flow<Int> = catalogDao.observeAudioCount().distinctUntilChanged()
    val videoCountFlow: Flow<Int> = catalogDao.observeMediaCount(DhammaMediaType.VIDEO.name).distinctUntilChanged()
    val pdfCountFlow: Flow<Int> = catalogDao.observeMediaCount(DhammaMediaType.PDF.name).distinctUntilChanged()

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

    @OptIn(ExperimentalCoroutinesApi::class)
    val favoritesFlow: Flow<List<FavoriteItem>> = activeOwnerUidFlow.flatMapLatest { uid ->
        favoriteDao.observeAllForOwner(uid).map { list -> list.map { it.toModel() } }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val playlistsFlow: Flow<List<Playlist>> = activeOwnerUidFlow.flatMapLatest { uid ->
        playlistDao.observeAllForOwner(uid).map { list -> list.map { it.toModel() } }
    }

    val downloadsFlow: Flow<List<DownloadRecord>> =
        downloadDao.observeAll().map { list -> list.map { it.toModel() } }

    @OptIn(ExperimentalCoroutinesApi::class)
    val continueListeningFlow: Flow<PlaybackProgress?> = activeOwnerUidFlow.flatMapLatest { uid ->
        progressDao.observeContinueListeningForOwner(uid).map { it?.toModel() }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val continueWatchingFlow: Flow<PlaybackProgress?> = activeOwnerUidFlow.flatMapLatest { uid ->
        progressDao.observeContinueWatchingForOwner(uid).map { it?.toModel() }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val continueReadingFlow: Flow<PlaybackProgress?> = activeOwnerUidFlow.flatMapLatest { uid ->
        progressDao.observeContinueReadingForOwner(uid).map { it?.toModel() }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val listeningHistoryFlow: Flow<List<PlaybackProgress>> = activeOwnerUidFlow.flatMapLatest { uid ->
        progressDao.observeHistoryForOwnerAndType(uid, DhammaMediaType.AUDIO.name).map { list -> list.map { it.toModel() } }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val watchHistoryFlow: Flow<List<PlaybackProgress>> = activeOwnerUidFlow.flatMapLatest { uid ->
        progressDao.observeHistoryForOwnerAndType(uid, DhammaMediaType.VIDEO.name).map { list -> list.map { it.toModel() } }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val readingHistoryFlow: Flow<List<PlaybackProgress>> = activeOwnerUidFlow.flatMapLatest { uid ->
        progressDao.observeHistoryForOwnerAndType(uid, DhammaMediaType.PDF.name).map { list -> list.map { it.toModel() } }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val recentlyPlayedFlow: Flow<List<PlaybackProgress>> = activeOwnerUidFlow.flatMapLatest { uid ->
        progressDao.observeRecentlyPlayedForOwner(uid).map { list -> list.map { it.toModel() } }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val bookmarksFlow: Flow<List<DhammaBookmark>> = activeOwnerUidFlow.flatMapLatest { uid ->
        bookmarkDao.observeAllForOwner(uid).map { list -> list.map { it.toModel() } }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeBookmarksForMedia(mediaId: String): Flow<List<DhammaBookmark>> =
        activeOwnerUidFlow.flatMapLatest { uid ->
            bookmarkDao.observeForMediaAndOwner(uid, mediaId).map { list -> list.map { it.toModel() } }
        }

    val searchHistoryFlow: Flow<List<String>> =
        searchHistoryDao.observeRecent().map { list -> list.map { it.query } }

    @OptIn(ExperimentalCoroutinesApi::class)
    val settingsFlow: Flow<UserAppSettings> = activeOwnerUidFlow.flatMapLatest { uid ->
        settingsDao.observeSettingsForOwner(uid).map { it?.toModel() ?: UserAppSettings() }
    }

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

    val allAdminEventsFlow: Flow<List<DhammaEvent>> = combine(
        dhammaEventDao.observeAllEvents(),
        dhammaEventDao.observeReminders()
    ) { rows, reminders ->
        val reminderIds = reminders.mapTo(hashSetOf()) { it.eventId }
        val nowMs = System.currentTimeMillis()
        rows.map { entity ->
            val base = entity.toModel(reminderEnabled = entity.id in reminderIds)
            base.copy(lifecycleStatus = DhammaEventProcessor.computeLifecycleStatus(base, nowMs))
        }
    }.distinctUntilChanged()

    val eventSourcesFlow: Flow<List<EventSourceConfig>> =
        dhammaEventDao.observeSources().map { list -> list.map { it.toModel() } }.distinctUntilChanged()

    val discoveryLogsFlow: Flow<List<DiscoveryLogEntry>> =
        dhammaEventDao.observeDiscoveryLogs().map { list -> list.map { it.toModel() } }.distinctUntilChanged()

    val verificationAuditsFlow: Flow<List<EventVerificationAuditEntry>> =
        dhammaEventDao.observeVerifications().map { list -> list.map { it.toModel() } }.distinctUntilChanged()

    val allAudiosAdminFlow: Flow<List<DhammaAudio>> =
        catalogDao.observeAllAudiosAdmin(limit = 500).map { list -> list.map { it.toModel() } }.distinctUntilChanged()

    // ----- Initial Seed & Live Sync -----

    suspend fun getLocalCatalogSnapshotCounts(
        mediaType: DhammaMediaType = DhammaMediaType.AUDIO
    ): Pair<Int, Int> = withContext(Dispatchers.IO) {
        val audios = catalogDao.countQueryAudios("all", "", mediaType.name)
        val sayadaws = catalogDao.observeSayadawCount().first()
        audios to sayadaws
    }

    private fun stableFallbackPublishedDate(key: String, idx: Int): Long {
        val hashOffset = (key.hashCode().toLong() and 0x00FF_FFFFL)
        return 1_600_000_000_000L + hashOffset - idx.coerceAtLeast(0) * 1000L
    }

    suspend fun ensureCanonicalCategories() = withContext(Dispatchers.IO) {
        catalogDao.insertCategoriesIgnore(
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

    private fun isEnglishCatalogMeta(
        sourceId: String,
        sourceName: String,
        language: String = "my"
    ): Boolean {
        return language.equals("en", ignoreCase = true) ||
            sourceId.endsWith("-en", ignoreCase = true) ||
            sourceName.contains("English", ignoreCase = true)
    }

    private fun resolveMyanmarSayadawNameOrNull(
        rawName: String,
        englishSlug: String,
        sourceId: String,
        sourceName: String,
        language: String
    ): String? {
        if (isEnglishCatalogMeta(sourceId, sourceName, language)) return null
        val formatted = DhammaDisplayFormatter.formatSayadawName(rawName, englishSlug)
        return formatted.takeIf { DhammaDisplayFormatter.hasMyanmarScript(it) }
    }

    private fun isMyanmarCatalogAudio(
        title: String,
        section: String?,
        categoryName: String,
        sourceId: String,
        sourceName: String
    ): Boolean {
        if (isEnglishCatalogMeta(sourceId, sourceName)) return false
        val formattedTitle = DhammaDisplayFormatter.formatAudioTitle(title, section, categoryName)
        return DhammaDisplayFormatter.hasMyanmarScript(formattedTitle)
    }

    /**
     * Synchronizes Myanmar-only Sayadaw & Talk catalog from both the published Website API
     * (https://dhamma-audio-pro.ai.studio/api/library/...) and dhammadownload.com
     * Myanmar directories into Room with zero duplicates.
     */
    suspend fun syncDirectoryAndPrioritySayadaws(priorityBatchSize: Int = 10): Result<Int> =
        withContext(Dispatchers.IO) {
            try {
                ensureCanonicalCategories()
                db.withTransaction {
                    catalogDao.pruneEnglishAudios()
                    catalogDao.pruneEnglishSayadaws()
                }
                deduplicateExistingCatalogSafely()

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

                    // Insert Myanmar HTML directory entries FIRST inside a single transaction so pageUrl is preserved
                    val allDirEntries = (mmDirDeferred.await() + abhidhammaMmDeferred.await())
                        .mapNotNull { e ->
                            val myName = resolveMyanmarSayadawNameOrNull(
                                rawName = e.name,
                                englishSlug = e.englishSlug,
                                sourceId = e.sourceId,
                                sourceName = e.sourceName,
                                language = e.language
                            ) ?: return@mapNotNull null
                            e.copy(name = myName)
                        }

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

                    val webSayadaws = webSayadawsDeferred.await().mapNotNull { s ->
                        val myName = resolveMyanmarSayadawNameOrNull(
                            rawName = s.name,
                            englishSlug = s.englishSlug,
                            sourceId = s.sourceId,
                            sourceName = s.sourceName,
                            language = s.language
                        ) ?: return@mapNotNull null
                        s.copy(name = myName)
                    }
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

                if (totalInserted > 0) {
                    catalogDao.refreshSayadawCountsFromAudios()
                }

                val existingAudios = catalogDao.countQueryAudios("all", "")
                val pendingUnindexed = catalogDao.getTopUnindexedSayadaws(1).size
                if (totalInserted == 0 && pendingUnindexed == 0 && existingAudios == 0) {
                    Result.failure(IllegalStateException("Directory ချိတ်ဆက်၍ မရပါ"))
                } else {
                    Result.success(totalInserted)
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

    private suspend fun persistMediaLinksInternal(
        links: List<ParsedMediaLink>,
        sourceId: String,
        sourceName: String,
        existingSayadaws: List<SayadawEntity>,
        sayadawByNormName: Map<String, SayadawEntity>,
        fallbackSayadawPhoto: String = "",
        preferredSayadawId: String? = null
    ): Int {
        val filtered = links.filter { link ->
            val formattedTitle = DhammaDisplayFormatter.formatAudioTitle(
                rawTitle = link.title,
                section = link.section,
                categoryName = link.category.name
            )
            val formattedTeacher = DhammaDisplayFormatter.formatSayadawName(link.sayadawName)
            DhammaDisplayFormatter.hasMyanmarScript(formattedTitle) &&
                DhammaDisplayFormatter.hasMyanmarScript(formattedTeacher)
        }.distinctBy { link ->
            DhammaDownloadScraper.canonicalizeUrl(link.mediaUrl)
                .ifBlank { link.canonicalKey }
                .ifBlank { link.id }
        }
        if (filtered.isEmpty()) return 0

        val parentEntities = mutableListOf<SayadawEntity>()
        val audioEntities = mutableListOf<DhammaAudioEntity>()

        filtered.forEachIndexed { idx, link ->
            val cleanTeacher = DhammaDisplayFormatter.formatSayadawName(link.sayadawName)
            val normTeacher = BilingualSearchMap.normalizeForSearch(cleanTeacher)
            val matchedSayadaw = preferredSayadawId?.let { id ->
                existingSayadaws.firstOrNull { it.id == id }
            } ?: sayadawByNormName[normTeacher]

            val resolvedSayadawId = matchedSayadaw?.id
                ?: DhammaDownloadScraper.makeStableId("media-sayadaw:$normTeacher")
            val resolvedSayadawName = matchedSayadaw?.name ?: cleanTeacher
            val resolvedPhoto = link.thumbnailUrl
                .ifBlank { fallbackSayadawPhoto }
                .ifBlank { matchedSayadaw?.photoUrl.orEmpty() }

            if (matchedSayadaw == null) {
                parentEntities.add(
                    SayadawEntity(
                        id = resolvedSayadawId,
                        name = resolvedSayadawName,
                        photoUrl = resolvedPhoto,
                        verified = true,
                        indexed = true,
                        priorityScore = 150,
                        sourceId = sourceId,
                        sourceName = sourceName,
                        language = "my",
                        lastSyncedAt = System.currentTimeMillis()
                    )
                )
            }

            val blob = BilingualSearchMap.normalizeNfc(
                "${link.title} $resolvedSayadawName ${link.section.orEmpty()} ${link.category.name} ${link.format} ${link.mediaType.label}"
            )
            val canonical = DhammaDownloadScraper.canonicalizeUrl(link.mediaUrl)
                .ifBlank { link.canonicalKey }
                .ifBlank { link.id }
            audioEntities.add(
                DhammaAudioEntity(
                    id = link.id,
                    canonicalUrl = canonical,
                    title = link.title,
                    sayadawId = resolvedSayadawId,
                    sayadawName = resolvedSayadawName,
                    section = link.section,
                    audioUrl = link.mediaUrl,
                    durationSec = 0,
                    categoryId = link.category.id,
                    categoryName = link.category.name,
                    thumbnailUrl = resolvedPhoto,
                    sourceId = sourceId,
                    sourceName = sourceName,
                    format = link.format,
                    publishedDate = stableFallbackPublishedDate(canonical, idx),
                    downloadable = true,
                    searchBlob = blob,
                    mediaType = link.mediaType.name,
                    fileSizeBytes = link.estimatedSizeBytes,
                    pageCount = link.pageCount,
                    available = true
                )
            )
        }

        val dedupedEntities = audioEntities.distinctBy { it.canonicalUrl.ifBlank { it.id } }
        return db.withTransaction {
            if (parentEntities.isNotEmpty()) {
                catalogDao.insertSayadawsIgnore(parentEntities.distinctBy { it.id })
            }
            val results = catalogDao.insertAudiosIgnoreDuplicates(dedupedEntities)
            enrichConflictingEntitiesIfBlank(dedupedEntities, results)
            results.count { it != -1L }
        }
    }

    /**
     * Independent, in-flight deduplicated Video catalog sync (`VideoInMyanmar.htm`).
     * Never crawls PDFs and invokes [onBatchInserted] progressively as batches persist.
     */
    suspend fun syncVideoCatalog(
        maxVideoSayadaws: Int = 18,
        onBatchInserted: (suspend (Int) -> Unit)? = null
    ): Result<Int> = withContext(Dispatchers.IO) {
        cacheCoordinator.runDeduplicated(MediaCacheBucket.VIDEO) {
            try {
                ensureCanonicalCategories()
                val existingSayadaws = catalogDao.observeAllSayadaws().first()
                val sayadawByNormName = existingSayadaws.associateBy {
                    BilingualSearchMap.normalizeForSearch(it.name)
                }
                val fetchedDir = networkSemaphore.withPermit {
                    DhammaDownloadScraper.fetchHtml(DhammaDownloadScraper.VIDEO_IN_MYANMAR_URL)
                } ?: return@runDeduplicated Result.success(0)
                val (entries, directLinks) = DhammaDownloadScraper.parseVideoOrPdfDirectory(
                    html = fetchedDir.first,
                    directoryUrl = fetchedDir.second,
                    sourceId = "dhammadownload-video-mm",
                    sourceName = "Dhamma Download Video (Myanmar)",
                    targetMediaType = DhammaMediaType.VIDEO
                )
                var totalInserted = persistMediaLinksInternal(
                    links = directLinks,
                    sourceId = "dhammadownload-video-mm",
                    sourceName = "Dhamma Download Video (Myanmar)",
                    existingSayadaws = existingSayadaws,
                    sayadawByNormName = sayadawByNormName
                )
                if (totalInserted > 0) {
                    onBatchInserted?.invoke(totalInserted)
                }
                val myEntries = entries.mapNotNull { e ->
                    val myName = resolveMyanmarSayadawNameOrNull(
                        rawName = e.name,
                        englishSlug = e.englishSlug,
                        sourceId = e.sourceId,
                        sourceName = e.sourceName,
                        language = "my"
                    ) ?: return@mapNotNull null
                    e.copy(name = myName)
                }.sortedByDescending { it.priorityScore }.take(maxVideoSayadaws)

                val pageInserted = coroutineScope {
                    myEntries.map { entry ->
                        async(Dispatchers.IO) {
                            val pageHtml = networkSemaphore.withPermit {
                                DhammaDownloadScraper.fetchHtml(entry.pageUrl)
                            } ?: return@async 0
                            val parsed = DhammaDownloadScraper.parseMediaSayadawPage(
                                html = pageHtml.first,
                                pageUrl = pageHtml.second,
                                fallbackSayadaw = entry.name,
                                englishSlug = entry.englishSlug,
                                targetMediaType = DhammaMediaType.VIDEO,
                                sourceIdHint = entry.sourceId
                            )
                            val inserted = persistMediaLinksInternal(
                                links = parsed.links,
                                sourceId = entry.sourceId,
                                sourceName = entry.sourceName,
                                existingSayadaws = existingSayadaws,
                                sayadawByNormName = sayadawByNormName,
                                fallbackSayadawPhoto = parsed.portraitUrl
                            )
                            if (inserted > 0) {
                                onBatchInserted?.invoke(inserted)
                            }
                            inserted
                        }
                    }.awaitAll().sum()
                }
                totalInserted += pageInserted
                if (totalInserted > 0) {
                    catalogDao.refreshSayadawCountsFromAudios()
                }
                Result.success(totalInserted)
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    /**
     * Independent, in-flight deduplicated PDF catalog sync (`eBook-Myanmar.htm`).
     * Never crawls Videos and invokes [onBatchInserted] progressively as batches persist.
     */
    suspend fun syncPdfCatalog(
        maxPdfSayadaws: Int = 18,
        onBatchInserted: (suspend (Int) -> Unit)? = null
    ): Result<Int> = withContext(Dispatchers.IO) {
        cacheCoordinator.runDeduplicated(MediaCacheBucket.PDF_BOOK) {
            try {
                ensureCanonicalCategories()
                val existingSayadaws = catalogDao.observeAllSayadaws().first()
                val sayadawByNormName = existingSayadaws.associateBy {
                    BilingualSearchMap.normalizeForSearch(it.name)
                }
                val fetchedDir = networkSemaphore.withPermit {
                    DhammaDownloadScraper.fetchHtml(DhammaDownloadScraper.EBOOK_IN_MYANMAR_URL)
                } ?: return@runDeduplicated Result.success(0)
                val (entries, directLinks) = DhammaDownloadScraper.parseVideoOrPdfDirectory(
                    html = fetchedDir.first,
                    directoryUrl = fetchedDir.second,
                    sourceId = "dhammadownload-pdf-mm",
                    sourceName = "Dhamma Download eBook (Myanmar)",
                    targetMediaType = DhammaMediaType.PDF
                )
                var totalInserted = persistMediaLinksInternal(
                    links = directLinks,
                    sourceId = "dhammadownload-pdf-mm",
                    sourceName = "Dhamma Download eBook (Myanmar)",
                    existingSayadaws = existingSayadaws,
                    sayadawByNormName = sayadawByNormName
                )
                if (totalInserted > 0) {
                    onBatchInserted?.invoke(totalInserted)
                }
                val myEntries = entries.mapNotNull { e ->
                    val myName = resolveMyanmarSayadawNameOrNull(
                        rawName = e.name,
                        englishSlug = e.englishSlug,
                        sourceId = e.sourceId,
                        sourceName = e.sourceName,
                        language = "my"
                    ) ?: return@mapNotNull null
                    e.copy(name = myName)
                }.sortedByDescending { it.priorityScore }.take(maxPdfSayadaws)

                val pageInserted = coroutineScope {
                    myEntries.map { entry ->
                        async(Dispatchers.IO) {
                            val pageHtml = networkSemaphore.withPermit {
                                DhammaDownloadScraper.fetchHtml(entry.pageUrl)
                            } ?: return@async 0
                            val parsed = DhammaDownloadScraper.parseMediaSayadawPage(
                                html = pageHtml.first,
                                pageUrl = pageHtml.second,
                                fallbackSayadaw = entry.name,
                                englishSlug = entry.englishSlug,
                                targetMediaType = DhammaMediaType.PDF,
                                sourceIdHint = entry.sourceId
                            )
                            val inserted = persistMediaLinksInternal(
                                links = parsed.links,
                                sourceId = entry.sourceId,
                                sourceName = entry.sourceName,
                                existingSayadaws = existingSayadaws,
                                sayadawByNormName = sayadawByNormName,
                                fallbackSayadawPhoto = parsed.portraitUrl
                            )
                            if (inserted > 0) {
                                onBatchInserted?.invoke(inserted)
                            }
                            inserted
                        }
                    }.awaitAll().sum()
                }
                totalInserted += pageInserted
                if (totalInserted > 0) {
                    catalogDao.refreshSayadawCountsFromAudios()
                    cacheCoordinator.markSuccess(MediaCacheBucket.PDF_DOC)
                }
                Result.success(totalInserted)
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Exception) {
                cacheCoordinator.markFailure(MediaCacheBucket.PDF_DOC)
                Result.failure(e)
            }
        }
    }

    /**
     * Crawls verified Video (`VideoInMyanmar.htm`) and eBook PDF (`eBook-Myanmar.htm`) archives
     * from `dhammadownload.com`, delegating to independent deduplicated sync pipelines.
     */
    suspend fun syncVideoAndPdfCatalog(
        maxVideoSayadaws: Int = 18,
        maxPdfSayadaws: Int = 18
    ): Result<Int> = withContext(Dispatchers.IO) {
        coroutineScope {
            val videoDeferred = async { syncVideoCatalog(maxVideoSayadaws = maxVideoSayadaws) }
            val pdfDeferred = async { syncPdfCatalog(maxPdfSayadaws = maxPdfSayadaws) }
            val videoRes = videoDeferred.await()
            val pdfRes = pdfDeferred.await()
            if (videoRes.isFailure && pdfRes.isFailure) {
                Result.failure(videoRes.exceptionOrNull() ?: pdfRes.exceptionOrNull() ?: Exception("Sync failed"))
            } else {
                Result.success(videoRes.getOrDefault(0) + pdfRes.getOrDefault(0))
            }
        }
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
        val audioEntities = parsed.links
            .filter { link ->
                isMyanmarCatalogAudio(
                    title = link.title,
                    section = link.section,
                    categoryName = link.category.name,
                    sourceId = entity.sourceId,
                    sourceName = entity.sourceName
                )
            }
            .mapIndexed { idx, link ->
                val canonical = DhammaDownloadScraper.canonicalizeUrl(link.audioUrl)
                    .ifBlank { link.canonicalKey }
                    .ifBlank { link.id }
                val blob = BilingualSearchMap.normalizeNfc(
                    "${link.title} ${entity.name} ${entity.englishSlug} ${link.section.orEmpty()} ${link.category.name}"
                )
                DhammaAudioEntity(
                    id = link.id,
                    canonicalUrl = canonical,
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
                    publishedDate = stableFallbackPublishedDate(canonical, idx),
                    downloadable = true,
                    searchBlob = blob
                )
            }
            .distinctBy { it.canonicalUrl.ifBlank { it.id } }
        val insertedCount = if (audioEntities.isNotEmpty()) {
            db.withTransaction {
                val results = catalogDao.insertAudiosIgnoreDuplicates(audioEntities)
                enrichConflictingEntitiesIfBlank(audioEntities, results)
                results.count { it != -1L }
            }
        } else 0
        val count = catalogDao.countAudiosForSayadaw(entity.id)
        catalogDao.markSayadawIndexed(
            id = entity.id,
            photoUrl = parsed.portraitUrl,
            audioCount = count,
            featured = entity.featured || (parsed.portraitUrl.isNotBlank() && count >= 15),
            syncedAt = System.currentTimeMillis()
        )
        return insertedCount
    }

    private suspend fun persistWebsiteAudios(dtos: List<WebsiteAudioDto>): Int {
        val playableDtos = dtos
            .filter { dto ->
                DhammaWebsiteApi.isPlayableAudioUrl(dto.audioUrl) &&
                    isMyanmarCatalogAudio(
                        title = dto.title,
                        section = dto.section,
                        categoryName = dto.categoryName,
                        sourceId = dto.sourceId,
                        sourceName = dto.sourceName
                    ) &&
                    resolveMyanmarSayadawNameOrNull(
                        rawName = dto.teacherName,
                        englishSlug = "",
                        sourceId = dto.sourceId,
                        sourceName = dto.sourceName,
                        language = "my"
                    ) != null
            }
            .distinctBy { DhammaDownloadScraper.canonicalizeUrl(it.audioUrl).ifBlank { it.id } }
        if (playableDtos.isEmpty()) return 0
        // Guarantee foreign key parent SayadawEntity exists for every DTO
        val missingParents = playableDtos.distinctBy { it.teacherId }.map { dto ->
            val resolvedTeacher = DhammaDisplayFormatter.formatSayadawName(dto.teacherName)
            SayadawEntity(
                id = dto.teacherId,
                name = resolvedTeacher,
                photoUrl = dto.coverUrl,
                sourceId = dto.sourceId,
                sourceName = dto.sourceName
            )
        }

        val entities = playableDtos.mapIndexed { idx, dto ->
            val resolvedTeacher = DhammaDisplayFormatter.formatSayadawName(dto.teacherName)
            val canonical = DhammaDownloadScraper.canonicalizeUrl(dto.audioUrl)
            val blob = BilingualSearchMap.normalizeNfc(
                "${dto.title} $resolvedTeacher ${dto.teacherName} ${dto.section.orEmpty()} ${dto.categoryName}"
            )
            DhammaAudioEntity(
                id = dto.id,
                canonicalUrl = canonical,
                title = dto.title,
                sayadawId = dto.teacherId,
                sayadawName = resolvedTeacher,
                section = dto.section,
                audioUrl = dto.audioUrl,
                durationSec = dto.durationSec,
                categoryId = dto.categoryId,
                categoryName = dto.categoryName,
                thumbnailUrl = dto.coverUrl,
                sourceId = dto.sourceId,
                sourceName = dto.sourceName,
                format = dto.format,
                publishedDate = if (dto.createdAt > 0L) dto.createdAt else stableFallbackPublishedDate(canonical.ifBlank { dto.id }, idx),
                downloadable = true,
                searchBlob = blob
            )
        }
        val dedupedEntities = entities.distinctBy { it.canonicalUrl.ifBlank { it.id } }
        return db.withTransaction {
            catalogDao.insertSayadawsIgnore(missingParents)
            val inserted = catalogDao.insertAudiosIgnoreDuplicates(dedupedEntities)
            enrichConflictingEntitiesIfBlank(dedupedEntities, inserted)
            inserted.count { it != -1L }
        }
    }

    private suspend fun enrichConflictingEntitiesIfBlank(
        entities: List<DhammaAudioEntity>,
        insertResults: List<Long>
    ) {
        for (i in entities.indices) {
            if (insertResults.getOrNull(i) != -1L) continue
            val incoming = entities[i]
            val hasEnrichableData = incoming.durationSec > 0 ||
                incoming.thumbnailUrl.isNotBlank() ||
                incoming.fileSizeBytes > 0L ||
                incoming.pageCount > 0 ||
                incoming.localFilePath.isNotBlank() ||
                incoming.fileHash.isNotBlank()
            if (!hasEnrichableData) continue
            val existing = catalogDao.getAudioById(incoming.id)
                ?: incoming.canonicalUrl.takeIf { it.isNotBlank() }?.let { catalogDao.getAudioByCanonicalUrl(it) }
                ?: continue
            catalogDao.enrichAudioMetadataIfBlank(
                id = existing.id,
                durationSec = incoming.durationSec,
                thumbnailUrl = incoming.thumbnailUrl,
                fileSizeBytes = incoming.fileSizeBytes,
                pageCount = incoming.pageCount,
                localFilePath = incoming.localFilePath,
                fileHash = incoming.fileHash
            )
        }
    }

    data class CatalogDedupReport(
        val beforeCountByType: Map<DhammaMediaType, Int>,
        val afterCountByType: Map<DhammaMediaType, Int>,
        val removedCountByType: Map<DhammaMediaType, Int>,
        val preservedSameTitleDistinctCount: Int,
        val remappedReferences: Int
    ) {
        val totalBefore: Int get() = beforeCountByType.values.sum()
        val totalAfter: Int get() = afterCountByType.values.sum()
        val totalRemoved: Int get() = removedCountByType.values.sum()
    }

    /**
     * Non-destructive, transactional deduplication for existing catalog records.
     *
     * Rules:
     * - Operates separately per mediaType (MP3 / VIDEO / PDF never merged across types).
     * - Removes ONLY proven true duplicates sharing either:
     *   (a) the same normalized canonical audio/media URL, OR
     *   (b) the same sayadawId and the same non-empty normalized localFilePath.
     * - NEVER merges items that merely share a title with different URLs, parts, or Sayadaws.
     * - Remaps Favorites, Playlists, PlaybackProgress, Bookmarks, and Downloads to the kept ID
     *   so user history and downloaded files are preserved without loss.
     */
    suspend fun deduplicateExistingCatalogSafely(): CatalogDedupReport = withContext(Dispatchers.IO) {
        var totalRemovedAny = false
        val report = db.withTransaction {
            val allRows = catalogDao.getAllAudiosForDedup()
            val beforeCounts = linkedMapOf(
                DhammaMediaType.AUDIO to 0,
                DhammaMediaType.VIDEO to 0,
                DhammaMediaType.PDF to 0
            )
            val removedCounts = linkedMapOf(
                DhammaMediaType.AUDIO to 0,
                DhammaMediaType.VIDEO to 0,
                DhammaMediaType.PDF to 0
            )
            for (row in allRows) {
                val mt = DhammaMediaType.fromRaw(row.mediaType)
                beforeCounts[mt] = (beforeCounts[mt] ?: 0) + 1
            }

            if (allRows.size <= 1) {
                return@withTransaction CatalogDedupReport(
                    beforeCountByType = beforeCounts,
                    afterCountByType = beforeCounts.toMap(),
                    removedCountByType = removedCounts,
                    preservedSameTitleDistinctCount = 0,
                    remappedReferences = 0
                )
            }

            val downloadsAll = downloadDao.getAllOnce()
            val completedDownloadIds = downloadsAll.asSequence()
                .filter { it.status == "completed" && it.localFilePath.isNotBlank() }
                .mapTo(hashSetOf()) { it.audioId }
            val allFavorites = favoriteDao.getAllIncludingDeleted()
            val allPlaylists = playlistDao.getAllIncludingDeleted()
            val allProgress = progressDao.getAllIncludingDeleted()
            val allBookmarks = bookmarkDao.getAllIncludingDeleted()

            val referencedIds = HashSet<String>()
            downloadsAll.forEach { referencedIds.add(it.audioId) }
            allFavorites.filter { it.itemType == "audio" }.forEach { referencedIds.add(it.itemId) }
            allProgress.forEach { referencedIds.add(it.audioId) }
            allBookmarks.forEach { referencedIds.add(it.mediaId) }
            allPlaylists.forEach { pl ->
                pl.audioIdsCsv.split(',').map { it.trim() }.filter { it.isNotEmpty() }.forEach { referencedIds.add(it) }
            }

            val remapOldToKeeper = LinkedHashMap<String, String>()
            var preservedSameTitleCount = 0

            val byType = allRows.groupBy { DhammaMediaType.fromRaw(it.mediaType) }
            for ((mediaType, rows) in byType) {
                if (rows.size <= 1) continue

                val parent = IntArray(rows.size) { it }
                fun find(x: Int): Int {
                    var curr = x
                    while (parent[curr] != curr) {
                        parent[curr] = parent[parent[curr]]
                        curr = parent[curr]
                    }
                    return curr
                }
                fun union(a: Int, b: Int) {
                    val ra = find(a)
                    val rb = find(b)
                    if (ra != rb) parent[rb] = ra
                }

                val firstByUrl = HashMap<String, Int>()
                val firstByLocalPath = HashMap<String, Int>()
                rows.forEachIndexed { idx, row ->
                    val normUrl = DhammaDownloadScraper.canonicalizeUrl(row.audioUrl)
                        .ifBlank { DhammaDownloadScraper.canonicalizeUrl(row.canonicalUrl) }
                    if (normUrl.isNotBlank()) {
                        val prev = firstByUrl.putIfAbsent(normUrl, idx)
                        if (prev != null) union(prev, idx)
                    }
                    val normLocalPath = row.localFilePath.trim().replace('\\', '/').lowercase()
                    if (normLocalPath.isNotBlank()) {
                        val pathKey = "${row.sayadawId}\u0000$normLocalPath"
                        val prev = firstByLocalPath.putIfAbsent(pathKey, idx)
                        if (prev != null) union(prev, idx)
                    }
                }

                val components = rows.indices.groupBy { find(it) }.values
                val keptRows = ArrayList<DhammaAudioEntity>(components.size)

                for (component in components) {
                    if (component.size == 1) {
                        keptRows.add(rows[component[0]])
                        continue
                    }
                    val group = component.map { rows[it] }
                    val keeper = group.sortedWith(
                        compareByDescending<DhammaAudioEntity> { it.localFilePath.isNotBlank() }
                            .thenByDescending { it.id in completedDownloadIds }
                            .thenByDescending { it.id in referencedIds }
                            .thenByDescending { entity ->
                                (if (entity.durationSec > 0) 2 else 0) +
                                    (if (entity.pageCount > 0) 1 else 0) +
                                    (if (entity.fileSizeBytes > 0L) 1 else 0) +
                                    (if (entity.thumbnailUrl.isNotBlank()) 1 else 0) +
                                    (if (entity.fileHash.isNotBlank()) 1 else 0)
                            }
                            .thenByDescending { it.available }
                            .thenBy { if (it.publishedDate > 0L) it.publishedDate else Long.MAX_VALUE }
                            .thenBy { it.id }
                    ).first()

                    for (dup in group) {
                        if (dup.id == keeper.id) continue
                        catalogDao.enrichAudioMetadataIfBlank(
                            id = keeper.id,
                            durationSec = dup.durationSec,
                            thumbnailUrl = dup.thumbnailUrl,
                            fileSizeBytes = dup.fileSizeBytes,
                            pageCount = dup.pageCount,
                            localFilePath = dup.localFilePath,
                            fileHash = dup.fileHash
                        )
                        remapOldToKeeper[dup.id] = keeper.id
                        removedCounts[mediaType] = (removedCounts[mediaType] ?: 0) + 1
                    }
                    keptRows.add(keeper)
                }

                // Count distinct kept items sharing identical normalized titles (intentionally preserved)
                preservedSameTitleCount += keptRows
                    .groupBy { BilingualSearchMap.normalizeForSearch(it.title) }
                    .count { (t, list) -> t.isNotBlank() && list.size > 1 }
            }

            var remappedRefs = 0
            if (remapOldToKeeper.isNotEmpty()) {
                totalRemovedAny = true
                val now = System.currentTimeMillis()

                // 1. Favorites (respect UNIQUE ownerUid, itemType, itemId)
                val favByKey = allFavorites.associateBy { Triple(it.ownerUid, it.itemType, it.itemId) }.toMutableMap()
                for (fav in allFavorites) {
                    if (fav.itemType != "audio") continue
                    val targetId = remapOldToKeeper[fav.itemId] ?: continue
                    val targetKey = Triple(fav.ownerUid, fav.itemType, targetId)
                    val existingTarget = favByKey[targetKey]
                    if (existingTarget == null) {
                        favoriteDao.updateItemId(fav.id, targetId, maxOf(fav.updatedAt, now))
                        favByKey.remove(Triple(fav.ownerUid, fav.itemType, fav.itemId))
                        favByKey[targetKey] = fav.copy(itemId = targetId)
                        remappedRefs += 1
                    } else if (existingTarget.id != fav.id) {
                        if (existingTarget.deleted && !fav.deleted) {
                            favoriteDao.deleteById(existingTarget.id)
                            favoriteDao.updateItemId(fav.id, targetId, maxOf(fav.updatedAt, now))
                            favByKey[targetKey] = fav.copy(itemId = targetId)
                        } else {
                            favoriteDao.deleteById(fav.id)
                        }
                        remappedRefs += 1
                    }
                }

                // 2. Playlists (replace oldId with keeperId and deduplicate IDs)
                for (pl in allPlaylists) {
                    val originalIds = pl.audioIdsCsv.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                    val mappedIds = originalIds.map { remapOldToKeeper[it] ?: it }.distinct()
                    if (mappedIds != originalIds) {
                        playlistDao.upsert(
                            pl.copy(
                                audioIdsCsv = mappedIds.joinToString(","),
                                updatedAt = maxOf(pl.updatedAt, now),
                                syncPending = pl.ownerUid.isNotBlank() || pl.syncPending
                            )
                        )
                        remappedRefs += 1
                    }
                }

                // 3. PlaybackProgress (composite PK audioId, ownerUid)
                val progByKey = allProgress.associateBy { it.audioId to it.ownerUid }.toMutableMap()
                for (prog in allProgress) {
                    val targetId = remapOldToKeeper[prog.audioId] ?: continue
                    val targetKey = targetId to prog.ownerUid
                    val existingTarget = progByKey[targetKey]
                    if (existingTarget == null) {
                        progressDao.upsert(prog.copy(audioId = targetId))
                        progressDao.deleteByAudioIdAndOwner(prog.audioId, prog.ownerUid)
                        progByKey[targetKey] = prog.copy(audioId = targetId)
                        remappedRefs += 1
                    } else {
                        val preferDup = (!prog.deleted && existingTarget.deleted) ||
                            (prog.deleted == existingTarget.deleted && (
                                prog.updatedAt > existingTarget.updatedAt ||
                                    prog.positionSec > existingTarget.positionSec ||
                                    prog.lastReadPage > existingTarget.lastReadPage
                                ))
                        if (preferDup) {
                            progressDao.upsert(prog.copy(audioId = targetId))
                            progByKey[targetKey] = prog.copy(audioId = targetId)
                        }
                        progressDao.deleteByAudioIdAndOwner(prog.audioId, prog.ownerUid)
                        remappedRefs += 1
                    }
                }

                // 4. Bookmarks
                for (bm in allBookmarks) {
                    val targetId = remapOldToKeeper[bm.mediaId] ?: continue
                    bookmarkDao.updateMediaId(bm.id, targetId, maxOf(bm.updatedAt, now))
                    remappedRefs += 1
                }

                // 5. Downloads (never delete physical offline files!)
                val downloadsById = downloadsAll.associateBy { it.audioId }.toMutableMap()
                for (dl in downloadsAll) {
                    val targetId = remapOldToKeeper[dl.audioId] ?: continue
                    val existingTarget = downloadsById[targetId]
                    if (existingTarget == null || (existingTarget.status != "completed" && dl.status == "completed")) {
                        downloadDao.upsert(dl.copy(audioId = targetId))
                        downloadDao.deleteById(dl.audioId)
                        downloadsById[targetId] = dl.copy(audioId = targetId)
                        remappedRefs += 1
                    } else if (existingTarget.localFilePath == dl.localFilePath || dl.status != "completed") {
                        downloadDao.deleteById(dl.audioId)
                        remappedRefs += 1
                    }
                }

                // 6. Remove only verified redundant catalog rows
                for (dupId in remapOldToKeeper.keys) {
                    catalogDao.deleteAudioById(dupId)
                }
                catalogDao.refreshSayadawCountsFromAudios()
            }

            val afterCounts = linkedMapOf(
                DhammaMediaType.AUDIO to ((beforeCounts[DhammaMediaType.AUDIO] ?: 0) - (removedCounts[DhammaMediaType.AUDIO] ?: 0)),
                DhammaMediaType.VIDEO to ((beforeCounts[DhammaMediaType.VIDEO] ?: 0) - (removedCounts[DhammaMediaType.VIDEO] ?: 0)),
                DhammaMediaType.PDF to ((beforeCounts[DhammaMediaType.PDF] ?: 0) - (removedCounts[DhammaMediaType.PDF] ?: 0))
            )

            CatalogDedupReport(
                beforeCountByType = beforeCounts,
                afterCountByType = afterCounts,
                removedCountByType = removedCounts,
                preservedSameTitleDistinctCount = preservedSameTitleCount,
                remappedReferences = remappedRefs
            )
        }
        if (totalRemovedAny) {
            clearMetadataMemoryCaches()
        }
        report
    }

    private fun deduplicateAudiosByCanonicalUrl(audios: List<DhammaAudio>): List<DhammaAudio> {
        if (audios.size <= 1) return audios
        val seenIds = HashSet<String>(audios.size)
        val seenUrls = HashSet<String>(audios.size)
        return audios.filter { audio ->
            val idAdded = seenIds.add(audio.id)
            val canonical = DhammaDownloadScraper.canonicalizeUrl(audio.audioUrl)
            val urlAdded = canonical.isBlank() || seenUrls.add(canonical)
            idAdded && urlAdded
        }
    }

    // ----- Queries -----

    suspend fun getAudiosForSayadaw(sayadawId: String): List<DhammaAudio> =
        getMediaForSayadaw(sayadawId, DhammaMediaType.AUDIO)

    suspend fun getMediaForSayadaw(sayadawId: String, mediaType: DhammaMediaType): List<DhammaAudio> =
        withContext(Dispatchers.IO) {
            val slug = catalogDao.getSayadawById(sayadawId)?.englishSlug.orEmpty()
            val rawEntities = catalogDao.getMediaBySayadawAndType(sayadawId, mediaType.name)
            val orderedEntities = DhammaTitleNaturalSort.orderSeriesNaturallyPreservingBaseOrder(
                items = rawEntities,
                teacherKeySelector = { it.sayadawId.ifBlank { it.sayadawName } },
                partKeySelector = { DhammaTitleNaturalSort.extractPartKey(it.title) },
                titleSelector = { it.title }
            )
            deduplicateAudiosByCanonicalUrl(
                orderedEntities.map { it.toModel(slug) }
            )
        }

    private suspend fun getOrBuildSearchIndexForType(mediaType: DhammaMediaType): List<IndexedAudioEntry> {
        val sig = "${catalogDao.getMediaIndexSignature(mediaType.name).orEmpty()}|${catalogDao.getSayadawIndexSignature().orEmpty()}"
        val current = cachedSearchIndexByType[mediaType]
        if (current != null && sig == cachedSearchSignatureByType[mediaType] && (current.isNotEmpty() || sig.startsWith("0:"))) {
            return current
        }
        val mutex = searchIndexMutexByType.getValue(mediaType)
        return mutex.withLock {
            val latestSig = "${catalogDao.getMediaIndexSignature(mediaType.name).orEmpty()}|${catalogDao.getSayadawIndexSignature().orEmpty()}"
            val latestCached = cachedSearchIndexByType[mediaType]
            if (latestCached != null && latestSig == cachedSearchSignatureByType[mediaType] && (latestCached.isNotEmpty() || latestSig.startsWith("0:"))) {
                return@withLock latestCached
            }
            val slugsById = catalogDao.loadSayadawSlugs().associate { it.id to it.englishSlug }
            val catMetaById = DhammaCatalogConstants.CANONICAL_CATEGORIES.associate {
                it.id to "${it.name} ${it.slug} ${it.description}"
            }
            val rows = catalogDao.loadAudioSearchIndexRowsByType(mediaType.name)
            // Deduplicate inside the search index before computing totals and paginating
            val seenIds = HashSet<String>(rows.size)
            val seenUrls = HashSet<String>(rows.size)
            val seenLocalPaths = HashSet<String>()
            val uniqueRows = rows.sortedByDescending { it.localFilePath.isNotBlank() }.filter { row ->
                val idOk = seenIds.add(row.id)
                val normUrl = DhammaDownloadScraper.canonicalizeUrl(row.audioUrl)
                    .ifBlank { DhammaDownloadScraper.canonicalizeUrl(row.canonicalUrl) }
                val urlOk = normUrl.isBlank() || seenUrls.add(normUrl)
                val normPath = row.localFilePath.trim().replace('\\', '/').lowercase()
                val pathOk = normPath.isBlank() || seenLocalPaths.add("${row.sayadawId}\u0000$normPath")
                idOk && urlOk && pathOk
            }
            val built = uniqueRows.map { row ->
                val slug = slugsById[row.sayadawId].orEmpty()
                val formattedTeacher = DhammaDisplayFormatter.formatSayadawName(row.sayadawName, slug)
                val formattedTitle = DhammaDisplayFormatter.formatAudioTitle(row.title, row.section, row.categoryName)
                val titleNorm = BilingualSearchMap.normalizeForSearch("${row.title} $formattedTitle")
                val teacherNorm = BilingualSearchMap.normalizeForSearch("$formattedTeacher ${row.sayadawName}")
                val catExtra = catMetaById[row.categoryId].orEmpty()
                val allNorm = BilingualSearchMap.normalizeForSearch(
                    "${row.title} $formattedTitle ${row.sayadawName} $formattedTeacher $slug ${row.section.orEmpty()} ${row.categoryName} $catExtra ${row.sourceName} ${row.searchBlob}"
                )
                IndexedAudioEntry(
                    id = row.id,
                    mediaType = DhammaMediaType.fromRaw(row.mediaType),
                    title = row.title,
                    sayadawId = row.sayadawId,
                    sayadawName = row.sayadawName,
                    categoryId = row.categoryId,
                    publishedDate = row.publishedDate,
                    partKey = DhammaTitleNaturalSort.extractPartKey(row.title),
                    titleNorm = titleNorm,
                    titleCompact = BilingualSearchMap.compactForSearch(titleNorm),
                    teacherNorm = teacherNorm,
                    teacherCompact = BilingualSearchMap.compactForSearch(teacherNorm),
                    allNorm = allNorm,
                    allCompact = BilingualSearchMap.compactForSearch(allNorm)
                )
            }
            cachedSearchSignatureByType[mediaType] = latestSig
            cachedSearchIndexByType[mediaType] = built
            built
        }
    }

    suspend fun clearMetadataMemoryCaches() {
        cachedSearchSignatureByType.clear()
        cachedSearchIndexByType.clear()
        cacheCoordinator.clearMetadataTimestamps()
    }

    suspend fun queryAudios(
        categoryId: String,
        query: String,
        sort: String,
        limit: Int,
        offset: Int,
        mediaType: DhammaMediaType = DhammaMediaType.AUDIO
    ): Pair<List<DhammaAudio>, Int> = withContext(Dispatchers.IO) {
        val virtualSutta = if (mediaType == DhammaMediaType.AUDIO) {
            DhammaCatalogConstants.HOME_SUTTA_CARDS
                .firstOrNull { it.id == categoryId && it.id != "cat-paritta" }
        } else {
            null
        }
        val effectiveCat = if (virtualSutta != null) "all" else categoryId
        val rawQ = when {
            virtualSutta != null && query.isNotBlank() -> "${virtualSutta.keyword} $query"
            virtualSutta != null -> virtualSutta.keyword
            else -> query
        }
        val expanded = BilingualSearchMap.expandSearchQuery(rawQ)
        val normQ = expanded.normalized

        val index = getOrBuildSearchIndexForType(mediaType)

        // Blank browse query: sort naturally across categories/sort modes while preserving consistent pagination
        if (normQ.isEmpty()) {
            val filtered = if (effectiveCat == "all") {
                index
            } else {
                index.filter { it.categoryId == effectiveCat }
            }
            if (filtered.isEmpty()) {
                return@withContext emptyList<DhammaAudio>() to 0
            }

            val orderedEntries = when (sort) {
                "title" -> filtered.sortedWith { a, b ->
                    val titleCmp = DhammaTitleNaturalSort.compareByTitleAndParts(a.title, a.partKey, b.title, b.partKey)
                    if (titleCmp != 0) return@sortedWith titleCmp
                    val dateCmp = b.publishedDate.compareTo(a.publishedDate)
                    if (dateCmp != 0) dateCmp else a.id.compareTo(b.id)
                }
                "sayadaw" -> filtered.sortedWith { a, b ->
                    val teacherCmp = DhammaTitleNaturalSort.compareNaturalStrings(a.teacherNorm, b.teacherNorm)
                    if (teacherCmp != 0) return@sortedWith teacherCmp
                    val titleCmp = DhammaTitleNaturalSort.compareByTitleAndParts(a.title, a.partKey, b.title, b.partKey)
                    if (titleCmp != 0) return@sortedWith titleCmp
                    val dateCmp = b.publishedDate.compareTo(a.publishedDate)
                    if (dateCmp != 0) dateCmp else a.id.compareTo(b.id)
                }
                else -> DhammaTitleNaturalSort.orderSeriesNaturallyPreservingBaseOrder(
                    items = filtered.sortedWith(
                        compareByDescending<IndexedAudioEntry> { it.publishedDate }
                            .thenBy { it.id }
                    ),
                    teacherKeySelector = { it.sayadawId.ifBlank { it.sayadawName } },
                    partKeySelector = { it.partKey },
                    titleSelector = { it.title }
                )
            }

            val total = orderedEntries.size
            if (offset >= total || limit <= 0) {
                return@withContext emptyList<DhammaAudio>() to total
            }

            val pageIds = orderedEntries
                .subList(offset.coerceAtLeast(0), minOf(total, offset.coerceAtLeast(0) + limit))
                .map { it.id }

            val slugsById = catalogDao.loadSayadawSlugs().associate { it.id to it.englishSlug }
            val byId = LinkedHashMap<String, DhammaAudio>(pageIds.size)
            for (chunk in pageIds.chunked(450)) {
                for (entity in catalogDao.getAudiosByIds(chunk)) {
                    if (DhammaMediaType.fromRaw(entity.mediaType) == mediaType) {
                        byId[entity.id] = entity.toModel(slugsById[entity.sayadawId].orEmpty())
                    }
                }
            }
            val ordered = deduplicateAudiosByCanonicalUrl(
                pageIds.mapNotNull { byId[it] }.filter { it.mediaType == mediaType }
            )
            return@withContext ordered to total
        }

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
            "title" -> Comparator<Pair<IndexedAudioEntry, Int>> { a, b ->
                val titleCmp = DhammaTitleNaturalSort.compareByTitleAndParts(
                    a.first.title, a.first.partKey, b.first.title, b.first.partKey
                )
                if (titleCmp != 0) return@Comparator titleCmp
                val scoreCmp = b.second.compareTo(a.second)
                if (scoreCmp != 0) return@Comparator scoreCmp
                val dateCmp = b.first.publishedDate.compareTo(a.first.publishedDate)
                if (dateCmp != 0) dateCmp else a.first.id.compareTo(b.first.id)
            }
            "sayadaw" -> Comparator<Pair<IndexedAudioEntry, Int>> { a, b ->
                val teacherCmp = DhammaTitleNaturalSort.compareNaturalStrings(a.first.teacherNorm, b.first.teacherNorm)
                if (teacherCmp != 0) return@Comparator teacherCmp
                val titleCmp = DhammaTitleNaturalSort.compareByTitleAndParts(
                    a.first.title, a.first.partKey, b.first.title, b.first.partKey
                )
                if (titleCmp != 0) return@Comparator titleCmp
                val scoreCmp = b.second.compareTo(a.second)
                if (scoreCmp != 0) scoreCmp else a.first.id.compareTo(b.first.id)
            }
            else -> Comparator<Pair<IndexedAudioEntry, Int>> { a, b ->
                val scoreCmp = b.second.compareTo(a.second)
                if (scoreCmp != 0) return@Comparator scoreCmp
                val dateCmp = b.first.publishedDate.compareTo(a.first.publishedDate)
                if (dateCmp != 0) return@Comparator dateCmp
                val titleCmp = DhammaTitleNaturalSort.compareByTitleAndParts(
                    a.first.title, a.first.partKey, b.first.title, b.first.partKey
                )
                if (titleCmp != 0) titleCmp else a.first.id.compareTo(b.first.id)
            }
        }
        scored.sortWith(comparator)

        val queryHasExplicitDigit = normQ.any { it in '0'..'9' }
        val finalScored = if (sort != "title" && sort != "sayadaw" && !queryHasExplicitDigit) {
            DhammaTitleNaturalSort.orderSeriesNaturallyPreservingBaseOrder(
                items = scored,
                teacherKeySelector = { it.first.sayadawId.ifBlank { it.first.sayadawName } },
                partKeySelector = { it.first.partKey },
                titleSelector = { it.first.title }
            )
        } else {
            scored
        }

        val total = finalScored.size
        if (offset >= total || limit <= 0) {
            return@withContext emptyList<DhammaAudio>() to total
        }

        val pageIds = finalScored
            .subList(offset.coerceAtLeast(0), minOf(total, offset.coerceAtLeast(0) + limit))
            .map { it.first.id }

        val slugsById = catalogDao.loadSayadawSlugs().associate { it.id to it.englishSlug }
        val byId = LinkedHashMap<String, DhammaAudio>(pageIds.size)
        for (chunk in pageIds.chunked(450)) {
            for (entity in catalogDao.getAudiosByIds(chunk)) {
                if (DhammaMediaType.fromRaw(entity.mediaType) == mediaType) {
                    byId[entity.id] = entity.toModel(slugsById[entity.sayadawId].orEmpty())
                }
            }
        }
        val ordered = deduplicateAudiosByCanonicalUrl(
            pageIds.mapNotNull { byId[it] }.filter { it.mediaType == mediaType }
        )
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

    private fun matchesParittaSuttaStrictly(
        audio: DhammaAudio,
        sutta: com.dhammaaudiopro.data.model.ParittaSuttaDef
    ): Boolean {
        // Match ONLY on track title & section (never Sayadaw name/bio) to prevent false positives
        val titleAndSection = BilingualSearchMap.normalizeNfc(
            "${audio.title} ${audio.section.orEmpty()}"
        ).lowercase()
        val compactTitle = titleAndSection.replace(" ", "")
        return sutta.matchKeywords.any { kw ->
            val normKw = BilingualSearchMap.normalizeNfc(kw).lowercase()
            titleAndSection.contains(normKw) || compactTitle.contains(normKw.replace(" ", ""))
        }
    }

    suspend fun loadParittaMatches(): Pair<List<DhammaAudio>, Map<String, List<DhammaAudio>>> =
        withContext(Dispatchers.IO) {
            var fullSet = deduplicateAudiosByCanonicalUrl(
                catalogDao.searchByKeyword("ပရိတ်", 64).map { it.toModel() }
            )
            if (enableRemoteQueryHydration && fullSet.size < 20) {
                val (remoteParitta, _) = DhammaWebsiteApi.queryAudios("all", "ပရိတ်", 1, 70)
                if (remoteParitta.isNotEmpty()) {
                    persistWebsiteAudios(remoteParitta)
                    fullSet = deduplicateAudiosByCanonicalUrl(
                        catalogDao.searchByKeyword("ပရိတ်", 64).map { it.toModel() }
                    )
                }
            }

            suspend fun querySuttaStrictly(
                sutta: com.dhammaaudiopro.data.model.ParittaSuttaDef
            ): List<DhammaAudio> {
                val collected = linkedMapOf<String, DhammaAudio>()
                for (kw in sutta.matchKeywords) {
                    val hits = catalogDao.searchByKeyword(BilingualSearchMap.normalizeNfc(kw), 24)
                    for (h in hits) {
                        val model = h.toModel()
                        if (matchesParittaSuttaStrictly(model, sutta)) {
                            collected.putIfAbsent(model.id, model)
                        }
                    }
                }
                return deduplicateAudiosByCanonicalUrl(collected.values.toList())
            }

            val initialBySutta = linkedMapOf<String, List<DhammaAudio>>()
            val missingRemoteQueries = mutableListOf<com.dhammaaudiopro.data.model.ParittaSuttaDef>()
            for (sutta in DhammaCatalogConstants.PARITTA_11_SUTTAS) {
                val matches = querySuttaStrictly(sutta)
                initialBySutta[sutta.id] = matches
                if (enableRemoteQueryHydration && matches.isEmpty()) {
                    missingRemoteQueries += sutta
                }
            }

            if (missingRemoteQueries.isNotEmpty()) {
                val hydratedAny = coroutineScope {
                    val fetched = missingRemoteQueries.map { sutta ->
                        async(Dispatchers.IO) {
                            networkSemaphore.withPermit {
                                DhammaWebsiteApi.queryAudios("all", sutta.query, 1, 30).first
                            }
                        }
                    }.awaitAll().flatten()
                    if (fetched.isNotEmpty()) persistWebsiteAudios(fetched) > 0 else false
                }
                if (hydratedAny) {
                    for (sutta in missingRemoteQueries) {
                        initialBySutta[sutta.id] = querySuttaStrictly(sutta)
                    }
                }
            }

            val sortedFullSet = DhammaTitleNaturalSort.sortAudiosPreservingBaseOrder(fullSet)
            val sortedBySutta = initialBySutta.mapValues { (_, list) ->
                DhammaTitleNaturalSort.sortAudiosPreservingBaseOrder(list)
            }
            sortedFullSet to sortedBySutta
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

    suspend fun updatePdfPageCount(mediaId: String, pageCount: Int) =
        withContext(Dispatchers.IO) {
            if (pageCount > 0) catalogDao.updatePdfPageCount(mediaId, pageCount)
        }

    suspend fun updateMediaOfflineMetadata(
        mediaId: String,
        localFilePath: String,
        fileSizeBytes: Long,
        fileHash: String
    ) = withContext(Dispatchers.IO) {
        catalogDao.updateMediaOfflineMetadata(mediaId, localFilePath, fileSizeBytes, fileHash)
    }

    suspend fun getPlaybackProgress(mediaId: String): PlaybackProgress? =
        withContext(Dispatchers.IO) {
            progressDao.getByIdForOwner(mediaId, activeOwnerUidFlow.value)?.toModel()
        }

    // ----- Local Personal Data CRUD -----

    suspend fun toggleFavoriteAudio(audio: DhammaAudio, currentlyFavorite: Boolean) =
        withContext(Dispatchers.IO) {
            val uid = activeOwnerUidFlow.value
            val now = System.currentTimeMillis()
            val existing = favoriteDao.getByOwnerAndItem(uid, "audio", audio.id)
            val id = existing?.id ?: if (uid.isBlank()) "audio_${audio.id}" else "${uid}__audio_${audio.id}"
            if (currentlyFavorite) {
                if (uid.isBlank()) {
                    favoriteDao.deleteById(id)
                } else {
                    favoriteDao.softDeleteById(id, now, syncPending = true)
                }
            } else {
                favoriteDao.upsert(
                    FavoriteEntity(
                        id = id,
                        itemType = "audio",
                        itemId = audio.id,
                        title = audio.title,
                        subtitle = audio.teacherName,
                        createdAt = existing?.createdAt ?: now,
                        ownerUid = uid,
                        syncPending = uid.isNotBlank(),
                        deleted = false,
                        updatedAt = now
                    )
                )
            }
        }

    suspend fun toggleFavoriteTeacher(teacher: Teacher, currentlyFavorite: Boolean) =
        withContext(Dispatchers.IO) {
            val uid = activeOwnerUidFlow.value
            val now = System.currentTimeMillis()
            val existing = favoriteDao.getByOwnerAndItem(uid, "teacher", teacher.id)
            val id = existing?.id ?: if (uid.isBlank()) "teacher_${teacher.id}" else "${uid}__teacher_${teacher.id}"
            if (currentlyFavorite) {
                if (uid.isBlank()) {
                    favoriteDao.deleteById(id)
                } else {
                    favoriteDao.softDeleteById(id, now, syncPending = true)
                }
            } else {
                favoriteDao.upsert(
                    FavoriteEntity(
                        id = id,
                        itemType = "teacher",
                        itemId = teacher.id,
                        title = teacher.name,
                        subtitle = "${teacher.audioCount} ပုဒ်",
                        createdAt = existing?.createdAt ?: now,
                        ownerUid = uid,
                        syncPending = uid.isNotBlank(),
                        deleted = false,
                        updatedAt = now
                    )
                )
            }
        }

    suspend fun createPlaylist(name: String, description: String, initialAudioId: String? = null): Playlist? =
        withContext(Dispatchers.IO) {
            val clean = name.trim().take(120)
            if (clean.isEmpty()) return@withContext null
            val uid = activeOwnerUidFlow.value
            val now = System.currentTimeMillis()
            val entity = PlaylistEntity(
                id = "pl_${UUID.randomUUID().toString().take(10)}",
                name = clean,
                description = description.trim().take(400),
                audioIdsCsv = initialAudioId.orEmpty(),
                createdAt = now,
                updatedAt = now,
                ownerUid = uid,
                syncPending = uid.isNotBlank(),
                deleted = false
            )
            playlistDao.upsert(entity)
            entity.toModel()
        }

    suspend fun renamePlaylist(playlistId: String, name: String, description: String): Playlist? =
        withContext(Dispatchers.IO) {
            val clean = name.trim().take(120)
            if (clean.isEmpty()) return@withContext null
            val uid = activeOwnerUidFlow.value
            val existing = playlistDao.getById(playlistId) ?: return@withContext null
            val updated = existing.copy(
                name = clean,
                description = description.trim().take(400),
                updatedAt = System.currentTimeMillis(),
                ownerUid = uid,
                syncPending = uid.isNotBlank(),
                deleted = false
            )
            playlistDao.upsert(updated)
            updated.toModel()
        }

    suspend fun deletePlaylist(playlistId: String) = withContext(Dispatchers.IO) {
        val uid = activeOwnerUidFlow.value
        val now = System.currentTimeMillis()
        if (uid.isBlank()) {
            playlistDao.deleteById(playlistId)
        } else {
            playlistDao.softDeleteById(playlistId, now, syncPending = true)
        }
    }

    suspend fun addAudioToPlaylist(playlistId: String, audioId: String) = withContext(Dispatchers.IO) {
        val uid = activeOwnerUidFlow.value
        val existing = playlistDao.getById(playlistId) ?: return@withContext
        val ids = parseCsv(existing.audioIdsCsv).toMutableList()
        if (!ids.contains(audioId) && ids.size < 150) {
            ids.add(audioId)
            playlistDao.upsert(
                existing.copy(
                    audioIdsCsv = ids.joinToString(","),
                    updatedAt = System.currentTimeMillis(),
                    ownerUid = uid,
                    syncPending = uid.isNotBlank(),
                    deleted = false
                )
            )
        }
    }

    suspend fun removeAudioFromPlaylist(playlistId: String, audioId: String) = withContext(Dispatchers.IO) {
        val uid = activeOwnerUidFlow.value
        val existing = playlistDao.getById(playlistId) ?: return@withContext
        val ids = parseCsv(existing.audioIdsCsv).filterNot { it == audioId }
        playlistDao.upsert(
            existing.copy(
                audioIdsCsv = ids.joinToString(","),
                updatedAt = System.currentTimeMillis(),
                ownerUid = uid,
                syncPending = uid.isNotBlank(),
                deleted = false
            )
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
                downloadedAt = record.downloadedAt,
                mediaType = record.mediaType.name,
                pageCount = record.pageCount,
                fileHash = record.fileHash,
                resolution = record.resolution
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
        completed: Boolean,
        lastReadPage: Int = 0,
        totalPages: Int = audio.pageCount
    ) = withContext(Dispatchers.IO) {
        val uid = activeOwnerUidFlow.value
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
                positionSec = positionSec.coerceAtLeast(0),
                durationSec = durationSec.coerceAtLeast(0),
                completed = completed,
                updatedAt = System.currentTimeMillis(),
                mediaType = audio.mediaType.name,
                lastReadPage = lastReadPage.coerceAtLeast(0),
                totalPages = totalPages.coerceAtLeast(0),
                ownerUid = uid,
                syncPending = uid.isNotBlank(),
                deleted = false
            )
        )
    }

    suspend fun addBookmark(
        media: DhammaAudio,
        positionSec: Int,
        pageNumber: Int,
        note: String = ""
    ): DhammaBookmark = withContext(Dispatchers.IO) {
        val uid = activeOwnerUidFlow.value
        val now = System.currentTimeMillis()
        val entity = BookmarkEntity(
            id = "bm_${UUID.randomUUID().toString().take(12)}",
            mediaId = media.id,
            mediaType = media.mediaType.name,
            positionSec = positionSec.coerceAtLeast(0),
            pageNumber = pageNumber.coerceAtLeast(0),
            note = note.trim().take(500),
            ownerUid = uid,
            syncPending = uid.isNotBlank(),
            deleted = false,
            createdAt = now,
            updatedAt = now
        )
        bookmarkDao.upsert(entity)
        entity.toModel()
    }

    suspend fun deleteBookmark(bookmarkId: String) = withContext(Dispatchers.IO) {
        val uid = activeOwnerUidFlow.value
        val now = System.currentTimeMillis()
        if (uid.isBlank()) {
            bookmarkDao.deleteById(bookmarkId)
        } else {
            bookmarkDao.softDeleteById(bookmarkId, now, syncPending = true)
        }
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
        val uid = activeOwnerUidFlow.value
        settingsDao.upsert(
            AppSettingsEntity(
                ownerUid = uid,
                darkTheme = settings.darkTheme,
                audioQuality = settings.audioQuality,
                defaultSpeed = settings.defaultSpeed,
                wifiOnlyDownload = settings.wifiOnlyDownload,
                autoOfflineSave = settings.autoOfflineSave,
                allowMobileDataDownload = settings.allowMobileDataDownload,
                pdfContinuousMode = settings.pdfContinuousMode,
                notificationsEnabled = settings.notificationsEnabled,
                updatedAt = settings.updatedAt,
                syncPending = uid.isNotBlank()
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
        id = id,
        name = DhammaDisplayFormatter.formatSayadawName(name, englishSlug),
        englishSlug = englishSlug,
        pageUrl = pageUrl,
        photoUrl = photoUrl,
        bio = biography,
        audioCount = totalAudioCount,
        featured = featured,
        indexed = indexed,
        verified = verified,
        sourceId = sourceId,
        sourceName = sourceName,
        language = language,
        lastSyncedAt = lastSyncedAt
    )

    private fun DhammaAudioEntity.toModel(englishSlug: String = "") = DhammaAudio(
        id = id,
        title = DhammaDisplayFormatter.formatAudioTitle(title, section, categoryName),
        teacherId = sayadawId,
        teacherName = DhammaDisplayFormatter.formatSayadawName(sayadawName, englishSlug),
        section = DhammaDisplayFormatter.formatSectionName(section),
        categoryId = categoryId,
        categoryName = categoryName,
        audioUrl = audioUrl,
        coverUrl = thumbnailUrl,
        durationSec = durationSec,
        format = format,
        downloadable = downloadable,
        sourceId = sourceId,
        sourceName = sourceName,
        publishedAt = publishedDate,
        mediaType = DhammaMediaType.fromRaw(mediaType),
        fileSizeBytes = fileSizeBytes,
        pageCount = pageCount,
        localFilePath = localFilePath,
        fileHash = fileHash,
        resolution = resolution,
        available = available
    )

    private fun FavoriteEntity.toModel() = FavoriteItem(
        id = id,
        itemType = itemType,
        itemId = itemId,
        title = if (itemType == "teacher") {
            DhammaDisplayFormatter.formatSayadawName(title)
        } else {
            DhammaDisplayFormatter.formatAudioTitle(title)
        },
        subtitle = if (itemType == "audio") {
            DhammaDisplayFormatter.formatSayadawName(subtitle)
        } else {
            subtitle
        },
        createdAt = createdAt
    )

    private fun PlaylistEntity.toModel() = Playlist(
        id = id, name = name, description = description, audioIds = parseCsv(audioIdsCsv),
        createdAt = createdAt, updatedAt = updatedAt
    )

    private fun DownloadEntity.toModel() = DownloadRecord(
        audioId = audioId,
        sayadawId = sayadawId,
        title = DhammaDisplayFormatter.formatAudioTitle(title),
        teacherName = DhammaDisplayFormatter.formatSayadawName(teacherName),
        coverUrl = coverUrl,
        audioUrl = remoteAudioUrl,
        localFilePath = localFilePath,
        format = format,
        durationSec = durationSec,
        status = status,
        progress = progress,
        bytesDownloaded = bytesDownloaded,
        totalBytes = totalBytes,
        errorMessage = errorMessage,
        downloadedAt = downloadedAt,
        mediaType = DhammaMediaType.fromRaw(mediaType),
        pageCount = pageCount,
        fileHash = fileHash,
        resolution = resolution
    )

    private fun PlaybackProgressEntity.toModel() = PlaybackProgress(
        audioId = audioId,
        title = DhammaDisplayFormatter.formatAudioTitle(title, categoryName = categoryName),
        teacherId = teacherId,
        teacherName = DhammaDisplayFormatter.formatSayadawName(teacherName),
        categoryId = categoryId,
        categoryName = categoryName,
        audioUrl = audioUrl,
        coverUrl = coverUrl,
        format = format,
        positionSec = positionSec,
        durationSec = durationSec,
        completed = completed,
        updatedAt = updatedAt,
        mediaType = DhammaMediaType.fromRaw(mediaType),
        lastReadPage = lastReadPage,
        totalPages = totalPages
    )

    private fun BookmarkEntity.toModel() = DhammaBookmark(
        id = id,
        mediaId = mediaId,
        mediaType = DhammaMediaType.fromRaw(mediaType),
        positionSec = positionSec,
        pageNumber = pageNumber,
        note = note,
        ownerUid = ownerUid,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    // ----- Dhamma Live & Events + Standalone Admin CRUD -----

    suspend fun syncVerifiedEvents(syncEndpointUrl: String = ""): Result<Int> = withContext(Dispatchers.IO) {
        val cleanUrl = syncEndpointUrl.trim().trimEnd('/')
        if (cleanUrl.isEmpty()) {
            val localCount = dhammaEventDao.observeVerifiedEvents().first().size
            return@withContext Result.success(localCount)
        }
        val remoteResult = DhammaEventsApi.fetchVerifiedEventsResult(cleanUrl)
        if (remoteResult.isFailure) {
            return@withContext Result.failure(
                remoteResult.exceptionOrNull() ?: IllegalStateException("Optional sync feed unavailable")
            )
        }
        val remoteEvents = DhammaEventProcessor.deduplicateEvents(
            DhammaEventProcessor.filterPublishedForUsers(remoteResult.getOrDefault(emptyList()))
        )
        if (remoteEvents.isNotEmpty()) {
            dhammaEventDao.upsertEvents(remoteEvents.map { it.toEntity() })
        }
        Result.success(remoteEvents.size)
    }

    suspend fun saveEvents(events: List<DhammaEvent>) = withContext(Dispatchers.IO) {
        val deduped = DhammaEventProcessor.deduplicateEvents(events)
        if (deduped.isNotEmpty()) {
            dhammaEventDao.upsertEvents(deduped.map { it.toEntity() })
        }
    }

    suspend fun saveAdminEvent(draft: AdminEventDraft, adminActor: String): Result<DhammaEvent> =
        withContext(Dispatchers.IO) {
            val cleanTitle = draft.title.trim()
            val cleanSayadaw = draft.sayadawName.trim()
            if (cleanTitle.isEmpty() || cleanSayadaw.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("ခေါင်းစဉ်နှင့် ဆရာတော်အမည် ဖြည့်သွင်းပါ"))
            }

            val now = System.currentTimeMillis()
            val existing = draft.id?.takeIf { it.isNotBlank() }?.let { dhammaEventDao.getById(it) }
            val safeLiveUrl = sanitizeOptionalHttpsUrl(draft.liveUrl)
            val safeSourceUrl = sanitizeOptionalHttpsUrl(draft.sourceUrl).ifBlank { safeLiveUrl }
            val safePosterUrl = sanitizeOptionalHttpsUrl(draft.posterUrl)
            val safeSayadawPhoto = sanitizeOptionalHttpsUrl(draft.sayadawPhotoUrl)
            val dedupKey = DhammaEventProcessor.generateDedupKey(
                liveUrl = safeLiveUrl,
                sourceUrl = safeSourceUrl,
                title = cleanTitle,
                sayadawName = cleanSayadaw,
                startTimeEpochMs = draft.startTimeEpochMs,
                eventDateText = draft.eventDateText.trim()
            )
            val id = existing?.id ?: "adm_${UUID.randomUUID().toString().take(12)}"
            val previousStatus = existing?.verificationStatus ?: "NONE"
            val actionType = if (existing == null) "CREATE" else "EDIT"

            val entity = DhammaEventEntity(
                id = id,
                dedupKey = dedupKey,
                title = cleanTitle,
                sayadawName = cleanSayadaw,
                sayadawPhotoUrl = safeSayadawPhoto,
                categoryName = draft.categoryName.trim().ifBlank { "ဓမ္မသဘင်" },
                eventDateText = draft.eventDateText.trim(),
                startTimeEpochMs = draft.startTimeEpochMs,
                endTimeEpochMs = draft.endTimeEpochMs,
                timezoneId = existing?.timezoneId ?: "Asia/Yangon",
                location = draft.location.trim(),
                organizer = draft.organizer.trim(),
                description = draft.description.trim(),
                posterUrl = safePosterUrl,
                sourcePlatform = draft.sourcePlatform.name,
                sourcePageName = draft.sourcePageName.trim().ifBlank { existing?.sourcePageName.orEmpty() },
                sourceUrl = safeSourceUrl,
                liveUrl = safeLiveUrl,
                verificationStatus = draft.verificationStatus.name,
                lifecycleStatus = draft.lifecycleStatus.name,
                pinned = draft.pinned,
                discoveredAt = existing?.discoveredAt?.takeIf { it > 0L } ?: now,
                updatedAt = now
            )

            db.withTransaction {
                dhammaEventDao.upsertEvent(entity)
                dhammaEventDao.insertVerification(
                    EventVerificationEntity(
                        id = "ver_${UUID.randomUUID().toString().take(12)}",
                        eventId = entity.id,
                        actionType = actionType,
                        adminActor = adminActor,
                        previousStatus = previousStatus,
                        newStatus = entity.verificationStatus,
                        note = if (existing == null) "Created in Admin" else "Edited in Admin",
                        verifiedAt = now
                    )
                )
            }
            Result.success(entity.toModel(reminderEnabled = false))
        }

    suspend fun verifyAdminEvent(
        eventId: String,
        newStatus: EventVerificationStatus,
        adminActor: String,
        note: String = ""
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val existing = dhammaEventDao.getById(eventId)
            ?: return@withContext Result.failure(IllegalArgumentException("တရားပွဲ မှတ်တမ်း မတွေ့ရှိပါ"))
        val now = System.currentTimeMillis()
        db.withTransaction {
            dhammaEventDao.upsertEvent(
                existing.copy(
                    verificationStatus = newStatus.name,
                    updatedAt = now
                )
            )
            dhammaEventDao.insertVerification(
                EventVerificationEntity(
                    id = "ver_${UUID.randomUUID().toString().take(12)}",
                    eventId = eventId,
                    actionType = "MODERATE",
                    adminActor = adminActor,
                    previousStatus = existing.verificationStatus,
                    newStatus = newStatus.name,
                    note = note.trim(),
                    verifiedAt = now
                )
            )
        }
        Result.success(Unit)
    }

    suspend fun toggleAdminEventPin(eventId: String, adminActor: String): Result<Boolean> =
        withContext(Dispatchers.IO) {
            val existing = dhammaEventDao.getById(eventId)
                ?: return@withContext Result.failure(IllegalArgumentException("တရားပွဲ မှတ်တမ်း မတွေ့ရှိပါ"))
            val nextPinned = !existing.pinned
            val now = System.currentTimeMillis()
            db.withTransaction {
                dhammaEventDao.upsertEvent(existing.copy(pinned = nextPinned, updatedAt = now))
                dhammaEventDao.insertVerification(
                    EventVerificationEntity(
                        id = "ver_${UUID.randomUUID().toString().take(12)}",
                        eventId = eventId,
                        actionType = if (nextPinned) "PIN" else "UNPIN",
                        adminActor = adminActor,
                        previousStatus = existing.verificationStatus,
                        newStatus = existing.verificationStatus,
                        note = if (nextPinned) "Pinned by Admin" else "Unpinned by Admin",
                        verifiedAt = now
                    )
                )
            }
            Result.success(nextPinned)
        }

    suspend fun deleteAdminEvent(eventId: String, adminActor: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            val existing = dhammaEventDao.getById(eventId)
                ?: return@withContext Result.failure(IllegalArgumentException("တရားပွဲ မှတ်တမ်း မတွေ့ရှိပါ"))
            val now = System.currentTimeMillis()
            db.withTransaction {
                dhammaEventDao.deleteById(eventId)
                dhammaEventDao.deleteReminder(eventId)
                dhammaEventDao.insertVerification(
                    EventVerificationEntity(
                        id = "ver_${UUID.randomUUID().toString().take(12)}",
                        eventId = eventId,
                        actionType = "DELETE",
                        adminActor = adminActor,
                        previousStatus = existing.verificationStatus,
                        newStatus = "DELETED",
                        note = existing.title,
                        verifiedAt = now
                    )
                )
            }
            Result.success(Unit)
        }

    suspend fun addEventSource(
        name: String,
        platform: EventSourcePlatform,
        channelOrPageId: String,
        feedOrPageUrl: String,
        keywordsFilter: String
    ): Result<EventSourceConfig> = withContext(Dispatchers.IO) {
        val cleanName = name.trim()
        val cleanId = channelOrPageId.trim()
        val cleanUrl = feedOrPageUrl.trim()
        if (cleanName.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Source အမည် ဖြည့်သွင်းပါ"))
        }
        val effectiveUrl = when {
            cleanUrl.isNotBlank() -> cleanUrl
            platform == EventSourcePlatform.YOUTUBE && cleanId.startsWith("UC", ignoreCase = true) ->
                "https://www.youtube.com/feeds/videos.xml?channel_id=$cleanId"
            else -> ""
        }
        if (effectiveUrl.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("HTTPS Feed URL သို့မဟုတ် YouTube Channel ID (UC...) ထည့်သွင်းပါ"))
        }
        val lower = effectiveUrl.lowercase()
        val isLoopback = lower.startsWith("http://127.0.0.1") || lower.startsWith("http://localhost")
        if (!lower.startsWith("https://") && !isLoopback) {
            return@withContext Result.failure(IllegalArgumentException("Source URL သည် HTTPS လိပ်စာ ဖြစ်ရပါမည်"))
        }

        val now = System.currentTimeMillis()
        val entity = EventSourceEntity(
            id = "src_${UUID.randomUUID().toString().take(12)}",
            name = cleanName,
            platform = platform.name,
            channelOrPageId = cleanId,
            feedOrPageUrl = effectiveUrl,
            keywordsFilter = keywordsFilter.trim(),
            active = true,
            lastPolledAt = 0L,
            lastStatus = "READY",
            lastErrorMessage = "",
            createdAt = now
        )
        dhammaEventDao.upsertSource(entity)
        Result.success(entity.toModel())
    }

    suspend fun toggleEventSourceActive(sourceId: String, active: Boolean) = withContext(Dispatchers.IO) {
        dhammaEventDao.setSourceActive(sourceId, active)
    }

    suspend fun deleteEventSource(sourceId: String) = withContext(Dispatchers.IO) {
        dhammaEventDao.deleteSourceById(sourceId)
    }

    // ----- Standalone Catalog Admin CRUD (Sayadaws, Audios, Categories) -----

    suspend fun saveAdminSayadaw(
        id: String?,
        name: String,
        englishSlug: String,
        photoUrl: String,
        bio: String,
        featured: Boolean
    ): Result<Teacher> = withContext(Dispatchers.IO) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("ဆရာတော်အမည် ဖြည့်သွင်းပါ"))
        }
        val existing = id?.takeIf { it.isNotBlank() }?.let { catalogDao.getSayadawById(it) }
        val resolvedId = existing?.id ?: "say_${UUID.randomUUID().toString().take(10)}"
        val now = System.currentTimeMillis()
        val entity = SayadawEntity(
            id = resolvedId,
            name = cleanName,
            englishSlug = englishSlug.trim().ifBlank { existing?.englishSlug.orEmpty() },
            pageUrl = existing?.pageUrl.orEmpty(),
            photoUrl = sanitizeOptionalHttpsUrl(photoUrl),
            biography = bio.trim(),
            verified = true,
            indexed = true,
            featured = featured,
            totalAudioCount = existing?.totalAudioCount ?: 0,
            priorityScore = existing?.priorityScore ?: if (featured) 120 else 60,
            sourceId = existing?.sourceId ?: "admin-local",
            sourceName = existing?.sourceName ?: "Admin Standalone",
            language = existing?.language ?: "my",
            lastSyncedAt = now
        )
        catalogDao.upsertSayadaw(entity)
        Result.success(entity.toModel())
    }

    suspend fun deleteAdminSayadaw(sayadawId: String) = withContext(Dispatchers.IO) {
        catalogDao.deleteSayadawById(sayadawId)
    }

    suspend fun saveAdminAudio(
        id: String?,
        title: String,
        sayadawId: String,
        categoryId: String,
        audioUrl: String,
        coverUrl: String,
        durationSec: Int,
        format: String,
        mediaType: DhammaMediaType = DhammaMediaType.AUDIO,
        fileSizeBytes: Long = 0L,
        pageCount: Int = 0,
        fileHash: String = ""
    ): Result<DhammaAudio> = withContext(Dispatchers.IO) {
        val cleanTitle = title.trim()
        val rawSafeUrl = sanitizeOptionalHttpsUrl(audioUrl)
        val cleanAudioUrl = DhammaDownloadScraper.encodeAnyHttpsUrl(rawSafeUrl) ?: rawSafeUrl
        if (cleanTitle.isEmpty() || cleanAudioUrl.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("တရားခေါင်းစဉ်နှင့် HTTPS URL ဖြည့်သွင်းပါ"))
        }
        val sayadaw = catalogDao.getSayadawById(sayadawId)
            ?: return@withContext Result.failure(IllegalArgumentException("ဆရာတော် ရွေးချယ်ပါ"))
        val existing = id?.takeIf { it.isNotBlank() }?.let { catalogDao.getAudioById(it) }
        val cats = catalogDao.observeCategories().first()
        val category = cats.firstOrNull { it.id == categoryId }?.toModel()
            ?: DhammaCatalogConstants.CANONICAL_CATEGORIES.firstOrNull { it.id == categoryId }
            ?: DhammaCatalogConstants.CANONICAL_CATEGORIES.last()

        val idPrefix = when (mediaType) {
            DhammaMediaType.VIDEO -> "vid_"
            DhammaMediaType.PDF -> "pdf_"
            DhammaMediaType.AUDIO -> "aud_"
        }
        val resolvedId = existing?.id ?: "$idPrefix${UUID.randomUUID().toString().take(12)}"
        val resolvedCanonical = DhammaDownloadScraper.canonicalizeUrl(cleanAudioUrl).ifBlank { "admin/$resolvedId" }
        val cleanHash = fileHash.trim()
        val duplicateByUrl = catalogDao.getAudioByCanonicalUrl(resolvedCanonical)
        if (duplicateByUrl != null && duplicateByUrl.id != resolvedId) {
            return@withContext Result.failure(
                IllegalArgumentException("ဤ URL ဖြင့် ဖိုင်စာရင်းထဲတွင် ရှိပြီးဖြစ်ပါသည်")
            )
        }
        if (cleanHash.isNotEmpty()) {
            val duplicateByHash = catalogDao.getAudioByFileHash(cleanHash)
            if (duplicateByHash != null && duplicateByHash.id != resolvedId) {
                return@withContext Result.failure(
                    IllegalArgumentException("ဤ File Hash ဖြင့် ဖိုင်စာရင်းထဲတွင် ရှိပြီးဖြစ်ပါသည်")
                )
            }
        }
        val defaultFmt = when (mediaType) {
            DhammaMediaType.VIDEO -> "MP4"
            DhammaMediaType.PDF -> "PDF"
            DhammaMediaType.AUDIO -> "MP3"
        }
        val now = System.currentTimeMillis()
        val searchBlob = BilingualSearchMap.normalizeForSearch(
            "$cleanTitle ${sayadaw.name} ${sayadaw.englishSlug} ${category.name} ${mediaType.label}"
        )
        val entity = DhammaAudioEntity(
            id = resolvedId,
            canonicalUrl = resolvedCanonical,
            title = cleanTitle,
            sayadawId = sayadaw.id,
            sayadawName = sayadaw.name,
            section = existing?.section,
            audioUrl = cleanAudioUrl,
            durationSec = durationSec.coerceAtLeast(0),
            categoryId = category.id,
            categoryName = category.name,
            thumbnailUrl = sanitizeOptionalHttpsUrl(coverUrl),
            sourceId = existing?.sourceId ?: "admin-local",
            sourceName = existing?.sourceName ?: "Admin Standalone",
            format = format.trim().ifBlank { defaultFmt }.uppercase(),
            publishedDate = existing?.publishedDate?.takeIf { it > 0L } ?: now,
            downloadable = true,
            searchBlob = searchBlob,
            mediaType = mediaType.name,
            fileSizeBytes = fileSizeBytes.coerceAtLeast(existing?.fileSizeBytes ?: 0L),
            pageCount = pageCount.coerceAtLeast(existing?.pageCount ?: 0),
            localFilePath = existing?.localFilePath.orEmpty(),
            fileHash = cleanHash.ifBlank { existing?.fileHash.orEmpty() },
            available = true
        )
        db.withTransaction {
            catalogDao.upsertAudio(entity)
            catalogDao.refreshSayadawCountsFromAudios()
        }
        Result.success(entity.toModel())
    }

    suspend fun deleteAdminAudio(audioId: String) = withContext(Dispatchers.IO) {
        db.withTransaction {
            catalogDao.deleteAudioById(audioId)
            catalogDao.refreshSayadawCountsFromAudios()
        }
    }

    suspend fun saveAdminCategory(
        id: String?,
        name: String,
        description: String,
        sortOrder: Int
    ): Result<DhammaCategory> = withContext(Dispatchers.IO) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("ကဏ္ဍအမည် ဖြည့်သွင်းပါ"))
        }
        val resolvedId = id?.takeIf { it.isNotBlank() } ?: "cat_${UUID.randomUUID().toString().take(10)}"
        val slug = cleanName.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').ifBlank { resolvedId }
        val entity = CategoryEntity(
            id = resolvedId,
            name = cleanName,
            slug = slug,
            description = description.trim(),
            sortOrder = sortOrder.coerceIn(0, 999)
        )
        catalogDao.upsertCategory(entity)
        Result.success(entity.toModel())
    }

    suspend fun deleteAdminCategory(categoryId: String) = withContext(Dispatchers.IO) {
        catalogDao.deleteCategoryById(categoryId)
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

    private fun sanitizeOptionalHttpsUrl(raw: String): String {
        val clean = raw.trim()
        if (clean.isEmpty()) return ""
        val lower = clean.lowercase()
        return when {
            lower.startsWith("https://") -> clean
            lower.startsWith("http://127.0.0.1") || lower.startsWith("http://localhost") -> clean
            lower.startsWith("http://") -> "https://" + clean.substringAfter("://")
            else -> ""
        }
    }

    private fun AppSettingsEntity.toModel() = UserAppSettings(
        darkTheme = darkTheme,
        audioQuality = audioQuality,
        defaultSpeed = defaultSpeed,
        wifiOnlyDownload = wifiOnlyDownload,
        autoOfflineSave = autoOfflineSave,
        allowMobileDataDownload = allowMobileDataDownload,
        pdfContinuousMode = pdfContinuousMode,
        notificationsEnabled = notificationsEnabled,
        updatedAt = updatedAt
    )

    private fun DhammaEventEntity.toModel(reminderEnabled: Boolean) = DhammaEvent(
        id = id,
        dedupKey = dedupKey,
        title = title,
        sayadawName = sayadawName,
        sayadawPhotoUrl = sayadawPhotoUrl,
        categoryName = categoryName,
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
        sayadawPhotoUrl = sayadawPhotoUrl,
        categoryName = categoryName.ifBlank { "ဓမ္မသဘင်" },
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

    private fun EventSourceEntity.toModel() = EventSourceConfig(
        id = id,
        name = name,
        platform = runCatching { EventSourcePlatform.valueOf(platform) }.getOrDefault(EventSourcePlatform.YOUTUBE),
        channelOrPageId = channelOrPageId,
        feedOrPageUrl = feedOrPageUrl,
        keywordsFilter = keywordsFilter,
        active = active,
        lastPolledAt = lastPolledAt,
        lastStatus = lastStatus,
        lastErrorMessage = lastErrorMessage,
        createdAt = createdAt
    )

    private fun DiscoveryLogEntity.toModel() = DiscoveryLogEntry(
        id = id,
        sourceId = sourceId,
        sourceName = sourceName,
        ranAt = ranAt,
        fetchedCount = fetchedCount,
        insertedCount = insertedCount,
        dedupedCount = dedupedCount,
        status = status,
        errorMessage = errorMessage
    )

    private fun EventVerificationEntity.toModel() = EventVerificationAuditEntry(
        id = id,
        eventId = eventId,
        actionType = actionType,
        adminActor = adminActor,
        previousStatus = previousStatus,
        newStatus = newStatus,
        note = note,
        verifiedAt = verifiedAt
    )
}
