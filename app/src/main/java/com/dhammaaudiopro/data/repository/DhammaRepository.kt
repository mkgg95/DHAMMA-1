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

class DhammaRepository(private val db: DhammaDatabase) {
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
     * Fetches the live Myanmar & English directories from dhammadownload.com, stores Sayadaws
     * in Room, and indexes the top priority Sayadaw pages so Home fills with real MP3 talks
     * and verified portraits immediately.
     */
    suspend fun syncDirectoryAndPrioritySayadaws(priorityBatchSize: Int = 10): Result<Int> =
        withContext(Dispatchers.IO) {
            try {
                ensureCanonicalCategories()

                val mmEntries = DhammaDownloadScraper.fetchHtml(DhammaDownloadScraper.MYANMAR_DIR_URL)
                    ?.let { (html, finalUrl) ->
                        DhammaDownloadScraper.parseDirectory(
                            html = html,
                            directoryUrl = finalUrl,
                            sourceId = "dhammadownload-mm",
                            sourceName = "Dhamma Download (Myanmar)",
                            language = "my"
                        )
                    }.orEmpty()

                val enEntries = DhammaDownloadScraper.fetchHtml(DhammaDownloadScraper.ENGLISH_DIR_URL)
                    ?.let { (html, finalUrl) ->
                        DhammaDownloadScraper.parseDirectory(
                            html = html,
                            directoryUrl = finalUrl,
                            sourceId = "dhammadownload-en",
                            sourceName = "Dhamma Download (English)",
                            language = "en"
                        )
                    }.orEmpty()

                val allEntries = mmEntries + enEntries
                if (allEntries.isNotEmpty()) {
                    catalogDao.insertSayadawsIgnore(
                        allEntries.map { e ->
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
                }

                val unindexed = catalogDao.getTopUnindexedSayadaws(priorityBatchSize)
                var totalInserted = 0
                if (unindexed.isNotEmpty()) {
                    coroutineScope {
                        val counts = unindexed.map { s ->
                            async(Dispatchers.IO) {
                                networkSemaphore.withPermit {
                                    indexSayadawPageInternal(s)
                                }
                            }
                        }.awaitAll()
                        totalInserted = counts.sum()
                    }
                }

                if (allEntries.isEmpty() && unindexed.isEmpty()) {
                    Result.failure(IllegalStateException("Directory ချိတ်ဆက်၍ မရပါ"))
                } else {
                    Result.success(totalInserted)
                }
            } catch (e: Exception) {
                Result.failure(e)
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
        if (entity.pageUrl.isBlank()) return 0
        val fetched = DhammaDownloadScraper.fetchHtml(entity.pageUrl) ?: return 0
        val (html, finalUrl) = fetched
        val parsed = DhammaDownloadScraper.parseSayadawPage(
            html = html,
            pageUrl = finalUrl,
            fallbackSayadaw = entity.name,
            englishSlug = entity.englishSlug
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

        val primaryList = catalogDao.queryAudios(effectiveCat, normQ, sort, limit, offset)
        val primaryTotal = catalogDao.countQueryAudios(effectiveCat, normQ)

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
            val fullSet = catalogDao.searchByKeyword("ပရိတ်", 24).map { it.toModel() }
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

    suspend fun createPlaylist(name: String, description: String, initialAudioId: String? = null) =
        withContext(Dispatchers.IO) {
            val clean = name.trim().take(120)
            if (clean.isEmpty()) return@withContext
            val now = System.currentTimeMillis()
            playlistDao.upsert(
                PlaylistEntity(
                    id = "pl_${UUID.randomUUID().toString().take(10)}",
                    name = clean,
                    description = description.trim().take(400),
                    audioIdsCsv = initialAudioId.orEmpty(),
                    createdAt = now,
                    updatedAt = now
                )
            )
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
                updatedAt = System.currentTimeMillis()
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

    private fun AppSettingsEntity.toModel() = UserAppSettings(
        darkTheme = darkTheme, audioQuality = audioQuality, defaultSpeed = defaultSpeed,
        wifiOnlyDownload = wifiOnlyDownload, notificationsEnabled = notificationsEnabled,
        updatedAt = updatedAt
    )
}
