package com.dhammaaudiopro.viewmodel

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.dhammaaudio.kmpzqx.R
import com.dhammaaudiopro.data.cache.MediaCacheBucket
import com.dhammaaudiopro.data.cache.MediaCacheCoordinator
import com.dhammaaudiopro.data.cache.SharedPrefsCacheTimestampStore
import com.dhammaaudiopro.data.local.AdminBackupManager
import com.dhammaaudiopro.data.local.AdminSessionStore
import com.dhammaaudiopro.data.local.DhammaDatabase
import com.dhammaaudiopro.data.local.LocalAdminAuthManager
import com.dhammaaudiopro.data.local.LocalAuthResult
import com.dhammaaudiopro.data.model.AccountUser
import com.dhammaaudiopro.data.model.AdminAccountSummary
import com.dhammaaudiopro.data.model.AdminBackupSummary
import com.dhammaaudiopro.data.model.AdminDiscoveryResult
import com.dhammaaudiopro.data.model.AdminEventDraft
import com.dhammaaudiopro.data.model.AdminSession
import com.dhammaaudiopro.data.model.AdminTab
import com.dhammaaudiopro.data.model.AppTab
import com.dhammaaudiopro.data.model.AudioSortOption
import com.dhammaaudiopro.data.model.DhammaAudio
import com.dhammaaudiopro.data.model.DhammaBookmark
import com.dhammaaudiopro.data.model.DhammaCategory
import com.dhammaaudiopro.data.model.DhammaEvent
import com.dhammaaudiopro.data.model.DhammaMediaType
import com.dhammaaudiopro.data.model.DiscoveryDateFilter
import com.dhammaaudiopro.data.model.DiscoveryLogEntry
import com.dhammaaudiopro.data.model.DownloadRecord
import com.dhammaaudiopro.data.model.EventFilterTab
import com.dhammaaudiopro.data.model.EventSourceConfig
import com.dhammaaudiopro.data.model.EventSourcePlatform
import com.dhammaaudiopro.data.model.EventVerificationAuditEntry
import com.dhammaaudiopro.data.model.EventVerificationStatus
import com.dhammaaudiopro.data.model.HomeQuickMenuDestination
import com.dhammaaudiopro.data.model.LibraryStats
import com.dhammaaudiopro.data.model.PendingSyncSummary
import com.dhammaaudiopro.data.model.PlaybackProgress
import com.dhammaaudiopro.data.model.Playlist
import com.dhammaaudiopro.data.model.RepeatMode
import com.dhammaaudiopro.data.model.SavedSection
import com.dhammaaudiopro.data.model.SayadawSortOption
import com.dhammaaudiopro.data.model.SleepMode
import com.dhammaaudiopro.data.model.StorageUsageSummary
import com.dhammaaudiopro.data.model.SyncStateType
import com.dhammaaudiopro.data.model.SyncStatusUiState
import com.dhammaaudiopro.data.model.Teacher
import com.dhammaaudiopro.data.model.UserAppSettings
import com.dhammaaudiopro.data.remote.BilingualSearchMap
import com.dhammaaudiopro.data.remote.CloudSyncRepository
import com.dhammaaudiopro.data.remote.DhammaDownloadScraper
import com.dhammaaudiopro.data.remote.DhammaEventProcessor
import com.dhammaaudiopro.data.remote.GoogleAuthManager
import com.dhammaaudiopro.data.remote.LocalDhammaDiscoveryEngine
import com.dhammaaudiopro.data.repository.DhammaRepository
import com.dhammaaudiopro.service.DhammaPlaybackService
import com.dhammaaudiopro.worker.CloudSyncWorker
import com.dhammaaudiopro.worker.DhammaDownloadManager
import com.dhammaaudiopro.worker.DhammaEventReminderScheduler
import com.google.common.util.concurrent.ListenableFuture
import com.google.firebase.FirebaseApp
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

data class PlayerUiState(
    val queue: List<DhammaAudio> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isOfflineSource: Boolean = false,
    val positionSec: Int = 0,
    val durationSec: Int = 0,
    val speed: Float = 1.0f,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val shuffle: Boolean = false,
    val sleepMode: SleepMode = SleepMode.OFF,
    val sleepRemainingSec: Int? = null,
    val expanded: Boolean = false,
    val errorMessage: String? = null
) {
    val currentTrack: DhammaAudio?
        get() = queue.getOrNull(currentIndex)
}

data class VideoPlayerUiState(
    val item: DhammaAudio? = null,
    val initialPositionSec: Int = 0,
    val offlineFilePath: String? = null
)

data class PdfReaderUiState(
    val item: DhammaAudio? = null,
    val initialPage: Int = 1,
    val offlineFilePath: String? = null
)

data class LibraryUiState(
    val mediaType: DhammaMediaType = DhammaMediaType.AUDIO,
    val query: String = "",
    val categoryId: String = "all",
    val sortBy: AudioSortOption = AudioSortOption.LATEST,
    val isGrid: Boolean = false,
    val items: List<DhammaAudio> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val parittaFullSet: List<DhammaAudio> = emptyList(),
    val parittaBySutta: Map<String, List<DhammaAudio>> = emptyMap(),
    val parittaLoading: Boolean = false
)

data class TeacherDetailUiState(
    val teacher: Teacher? = null,
    val allAudios: List<DhammaAudio> = emptyList(),
    val query: String = "",
    val categoryId: String = "all",
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

data class AdminUiState(
    val isOpen: Boolean = false,
    val needsInitialSetup: Boolean = false,
    val session: AdminSession? = null,
    val accountSummary: AdminAccountSummary? = null,
    val oneTimeRecoveryCode: String? = null,
    val activeTab: AdminTab = AdminTab.OVERVIEW,
    val allEvents: List<DhammaEvent> = emptyList(),
    val sayadaws: List<Teacher> = emptyList(),
    val audios: List<DhammaAudio> = emptyList(),
    val categories: List<DhammaCategory> = emptyList(),
    val sources: List<EventSourceConfig> = emptyList(),
    val logs: List<DiscoveryLogEntry> = emptyList(),
    val auditLogs: List<EventVerificationAuditEntry> = emptyList(),
    val lastDiscovery: AdminDiscoveryResult? = null,
    val searchQuery: String = "",
    val discoverQuery: String = "",
    val discoverSayadawFilter: String = "",
    val discoverPlatformFilter: EventSourcePlatform? = null,
    val discoverDateFilter: DiscoveryDateFilter = DiscoveryDateFilter.ALL,
    val discoverSearchHistory: List<String> = emptyList(),
    val backupJsonPreview: String = "",
    val lastBackupSummary: AdminBackupSummary? = null,
    val isAuthLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isActionInProgress: Boolean = false,
    val authError: String? = null,
    val statusBanner: String? = null
) {
    val totalEventsCount: Int
        get() = allEvents.size
    val pendingEvents: List<DhammaEvent>
        get() = allEvents.filter { it.verificationStatus == EventVerificationStatus.PENDING }
    val verifiedEvents: List<DhammaEvent>
        get() = allEvents.filter { it.verificationStatus == EventVerificationStatus.VERIFIED }
    val rejectedEvents: List<DhammaEvent>
        get() = allEvents.filter { it.verificationStatus == EventVerificationStatus.REJECTED }
    val hiddenEvents: List<DhammaEvent>
        get() = allEvents.filter { it.verificationStatus == EventVerificationStatus.HIDDEN }
}

class DhammaViewModel(application: Application) : AndroidViewModel(application) {
    private val syncPrefs by lazy {
        application.getSharedPreferences("dhamma_sync_prefs", Context.MODE_PRIVATE)
    }
    private val cacheCoordinator by lazy {
        MediaCacheCoordinator(store = SharedPrefsCacheTimestampStore(syncPrefs))
    }
    private val db = DhammaDatabase.getInstance(application)
    private val repo = DhammaRepository(db, cacheCoordinator = cacheCoordinator)
    private val downloadManager = DhammaDownloadManager(application)
    private val adminSessionStore = AdminSessionStore(application)
    private val localAuthManager = LocalAdminAuthManager(db, adminSessionStore)
    private val discoveryEngine = LocalDhammaDiscoveryEngine(db)
    private val backupManager = AdminBackupManager(db)
    private val authManager: GoogleAuthManager? by lazy {
        if (FirebaseApp.getApps(application).isEmpty()) null
        else runCatching { GoogleAuthManager(application) }.getOrNull()
    }
    private val cloudSyncRepo: CloudSyncRepository? by lazy {
        if (FirebaseApp.getApps(application).isEmpty()) null
        else runCatching { CloudSyncRepository(application, db) }.getOrNull()
    }
    private var adminDataJob: Job? = null
    private var cloudSyncJob: Job? = null

    // ----- Navigation State -----
    private val _activeTab = MutableStateFlow(AppTab.HOME)
    val activeTab: StateFlow<AppTab> = _activeTab.asStateFlow()

    private val _savedSection = MutableStateFlow(SavedSection.FAVORITES)
    val savedSection: StateFlow<SavedSection> = _savedSection.asStateFlow()

    private val _showAccountHub = MutableStateFlow(false)
    val showAccountHub: StateFlow<Boolean> = _showAccountHub.asStateFlow()

    private val _accountUser = MutableStateFlow(AccountUser())
    val accountUser: StateFlow<AccountUser> = _accountUser.asStateFlow()

    private val _syncStatus = MutableStateFlow(SyncStatusUiState())
    val syncStatus: StateFlow<SyncStatusUiState> = _syncStatus.asStateFlow()

    private val _storageUsage = MutableStateFlow(StorageUsageSummary())
    val storageUsage: StateFlow<StorageUsageSummary> = _storageUsage.asStateFlow()

    private val _isOnline = MutableStateFlow(checkOnlineNow())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val _syncInProgress = MutableStateFlow(false)
    private val _syncError = MutableStateFlow<String?>(null)

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _showExitDialog = MutableStateFlow(false)
    val showExitDialog: StateFlow<Boolean> = _showExitDialog.asStateFlow()

    // ----- Reactive Catalog & Personal Streams -----
    val categories: StateFlow<List<DhammaCategory>> = repo.categoriesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSayadaws: StateFlow<List<Teacher>> = repo.allSayadawsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val featuredSayadaws: StateFlow<List<Teacher>> = repo.featuredSayadawsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val popularSayadaws: StateFlow<List<Teacher>> = repo.popularSayadawsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val latestAudios: StateFlow<List<DhammaAudio>> = repo.latestAudiosFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val suttaCounts: StateFlow<Map<String, Int>> = repo.suttaCountsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val stats: StateFlow<LibraryStats> = combine(
        repo.sayadawCountFlow,
        repo.indexedSayadawCountFlow,
        repo.sayadawsWithPhotosCountFlow,
        repo.audioCountFlow,
        combine(
            repo.videoCountFlow,
            repo.pdfCountFlow,
            _syncInProgress,
            _syncError
        ) { totalV, totalP, syncing, err -> listOf(totalV, totalP, syncing, err) }
    ) { totalS, indexedS, withPhotos, totalA, extra ->
        val totalV = extra[0] as Int
        val totalP = extra[1] as Int
        val syncing = extra[2] as Boolean
        val err = extra[3] as String?
        LibraryStats(
            totalSayadaws = totalS,
            indexedSayadaws = indexedS,
            sayadawsWithPhotos = withPhotos,
            totalAudios = totalA,
            totalVideos = totalV,
            totalPdfs = totalP,
            syncInProgress = syncing,
            syncError = err
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LibraryStats())

    val favoriteAudioIds: StateFlow<Set<String>> = repo.favoritesFlow
        .map { list -> list.filter { it.itemType == "audio" }.map { it.itemId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val favoriteTeacherIds: StateFlow<Set<String>> = repo.favoritesFlow
        .map { list -> list.filter { it.itemType == "teacher" }.map { it.itemId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val playlists: StateFlow<List<Playlist>> = repo.playlistsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloads: StateFlow<List<DownloadRecord>> = repo.downloadsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val completedOfflineFiles: StateFlow<Map<String, String>> = downloads
        .map { list ->
            list.asSequence()
                .filter { it.status == "completed" && it.localFilePath.isNotBlank() }
                .associate { it.audioId to it.localFilePath }
        }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private val _availableStorageBytes = MutableStateFlow(0L)
    val availableStorageBytes: StateFlow<Long> = _availableStorageBytes.asStateFlow()

    val continueListening: StateFlow<PlaybackProgress?> = repo.continueListeningFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val continueWatching: StateFlow<PlaybackProgress?> = repo.continueWatchingFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val continueReading: StateFlow<PlaybackProgress?> = repo.continueReadingFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val listeningHistory: StateFlow<List<PlaybackProgress>> = repo.listeningHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val watchHistory: StateFlow<List<PlaybackProgress>> = repo.watchHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val readingHistory: StateFlow<List<PlaybackProgress>> = repo.readingHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyPlayed: StateFlow<List<PlaybackProgress>> = repo.recentlyPlayedFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bookmarks: StateFlow<List<DhammaBookmark>> = repo.bookmarksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun observeBookmarksForMedia(mediaId: String): Flow<List<DhammaBookmark>> =
        repo.observeBookmarksForMedia(mediaId)

    val searchHistory: StateFlow<List<String>> = repo.searchHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<UserAppSettings> = repo.settingsFlow
        .map { it.copy(darkTheme = false) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserAppSettings(darkTheme = false))

    private val _savedAudioCache = MutableStateFlow<Map<String, DhammaAudio>>(emptyMap())
    val savedAudioCache: StateFlow<Map<String, DhammaAudio>> = _savedAudioCache.asStateFlow()

    // ----- Library Screen State -----
    private val _libraryState = MutableStateFlow(LibraryUiState())
    val libraryState: StateFlow<LibraryUiState> = _libraryState.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val categoriesForActiveMediaType: StateFlow<List<DhammaCategory>> = _libraryState
        .map { it.mediaType }
        .distinctUntilChanged()
        .flatMapLatest { type -> repo.categoriesForTypeFlow(type) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _videoPlayerState = MutableStateFlow(VideoPlayerUiState())
    val videoPlayerState: StateFlow<VideoPlayerUiState> = _videoPlayerState.asStateFlow()

    private val _pdfReaderState = MutableStateFlow(PdfReaderUiState())
    val pdfReaderState: StateFlow<PdfReaderUiState> = _pdfReaderState.asStateFlow()

    private val librarySliceCache = HashMap<DhammaMediaType, LibraryUiState>()
    private var libraryQueryJob: Job? = null
    private var activeLibraryFetchJob: Job? = null
    private var remoteHydrationJob: Job? = null
    private var mediaSyncJobByType = HashMap<DhammaMediaType, Job>()
    private var lastCompletedDownloadIds: Set<String> = emptySet()

    // ----- Teachers Screen State -----
    private val _teacherDirQuery = MutableStateFlow("")
    val teacherDirQuery: StateFlow<String> = _teacherDirQuery.asStateFlow()

    private val _teacherDirSort = MutableStateFlow(SayadawSortOption.POPULAR)
    val teacherDirSort: StateFlow<SayadawSortOption> = _teacherDirSort.asStateFlow()

    private val _teacherDetail = MutableStateFlow(TeacherDetailUiState())
    val teacherDetail: StateFlow<TeacherDetailUiState> = _teacherDetail.asStateFlow()

    // ----- Dhamma Live & Events State -----
    private val _isEventsOverlayOpen = MutableStateFlow(false)
    val isEventsOverlayOpen: StateFlow<Boolean> = _isEventsOverlayOpen.asStateFlow()

    private val _eventsSyncInProgress = MutableStateFlow(false)
    val eventsSyncInProgress: StateFlow<Boolean> = _eventsSyncInProgress.asStateFlow()

    private val _eventsQuery = MutableStateFlow("")
    val eventsQuery: StateFlow<String> = _eventsQuery.asStateFlow()

    private val _eventsFilterTab = MutableStateFlow(EventFilterTab.ALL)
    val eventsFilterTab: StateFlow<EventFilterTab> = _eventsFilterTab.asStateFlow()

    // ----- Protected Standalone Admin Dashboard State -----
    private val _adminState = MutableStateFlow(AdminUiState())
    val adminState: StateFlow<AdminUiState> = _adminState.asStateFlow()

    val verifiedEvents: StateFlow<List<DhammaEvent>> = repo.verifiedEventsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredEvents: StateFlow<List<DhammaEvent>> = combine(
        verifiedEvents,
        _eventsFilterTab,
        _eventsQuery
    ) { all, tab, q ->
        DhammaEventProcessor.filterAndSearchEvents(
            events = all,
            filterTab = tab,
            query = q
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ----- Player State & MediaController -----
    private val _playerState = MutableStateFlow(PlayerUiState())
    val playerState: StateFlow<PlayerUiState> = _playerState.asStateFlow()

    val currentAudioId: StateFlow<String?> = _playerState
        .map { it.currentTrack?.id }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val isAudioPlaying: StateFlow<Boolean> = _playerState
        .map { it.isPlaying }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val hasMiniPlayer: StateFlow<Boolean> = _playerState
        .map { it.currentTrack != null && !it.expanded }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val isPlayerExpanded: StateFlow<Boolean> = _playerState
        .map { it.expanded && it.currentTrack != null }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val activeTeacherPhotoUrl: StateFlow<String> = combine(
        _playerState.map { it.currentTrack }.distinctUntilChanged(),
        allSayadaws
    ) { current, sayadaws ->
        if (current == null) {
            ""
        } else {
            sayadaws.firstOrNull {
                (current.teacherId.isNotBlank() && it.id == current.teacherId) ||
                    it.name.equals(current.teacherName, ignoreCase = true)
            }?.photoUrl.orEmpty()
        }
    }.distinctUntilChanged().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var pendingSeekSec: Int? = null
    private var pendingPlaybackRequest: Pair<DhammaAudio, Int>? = null
    private var pendingExpandFromNotification: Boolean = false
    private var startTrackJob: Job? = null
    private var bufferingWatchdogJob: Job? = null
    private var progressSaveJob: Job? = null
    private var backgroundExpansionJob: Job? = null
    private var lastProgressSavedAt: Long = 0L
    private var lastBufferedPositionMs: Long = -1L
    private var sleepTimerJob: Job? = null
    private var connectivityCallback: ConnectivityManager.NetworkCallback? = null
    @Volatile
    private var hasCompletedInitialSync: Boolean = false

    init {
        registerConnectivityCallback()
        if (!skipMediaControllerForTesting) {
            connectMediaController()
        }
        startProgressTicker()
        observeSavedAudioLookup()
        observeAuthAndAccountState()

        viewModelScope.launch {
            val savedSettings = repo.settingsFlow.first()
            _playerState.update { it.copy(speed = savedSettings.defaultSpeed) }
            repo.ensureCanonicalCategories()
            if (_libraryState.value.items.isEmpty()) {
                refreshLibraryQuery(resetPage = true)
            }
            repo.reconcileDownloadsWithDisk { audioId ->
                downloadManager.getVerifiedLocalFile(audioId) != null
            }
            refreshAvailableStorage()
            if (!skipAutoSyncForTesting) {
                val (audioCount, sayadawCount) = repo.getLocalCatalogSnapshotCounts()
                val lastSyncAt = syncPrefs.getLong(KEY_LAST_CATALOG_SYNC_MS, 0L)
                val cooldownElapsed = System.currentTimeMillis() - lastSyncAt >= CATALOG_SYNC_COOLDOWN_MS
                if (audioCount == 0 || sayadawCount == 0 || cooldownElapsed) {
                    syncLibrary(priorityBatchSize = 10, force = (audioCount == 0 || sayadawCount == 0))
                } else {
                    hasCompletedInitialSync = true
                }
            }
        }
    }

    private fun observeAuthAndAccountState() {
        viewModelScope.launch {
            downloads.collect { list ->
                val completedIds = list.asSequence()
                    .filter { it.status == "completed" }
                    .map { it.audioId }
                    .toSet()
                val completedChanged = completedIds != lastCompletedDownloadIds
                if (completedChanged || _storageUsage.value.offlineTotalBytes == 0L) {
                    lastCompletedDownloadIds = completedIds
                    _storageUsage.value = withContext(Dispatchers.IO) {
                        downloadManager.computeStorageSummary(list)
                    }
                    if (completedChanged && _accountUser.value.isSignedIn && completedIds.isNotEmpty()) {
                        scheduleCloudSyncIfSignedIn()
                    }
                }
            }
        }
        val manager = authManager ?: return
        viewModelScope.launch {
            manager.authStateFlow().collect { user ->
                _accountUser.value = user
                repo.setActiveOwnerUid(user.uid)
                if (!user.isSignedIn) {
                    _syncStatus.value = SyncStatusUiState(state = SyncStateType.GUEST)
                } else {
                    val syncRepo = cloudSyncRepo
                    val guestCount = if (syncRepo != null) {
                        val dismissedKey = "${KEY_GUEST_PROMPT_DISMISSED_PREFIX}${user.uid}"
                        if (syncPrefs.getBoolean(dismissedKey, false)) 0 else syncRepo.countGuestData()
                    } else 0
                    val pending = syncRepo?.computePendingSummary(user.uid) ?: PendingSyncSummary()
                    val (lastSync, lastBackup) = if (_isOnline.value && syncRepo != null) {
                        syncRepo.fetchLastSyncTimestamps(user.uid)
                    } else {
                        syncPrefs.getLong("${KEY_LAST_ACCOUNT_SYNC_PREFIX}${user.uid}", 0L) to
                            syncPrefs.getLong("${KEY_LAST_ACCOUNT_BACKUP_PREFIX}${user.uid}", 0L)
                    }
                    _syncStatus.update { curr ->
                        curr.copy(
                            state = when {
                                !_isOnline.value -> SyncStateType.OFFLINE
                                pending.totalCount > 0 -> SyncStateType.PENDING
                                else -> SyncStateType.SYNCED
                            },
                            lastSyncAt = lastSync.takeIf { it > 0L } ?: curr.lastSyncAt,
                            lastBackupAt = lastBackup.takeIf { it > 0L } ?: curr.lastBackupAt,
                            pendingSummary = pending,
                            errorMessage = null,
                            hasGuestDataPendingPrompt = guestCount > 0,
                            guestItemsCount = guestCount
                        )
                    }
                    if (!skipAutoSyncForTesting && _isOnline.value) {
                        triggerCloudSyncInternal(user = user, isExplicitBackup = false)
                    }
                }
            }
        }
    }

    private fun observeSavedAudioLookup() {
        viewModelScope.launch {
            combine(favoriteAudioIds, playlists, downloads) { favIds, pls, dlList ->
                val allIds = linkedSetOf<String>()
                allIds.addAll(favIds)
                pls.forEach { allIds.addAll(it.audioIds) }
                allIds.toList() to dlList
            }.collect { (ids, dlList) ->
                if (ids.isEmpty()) {
                    _savedAudioCache.value = emptyMap()
                } else {
                    val found = repo.getAudiosByIds(ids).associateBy { it.id }.toMutableMap()
                    for (d in dlList) {
                        if (d.audioId in ids && !found.containsKey(d.audioId)) {
                            found[d.audioId] = DhammaAudio(
                                id = d.audioId,
                                title = d.title,
                                teacherId = d.sayadawId,
                                teacherName = d.teacherName,
                                categoryId = "cat-discourse",
                                categoryName = "Offline",
                                audioUrl = d.audioUrl,
                                coverUrl = d.coverUrl,
                                durationSec = d.durationSec,
                                format = d.format,
                                publishedAt = d.downloadedAt,
                                mediaType = d.mediaType,
                                fileSizeBytes = d.totalBytes,
                                pageCount = d.pageCount,
                                localFilePath = d.localFilePath,
                                fileHash = d.fileHash
                            )
                        }
                    }
                    _savedAudioCache.value = found
                }
            }
        }
    }

    fun syncLibrary(priorityBatchSize: Int = 10, force: Boolean = false) {
        if (_syncInProgress.value) return
        viewModelScope.launch {
            _syncInProgress.value = true
            _syncError.value = null
            val (beforeAudios, _) = repo.getLocalCatalogSnapshotCounts()
            val result = repo.syncDirectoryAndPrioritySayadaws(priorityBatchSize)
            val newlyAdded = result.getOrDefault(0)
            if (result.isFailure) {
                _syncError.value = result.exceptionOrNull()?.message ?: "ချိတ်ဆက်၍ မရပါ"
            } else {
                hasCompletedInitialSync = true
                syncPrefs.edit().putLong(KEY_LAST_CATALOG_SYNC_MS, System.currentTimeMillis()).apply()
            }
            _syncInProgress.value = false
            launch { repo.syncVerifiedEvents(adminSessionStore.getOptionalSyncEndpointUrl()) }
            launch {
                val hasVideos = stats.value.totalVideos > 0
                if (cacheCoordinator.shouldRefresh(MediaCacheBucket.VIDEO, hasCachedData = hasVideos, force = force)) {
                    syncVideoAndPdfLibrary(targetType = DhammaMediaType.VIDEO, force = force)
                }
                val hasPdfs = stats.value.totalPdfs > 0
                if (cacheCoordinator.shouldRefresh(MediaCacheBucket.PDF_BOOK, hasCachedData = hasPdfs, force = force)) {
                    syncVideoAndPdfLibrary(targetType = DhammaMediaType.PDF, force = force)
                }
            }

            val libState = _libraryState.value
            val shouldRefreshLibraryList = libState.query.isBlank() &&
                (libState.items.isEmpty() || (libState.page == 1 && newlyAdded > 0))
            if (shouldRefreshLibraryList) {
                refreshLibraryQuery(resetPage = true)
                if (libState.mediaType == DhammaMediaType.AUDIO && libState.categoryId == "cat-paritta") {
                    loadParittaMatches()
                }
            }

            val shouldExpandRemaining = result.isSuccess &&
                (force || beforeAudios < 500 || newlyAdded > 0) &&
                backgroundExpansionJob?.isActive != true
            if (shouldExpandRemaining) {
                backgroundExpansionJob = viewModelScope.launch {
                    val extra = repo.syncRemainingCatalogBatches()
                    if (extra > 0) {
                        val lib = _libraryState.value
                        if (lib.query.isBlank()) {
                            if (lib.mediaType == DhammaMediaType.AUDIO && lib.categoryId == "cat-paritta") {
                                loadParittaMatches()
                            } else if (lib.page == 1 && lib.items.size < 30) {
                                refreshLibraryQuery(resetPage = true)
                            }
                        }
                    }
                }
            }
        }
    }

    fun syncVideoAndPdfLibrary(
        targetType: DhammaMediaType? = null,
        force: Boolean = false
    ) {
        val resolvedType = targetType ?: _libraryState.value.mediaType.takeIf { it != DhammaMediaType.AUDIO }
        if (resolvedType == null) {
            syncVideoAndPdfLibrary(targetType = DhammaMediaType.VIDEO, force = force)
            syncVideoAndPdfLibrary(targetType = DhammaMediaType.PDF, force = force)
            return
        }
        if (resolvedType == DhammaMediaType.AUDIO) return

        val bucket = if (resolvedType == DhammaMediaType.VIDEO) MediaCacheBucket.VIDEO else MediaCacheBucket.PDF_BOOK
        val hasCached = if (resolvedType == DhammaMediaType.VIDEO) stats.value.totalVideos > 0 else stats.value.totalPdfs > 0
        if (!force && !cacheCoordinator.shouldRefresh(bucket, hasCachedData = hasCached)) {
            return
        }
        if (mediaSyncJobByType[resolvedType]?.isActive == true) {
            return
        }

        val currentLib = _libraryState.value
        if (currentLib.mediaType == resolvedType && currentLib.items.isEmpty() && !hasCached) {
            _libraryState.update { it.copy(isLoading = true, errorMessage = null) }
        }

        mediaSyncJobByType[resolvedType] = viewModelScope.launch {
            var progressiveRefreshed = false
            val onBatch: suspend (Int) -> Unit = { inserted ->
                if (inserted > 0 && !progressiveRefreshed) {
                    progressiveRefreshed = true
                    if (_libraryState.value.mediaType == resolvedType && _libraryState.value.items.isEmpty()) {
                        refreshLibraryQuery(resetPage = true)
                    }
                }
            }
            val result = try {
                kotlinx.coroutines.withTimeout(30_000L) {
                    if (resolvedType == DhammaMediaType.VIDEO) {
                        repo.syncVideoCatalog(onBatchInserted = onBatch)
                    } else {
                        repo.syncPdfCatalog(onBatchInserted = onBatch)
                    }
                }
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Exception) {
                Result.failure(e)
            }
            if (result.isSuccess) {
                val added = result.getOrDefault(0)
                val latestLib = _libraryState.value
                if (latestLib.mediaType == resolvedType) {
                    if (added > 0 && (latestLib.items.isEmpty() || latestLib.page == 1)) {
                        refreshLibraryQuery(resetPage = true)
                    } else {
                        _libraryState.update {
                            if (it.mediaType == resolvedType) {
                                it.copy(
                                    isLoading = false,
                                    errorMessage = if (it.items.isEmpty() && !_isOnline.value) {
                                        "အင်တာနက်ချိတ်ဆက်မှု မရှိသဖြင့် စာရင်းအသစ် ရယူ၍ မရပါ။"
                                    } else null
                                )
                            } else it
                        }
                    }
                }
            } else {
                _libraryState.update {
                    if (it.mediaType == resolvedType) {
                        it.copy(
                            isLoading = false,
                            errorMessage = if (it.items.isEmpty()) {
                                "တရားတော်စာရင်း ရယူ၍ မရပါ — အင်တာနက်စစ်ဆေးပြီး ပြန်ကြိုးစားပါ။"
                            } else null
                        )
                    } else it
                }
            }
        }
    }

    fun indexMoreSayadaws() {
        syncLibrary(priorityBatchSize = 12, force = true)
    }

    // ----- Dhamma Live & Events Actions -----

    fun openEventsOverlay() {
        _isEventsOverlayOpen.value = true
        if (!skipAutoSyncForTesting && verifiedEvents.value.isEmpty()) {
            refreshEvents()
        }
    }

    fun closeEventsOverlay() {
        _isEventsOverlayOpen.value = false
    }

    fun setEventsQuery(q: String) {
        _eventsQuery.value = q
    }

    fun setEventsFilterTab(tab: EventFilterTab) {
        _eventsFilterTab.value = tab
    }

    fun refreshEvents() {
        if (_eventsSyncInProgress.value) return
        viewModelScope.launch {
            _eventsSyncInProgress.value = true
            val res = repo.syncVerifiedEvents(adminSessionStore.getOptionalSyncEndpointUrl())
            _eventsSyncInProgress.value = false
            if (res.isSuccess) {
                val count = res.getOrDefault(0)
                if (count > 0) {
                    showSnackbar("တရားပွဲ အစီအစဉ် ${count} ခု ရယူပြီးပါပြီ")
                }
            } else if (!_isOnline.value) {
                showSnackbar("အင်တာနက်မရှိသဖြင့် သိမ်းဆည်းထားသော အစီအစဉ်များကိုသာ ပြသထားပါသည်")
            }
        }
    }

    fun toggleEventReminder(event: DhammaEvent) {
        val nextEnable = !event.reminderEnabled
        viewModelScope.launch {
            val app = getApplication<Application>()
            if (nextEnable) {
                val scheduledAtMs = withContext(Dispatchers.IO) {
                    DhammaEventReminderScheduler.scheduleReminder(app, event)
                }
                repo.setEventReminder(event.id, enabled = true, scheduledAtMs = scheduledAtMs)
                showSnackbar("တရားပွဲ စတင်မီ ၃၀ မိနစ်အလိုတွင် အသိပေးပါမည်")
            } else {
                withContext(Dispatchers.IO) {
                    DhammaEventReminderScheduler.cancelReminder(app, event.id)
                }
                repo.setEventReminder(event.id, enabled = false)
                showSnackbar("တရားပွဲ အသိပေးချက်ကို ပိတ်လိုက်ပါပြီ")
            }
        }
    }

    // ----- Protected Standalone Admin Dashboard Actions (On-Device Room + PBKDF2) -----

    fun openAdminDashboard() {
        _adminState.update {
            it.copy(
                isOpen = true,
                isAuthLoading = true,
                authError = null,
                statusBanner = null
            )
        }
        viewModelScope.launch {
            val needsSetup = localAuthManager.needsInitialSetup()
            val summary = localAuthManager.getAccountSummary()
            val activeSession = if (needsSetup) null else localAuthManager.verifyActiveSession()
            if (activeSession != null) {
                _adminState.update {
                    it.copy(
                        isAuthLoading = false,
                        needsInitialSetup = false,
                        session = activeSession,
                        accountSummary = summary,
                        authError = null
                    )
                }
                startObservingAdminStreams()
            } else {
                adminDataJob?.cancel()
                adminDataJob = null
                _adminState.update {
                    it.copy(
                        isAuthLoading = false,
                        needsInitialSetup = needsSetup,
                        session = null,
                        accountSummary = summary
                    )
                }
            }
        }
    }

    fun closeAdminDashboard() {
        _adminState.update { it.copy(isOpen = false, authError = null) }
    }

    fun selectAdminTab(tab: AdminTab) {
        _adminState.update { it.copy(activeTab = tab) }
    }

    fun setAdminSearchQuery(q: String) {
        _adminState.update { it.copy(searchQuery = q) }
    }

    fun createPrimaryAdminAccount(username: String, password: String, timeoutMinutes: Int) {
        _adminState.update { it.copy(isAuthLoading = true, authError = null) }
        viewModelScope.launch {
            when (val res = localAuthManager.createPrimaryAdmin(username, password, timeoutMinutes)) {
                is LocalAuthResult.Success -> {
                    val (session, recoveryCode) = res.data
                    val summary = localAuthManager.getAccountSummary()
                    _adminState.update {
                        it.copy(
                            isAuthLoading = false,
                            needsInitialSetup = false,
                            session = session,
                            accountSummary = summary,
                            oneTimeRecoveryCode = recoveryCode,
                            authError = null,
                            statusBanner = "Standalone Admin Account (${session.username}) ဖန်တီးပြီးပါပြီ"
                        )
                    }
                    startObservingAdminStreams()
                }
                is LocalAuthResult.Locked -> {
                    _adminState.update { it.copy(isAuthLoading = false, session = null, authError = res.message) }
                }
                is LocalAuthResult.Error -> {
                    _adminState.update { it.copy(isAuthLoading = false, session = null, authError = res.message) }
                }
            }
        }
    }

    fun loginAdmin(username: String, password: String) {
        _adminState.update { it.copy(isAuthLoading = true, authError = null) }
        viewModelScope.launch {
            when (val res = localAuthManager.login(username, password)) {
                is LocalAuthResult.Success -> {
                    val session = res.data
                    val summary = localAuthManager.getAccountSummary()
                    _adminState.update {
                        it.copy(
                            isAuthLoading = false,
                            needsInitialSetup = false,
                            session = session,
                            accountSummary = summary,
                            authError = null,
                            statusBanner = "${session.username} ဖြင့် Standalone Admin ဝင်ရောက်ပြီးပါပြီ"
                        )
                    }
                    startObservingAdminStreams()
                }
                is LocalAuthResult.Locked -> {
                    _adminState.update { it.copy(isAuthLoading = false, session = null, authError = res.message) }
                }
                is LocalAuthResult.Error -> {
                    _adminState.update { it.copy(isAuthLoading = false, session = null, authError = res.message) }
                }
            }
        }
    }

    fun recoverAdminPassword(username: String, recoveryCode: String, newPassword: String) {
        _adminState.update { it.copy(isAuthLoading = true, authError = null) }
        viewModelScope.launch {
            when (val res = localAuthManager.recoverPasswordWithCode(username, recoveryCode, newPassword)) {
                is LocalAuthResult.Success -> {
                    val (session, rotatedCode) = res.data
                    val summary = localAuthManager.getAccountSummary()
                    _adminState.update {
                        it.copy(
                            isAuthLoading = false,
                            needsInitialSetup = false,
                            session = session,
                            accountSummary = summary,
                            oneTimeRecoveryCode = rotatedCode,
                            authError = null,
                            statusBanner = "Password အသစ် ပြန်လည်သတ်မှတ်ပြီးပါပြီ"
                        )
                    }
                    startObservingAdminStreams()
                }
                is LocalAuthResult.Locked -> {
                    _adminState.update { it.copy(isAuthLoading = false, authError = res.message) }
                }
                is LocalAuthResult.Error -> {
                    _adminState.update { it.copy(isAuthLoading = false, authError = res.message) }
                }
            }
        }
    }

    fun dismissRecoveryCodeBanner() {
        _adminState.update { it.copy(oneTimeRecoveryCode = null) }
    }

    fun changeAdminPassword(currentPassword: String, newPassword: String) {
        viewModelScope.launch {
            ensureActiveAdminSession() ?: return@launch
            _adminState.update { it.copy(isActionInProgress = true) }
            when (val res = localAuthManager.changePassword(currentPassword, newPassword)) {
                is LocalAuthResult.Success -> {
                    _adminState.update {
                        it.copy(
                            isActionInProgress = false,
                            oneTimeRecoveryCode = res.data,
                            statusBanner = "Password ပြောင်းလဲပြီး Recovery Code အသစ် ထုတ်ပေးပြီးပါပြီ"
                        )
                    }
                }
                is LocalAuthResult.Locked -> {
                    _adminState.update { it.copy(isActionInProgress = false, statusBanner = res.message) }
                }
                is LocalAuthResult.Error -> {
                    _adminState.update { it.copy(isActionInProgress = false, statusBanner = res.message) }
                }
            }
        }
    }

    fun updateAdminPreferences(timeoutMinutes: Int, optionalSyncUrl: String) {
        viewModelScope.launch {
            ensureActiveAdminSession() ?: return@launch
            _adminState.update { it.copy(isActionInProgress = true) }
            when (val res = localAuthManager.updateAdminPreferences(timeoutMinutes, optionalSyncUrl)) {
                is LocalAuthResult.Success -> {
                    val summary = localAuthManager.getAccountSummary()
                    _adminState.update {
                        it.copy(
                            isActionInProgress = false,
                            session = res.data,
                            accountSummary = summary,
                            statusBanner = "Admin Settings သိမ်းဆည်းပြီးပါပြီ"
                        )
                    }
                }
                is LocalAuthResult.Locked -> {
                    _adminState.update { it.copy(isActionInProgress = false, statusBanner = res.message) }
                }
                is LocalAuthResult.Error -> {
                    _adminState.update { it.copy(isActionInProgress = false, statusBanner = res.message) }
                }
            }
        }
    }

    fun logoutAdmin() {
        adminDataJob?.cancel()
        adminDataJob = null
        localAuthManager.logout()
        _adminState.update {
            it.copy(
                session = null,
                oneTimeRecoveryCode = null,
                allEvents = emptyList(),
                sayadaws = emptyList(),
                audios = emptyList(),
                categories = emptyList(),
                sources = emptyList(),
                logs = emptyList(),
                auditLogs = emptyList(),
                lastDiscovery = null,
                backupJsonPreview = "",
                lastBackupSummary = null,
                statusBanner = null,
                authError = null,
                isRefreshing = false,
                isActionInProgress = false
            )
        }
    }

    private fun startObservingAdminStreams() {
        adminDataJob?.cancel()
        adminDataJob = viewModelScope.launch {
            launch {
                repo.allAdminEventsFlow.collect { events ->
                    _adminState.update { it.copy(allEvents = events) }
                }
            }
            launch {
                repo.eventSourcesFlow.collect { sources ->
                    _adminState.update { it.copy(sources = sources) }
                }
            }
            launch {
                repo.discoveryLogsFlow.collect { logs ->
                    _adminState.update { it.copy(logs = logs) }
                }
            }
            launch {
                repo.verificationAuditsFlow.collect { audits ->
                    _adminState.update { it.copy(auditLogs = audits) }
                }
            }
            launch {
                repo.allSayadawsFlow.collect { sayadaws ->
                    _adminState.update { it.copy(sayadaws = sayadaws) }
                }
            }
            launch {
                repo.allAudiosAdminFlow.collect { audios ->
                    _adminState.update { it.copy(audios = audios) }
                }
            }
            launch {
                repo.categoriesFlow.collect { cats ->
                    _adminState.update { it.copy(categories = cats) }
                }
            }
        }
    }

    private suspend fun ensureActiveAdminSession(): AdminSession? {
        val active = localAuthManager.touchSessionActivity()
        if (active == null) {
            handleAdminUnauthorized("Admin Session သက်တမ်းကုန်ဆုံးသွားပါပြီ — ထပ်မံ Login ဝင်ပါ")
            return null
        }
        _adminState.update { curr ->
            if (curr.session != active) curr.copy(session = active) else curr
        }
        return active
    }

    fun refreshAdminDashboard() {
        viewModelScope.launch {
            val active = ensureActiveAdminSession() ?: return@launch
            _adminState.update { it.copy(isRefreshing = true) }
            if (adminDataJob?.isActive != true) {
                startObservingAdminStreams()
            }
            val summary = localAuthManager.getAccountSummary()
            val syncUrl = active.optionalSyncEndpointUrl
            val syncNote = if (syncUrl.isNotBlank()) {
                val res = repo.syncVerifiedEvents(syncUrl)
                if (res.isSuccess) " · Optional Feed မှ ${res.getOrDefault(0)} ခု Sync ပြီး"
                else " · Optional Feed Error: ${res.exceptionOrNull()?.message.orEmpty()}"
            } else {
                ""
            }
            _adminState.update { curr ->
                curr.copy(
                    isRefreshing = false,
                    accountSummary = summary,
                    statusBanner = if (syncNote.isNotBlank()) "Local Database ပြန်လည်စစ်ဆေးပြီး$syncNote" else curr.statusBanner
                )
            }
        }
    }

    fun verifyAdminEvent(eventId: String, status: EventVerificationStatus, note: String = "") {
        viewModelScope.launch {
            val session = ensureActiveAdminSession() ?: return@launch
            _adminState.update { it.copy(isActionInProgress = true) }
            val res = repo.verifyAdminEvent(eventId, status, session.username, note)
            val label = when (status) {
                EventVerificationStatus.VERIFIED -> "အတည်ပြုပြီး (Public Events တွင် ချက်ချင်းပြသပါမည်)"
                EventVerificationStatus.REJECTED -> "ပယ်ချလိုက်ပါပြီ"
                EventVerificationStatus.HIDDEN -> "ဖျောက်ထားလိုက်ပါပြီ"
                EventVerificationStatus.PENDING -> "စိစစ်ရန်စာရင်းသို့ ပြန်ပို့ပြီးပါပြီ"
            }
            _adminState.update {
                it.copy(
                    isActionInProgress = false,
                    statusBanner = res.fold(
                        onSuccess = { label },
                        onFailure = { err -> err.message ?: "ပြင်ဆင်၍ မရပါ" }
                    )
                )
            }
        }
    }

    fun toggleAdminEventPin(event: DhammaEvent) {
        viewModelScope.launch {
            val session = ensureActiveAdminSession() ?: return@launch
            _adminState.update { it.copy(isActionInProgress = true) }
            val res = repo.toggleAdminEventPin(event.id, session.username)
            _adminState.update {
                it.copy(
                    isActionInProgress = false,
                    statusBanner = res.fold(
                        onSuccess = { pinned -> if (pinned) "ထိပ်ဆုံးတွင် Pin တင်ပြီးပါပြီ" else "Pin ဖြုတ်လိုက်ပါပြီ" },
                        onFailure = { err -> err.message ?: "Pin ပြင်ဆင်၍ မရပါ" }
                    )
                )
            }
        }
    }

    fun saveAdminEvent(draft: AdminEventDraft) {
        viewModelScope.launch {
            val session = ensureActiveAdminSession() ?: return@launch
            _adminState.update { it.copy(isActionInProgress = true) }
            val res = repo.saveAdminEvent(draft, session.username)
            val msg = if (draft.id.isNullOrBlank()) "တရားပွဲအသစ် ထည့်သွင်းပြီးပါပြီ" else "တရားပွဲအချက်အလက် ပြင်ဆင်ပြီးပါပြီ"
            _adminState.update {
                it.copy(
                    isActionInProgress = false,
                    statusBanner = res.fold(
                        onSuccess = { msg },
                        onFailure = { err -> err.message ?: "သိမ်းဆည်း၍ မရပါ" }
                    )
                )
            }
        }
    }

    fun deleteAdminEvent(eventId: String) {
        viewModelScope.launch {
            val session = ensureActiveAdminSession() ?: return@launch
            _adminState.update { it.copy(isActionInProgress = true) }
            val res = repo.deleteAdminEvent(eventId, session.username)
            _adminState.update {
                it.copy(
                    isActionInProgress = false,
                    statusBanner = res.fold(
                        onSuccess = { "တရားပွဲကို ဖျက်လိုက်ပါပြီ" },
                        onFailure = { err -> err.message ?: "ဖျက်၍ မရပါ" }
                    )
                )
            }
        }
    }

    fun triggerAdminDiscovery() {
        viewModelScope.launch {
            ensureActiveAdminSession() ?: return@launch
            _adminState.update {
                it.copy(
                    isActionInProgress = true,
                    statusBanner = "Active Sources များမှ တရားပွဲသတင်းများ ရှာဖွေနေပါသည်..."
                )
            }
            val d = discoveryEngine.discoverAllActiveSources()
            _adminState.update {
                it.copy(
                    isActionInProgress = false,
                    lastDiscovery = d,
                    statusBanner = "စစ်ဆေးပြီး ${d.sourcesChecked} ခု · တွေ့ရှိ ${d.fetchedTotal} · အသစ် ${d.insertedTotal} · ထပ်နေ ${d.dedupedTotal} · အမှား ${d.failedSources}"
                )
            }
        }
    }

    fun retryAdminSource(sourceId: String) {
        viewModelScope.launch {
            ensureActiveAdminSession() ?: return@launch
            _adminState.update {
                it.copy(
                    isActionInProgress = true,
                    statusBanner = "Source ကို ပြန်လည် Scan လုပ်နေပါသည်..."
                )
            }
            val d = discoveryEngine.discoverSingleSource(sourceId)
            _adminState.update {
                it.copy(
                    isActionInProgress = false,
                    lastDiscovery = d,
                    statusBanner = "Retry ပြီး: တွေ့ရှိ ${d.fetchedTotal} · အသစ် ${d.insertedTotal} · ထပ်နေ ${d.dedupedTotal}"
                )
            }
        }
    }

    fun setDiscoverFilters(
        query: String,
        sayadaw: String,
        platform: EventSourcePlatform?,
        dateFilter: DiscoveryDateFilter
    ) {
        _adminState.update {
            it.copy(
                discoverQuery = query,
                discoverSayadawFilter = sayadaw,
                discoverPlatformFilter = platform,
                discoverDateFilter = dateFilter
            )
        }
    }

    fun submitDiscoverQuery(query: String) {
        val clean = query.trim()
        _adminState.update { curr ->
            val nextHistory = if (clean.length >= 2) {
                (listOf(clean) + curr.discoverSearchHistory.filterNot { it.equals(clean, ignoreCase = true) }).take(10)
            } else curr.discoverSearchHistory
            curr.copy(discoverQuery = clean, discoverSearchHistory = nextHistory)
        }
    }

    fun addAdminSource(
        name: String,
        platform: EventSourcePlatform,
        channelOrPageId: String,
        feedOrPageUrl: String,
        keywordsFilter: String
    ) {
        viewModelScope.launch {
            ensureActiveAdminSession() ?: return@launch
            _adminState.update { it.copy(isActionInProgress = true) }
            val res = repo.addEventSource(name, platform, channelOrPageId, feedOrPageUrl, keywordsFilter)
            _adminState.update {
                it.copy(
                    isActionInProgress = false,
                    statusBanner = res.fold(
                        onSuccess = { src -> "ရင်းမြစ်အသစ် (${src.name}) ထည့်သွင်းပြီးပါပြီ" },
                        onFailure = { err -> err.message ?: "ရင်းမြစ် ထည့်သွင်း၍ မရပါ" }
                    )
                )
            }
        }
    }

    fun toggleAdminSourceActive(sourceId: String, active: Boolean) {
        viewModelScope.launch {
            ensureActiveAdminSession() ?: return@launch
            _adminState.update { it.copy(isActionInProgress = true) }
            repo.toggleEventSourceActive(sourceId, active)
            _adminState.update {
                it.copy(
                    isActionInProgress = false,
                    statusBanner = if (active) "ရင်းမြစ်ကို ဖွင့်လိုက်ပါပြီ" else "ရင်းမြစ်ကို ခေတ္တပိတ်လိုက်ပါပြီ"
                )
            }
        }
    }

    fun deleteAdminSource(sourceId: String) {
        viewModelScope.launch {
            ensureActiveAdminSession() ?: return@launch
            _adminState.update { it.copy(isActionInProgress = true) }
            repo.deleteEventSource(sourceId)
            _adminState.update {
                it.copy(isActionInProgress = false, statusBanner = "ရင်းမြစ်ကို ဖျက်လိုက်ပါပြီ")
            }
        }
    }

    fun saveAdminSayadaw(
        id: String?,
        name: String,
        englishSlug: String,
        photoUrl: String,
        bio: String,
        featured: Boolean
    ) {
        viewModelScope.launch {
            ensureActiveAdminSession() ?: return@launch
            _adminState.update { it.copy(isActionInProgress = true) }
            val res = repo.saveAdminSayadaw(id, name, englishSlug, photoUrl, bio, featured)
            _adminState.update {
                it.copy(
                    isActionInProgress = false,
                    statusBanner = res.fold(
                        onSuccess = { t -> "${t.name} ကို သိမ်းဆည်းပြီးပါပြီ" },
                        onFailure = { err -> err.message ?: "ဆရာတော် သိမ်းဆည်း၍ မရပါ" }
                    )
                )
            }
        }
    }

    fun deleteAdminSayadaw(sayadawId: String) {
        viewModelScope.launch {
            ensureActiveAdminSession() ?: return@launch
            _adminState.update { it.copy(isActionInProgress = true) }
            repo.deleteAdminSayadaw(sayadawId)
            _adminState.update {
                it.copy(isActionInProgress = false, statusBanner = "ဆရာတော် မှတ်တမ်းကို ဖျက်လိုက်ပါပြီ")
            }
        }
    }

    fun saveAdminAudio(
        id: String?,
        title: String,
        sayadawId: String,
        categoryId: String,
        audioUrl: String,
        coverUrl: String,
        durationSec: Int,
        format: String,
        mediaType: DhammaMediaType = DhammaMediaType.AUDIO,
        pageCount: Int = 0
    ) {
        viewModelScope.launch {
            ensureActiveAdminSession() ?: return@launch
            _adminState.update { it.copy(isActionInProgress = true) }
            val res = repo.saveAdminAudio(
                id = id,
                title = title,
                sayadawId = sayadawId,
                categoryId = categoryId,
                audioUrl = audioUrl,
                coverUrl = coverUrl,
                durationSec = durationSec,
                format = format,
                mediaType = mediaType,
                pageCount = pageCount
            )
            _adminState.update {
                it.copy(
                    isActionInProgress = false,
                    statusBanner = res.fold(
                        onSuccess = { a -> "\"${a.title}\" ကို သိမ်းဆည်းပြီးပါပြီ" },
                        onFailure = { err -> err.message ?: "မီဒီယာဖိုင် သိမ်းဆည်း၍ မရပါ" }
                    )
                )
            }
            refreshLibraryQuery(resetPage = true)
        }
    }

    fun deleteAdminAudio(audioId: String) {
        viewModelScope.launch {
            ensureActiveAdminSession() ?: return@launch
            _adminState.update { it.copy(isActionInProgress = true) }
            repo.deleteAdminAudio(audioId)
            _adminState.update {
                it.copy(isActionInProgress = false, statusBanner = "တရားအသံဖိုင်ကို ဖျက်လိုက်ပါပြီ")
            }
        }
    }

    fun saveAdminCategory(id: String?, name: String, description: String, sortOrder: Int) {
        viewModelScope.launch {
            ensureActiveAdminSession() ?: return@launch
            _adminState.update { it.copy(isActionInProgress = true) }
            val res = repo.saveAdminCategory(id, name, description, sortOrder)
            _adminState.update {
                it.copy(
                    isActionInProgress = false,
                    statusBanner = res.fold(
                        onSuccess = { c -> "ကဏ္ဍ \"${c.name}\" ကို သိမ်းဆည်းပြီးပါပြီ" },
                        onFailure = { err -> err.message ?: "ကဏ္ဍ သိမ်းဆည်း၍ မရပါ" }
                    )
                )
            }
        }
    }

    fun deleteAdminCategory(categoryId: String) {
        viewModelScope.launch {
            ensureActiveAdminSession() ?: return@launch
            _adminState.update { it.copy(isActionInProgress = true) }
            repo.deleteAdminCategory(categoryId)
            _adminState.update {
                it.copy(isActionInProgress = false, statusBanner = "ကဏ္ဍကို ဖျက်လိုက်ပါပြီ")
            }
        }
    }

    suspend fun buildAdminBackupJson(): String? {
        ensureActiveAdminSession() ?: return null
        val json = backupManager.exportBackupJson()
        val summary = backupManager.validateBackupJson(json)
        _adminState.update {
            it.copy(
                backupJsonPreview = json,
                lastBackupSummary = summary,
                statusBanner = "SHA-256 Backup JSON ထုတ်ပြီးပါပြီ (${summary.eventCount} events, ${summary.sourceCount} sources)"
            )
        }
        return json
    }

    fun generateAdminBackupPreview() {
        viewModelScope.launch {
            buildAdminBackupJson()
        }
    }

    fun validateAdminBackupJson(rawJson: String) {
        viewModelScope.launch {
            ensureActiveAdminSession() ?: return@launch
            val summary = backupManager.validateBackupJson(rawJson)
            _adminState.update {
                it.copy(
                    backupJsonPreview = rawJson,
                    lastBackupSummary = summary,
                    statusBanner = if (summary.valid) {
                        "Backup SHA-256 မှန်ကန်ပါသည် (Events ${summary.eventCount}, Sources ${summary.sourceCount})"
                    } else {
                        summary.errorMessage
                    }
                )
            }
        }
    }

    fun restoreAdminBackupJson(rawJson: String) {
        viewModelScope.launch {
            ensureActiveAdminSession() ?: return@launch
            _adminState.update { it.copy(isActionInProgress = true) }
            val res = backupManager.restoreBackupJson(rawJson)
            _adminState.update { curr ->
                res.fold(
                    onSuccess = { sum ->
                        curr.copy(
                            isActionInProgress = false,
                            backupJsonPreview = rawJson,
                            lastBackupSummary = sum,
                            statusBanner = "Restore ပြီးပါပြီ — Events ${sum.eventCount}, Sources ${sum.sourceCount} ပြန်လည်ထည့်သွင်းပြီး"
                        )
                    },
                    onFailure = { err ->
                        curr.copy(
                            isActionInProgress = false,
                            lastBackupSummary = AdminBackupSummary(valid = false, errorMessage = err.message.orEmpty()),
                            statusBanner = err.message ?: "Restore မအောင်မြင်ပါ"
                        )
                    }
                )
            }
        }
    }

    private fun handleAdminUnauthorized(message: String) {
        adminDataJob?.cancel()
        adminDataJob = null
        localAuthManager.logout()
        _adminState.update {
            it.copy(
                session = null,
                oneTimeRecoveryCode = null,
                allEvents = emptyList(),
                sayadaws = emptyList(),
                audios = emptyList(),
                categories = emptyList(),
                sources = emptyList(),
                logs = emptyList(),
                auditLogs = emptyList(),
                backupJsonPreview = "",
                lastBackupSummary = null,
                isRefreshing = false,
                isActionInProgress = false,
                authError = message
            )
        }
    }

    // ----- Navigation -----

    fun selectTab(tab: AppTab) {
        _activeTab.value = tab
        if (tab == AppTab.DHAMMA && _libraryState.value.items.isEmpty()) {
            refreshLibraryQuery(resetPage = true)
        }
    }

    fun openSearchFromHome() {
        _activeTab.value = AppTab.DHAMMA
        _libraryState.update { curr ->
            val nextSort = if (curr.sortBy == AudioSortOption.OFFLINE) AudioSortOption.LATEST else curr.sortBy
            curr.copy(categoryId = "all", sortBy = nextSort, page = 1)
        }
        refreshLibraryQuery(resetPage = true)
    }

    fun openCategoryFromHome(categoryId: String) {
        _activeTab.value = AppTab.DHAMMA
        _libraryState.update { it.copy(mediaType = DhammaMediaType.AUDIO) }
        setLibraryCategory(categoryId)
    }

    fun selectSavedSection(section: SavedSection) {
        _savedSection.value = section
    }

    fun openSavedSection(section: SavedSection) {
        _savedSection.value = section
        _activeTab.value = AppTab.SAVED
    }

    fun requestExitDialog() {
        _showExitDialog.value = true
    }

    fun dismissExitDialog() {
        _showExitDialog.value = false
    }

    fun openTeacher(teacher: Teacher) {
        _activeTab.value = AppTab.TEACHERS
        _teacherDetail.value = TeacherDetailUiState(teacher = teacher, isLoading = true, errorMessage = null)
        viewModelScope.launch {
            try {
                val existingAudios = repo.getAudiosForSayadaw(teacher.id)
                if (existingAudios.isNotEmpty()) {
                    _teacherDetail.update {
                        if (it.teacher?.id == teacher.id) {
                            it.copy(allAudios = existingAudios, isLoading = !teacher.indexed, errorMessage = null)
                        } else it
                    }
                }
                val updated = try {
                    kotlinx.coroutines.withTimeout(20_000L) {
                        repo.indexSayadawIfNeeded(teacher.id) ?: teacher
                    }
                } catch (ce: kotlinx.coroutines.CancellationException) {
                    throw ce
                } catch (_: Exception) {
                    teacher
                }
                val audios = repo.getAudiosForSayadaw(teacher.id)
                _teacherDetail.update {
                    if (it.teacher?.id == teacher.id) {
                        it.copy(
                            teacher = updated,
                            allAudios = audios,
                            isLoading = false,
                            errorMessage = if (audios.isEmpty() && !_isOnline.value) {
                                "အင်တာနက်ချိတ်ဆက်မှု မရှိသဖြင့် တရားတော်စာရင်း ရယူ၍ မရပါ။"
                            } else null
                        )
                    } else it
                }
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (_: Exception) {
                _teacherDetail.update {
                    if (it.teacher?.id == teacher.id) {
                        it.copy(
                            isLoading = false,
                            errorMessage = if (it.allAudios.isEmpty()) {
                                "ဆရာတော်၏ တရားတော်စာရင်းကို ဖွင့်၍ မရပါ။ ပြန်ကြိုးစားပါ။"
                            } else null
                        )
                    } else it
                }
            }
        }
    }

    fun refreshSelectedTeacher() {
        val current = _teacherDetail.value.teacher ?: return
        _teacherDetail.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                val updated = kotlinx.coroutines.withTimeout(20_000L) {
                    repo.indexSayadawIfNeeded(current.id, forceRefresh = true) ?: current
                }
                val audios = repo.getAudiosForSayadaw(current.id)
                _teacherDetail.update {
                    if (it.teacher?.id == current.id) {
                        it.copy(teacher = updated, allAudios = audios, isLoading = false, errorMessage = null)
                    } else it
                }
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (_: Exception) {
                _teacherDetail.update {
                    if (it.teacher?.id == current.id) {
                        it.copy(
                            isLoading = false,
                            errorMessage = "ပြန်လည်ရယူ၍ မရပါ — အင်တာနက်စစ်ဆေးပြီး ပြန်ကြိုးစားပါ။"
                        )
                    } else it
                }
            }
        }
    }

    fun closeTeacherDetail() {
        _teacherDetail.value = TeacherDetailUiState()
    }

    fun setTeacherDetailQuery(q: String) {
        _teacherDetail.update { it.copy(query = q) }
    }

    fun setTeacherDetailCategory(categoryId: String) {
        _teacherDetail.update { it.copy(categoryId = categoryId) }
    }

    fun setTeacherDirQuery(q: String) {
        _teacherDirQuery.value = q
    }

    fun setTeacherDirSort(sort: SayadawSortOption) {
        _teacherDirSort.value = sort
    }

    // ----- Library Filters & Queries -----

    fun setLibraryMediaType(mediaType: DhammaMediaType) {
        val current = _libraryState.value
        if (current.mediaType == mediaType) return
        // Snapshot the outgoing media type so returning to it renders instantaneously with zero flash
        librarySliceCache[current.mediaType] = current.copy(isLoading = false)
        libraryQueryJob?.cancel()
        activeLibraryFetchJob?.cancel()
        remoteHydrationJob?.cancel()

        val cached = librarySliceCache[mediaType]
        if (cached != null && cached.items.isNotEmpty()) {
            _libraryState.value = cached.copy(isLoading = false, errorMessage = null)
        } else {
            _libraryState.value = (cached ?: LibraryUiState(mediaType = mediaType)).copy(
                mediaType = mediaType,
                isLoading = true,
                errorMessage = null
            )
            refreshLibraryQuery(resetPage = true)
        }

        if (!skipAutoSyncForTesting && _isOnline.value && mediaType != DhammaMediaType.AUDIO) {
            val bucket = if (mediaType == DhammaMediaType.VIDEO) MediaCacheBucket.VIDEO else MediaCacheBucket.PDF_BOOK
            val hasDbData = if (mediaType == DhammaMediaType.VIDEO) stats.value.totalVideos > 0 else stats.value.totalPdfs > 0
            if (cacheCoordinator.shouldRefresh(bucket, hasCachedData = hasDbData)) {
                syncVideoAndPdfLibrary(targetType = mediaType, force = false)
            }
        }
    }

    fun setLibraryQuery(q: String) {
        val nextCat = if (q.isNotBlank()) "all" else _libraryState.value.categoryId
        val changed = _libraryState.value.query != q || _libraryState.value.categoryId != nextCat
        _libraryState.update { curr ->
            if (changed) curr.copy(query = q, categoryId = nextCat, page = 1, isLoading = true) else curr
        }
        libraryQueryJob?.cancel()
        libraryQueryJob = viewModelScope.launch {
            if (q.isNotBlank()) delay(70L)
            refreshLibraryQuery(resetPage = true)
        }
    }

    fun submitLibrarySearch(term: String) {
        val clean = term.trim()
        if (clean.isNotEmpty()) {
            viewModelScope.launch { repo.addSearchHistory(clean) }
        }
        libraryQueryJob?.cancel()
        _libraryState.update { curr ->
            val nextCat = if (clean.isNotEmpty()) "all" else curr.categoryId
            curr.copy(query = clean, categoryId = nextCat, page = 1, isLoading = true)
        }
        refreshLibraryQuery(resetPage = true)
    }

    fun setLibraryCategory(categoryId: String) {
        libraryQueryJob?.cancel()
        val currentType = _libraryState.value.mediaType
        _libraryState.update { it.copy(categoryId = categoryId, page = 1) }
        if (currentType == DhammaMediaType.AUDIO && categoryId == "cat-paritta") {
            loadParittaMatches()
        } else {
            refreshLibraryQuery(resetPage = true)
        }
    }

    fun setLibrarySort(sort: AudioSortOption) {
        libraryQueryJob?.cancel()
        _libraryState.update { it.copy(sortBy = sort, page = 1) }
        refreshLibraryQuery(resetPage = true)
    }

    fun toggleLibraryViewMode() {
        _libraryState.update { it.copy(isGrid = !it.isGrid) }
    }

    fun loadMoreLibraryAudios() {
        val st = _libraryState.value
        if (st.isLoading || st.items.size >= st.total) return
        _libraryState.update { it.copy(page = it.page + 1) }
        refreshLibraryQuery(resetPage = false)
    }

    private fun refreshLibraryQuery(resetPage: Boolean) {
        val st = _libraryState.value
        if (st.mediaType == DhammaMediaType.AUDIO && st.categoryId == "cat-paritta") return
        val page = if (resetPage) 1 else st.page
        val pageSize = 30

        if (resetPage) {
            activeLibraryFetchJob?.cancel()
            remoteHydrationJob?.cancel()
        }

        if (st.sortBy == AudioSortOption.OFFLINE) {
            val expanded = BilingualSearchMap.expandSearchQuery(st.query)
            val baseCompleted = downloads.value
                .filter { it.status == "completed" && it.mediaType == st.mediaType }
                .map { d ->
                    DhammaAudio(
                        id = d.audioId,
                        title = d.title,
                        teacherId = d.sayadawId,
                        teacherName = d.teacherName,
                        categoryId = "cat-discourse",
                        categoryName = "အော့ဖ်လိုင်း",
                        audioUrl = d.audioUrl,
                        coverUrl = d.coverUrl,
                        durationSec = d.durationSec,
                        format = d.format,
                        publishedAt = d.downloadedAt,
                        mediaType = d.mediaType,
                        fileSizeBytes = d.totalBytes,
                        pageCount = d.pageCount,
                        localFilePath = d.localFilePath,
                        fileHash = d.fileHash
                    )
                }.mapNotNull { a ->
                    if (expanded.normalized.isEmpty()) {
                        a to 1
                    } else {
                        val titleNorm = BilingualSearchMap.normalizeForSearch(a.title)
                        val teacherNorm = BilingualSearchMap.normalizeForSearch(a.teacherName)
                        val allNorm = BilingualSearchMap.normalizeForSearch("${a.title} ${a.teacherName} ${a.categoryName}")
                        val score = BilingualSearchMap.scoreAudioMatch(
                            expanded = expanded,
                            titleNorm = titleNorm,
                            titleCompact = BilingualSearchMap.compactForSearch(titleNorm),
                            teacherNorm = teacherNorm,
                            teacherCompact = BilingualSearchMap.compactForSearch(teacherNorm),
                            allNorm = allNorm,
                            allCompact = BilingualSearchMap.compactForSearch(allNorm)
                        )
                        if (score > 0) a to score else null
                    }
                }.sortedByDescending { it.second }.map { it.first }
            val seenOfflineIds = HashSet<String>(baseCompleted.size)
            val seenOfflineUrls = HashSet<String>(baseCompleted.size)
            val uniqueOffline = baseCompleted.filter { audio ->
                val idOk = seenOfflineIds.add(audio.id)
                val canon = DhammaDownloadScraper.canonicalizeUrl(audio.audioUrl)
                val urlOk = canon.isBlank() || seenOfflineUrls.add(canon)
                idOk && urlOk
            }
            val queryHasExplicitDigit = expanded.normalized.any { it in '0'..'9' }
            val completed = if (!queryHasExplicitDigit) {
                com.dhammaaudiopro.data.model.DhammaTitleNaturalSort.sortAudiosPreservingBaseOrder(uniqueOffline)
            } else {
                uniqueOffline
            }
            _libraryState.update {
                it.copy(
                    items = completed.take(page * pageSize),
                    total = completed.size,
                    page = page,
                    isLoading = false,
                    errorMessage = null
                )
            }
            return
        }

        val targetType = st.mediaType
        val targetQuery = st.query
        val targetCat = st.categoryId
        val targetSort = st.sortBy

        activeLibraryFetchJob = viewModelScope.launch {
            _libraryState.update { curr ->
                if (!resetPage || curr.items.isEmpty()) curr.copy(isLoading = true, errorMessage = null)
                else curr.copy(errorMessage = null)
            }
            val sortKey = when (targetSort) {
                AudioSortOption.TITLE -> "title"
                AudioSortOption.SAYADAW -> "sayadaw"
                else -> "latest"
            }
            val queryResult = try {
                repo.queryAudios(
                    categoryId = targetCat,
                    query = targetQuery,
                    sort = sortKey,
                    limit = pageSize,
                    offset = (page - 1) * pageSize,
                    mediaType = targetType
                )
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (_: Exception) {
                if (!isActive) return@launch
                _libraryState.update { curr ->
                    if (curr.mediaType == targetType &&
                        curr.query == targetQuery &&
                        curr.categoryId == targetCat &&
                        curr.sortBy == targetSort
                    ) {
                        curr.copy(
                            isLoading = false,
                            errorMessage = "ဒေတာဖတ်ယူရာတွင် အမှားဖြစ်ပွားပါသည်။ ပြန်ကြိုးစားပါ။"
                        )
                    } else curr
                }
                return@launch
            }
            val (fetched, total) = queryResult
            if (!isActive) return@launch
            val currentState = _libraryState.value
            if (currentState.mediaType != targetType ||
                currentState.query != targetQuery ||
                currentState.categoryId != targetCat ||
                currentState.sortBy != targetSort
            ) {
                return@launch
            }
            val strictFetched = fetched.filter { it.mediaType == targetType }
            _libraryState.update { curr ->
                val combined = if (resetPage) {
                    strictFetched
                } else {
                    val base = curr.items.filter { it.mediaType == targetType }
                    val seenIds = base.mapTo(hashSetOf()) { it.id }
                    val seenUrls = base.mapNotNullTo(hashSetOf()) {
                        DhammaDownloadScraper.canonicalizeUrl(it.audioUrl).takeIf { c -> c.isNotBlank() }
                    }
                    base + strictFetched.filter { audio ->
                        val idOk = seenIds.add(audio.id)
                        val canon = DhammaDownloadScraper.canonicalizeUrl(audio.audioUrl)
                        val urlOk = canon.isBlank() || seenUrls.add(canon)
                        idOk && urlOk
                    }
                }
                val nextState = curr.copy(items = combined, total = total, page = page, isLoading = false, errorMessage = null)
                librarySliceCache[targetType] = nextState
                nextState
            }

            // Strict offline/local search: never call remote APIs or scrapers when a search query is active
            if (targetType == DhammaMediaType.AUDIO &&
                resetPage && page == 1 && total < 10 && _isOnline.value &&
                targetQuery.isBlank() && targetCat != "all"
            ) {
                remoteHydrationJob = viewModelScope.launch {
                    val added = repo.hydrateQueryFromRemote(targetCat, "", pageSize)
                    if (added > 0 && isActive) {
                        val latestSt = _libraryState.value
                        if (latestSt.mediaType == targetType &&
                            latestSt.query.isBlank() &&
                            latestSt.categoryId == targetCat &&
                            latestSt.sortBy == targetSort
                        ) {
                            val (reFetched, reTotal) = repo.queryAudios(
                                categoryId = targetCat,
                                query = "",
                                sort = sortKey,
                                limit = pageSize,
                                offset = 0,
                                mediaType = targetType
                            )
                            _libraryState.update { curr ->
                                if (curr.mediaType == targetType &&
                                    curr.query.isBlank() &&
                                    curr.categoryId == targetCat &&
                                    curr.sortBy == targetSort
                                ) {
                                    curr.copy(items = reFetched, total = reTotal, page = 1, isLoading = false)
                                } else curr
                            }
                        }
                    }
                }
            }
        }
    }

    fun loadParittaMatches() {
        viewModelScope.launch {
            _libraryState.update { it.copy(parittaLoading = true) }
            val (fullSet, bySutta) = repo.loadParittaMatches()
            _libraryState.update {
                it.copy(
                    parittaFullSet = fullSet,
                    parittaBySutta = bySutta,
                    parittaLoading = false
                )
            }
        }
    }

    // ----- Media3 Playback -----

    private fun connectMediaController() {
        val ctx = getApplication<Application>()
        val token = SessionToken(ctx, ComponentName(ctx, DhammaPlaybackService::class.java))
        val future = MediaController.Builder(ctx, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                try {
                    val ctrl = future.get()
                    mediaController = ctrl
                    ctrl.addListener(playerListener)
                    ctrl.setPlaybackSpeed(_playerState.value.speed)
                    val pending = pendingPlaybackRequest
                    if (pending != null) {
                        pendingPlaybackRequest = null
                        startTrackAt(pending.first, pending.second)
                    } else if (
                        _playerState.value.currentTrack == null &&
                        ctrl.mediaItemCount > 0 &&
                        (ctrl.isPlaying || ctrl.playbackState == Player.STATE_READY || ctrl.playbackState == Player.STATE_BUFFERING)
                    ) {
                        restorePlayerStateFromController(ctrl)
                    } else if (_playerState.value.currentTrack == null && !ctrl.isPlaying) {
                        // Startup safety guard: never auto-play on app launch
                        ctrl.playWhenReady = false
                    }
                } catch (_: Exception) {
                }
            },
            ContextCompat.getMainExecutor(ctx)
        )
    }

    fun requestOpenPlayerFromNotification() {
        if (_playerState.value.currentTrack != null) {
            _playerState.update { it.copy(expanded = true) }
        } else {
            pendingExpandFromNotification = true
        }
    }

    private fun restorePlayerStateFromController(ctrl: MediaController) {
        val count = ctrl.mediaItemCount
        if (count <= 0) return
        val restoredQueue = (0 until count).map { idx ->
            val item = ctrl.getMediaItemAt(idx)
            val meta = item.mediaMetadata
            val uriStr = (item.localConfiguration?.uri ?: item.requestMetadata.mediaUri)?.toString().orEmpty()
            DhammaAudio(
                id = item.mediaId.ifBlank { "restored_$idx" },
                title = meta.title?.toString().orEmpty().ifBlank { "တရားတော်" },
                teacherId = "",
                teacherName = meta.artist?.toString().orEmpty().ifBlank { "ဆရာတော်" },
                categoryId = "",
                categoryName = meta.albumTitle?.toString()?.removePrefix("DHAMMA AUDIO · ")?.ifBlank { "တရားတော်" } ?: "တရားတော်",
                audioUrl = uriStr
            )
        }
        val activeIdx = ctrl.currentMediaItemIndex.coerceIn(0, restoredQueue.lastIndex)
        val posSec = (ctrl.currentPosition / 1000L).toInt().coerceAtLeast(0)
        val durMs = ctrl.duration
        val durSec = if (durMs > 0L) (durMs / 1000L).toInt() else 0
        val shouldExpand = pendingExpandFromNotification
        pendingExpandFromNotification = false
        val mappedRepeat = when (ctrl.repeatMode) {
            Player.REPEAT_MODE_ONE -> RepeatMode.ONE
            Player.REPEAT_MODE_ALL -> RepeatMode.ALL
            else -> RepeatMode.OFF
        }
        _playerState.update {
            it.copy(
                queue = restoredQueue,
                currentIndex = activeIdx,
                isPlaying = ctrl.isPlaying,
                isBuffering = ctrl.playbackState == Player.STATE_BUFFERING,
                positionSec = posSec,
                durationSec = durSec,
                repeatMode = mappedRepeat,
                shuffle = ctrl.shuffleModeEnabled,
                speed = ctrl.playbackParameters.speed,
                expanded = shouldExpand || it.expanded,
                errorMessage = null
            )
        }
        val currentTrack = restoredQueue.getOrNull(activeIdx) ?: return
        viewModelScope.launch {
            val fromDb = repo.getAudioById(currentTrack.id)
            val verifiedOffline = withContext(Dispatchers.IO) {
                downloadManager.getVerifiedLocalFile(currentTrack.id) != null
            }
            _playerState.update { st ->
                val updatedQueue = if (fromDb != null) {
                    st.queue.map { q -> if (q.id == fromDb.id) fromDb else q }
                } else {
                    st.queue
                }
                if (st.currentTrack?.id == currentTrack.id) {
                    st.copy(
                        queue = updatedQueue,
                        isOfflineSource = verifiedOffline,
                        durationSec = if (st.durationSec > 0) st.durationSec else (fromDb?.durationSec ?: 0)
                    )
                } else {
                    st
                }
            }
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _playerState.update { it.copy(isPlaying = isPlaying) }
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int
        ) {
            val posSec = (newPosition.positionMs / 1000L).toInt().coerceAtLeast(0)
            _playerState.update { st ->
                if (st.currentTrack != null && posSec != st.positionSec) st.copy(positionSec = posSec) else st
            }
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            val mapped = when (repeatMode) {
                Player.REPEAT_MODE_ONE -> RepeatMode.ONE
                Player.REPEAT_MODE_ALL -> RepeatMode.ALL
                else -> RepeatMode.OFF
            }
            _playerState.update { it.copy(repeatMode = mapped) }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _playerState.update { it.copy(shuffle = shuffleModeEnabled) }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val id = mediaItem?.mediaId ?: return
            val st = _playerState.value
            if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO && st.sleepMode == SleepMode.END_OF_TRACK) {
                mediaController?.pause()
                setSleepMode(SleepMode.OFF)
                _playerState.update { it.copy(isPlaying = false, isBuffering = false) }
                showSnackbar("တရားတော် ပြီးဆုံး၍ အသံဖွင့်ခြင်းကို ရပ်နားလိုက်ပါပြီ")
                return
            }
            val newIdx = st.queue.indexOfFirst { it.id == id }
            if (newIdx >= 0 && newIdx != st.currentIndex) {
                val track = st.queue[newIdx]
                val cachedOffline = completedOfflineFiles.value.containsKey(track.id)
                _playerState.update {
                    it.copy(
                        currentIndex = newIdx,
                        isOfflineSource = cachedOffline,
                        positionSec = 0,
                        durationSec = track.durationSec,
                        errorMessage = null
                    )
                }
                viewModelScope.launch {
                    val verified = withContext(Dispatchers.IO) {
                        downloadManager.getVerifiedLocalFile(track.id) != null
                    }
                    _playerState.update { curr ->
                        if (curr.currentTrack?.id == track.id && curr.isOfflineSource != verified) {
                            curr.copy(isOfflineSource = verified)
                        } else {
                            curr
                        }
                    }
                }
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val ctrl = mediaController
            when (playbackState) {
                Player.STATE_BUFFERING -> {
                    val activeTrackId = _playerState.value.currentTrack?.id
                    val posMs = runCatching { ctrl?.currentPosition ?: -1L }.getOrDefault(-1L)
                    lastBufferedPositionMs = posMs
                    _playerState.update { it.copy(isBuffering = true, errorMessage = null) }
                    if (!activeTrackId.isNullOrBlank()) {
                        startBufferingWatchdog(activeTrackId)
                    }
                }
                Player.STATE_READY -> {
                    cancelBufferingWatchdog()
                    val durMs = runCatching { ctrl?.duration ?: 0L }.getOrDefault(0L)
                    val durSec = if (durMs > 0L) (durMs / 1000L).toInt() else 0
                    val seek = pendingSeekSec
                    if (seek != null && seek > 0) {
                        pendingSeekSec = null
                        val currentPosMs = runCatching { ctrl?.currentPosition ?: 0L }.getOrDefault(0L)
                        if (kotlin.math.abs(currentPosMs - seek * 1000L) > 1500L) {
                            runCatching { ctrl?.seekTo(seek * 1000L) }
                        }
                    }
                    _playerState.update {
                        it.copy(
                            isBuffering = false,
                            durationSec = if (durSec > 0) durSec else it.durationSec,
                            errorMessage = null
                        )
                    }
                    val track = _playerState.value.currentTrack
                    if (track != null && durSec > 0) {
                        viewModelScope.launch { repo.updateDurationIfUnknown(track.id, durSec) }
                    }
                }
                Player.STATE_ENDED -> {
                    cancelBufferingWatchdog()
                    val st = _playerState.value
                    val track = st.currentTrack
                    if (track != null) {
                        viewModelScope.launch {
                            repo.savePlaybackProgress(track, st.durationSec, st.durationSec, completed = true)
                            scheduleCloudSyncIfSignedIn()
                        }
                    }
                    if (st.sleepMode == SleepMode.END_OF_TRACK) {
                        setSleepMode(SleepMode.OFF)
                    }
                    _playerState.update { it.copy(isPlaying = false, isBuffering = false) }
                }
                else -> {
                    cancelBufferingWatchdog()
                    _playerState.update { it.copy(isBuffering = false) }
                }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            cancelBufferingWatchdog()
            val msg = when {
                _playerState.value.isOfflineSource ->
                    "Offline အသံဖိုင် ဖွင့်၍ မရပါ — ဖိုင်ပျက်စီးနေပါက ဖျက်ပြီး ထပ်မံ Download လုပ်ပါ။"
                error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
                    error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
                    "အင်တာနက်ချိတ်ဆက်မှု မအောင်မြင်ပါ — ကွန်ရက်စစ်ဆေးပြီး ပြန်ကြိုးစားပါ။"
                error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ||
                    error.errorCode == PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ->
                    "ဤတရားတော် အသံဖိုင်လင့်ခ်ကို ဆာဗာတွင် မတွေ့ရှိပါ။"
                else ->
                    "အသံဖိုင် ဖွင့်၍ မရပါ။ ကွန်ရက်စစ်ဆေးပြီး ပြန်ကြိုးစားပါ။"
            }
            _playerState.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = msg
                )
            }
        }
    }

    private fun startBufferingWatchdog(trackId: String) {
        bufferingWatchdogJob?.cancel()
        bufferingWatchdogJob = viewModelScope.launch {
            delay(BUFFERING_TIMEOUT_MS)
            val st = _playerState.value
            if (!isActive || st.currentTrack?.id != trackId || !st.isBuffering || st.errorMessage != null) {
                return@launch
            }
            val ctrl = mediaController
            val currentPosMs = runCatching { ctrl?.currentPosition ?: -1L }.getOrDefault(-1L)
            val advanced = lastBufferedPositionMs >= 0L && currentPosMs > lastBufferedPositionMs + 500L
            if (advanced) {
                lastBufferedPositionMs = currentPosMs
                return@launch
            }
            runCatching { ctrl?.pause() }
            _playerState.update {
                if (it.currentTrack?.id == trackId && it.isBuffering) {
                    it.copy(
                        isBuffering = false,
                        isPlaying = false,
                        errorMessage = if (it.isOfflineSource) {
                            "Offline အသံဖိုင် ဖွင့်ရန် ကြာမြင့်နေပါသည် — ပြန်လည်ကြိုးစားပါ။"
                        } else {
                            "အင်တာနက်လိုင်း နှေးကွေးနေပါသည် — ပြန်လည်ကြိုးစားဖွင့်ပါ။"
                        }
                    )
                } else {
                    it
                }
            }
        }
    }

    private fun cancelBufferingWatchdog() {
        bufferingWatchdogJob?.cancel()
        bufferingWatchdogJob = null
    }

    private fun startProgressTicker() {
        viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                val ctrl = mediaController ?: continue
                val st = _playerState.value
                val track = st.currentTrack ?: continue
                val playing = runCatching { ctrl.isPlaying }.getOrDefault(false)
                val pState = runCatching { ctrl.playbackState }.getOrDefault(Player.STATE_IDLE)
                if (playing || pState == Player.STATE_READY) {
                    val posMs = runCatching { ctrl.currentPosition }.getOrDefault(st.positionSec * 1000L)
                    val posSec = (posMs / 1000L).toInt().coerceAtLeast(0)
                    val durMs = runCatching { ctrl.duration }.getOrDefault(0L)
                    val durSec = if (durMs > 0L) (durMs / 1000L).toInt() else st.durationSec
                    if (st.isBuffering && lastBufferedPositionMs >= 0L && posMs > lastBufferedPositionMs + 500L) {
                        cancelBufferingWatchdog()
                        lastBufferedPositionMs = posMs
                    }
                    if (posSec != st.positionSec || durSec != st.durationSec) {
                        _playerState.update { it.copy(positionSec = posSec, durationSec = durSec) }
                    }
                    val now = System.currentTimeMillis()
                    if (playing && posSec > 5 && now - lastProgressSavedAt >= 10_000L &&
                        progressSaveJob?.isActive != true
                    ) {
                        lastProgressSavedAt = now
                        val done = durSec > 0 && posSec >= durSec - 10
                        progressSaveJob = viewModelScope.launch(Dispatchers.IO) {
                            runCatching {
                                repo.savePlaybackProgress(track, posSec, durSec, completed = done)
                            }
                        }
                    }
                }
            }
        }
    }

    // ----- Unified Media Dispatcher (Audio / Video / PDF) -----

    fun openMediaItem(item: DhammaAudio, queueList: List<DhammaAudio> = listOf(item)) {
        when (item.mediaType) {
            DhammaMediaType.VIDEO -> openVideoInternal(item)
            DhammaMediaType.PDF -> openPdfInternal(item)
            DhammaMediaType.AUDIO -> playAudio(item, queueList)
        }
    }

    private fun pauseAudioIfPlaying() {
        val ctrl = mediaController
        if (ctrl != null && ctrl.isPlaying) {
            ctrl.pause()
            persistCurrentPositionNow()
            _playerState.update { it.copy(isPlaying = false) }
        } else if (_playerState.value.isPlaying) {
            _playerState.update { it.copy(isPlaying = false) }
        }
    }

    private fun openVideoInternal(item: DhammaAudio) {
        pauseAudioIfPlaying()
        if (_pdfReaderState.value.item != null) {
            _pdfReaderState.value = PdfReaderUiState()
        }
        viewModelScope.launch {
            val localFile = withContext(Dispatchers.IO) {
                downloadManager.getVerifiedLocalFile(item.id)
            }
            if (localFile == null && !_isOnline.value) {
                showSnackbar("အင်တာနက်မရှိပါ — Offline သိမ်းဆည်းထားသော ဗီဒီယိုများကိုသာ ကြည့်ရှုနိုင်ပါသည်")
                return@launch
            }
            if (localFile == null && item.audioUrl.isBlank()) {
                showSnackbar("ဗီဒီယိုဖိုင် လင့်ခ် မတွေ့ရှိပါ")
                return@launch
            }
            val progress = repo.getPlaybackProgress(item.id)
            val resumePos = if (progress != null && !progress.completed) progress.positionSec else 0
            _videoPlayerState.value = VideoPlayerUiState(
                item = item,
                initialPositionSec = resumePos,
                offlineFilePath = localFile?.absolutePath
            )
        }
    }

    private fun openPdfInternal(item: DhammaAudio) {
        if (_videoPlayerState.value.item != null) {
            _videoPlayerState.value = VideoPlayerUiState()
        }
        viewModelScope.launch {
            val localFile = withContext(Dispatchers.IO) {
                downloadManager.getVerifiedLocalFile(item.id)
            }
            if (localFile == null && !_isOnline.value) {
                showSnackbar("အင်တာနက်မရှိပါ — Offline သိမ်းဆည်းထားသော စာအုပ်များကိုသာ ဖတ်ရှုနိုင်ပါသည်")
                return@launch
            }
            if (localFile == null && item.audioUrl.isBlank()) {
                showSnackbar("PDF စာအုပ် လင့်ခ် မတွေ့ရှိပါ")
                return@launch
            }
            val progress = repo.getPlaybackProgress(item.id)
            val resumePage = (progress?.lastReadPage ?: 1).coerceAtLeast(1)
            _pdfReaderState.value = PdfReaderUiState(
                item = item,
                initialPage = resumePage,
                offlineFilePath = localFile?.absolutePath
            )
        }
    }

    fun saveVideoWatchProgress(
        item: DhammaAudio,
        positionSec: Int,
        durationSec: Int,
        completed: Boolean = false
    ) {
        viewModelScope.launch {
            val safeDur = durationSec.coerceAtLeast(item.durationSec)
            if (safeDur > 0 && item.durationSec == 0) {
                repo.updateDurationIfUnknown(item.id, safeDur)
            }
            repo.savePlaybackProgress(
                audio = item.copy(mediaType = DhammaMediaType.VIDEO),
                positionSec = positionSec.coerceAtLeast(0),
                durationSec = safeDur,
                completed = completed
            )
            scheduleCloudSyncIfSignedIn()
        }
    }

    fun savePdfReadProgress(item: DhammaAudio, page1Based: Int, totalPages: Int) {
        viewModelScope.launch {
            val safeTotal = totalPages.coerceAtLeast(item.pageCount)
            if (safeTotal > 0 && item.pageCount != safeTotal) {
                repo.updatePdfPageCount(item.id, safeTotal)
            }
            repo.savePlaybackProgress(
                audio = item.copy(mediaType = DhammaMediaType.PDF, pageCount = safeTotal),
                positionSec = page1Based.coerceAtLeast(1),
                durationSec = safeTotal,
                completed = safeTotal > 0 && page1Based >= safeTotal,
                lastReadPage = page1Based.coerceAtLeast(1),
                totalPages = safeTotal
            )
            scheduleCloudSyncIfSignedIn()
        }
    }

    fun addVideoBookmark(item: DhammaAudio, positionSec: Int, note: String = "") {
        viewModelScope.launch {
            repo.addBookmark(
                media = item.copy(mediaType = DhammaMediaType.VIDEO),
                positionSec = positionSec.coerceAtLeast(0),
                pageNumber = 0,
                note = note
            )
            scheduleCloudSyncIfSignedIn()
            showSnackbar("ဗီဒီယို Bookmark သိမ်းဆည်းပြီးပါပြီ")
        }
    }

    fun addPdfBookmark(item: DhammaAudio, pageNumber: Int, note: String = "") {
        viewModelScope.launch {
            repo.addBookmark(
                media = item.copy(mediaType = DhammaMediaType.PDF),
                positionSec = 0,
                pageNumber = pageNumber.coerceAtLeast(1),
                note = note
            )
            scheduleCloudSyncIfSignedIn()
            showSnackbar("စာမျက်နှာ $pageNumber Bookmark သိမ်းဆည်းပြီးပါပြီ")
        }
    }

    fun deleteBookmark(bookmarkId: String) {
        viewModelScope.launch {
            repo.deleteBookmark(bookmarkId)
            scheduleCloudSyncIfSignedIn()
        }
    }

    fun continueVideoInBackgroundAudio(item: DhammaAudio, positionSec: Int) {
        _videoPlayerState.value = VideoPlayerUiState()
        val audioLike = item.copy(mediaType = DhammaMediaType.AUDIO)
        playAudio(audioLike, listOf(audioLike), resumeSec = positionSec.coerceAtLeast(0))
        showSnackbar("နောက်ခံအသံစနစ်ဖြင့် ဆက်လက်ဖွင့်ထားပါသည်")
    }

    fun closeVideoPlayer() {
        _videoPlayerState.value = VideoPlayerUiState()
    }

    fun closePdfReader() {
        _pdfReaderState.value = PdfReaderUiState()
    }

    fun playAudio(audio: DhammaAudio, queueList: List<DhammaAudio> = listOf(audio), resumeSec: Int = 0) {
        val current = _playerState.value.currentTrack
        if (current != null &&
            current.id == audio.id &&
            resumeSec == 0 &&
            mediaController != null &&
            _playerState.value.errorMessage == null
        ) {
            togglePlayPause()
            return
        }
        // Paint immediately on Main Thread with the tapped track (zero URL parsing/regex dedup stall).
        val cachedOffline = completedOfflineFiles.value.containsKey(audio.id)
        _playerState.update {
            it.copy(
                queue = listOf(audio),
                currentIndex = 0,
                positionSec = resumeSec,
                durationSec = audio.durationSec,
                isOfflineSource = cachedOffline,
                isBuffering = !cachedOffline,
                errorMessage = null
            )
        }
        startTrackAt(audio, resumeSec, rawQueueList = queueList)
    }

    fun resumeProgress(progress: PlaybackProgress) {
        viewModelScope.launch {
            val fromDb = repo.getAudioById(progress.audioId)
            val audio = fromDb ?: DhammaAudio(
                id = progress.audioId,
                title = progress.title,
                teacherId = progress.teacherId,
                teacherName = progress.teacherName,
                categoryId = progress.categoryId,
                categoryName = progress.categoryName.ifBlank { "တရားတော်" },
                audioUrl = progress.audioUrl,
                coverUrl = progress.coverUrl,
                durationSec = progress.durationSec,
                format = progress.format,
                mediaType = progress.mediaType,
                pageCount = progress.totalPages
            )
            when (audio.mediaType) {
                DhammaMediaType.VIDEO -> openVideoInternal(audio)
                DhammaMediaType.PDF -> openPdfInternal(audio)
                DhammaMediaType.AUDIO -> {
                    val hasLocalFile = withContext(Dispatchers.IO) {
                        downloadManager.getVerifiedLocalFile(audio.id) != null
                    }
                    if (audio.audioUrl.isBlank() && !hasLocalFile) {
                        showSnackbar("အသံဖိုင် လင့်ခ် မတွေ့ရှိပါ")
                        return@launch
                    }
                    val startPos = if (progress.completed) 0 else progress.positionSec
                    playAudio(audio, listOf(audio), resumeSec = startPos)
                }
            }
        }
    }

    private fun resolveTeacherFromIndex(
        track: DhammaAudio,
        byId: Map<String, Teacher>,
        byName: Map<String, Teacher>
    ): Teacher? {
        if (track.teacherId.isNotBlank()) {
            byId[track.teacherId]?.let { return it }
        }
        return byName[track.teacherName.trim().lowercase()]
    }

    private fun buildMediaItemIndexed(
        track: DhammaAudio,
        localFile: File?,
        sayadawById: Map<String, Teacher>,
        sayadawByName: Map<String, Teacher>
    ): MediaItem {
        val safeStreamUrl = com.dhammaaudiopro.data.remote.DhammaWebsiteApi.normalizeAudioStreamUrl(track.audioUrl)
        val uri = if (localFile != null) Uri.fromFile(localFile) else Uri.parse(safeStreamUrl)
        val matchedTeacher = resolveTeacherFromIndex(track, sayadawById, sayadawByName)
        val rawPhoto = matchedTeacher?.photoUrl?.takeIf { it.isNotBlank() } ?: track.coverUrl
        val teacherPhotoUrl = com.dhammaaudiopro.data.remote.DhammaWebsiteApi.resolveWebsiteMediaUrl(rawPhoto)
        val displayTitle = com.dhammaaudiopro.data.model.DhammaDisplayFormatter.formatAudioTitle(
            rawTitle = track.title,
            section = track.section,
            categoryName = track.categoryName
        )
        val displayTeacher = com.dhammaaudiopro.data.model.DhammaDisplayFormatter.formatSayadawName(
            rawName = track.teacherName,
            englishSlug = matchedTeacher?.englishSlug.orEmpty()
        )
        val compositeArtworkUri = Uri.Builder()
            .scheme(DhammaPlaybackService.ARTWORK_SCHEME)
            .authority(DhammaPlaybackService.ARTWORK_HOST)
            .appendQueryParameter("photo", teacherPhotoUrl)
            .appendQueryParameter("teacher", displayTeacher)
            .appendQueryParameter("category", track.categoryId)
            .appendQueryParameter("logo", R.drawable.dhamma_launcher_logo.toString())
            .build()

        val metadata = MediaMetadata.Builder()
            .setTitle(displayTitle)
            .setArtist(displayTeacher)
            .setSubtitle(displayTeacher)
            .setAlbumTitle("DHAMMA AUDIO · ${track.categoryName}")
            .setAlbumArtist("DHAMMA AUDIO")
            .setArtworkUri(compositeArtworkUri)
            .setIsBrowsable(false)
            .setIsPlayable(true)
            .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
            .build()

        return MediaItem.Builder()
            .setMediaId(track.id)
            .setUri(uri)
            .setRequestMetadata(MediaItem.RequestMetadata.Builder().setMediaUri(uri).build())
            .setMediaMetadata(metadata)
            .build()
    }

    private fun toPlayerRepeatMode(mode: RepeatMode): Int = when (mode) {
        RepeatMode.OFF -> Player.REPEAT_MODE_OFF
        RepeatMode.ONE -> Player.REPEAT_MODE_ONE
        RepeatMode.ALL -> Player.REPEAT_MODE_ALL
    }

    private fun startTrackAt(
        audio: DhammaAudio,
        resumeSec: Int,
        rawQueueList: List<DhammaAudio>? = null
    ) {
        startTrackJob?.cancel()
        cancelBufferingWatchdog()
        startTrackJob = viewModelScope.launch {
            val localFilesMap = withContext(Dispatchers.IO) {
                downloadManager.getVerifiedLocalFilesMap()
            }
            if (!isActive || _playerState.value.currentTrack?.id != audio.id) return@launch
            val localFile = downloadManager.findVerifiedFile(localFilesMap, audio.id)
            val isOffline = localFile != null
            if (!isOffline && !_isOnline.value) {
                pendingPlaybackRequest = null
                _playerState.update {
                    it.copy(
                        isOfflineSource = false,
                        isBuffering = false,
                        isPlaying = false,
                        errorMessage = "အင်တာနက်မရှိပါ — Offline သိမ်းဆည်းထားသော တရားတော်များကို နာယူနိုင်ပါသည်"
                    )
                }
                return@launch
            }
            if (!isOffline && audio.audioUrl.isBlank()) {
                pendingPlaybackRequest = null
                _playerState.update {
                    it.copy(
                        isOfflineSource = false,
                        isBuffering = false,
                        isPlaying = false,
                        errorMessage = "ဤတရားတော် အသံဖိုင်လင့်ခ်ကို မတွေ့ရှိပါ။"
                    )
                }
                return@launch
            }
            if (!isOffline &&
                audio.mediaType == DhammaMediaType.AUDIO &&
                audio.audioUrl.isNotBlank() &&
                settings.value.autoOfflineSave &&
                downloadManager.canStartDownloadNow(
                    wifiOnly = settings.value.wifiOnlyDownload,
                    allowMobileDataDownload = settings.value.allowMobileDataDownload
                )
            ) {
                startDownload(audio, silent = true)
            }

            _playerState.update { it.copy(isOfflineSource = isOffline, isBuffering = !isOffline, errorMessage = null) }
            pendingSeekSec = if (resumeSec > 0) resumeSec else null

            // Deduplicate and bound queue off Main Thread so tapping an item in a huge list never stalls UI.
            val sourceQueue = rawQueueList ?: _playerState.value.queue.ifEmpty { listOf(audio) }
            val sayadawsSnapshot = allSayadaws.value.ifEmpty {
                withTimeoutOrNull(1200L) { repo.allSayadawsFlow.first() }.orEmpty()
            }
            val prepared = withContext(Dispatchers.Default) {
                val (boundedQueue, startIndex) = buildBoundedPlayQueue(audio, sourceQueue, MAX_PLAY_QUEUE_SIZE)
                val byId = sayadawsSnapshot.associateBy { it.id }
                val byName = sayadawsSnapshot.associateBy { it.name.trim().lowercase() }
                val items = boundedQueue.map { track ->
                    buildMediaItemIndexed(
                        track = track,
                        localFile = downloadManager.findVerifiedFile(localFilesMap, track.id),
                        sayadawById = byId,
                        sayadawByName = byName
                    )
                }
                Triple(boundedQueue, startIndex, items)
            }
            if (!isActive || _playerState.value.currentTrack?.id != audio.id) return@launch

            val (boundedQueue, startIndex, mediaItems) = prepared
            if (mediaItems.isEmpty() || startIndex !in mediaItems.indices) {
                _playerState.update {
                    it.copy(
                        isBuffering = false,
                        isPlaying = false,
                        errorMessage = "အသံဖိုင် ဖွင့်၍ မရပါ။ ပြန်လည်ကြိုးစားပါ။"
                    )
                }
                return@launch
            }
            _playerState.update { st ->
                if (st.currentTrack?.id == audio.id) {
                    st.copy(queue = boundedQueue, currentIndex = startIndex)
                } else {
                    st
                }
            }

            val st = _playerState.value
            val startPosMs = if (resumeSec > 0) resumeSec * 1000L else 0L
            lastBufferedPositionMs = startPosMs

            val ctrl = mediaController
            if (ctrl != null) {
                pendingPlaybackRequest = null
                val dispatched = runCatching {
                    ctrl.setMediaItems(mediaItems, startIndex, startPosMs)
                    ctrl.repeatMode = toPlayerRepeatMode(st.repeatMode)
                    ctrl.shuffleModeEnabled = st.shuffle
                    ctrl.setPlaybackSpeed(st.speed)
                    ctrl.prepare()
                    ctrl.play()
                }.isSuccess
                if (!dispatched) {
                    _playerState.update {
                        it.copy(
                            isBuffering = false,
                            isPlaying = false,
                            errorMessage = "အသံဖွင့်စနစ် ချိတ်ဆက်မှု ပြတ်တောက်သွားပါသည် — ထပ်မံနှိပ်ကြည့်ပါ"
                        )
                    }
                } else if (!isOffline) {
                    startBufferingWatchdog(audio.id)
                }
            } else {
                pendingPlaybackRequest = audio to resumeSec
                repeat(12) {
                    delay(250L)
                    if (!isActive) return@launch
                    val readyCtrl = mediaController
                    if (readyCtrl != null) {
                        val req = pendingPlaybackRequest
                        if (req != null && req.first.id == audio.id && _playerState.value.currentTrack?.id == audio.id) {
                            pendingPlaybackRequest = null
                            val latestState = _playerState.value
                            val dispatched = runCatching {
                                readyCtrl.setMediaItems(mediaItems, startIndex, startPosMs)
                                readyCtrl.repeatMode = toPlayerRepeatMode(latestState.repeatMode)
                                readyCtrl.shuffleModeEnabled = latestState.shuffle
                                readyCtrl.setPlaybackSpeed(latestState.speed)
                                readyCtrl.prepare()
                                readyCtrl.play()
                            }.isSuccess
                            if (!dispatched) {
                                _playerState.update {
                                    it.copy(
                                        isBuffering = false,
                                        isPlaying = false,
                                        errorMessage = "အသံဖွင့်စနစ် ချိတ်ဆက်၍ မရသေးပါ — ထပ်မံနှိပ်ကြည့်ပါ"
                                    )
                                }
                            } else if (!isOffline) {
                                startBufferingWatchdog(audio.id)
                            }
                        }
                        return@launch
                    }
                }
                if (_playerState.value.currentTrack?.id == audio.id && mediaController == null) {
                    pendingPlaybackRequest = null
                    _playerState.update {
                        it.copy(
                            isBuffering = false,
                            isPlaying = false,
                            errorMessage = "အသံဖွင့်စနစ် ချိတ်ဆက်၍ မရသေးပါ — ထပ်မံနှိပ်ကြည့်ပါ"
                        )
                    }
                }
            }
        }
    }

    fun togglePlayPause() {
        val ctrl = mediaController
        if (ctrl == null) {
            _playerState.value.currentTrack?.let { startTrackAt(it, _playerState.value.positionSec) }
            return
        }
        val isPlayingNow = runCatching { ctrl.isPlaying }.getOrDefault(false)
        if (isPlayingNow) {
            runCatching { ctrl.pause() }
            cancelBufferingWatchdog()
            persistCurrentPositionNow()
        } else {
            val pState = runCatching { ctrl.playbackState }.getOrDefault(Player.STATE_IDLE)
            if (pState == Player.STATE_IDLE || _playerState.value.errorMessage != null) {
                _playerState.value.currentTrack?.let { startTrackAt(it, _playerState.value.positionSec) }
            } else {
                val ok = runCatching { ctrl.play() }.isSuccess
                if (!ok) {
                    _playerState.value.currentTrack?.let { startTrackAt(it, _playerState.value.positionSec) }
                }
            }
        }
    }

    fun retryCurrentTrack() {
        val st = _playerState.value
        val track = st.currentTrack ?: return
        cancelBufferingWatchdog()
        _playerState.update { it.copy(isBuffering = true, errorMessage = null) }
        startTrackAt(track, st.positionSec)
    }

    fun seekToSec(sec: Int) {
        val safe = sec.coerceAtLeast(0)
        runCatching { mediaController?.seekTo(safe * 1000L) }
        _playerState.update { it.copy(positionSec = safe) }
    }

    fun seekByDeltaSec(delta: Int) {
        val st = _playerState.value
        if (st.currentTrack == null) return
        val maxDur = if (st.durationSec > 0) st.durationSec else Int.MAX_VALUE
        seekToSec((st.positionSec + delta).coerceIn(0, maxDur))
    }

    fun skipNext(wrapAround: Boolean = true) {
        val st = _playerState.value
        if (st.queue.isEmpty()) return
        val ctrl = mediaController
        val handledByCtrl = ctrl != null && runCatching {
            if (ctrl.mediaItemCount == st.queue.size && ctrl.hasNextMediaItem()) {
                ctrl.seekToNextMediaItem()
                true
            } else {
                false
            }
        }.getOrDefault(false)
        if (handledByCtrl) return
        val nextIdx = if (st.shuffle && st.queue.size > 1) {
            val candidates = st.queue.indices.filter { it != st.currentIndex }
            candidates.random()
        } else if (st.currentIndex + 1 < st.queue.size) {
            st.currentIndex + 1
        } else if (wrapAround) {
            0
        } else {
            return
        }
        selectQueueIndex(nextIdx)
    }

    fun skipPrevious() {
        val st = _playerState.value
        if (st.queue.isEmpty()) return
        if (st.positionSec > 5) {
            seekToSec(0)
            return
        }
        val ctrl = mediaController
        val handledByCtrl = ctrl != null && runCatching {
            if (ctrl.mediaItemCount == st.queue.size && ctrl.hasPreviousMediaItem()) {
                ctrl.seekToPreviousMediaItem()
                true
            } else {
                false
            }
        }.getOrDefault(false)
        if (handledByCtrl) return
        val prevIdx = if (st.currentIndex - 1 >= 0) st.currentIndex - 1 else st.queue.lastIndex
        selectQueueIndex(prevIdx)
    }

    fun selectQueueIndex(index: Int) {
        val st = _playerState.value
        val target = st.queue.getOrNull(index) ?: return
        persistCurrentPositionNow()
        cancelBufferingWatchdog()
        val cachedOffline = completedOfflineFiles.value.containsKey(target.id)
        _playerState.update {
            it.copy(
                currentIndex = index,
                isOfflineSource = cachedOffline,
                isBuffering = !cachedOffline,
                positionSec = 0,
                durationSec = target.durationSec,
                errorMessage = null
            )
        }
        val ctrl = mediaController
        val dispatched = ctrl != null && runCatching {
            if (ctrl.mediaItemCount == st.queue.size && index in 0 until ctrl.mediaItemCount) {
                ctrl.seekTo(index, 0L)
                ctrl.prepare()
                ctrl.play()
                true
            } else {
                false
            }
        }.getOrDefault(false)
        if (dispatched) {
            if (!cachedOffline) startBufferingWatchdog(target.id)
            viewModelScope.launch {
                val verified = withContext(Dispatchers.IO) {
                    downloadManager.getVerifiedLocalFile(target.id) != null
                }
                _playerState.update { curr ->
                    if (curr.currentTrack?.id == target.id && curr.isOfflineSource != verified) {
                        curr.copy(isOfflineSource = verified)
                    } else {
                        curr
                    }
                }
            }
        } else {
            startTrackAt(target, 0)
        }
    }

    fun removeFromQueue(index: Int) {
        val st = _playerState.value
        if (index !in st.queue.indices) return
        val nextQueue = st.queue.toMutableList().apply { removeAt(index) }
        if (nextQueue.isEmpty()) {
            closePlayer()
            return
        }
        val ctrl = mediaController
        val remainingCount = runCatching {
            if (ctrl != null && index in 0 until ctrl.mediaItemCount) {
                ctrl.removeMediaItem(index)
            }
            ctrl?.mediaItemCount ?: -1
        }.getOrDefault(-1)
        if (index == st.currentIndex) {
            val nextIdx = index.coerceAtMost(nextQueue.lastIndex)
            _playerState.update { it.copy(queue = nextQueue, currentIndex = nextIdx) }
            if (ctrl == null || remainingCount != nextQueue.size) {
                startTrackAt(nextQueue[nextIdx], 0)
            }
        } else {
            val adjusted = if (index < st.currentIndex) st.currentIndex - 1 else st.currentIndex
            _playerState.update { it.copy(queue = nextQueue, currentIndex = adjusted) }
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        runCatching { mediaController?.setPlaybackSpeed(speed) }
        _playerState.update { it.copy(speed = speed) }
    }

    fun cycleRepeatMode() {
        _playerState.update {
            val next = when (it.repeatMode) {
                RepeatMode.OFF -> RepeatMode.ALL
                RepeatMode.ALL -> RepeatMode.ONE
                RepeatMode.ONE -> RepeatMode.OFF
            }
            runCatching { mediaController?.repeatMode = toPlayerRepeatMode(next) }
            it.copy(repeatMode = next)
        }
    }

    fun toggleShuffle() {
        _playerState.update {
            val next = !it.shuffle
            runCatching { mediaController?.shuffleModeEnabled = next }
            it.copy(shuffle = next)
        }
    }

    fun setSleepMode(mode: SleepMode, customMinutes: Int = 20) {
        sleepTimerJob?.cancel()
        val totalSec = when (mode) {
            SleepMode.OFF -> null
            SleepMode.MIN_15 -> 15 * 60
            SleepMode.MIN_30 -> 30 * 60
            SleepMode.MIN_45 -> 45 * 60
            SleepMode.MIN_60 -> 60 * 60
            SleepMode.CUSTOM -> customMinutes.coerceIn(1, 240) * 60
            SleepMode.END_OF_TRACK -> null
        }
        _playerState.update { it.copy(sleepMode = mode, sleepRemainingSec = totalSec) }

        if (totalSec != null) {
            sleepTimerJob = viewModelScope.launch {
                var remaining = totalSec
                while (remaining > 0 && isActive) {
                    delay(1000L)
                    remaining -= 1
                    _playerState.update { it.copy(sleepRemainingSec = remaining) }
                }
                if (isActive) {
                    runCatching { mediaController?.pause() }
                    persistCurrentPositionNow()
                    _playerState.update {
                        it.copy(sleepMode = SleepMode.OFF, sleepRemainingSec = null, isPlaying = false)
                    }
                    showSnackbar("Sleep Timer ပြည့်၍ အသံဖွင့်ခြင်းကို ရပ်နားလိုက်ပါပြီ")
                }
            }
        }
    }

    fun setPlayerExpanded(expanded: Boolean) {
        _playerState.update { it.copy(expanded = expanded) }
    }

    fun closePlayer() {
        persistCurrentPositionNow()
        startTrackJob?.cancel()
        cancelBufferingWatchdog()
        sleepTimerJob?.cancel()
        pendingPlaybackRequest = null
        runCatching {
            mediaController?.stop()
            mediaController?.clearMediaItems()
        }
        _playerState.value = PlayerUiState(speed = settings.value.defaultSpeed)
    }

    private fun persistCurrentPositionNow() {
        val st = _playerState.value
        val track = st.currentTrack ?: return
        if (st.positionSec > 5) {
            val done = st.durationSec > 0 && st.positionSec >= st.durationSec - 10
            viewModelScope.launch(Dispatchers.IO) {
                runCatching {
                    repo.savePlaybackProgress(track, st.positionSec, st.durationSec, completed = done)
                    scheduleCloudSyncIfSignedIn()
                }
            }
        }
    }

    // ----- Favorites, Playlists, Downloads, Settings -----

    fun toggleFavoriteAudio(audio: DhammaAudio) {
        val isFav = favoriteAudioIds.value.contains(audio.id)
        viewModelScope.launch {
            repo.toggleFavoriteAudio(audio, isFav)
            scheduleCloudSyncIfSignedIn()
        }
    }

    fun toggleFavoriteTeacher(teacher: Teacher) {
        val isFav = favoriteTeacherIds.value.contains(teacher.id)
        viewModelScope.launch {
            repo.toggleFavoriteTeacher(teacher, isFav)
            scheduleCloudSyncIfSignedIn()
        }
    }

    fun createPlaylist(name: String, description: String, initialAudioId: String? = null) {
        viewModelScope.launch {
            repo.createPlaylist(name, description, initialAudioId)
            scheduleCloudSyncIfSignedIn()
            showSnackbar("Playlist အသစ် ဖန်တီးပြီးပါပြီ")
        }
    }

    fun renamePlaylist(playlistId: String, name: String, description: String) {
        viewModelScope.launch {
            val updated = repo.renamePlaylist(playlistId, name, description)
            if (updated != null) {
                scheduleCloudSyncIfSignedIn()
                showSnackbar("Playlist အမည် ပြင်ဆင်ပြီးပါပြီ")
            }
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            repo.deletePlaylist(playlistId)
            scheduleCloudSyncIfSignedIn()
        }
    }

    fun addAudioToPlaylist(playlistId: String, audioId: String) {
        viewModelScope.launch {
            repo.addAudioToPlaylist(playlistId, audioId)
            scheduleCloudSyncIfSignedIn()
            showSnackbar("Playlist ထဲသို့ ထည့်သွင်းပြီးပါပြီ")
        }
    }

    fun removeAudioFromPlaylist(playlistId: String, audioId: String) {
        viewModelScope.launch {
            repo.removeAudioFromPlaylist(playlistId, audioId)
            scheduleCloudSyncIfSignedIn()
        }
    }

    fun startDownload(audio: DhammaAudio, silent: Boolean = false) {
        val effectiveWifiOnly = settings.value.wifiOnlyDownload || !settings.value.allowMobileDataDownload
        viewModelScope.launch {
            val verifiedFile = withContext(Dispatchers.IO) {
                downloadManager.getVerifiedLocalFile(audio.id)
            }
            if (verifiedFile != null) {
                val size = verifiedFile.length()
                val completedRecord = DownloadRecord(
                    audioId = audio.id,
                    sayadawId = audio.teacherId,
                    title = audio.title,
                    teacherName = audio.teacherName,
                    coverUrl = audio.coverUrl,
                    audioUrl = audio.audioUrl,
                    localFilePath = verifiedFile.absolutePath,
                    format = audio.format,
                    durationSec = audio.durationSec,
                    status = "completed",
                    progress = 100,
                    bytesDownloaded = size,
                    totalBytes = size,
                    downloadedAt = System.currentTimeMillis(),
                    mediaType = audio.mediaType,
                    pageCount = audio.pageCount,
                    fileHash = audio.fileHash,
                    resolution = audio.resolution
                )
                repo.upsertDownload(completedRecord)
                if (!silent) {
                    showSnackbar("Offline သိမ်းဆည်းပြီးသား ဖြစ်ပါသည်")
                }
                return@launch
            }
            val audioCanon = DhammaDownloadScraper.canonicalizeUrl(audio.audioUrl)
            val sameUrlExisting = if (audioCanon.isNotBlank()) {
                downloads.value.firstOrNull { d ->
                    d.audioId != audio.id &&
                        DhammaDownloadScraper.canonicalizeUrl(d.audioUrl) == audioCanon &&
                        (d.status == "completed" || d.status == "downloading")
                }
            } else null
            if (sameUrlExisting != null) {
                if (sameUrlExisting.status == "completed") {
                    val dupFile = withContext(Dispatchers.IO) {
                        downloadManager.getVerifiedLocalFile(sameUrlExisting.audioId)
                    }
                    if (dupFile != null) {
                        if (!silent) {
                            showSnackbar("ဤဖိုင်ကို Offline သိမ်းဆည်းပြီးသား ဖြစ်ပါသည်")
                        }
                        return@launch
                    }
                } else {
                    if (!silent) {
                        showSnackbar("ဤဖိုင်ကို Download လုပ်နေပါသည်")
                    }
                    return@launch
                }
            }
            val currentRec = downloads.value.firstOrNull { it.audioId == audio.id }
            if (currentRec?.status == "downloading") {
                return@launch
            }
            repo.upsertDownload(
                DownloadRecord(
                    audioId = audio.id,
                    sayadawId = audio.teacherId,
                    title = audio.title,
                    teacherName = audio.teacherName,
                    coverUrl = audio.coverUrl,
                    audioUrl = audio.audioUrl,
                    format = audio.format,
                    durationSec = audio.durationSec,
                    status = "downloading",
                    progress = currentRec?.progress ?: 0,
                    bytesDownloaded = currentRec?.bytesDownloaded ?: 0L,
                    totalBytes = currentRec?.totalBytes ?: audio.fileSizeBytes,
                    downloadedAt = System.currentTimeMillis(),
                    mediaType = audio.mediaType,
                    pageCount = audio.pageCount,
                    fileHash = audio.fileHash,
                    resolution = audio.resolution
                )
            )
            withContext(Dispatchers.IO) {
                downloadManager.enqueueSingle(
                    audioId = audio.id,
                    remoteUrl = audio.audioUrl,
                    wifiOnly = effectiveWifiOnly,
                    mediaType = audio.mediaType
                )
            }
        }
    }

    fun batchDownload(audios: List<DhammaAudio>) {
        val existing = downloads.value.associateBy { it.audioId }
        val existingByCanon = downloads.value
            .filter { it.status == "completed" || it.status == "downloading" }
            .mapNotNull { rec ->
                DhammaDownloadScraper.canonicalizeUrl(rec.audioUrl).takeIf { it.isNotBlank() }
            }
            .toHashSet()
        val seenBatchCanon = HashSet<String>()
        val toQueue = audios.filter { a ->
            val rec = existing[a.id]
            val okRec = rec == null || rec.status == "failed" || rec.status == "paused"
            val canon = DhammaDownloadScraper.canonicalizeUrl(a.audioUrl)
            val okCanon = canon.isBlank() ||
                (rec != null && (rec.status == "failed" || rec.status == "paused")) ||
                (!existingByCanon.contains(canon) && seenBatchCanon.add(canon))
            okRec && okCanon
        }
        if (toQueue.isEmpty()) {
            showSnackbar("အားလုံး Download လုပ်ပြီးသား ဖြစ်ပါသည်")
            return
        }
        val wifiOnly = settings.value.wifiOnlyDownload
        showSnackbar("ဖိုင် ${toQueue.size} ခုကို Download စီတန်းလိုက်ပါပြီ")
        viewModelScope.launch {
            val localFilesMap = withContext(Dispatchers.IO) {
                downloadManager.getVerifiedLocalFilesMap()
            }
            val now = System.currentTimeMillis()
            for (audio in toQueue) {
                val verifiedFile = downloadManager.findVerifiedFile(localFilesMap, audio.id)
                if (verifiedFile != null) {
                    val size = verifiedFile.length()
                    repo.upsertDownload(
                        DownloadRecord(
                            audioId = audio.id,
                            sayadawId = audio.teacherId,
                            title = audio.title,
                            teacherName = audio.teacherName,
                            coverUrl = audio.coverUrl,
                            audioUrl = audio.audioUrl,
                            localFilePath = verifiedFile.absolutePath,
                            format = audio.format,
                            durationSec = audio.durationSec,
                            status = "completed",
                            progress = 100,
                            bytesDownloaded = size,
                            totalBytes = size,
                            downloadedAt = now,
                            mediaType = audio.mediaType,
                            pageCount = audio.pageCount,
                            fileHash = audio.fileHash
                        )
                    )
                } else {
                    val currentRec = existing[audio.id]
                    repo.upsertDownload(
                        DownloadRecord(
                            audioId = audio.id,
                            sayadawId = audio.teacherId,
                            title = audio.title,
                            teacherName = audio.teacherName,
                            coverUrl = audio.coverUrl,
                            audioUrl = audio.audioUrl,
                            format = audio.format,
                            durationSec = audio.durationSec,
                            status = "downloading",
                            progress = currentRec?.progress ?: 0,
                            bytesDownloaded = currentRec?.bytesDownloaded ?: 0L,
                            totalBytes = currentRec?.totalBytes ?: audio.fileSizeBytes,
                            downloadedAt = now,
                            mediaType = audio.mediaType,
                            pageCount = audio.pageCount,
                            fileHash = audio.fileHash
                        )
                    )
                    withContext(Dispatchers.IO) {
                        downloadManager.enqueueSingle(
                            audioId = audio.id,
                            remoteUrl = audio.audioUrl,
                            wifiOnly = wifiOnly,
                            mediaType = audio.mediaType
                        )
                    }
                }
            }
        }
    }

    fun pauseDownload(audioId: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { downloadManager.pause(audioId) }
            val rec = downloads.value.firstOrNull { it.audioId == audioId }
            repo.updateDownloadState(
                audioId = audioId,
                status = "paused",
                progress = rec?.progress ?: 0,
                bytes = rec?.bytesDownloaded ?: 0L,
                total = rec?.totalBytes ?: 0L
            )
        }
    }

    fun pauseAllDownloads() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { downloadManager.pauseAll() }
            repo.pauseAllActiveDownloadsInDb()
        }
    }

    fun resumeAllDownloads() {
        val pausedOrFailed = downloads.value.filter { it.status == "paused" || it.status == "failed" }
        if (pausedOrFailed.isEmpty()) return
        val audios = pausedOrFailed.map { rec ->
            DhammaAudio(
                id = rec.audioId,
                title = rec.title,
                teacherId = rec.sayadawId,
                teacherName = rec.teacherName,
                categoryId = "cat-discourse",
                categoryName = "Offline",
                audioUrl = rec.audioUrl,
                coverUrl = rec.coverUrl,
                durationSec = rec.durationSec,
                format = rec.format,
                mediaType = rec.mediaType,
                fileSizeBytes = rec.totalBytes,
                pageCount = rec.pageCount,
                fileHash = rec.fileHash
            )
        }
        batchDownload(audios)
    }

    fun cancelDownload(audioId: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { downloadManager.cancel(audioId) }
            repo.deleteDownloadRecord(audioId)
        }
    }

    fun deleteDownload(audioId: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { downloadManager.deleteOfflineFile(audioId) }
            repo.deleteDownloadRecord(audioId)
            refreshAvailableStorage()
        }
    }

    fun deleteSelectedDownloads(ids: Set<String>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                ids.forEach { downloadManager.deleteOfflineFile(it) }
            }
            ids.forEach { repo.deleteDownloadRecord(it) }
            refreshAvailableStorage()
            showSnackbar("Offline ဖိုင် ${ids.size} ခုကို ဖျက်ပြီးပါပြီ (အကြိုက်ဆုံးနှင့် မှတ်တမ်းများ မပျက်ပါ)")
        }
    }

    fun deleteAllDownloads() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { downloadManager.deleteAllOfflineFiles() }
            repo.deleteAllDownloadRecords()
            refreshAvailableStorage()
            showSnackbar("Offline ဖိုင်များအားလုံးကို ဖျက်ပြီးပါပြီ")
        }
    }

    fun retryDownload(record: DownloadRecord) {
        startDownload(
            DhammaAudio(
                id = record.audioId,
                title = record.title,
                teacherId = record.sayadawId,
                teacherName = record.teacherName,
                categoryId = "cat-discourse",
                categoryName = "Offline",
                audioUrl = record.audioUrl,
                coverUrl = record.coverUrl,
                durationSec = record.durationSec,
                format = record.format,
                mediaType = record.mediaType,
                fileSizeBytes = record.totalBytes,
                pageCount = record.pageCount,
                fileHash = record.fileHash,
                resolution = record.resolution
            )
        )
    }

    fun clearSearchHistory() {
        viewModelScope.launch { repo.clearSearchHistory() }
    }

    fun clearCacheOnly() {
        viewModelScope.launch {
            repo.clearMetadataMemoryCaches()
            val clearedBytes = withContext(Dispatchers.IO) { downloadManager.clearAppCache() }
            refreshAvailableStorage()
            val mb = clearedBytes / (1024f * 1024f)
            showSnackbar("Cache (${String.format("%.1f", mb)} MB) ရှင်းလင်းပြီးပါပြီ (ဒေါင်းလုဒ်ဖိုင်များ မထိခိုက်ပါ)")
        }
    }

    fun clearCacheAndHistory() {
        viewModelScope.launch {
            repo.clearSearchHistory()
            repo.clearMetadataMemoryCaches()
            withContext(Dispatchers.IO) { downloadManager.clearAppCache() }
            refreshAvailableStorage()
            showSnackbar("ရှာဖွေမှုမှတ်တမ်းနှင့် ယာယီဖိုင်များကို ရှင်းလင်းပြီးပါပြီ (ဒေါင်းလုဒ်ဖိုင်များ မထိခိုက်ပါ)")
        }
    }

    fun updateSettings(transform: (UserAppSettings) -> UserAppSettings) {
        val next = transform(settings.value).copy(
            darkTheme = false,
            updatedAt = System.currentTimeMillis()
        )
        viewModelScope.launch {
            repo.saveSettings(next)
            mediaController?.setPlaybackSpeed(next.defaultSpeed)
            _playerState.update { it.copy(speed = next.defaultSpeed) }
            scheduleCloudSyncIfSignedIn()
        }
    }

    fun refreshAvailableStorage() {
        viewModelScope.launch {
            val avail = withContext(Dispatchers.IO) { downloadManager.getAvailableBytes() }
            val usage = withContext(Dispatchers.IO) { downloadManager.computeStorageSummary(downloads.value) }
            _availableStorageBytes.value = avail
            _storageUsage.value = usage
        }
    }

    fun getAvailableStorageBytes(): Long = _availableStorageBytes.value

    // ----- Home Quick Menu Navigation -----

    fun openQuickDestination(destination: HomeQuickMenuDestination) {
        when (destination) {
            HomeQuickMenuDestination.AUDIO_LIBRARY -> {
                setLibraryMediaType(DhammaMediaType.AUDIO)
                selectTab(AppTab.DHAMMA)
            }
            HomeQuickMenuDestination.VIDEO_LIBRARY -> {
                setLibraryMediaType(DhammaMediaType.VIDEO)
                selectTab(AppTab.DHAMMA)
            }
            HomeQuickMenuDestination.PDF_LIBRARY -> {
                setLibraryMediaType(DhammaMediaType.PDF)
                selectTab(AppTab.DHAMMA)
            }
            HomeQuickMenuDestination.CONTINUE_LISTENING -> {
                val item = continueListening.value
                if (item != null) resumeProgress(item)
                else {
                    setLibraryMediaType(DhammaMediaType.AUDIO)
                    selectTab(AppTab.DHAMMA)
                }
            }
            HomeQuickMenuDestination.CONTINUE_WATCHING -> {
                val item = continueWatching.value
                if (item != null) resumeProgress(item)
                else {
                    setLibraryMediaType(DhammaMediaType.VIDEO)
                    selectTab(AppTab.DHAMMA)
                }
            }
            HomeQuickMenuDestination.CONTINUE_READING -> {
                val item = continueReading.value
                if (item != null) resumeProgress(item)
                else {
                    setLibraryMediaType(DhammaMediaType.PDF)
                    selectTab(AppTab.DHAMMA)
                }
            }
            HomeQuickMenuDestination.DOWNLOADS -> {
                selectSavedSection(SavedSection.DOWNLOADS)
                selectTab(AppTab.SAVED)
            }
            HomeQuickMenuDestination.FAVORITES -> {
                selectSavedSection(SavedSection.FAVORITES)
                selectTab(AppTab.SAVED)
            }
            HomeQuickMenuDestination.MY_ACCOUNT -> openAccountHub()
        }
    }

    // ----- Google Account Sign-In, Cloud Backup, Sync & Restore -----

    fun openAccountHub() {
        _showAccountHub.value = true
        viewModelScope.launch {
            refreshPendingAndGuestCounts()
            refreshAvailableStorage()
        }
    }

    fun closeAccountHub() {
        _showAccountHub.value = false
    }

    fun signInWithGoogle(hostContext: Context) {
        val manager = authManager
        if (manager == null) {
            showSnackbar("Firebase Auth ချိတ်ဆက်မှု မတွေ့ရှိပါ")
            return
        }
        viewModelScope.launch {
            _syncStatus.update { it.copy(state = SyncStateType.SYNCING, errorMessage = null) }
            val res = manager.signInInteractive(hostContext)
            res.onSuccess { user ->
                _accountUser.value = user
                repo.setActiveOwnerUid(user.uid)
                showSnackbar("${user.displayName} ဖြင့် Google Account ဝင်ရောက်ပြီးပါပြီ")
            }.onFailure { err ->
                _syncStatus.update {
                    it.copy(
                        state = if (_accountUser.value.isSignedIn) SyncStateType.ERROR else SyncStateType.GUEST,
                        errorMessage = err.message ?: "Google Sign-In မအောင်မြင်ပါ"
                    )
                }
                showSnackbar(err.message ?: "Google Sign-In မအောင်မြင်ပါ")
            }
        }
    }

    fun signOut() {
        val manager = authManager ?: return
        viewModelScope.launch {
            manager.signOut()
            _accountUser.value = AccountUser()
            repo.setActiveOwnerUid("")
            _syncStatus.value = SyncStatusUiState(state = SyncStateType.GUEST)
            showSnackbar("Google Account မှ ထွက်လိုက်ပါပြီ")
        }
    }

    fun switchAccount(hostContext: Context) {
        val manager = authManager ?: return
        viewModelScope.launch {
            _syncStatus.update { it.copy(state = SyncStateType.SYNCING, errorMessage = null) }
            val res = manager.switchAccount(hostContext)
            res.onSuccess { user ->
                _accountUser.value = user
                repo.setActiveOwnerUid(user.uid)
                showSnackbar("Account (${user.email.ifBlank { user.displayName }}) သို့ ပြောင်းလဲပြီးပါပြီ")
            }.onFailure { err ->
                _syncStatus.update {
                    it.copy(
                        state = if (_accountUser.value.isSignedIn) SyncStateType.ERROR else SyncStateType.GUEST,
                        errorMessage = err.message ?: "Account ပြောင်းလဲ၍ မရပါ"
                    )
                }
            }
        }
    }

    fun backupNow() {
        val user = _accountUser.value
        if (!user.isSignedIn) {
            showSnackbar("Cloud Backup လုပ်ရန် Google Account ဝင်ရောက်ပါ")
            return
        }
        if (!_isOnline.value) {
            _syncStatus.update { it.copy(state = SyncStateType.OFFLINE) }
            showSnackbar("အင်တာနက်မရှိပါ — Offline Queue ထဲတွင် သိမ်းဆည်းထားပါသည်")
            return
        }
        viewModelScope.launch {
            triggerCloudSyncInternal(user = user, isExplicitBackup = true)
        }
    }

    fun restoreFromCloud() {
        val user = _accountUser.value
        val syncRepo = cloudSyncRepo
        if (!user.isSignedIn || syncRepo == null) {
            showSnackbar("Restore လုပ်ရန် Google Account ဝင်ရောက်ပါ")
            return
        }
        if (!_isOnline.value) {
            showSnackbar("Restore လုပ်ရန် အင်တာနက်ချိတ်ဆက်မှု လိုအပ်ပါသည်")
            return
        }
        viewModelScope.launch {
            _syncStatus.update { it.copy(state = SyncStateType.SYNCING, restoreInProgress = true, errorMessage = null) }
            val res = syncRepo.restoreFromCloud(user)
            val pending = syncRepo.computePendingSummary(user.uid)
            val now = System.currentTimeMillis()
            res.onSuccess { summary ->
                syncPrefs.edit().putLong("${KEY_LAST_ACCOUNT_SYNC_PREFIX}${user.uid}", now).apply()
                _syncStatus.update {
                    it.copy(
                        state = if (pending.totalCount > 0) SyncStateType.PENDING else SyncStateType.SYNCED,
                        lastSyncAt = now,
                        pendingSummary = pending,
                        restoreInProgress = false,
                        statusMessage = "Restore ပြီး: အကြိုက်ဆုံး ${summary.favoritesRestored}, Playlist ${summary.playlistsRestored}, မှတ်တမ်း ${summary.listeningRestored + summary.watchingRestored + summary.readingRestored}"
                    )
                }
                showSnackbar("Cloud မှ ဒေတာ (${summary.totalRestored} ခု) ပြန်လည်ရယူပြီးပါပြီ")
            }.onFailure { err ->
                _syncStatus.update {
                    it.copy(
                        state = SyncStateType.ERROR,
                        restoreInProgress = false,
                        errorMessage = err.message ?: "Restore မအောင်မြင်ပါ"
                    )
                }
                showSnackbar("Restore မအောင်မြင်ပါ — ${err.message.orEmpty()}")
            }
        }
    }

    fun confirmMigrateGuestData() {
        val user = _accountUser.value
        val syncRepo = cloudSyncRepo
        if (!user.isSignedIn || syncRepo == null) return
        viewModelScope.launch {
            val res = syncRepo.migrateGuestDataToUid(user.uid)
            syncPrefs.edit().putBoolean("${KEY_GUEST_PROMPT_DISMISSED_PREFIX}${user.uid}", true).apply()
            res.onSuccess { count ->
                syncRepo.clearLocalGuestData()
                _syncStatus.update { it.copy(hasGuestDataPendingPrompt = false, guestItemsCount = 0) }
                showSnackbar("Guest ဒေတာ $count ခုကို သင့် Account ထဲသို့ ပေါင်းစည်းပြီးပါပြီ")
                if (_isOnline.value) {
                    triggerCloudSyncInternal(user = user, isExplicitBackup = true)
                } else {
                    refreshPendingAndGuestCounts()
                }
            }.onFailure { err ->
                showSnackbar(err.message ?: "ဒေတာပေါင်းစည်း၍ မရပါ")
            }
        }
    }

    fun dismissGuestMigrationPrompt() {
        val uid = _accountUser.value.uid
        if (uid.isNotBlank()) {
            syncPrefs.edit().putBoolean("${KEY_GUEST_PROMPT_DISMISSED_PREFIX}$uid", true).apply()
        }
        _syncStatus.update { it.copy(hasGuestDataPendingPrompt = false) }
    }

    fun clearLocalUserDataOnly() {
        val syncRepo = cloudSyncRepo
        val uid = _accountUser.value.uid
        viewModelScope.launch {
            if (syncRepo != null) {
                syncRepo.clearLocalUserData(uid, includePhysicalDownloads = false)
            }
            refreshPendingAndGuestCounts()
            showSnackbar("ဖုန်းအတွင်းရှိ ကိုယ်ပိုင်ဒေတာများကို ဖယ်ရှားပြီးပါပြီ (Cloud Backup မပျက်ပါ)")
        }
    }

    fun deleteCloudUserDataOnly() {
        val uid = _accountUser.value.uid
        val syncRepo = cloudSyncRepo
        if (uid.isBlank() || syncRepo == null) return
        viewModelScope.launch {
            _syncStatus.update { it.copy(state = SyncStateType.SYNCING, errorMessage = null) }
            val res = syncRepo.deleteCloudUserData(uid)
            res.onSuccess {
                _syncStatus.update {
                    it.copy(
                        state = SyncStateType.SYNCED,
                        pendingSummary = PendingSyncSummary(),
                        lastBackupAt = 0L,
                        statusMessage = "Cloud Data များအားလုံးကို ဖျက်ပြီးပါပြီ"
                    )
                }
                showSnackbar("Cloud ပေါ်ရှိ ကိုယ်ပိုင်ဒေတာများအားလုံးကို ဖျက်ပြီးပါပြီ")
            }.onFailure { err ->
                _syncStatus.update { it.copy(state = SyncStateType.ERROR, errorMessage = err.message) }
                showSnackbar(err.message ?: "Cloud Data ဖျက်၍ မရပါ")
            }
        }
    }

    fun deleteAccountCompletely() {
        val uid = _accountUser.value.uid
        val syncRepo = cloudSyncRepo
        val manager = authManager
        if (uid.isBlank() || syncRepo == null || manager == null) return
        viewModelScope.launch {
            _syncStatus.update { it.copy(state = SyncStateType.SYNCING, errorMessage = null) }
            val res = syncRepo.deleteAccountAndCloudData(uid)
            res.onSuccess {
                manager.signOut()
                _accountUser.value = AccountUser()
                repo.setActiveOwnerUid("")
                _syncStatus.value = SyncStatusUiState(state = SyncStateType.GUEST)
                showSnackbar("Account နှင့် Cloud Data များအားလုံးကို အပြီးတိုင် ဖျက်သိမ်းပြီးပါပြီ")
            }.onFailure { err ->
                _syncStatus.update {
                    it.copy(
                        state = SyncStateType.ERROR,
                        errorMessage = err.message ?: "Account ဖျက်သိမ်းရန် Sign-In ပြန်လုပ်ပေးပါ"
                    )
                }
                showSnackbar("လုံခြုံရေးအရ Google Sign-In ပြန်ဝင်ပြီးမှ Account ဖျက်သိမ်းပါ")
            }
        }
    }

    private fun scheduleCloudSyncIfSignedIn() {
        val user = _accountUser.value
        if (!user.isSignedIn || skipAutoSyncForTesting) return
        val app = getApplication<Application>()
        viewModelScope.launch {
            refreshPendingAndGuestCounts()
            if (_isOnline.value) {
                triggerCloudSyncInternal(user = user, isExplicitBackup = false)
            } else {
                CloudSyncWorker.enqueuePendingSync(app)
            }
        }
    }

    private suspend fun refreshPendingAndGuestCounts() {
        val user = _accountUser.value
        val syncRepo = cloudSyncRepo ?: return
        if (!user.isSignedIn) return
        val pending = syncRepo.computePendingSummary(user.uid)
        val guestCount = syncRepo.countGuestData()
        _syncStatus.update { curr ->
            curr.copy(
                pendingSummary = pending,
                guestItemsCount = guestCount,
                state = when {
                    curr.backupInProgress || curr.restoreInProgress -> SyncStateType.SYNCING
                    !_isOnline.value -> SyncStateType.OFFLINE
                    pending.totalCount > 0 -> SyncStateType.PENDING
                    curr.errorMessage != null -> SyncStateType.ERROR
                    else -> SyncStateType.SYNCED
                }
            )
        }
    }

    private suspend fun triggerCloudSyncInternal(user: AccountUser, isExplicitBackup: Boolean) {
        val syncRepo = cloudSyncRepo ?: return
        if (!user.isSignedIn) return
        _syncStatus.update {
            it.copy(
                state = SyncStateType.SYNCING,
                backupInProgress = isExplicitBackup,
                errorMessage = null
            )
        }
        val res = syncRepo.syncAll(user, isExplicitBackup = isExplicitBackup)
        val pending = syncRepo.computePendingSummary(user.uid)
        val now = System.currentTimeMillis()
        res.onSuccess { summary ->
            syncPrefs.edit().apply {
                putLong("${KEY_LAST_ACCOUNT_SYNC_PREFIX}${user.uid}", now)
                if (isExplicitBackup) {
                    putLong("${KEY_LAST_ACCOUNT_BACKUP_PREFIX}${user.uid}", now)
                }
            }.apply()
            _syncStatus.update { curr ->
                curr.copy(
                    state = if (pending.totalCount > 0) SyncStateType.PENDING else SyncStateType.SYNCED,
                    lastSyncAt = now,
                    lastBackupAt = if (isExplicitBackup) now else curr.lastBackupAt,
                    pendingSummary = pending,
                    backupInProgress = false,
                    errorMessage = null,
                    statusMessage = if (isExplicitBackup) "Cloud Backup ပြီးစီးပါပြီ" else curr.statusMessage
                )
            }
            if (isExplicitBackup) {
                showSnackbar("Cloud Backup အောင်မြင်စွာ သိမ်းဆည်းပြီးပါပြီ")
            }
        }.onFailure { err ->
            CloudSyncWorker.enqueuePendingSync(getApplication())
            _syncStatus.update { curr ->
                curr.copy(
                    state = if (!_isOnline.value) SyncStateType.OFFLINE else SyncStateType.ERROR,
                    pendingSummary = pending,
                    backupInProgress = false,
                    errorMessage = err.message ?: "Cloud Sync မအောင်မြင်ပါ"
                )
            }
            if (isExplicitBackup) {
                showSnackbar("Backup မအောင်မြင်ပါ — ${err.message.orEmpty()}")
            }
        }
    }

    fun showSnackbar(msg: String) {
        _snackbarMessage.value = msg
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    private fun checkOnlineNow(): Boolean {
        val cm = getApplication<Application>().getSystemService(ConnectivityManager::class.java) ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun registerConnectivityCallback() {
        val cm = getApplication<Application>().getSystemService(ConnectivityManager::class.java) ?: return
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                _isOnline.value = true
                if (!skipAutoSyncForTesting && !hasCompletedInitialSync && !_syncInProgress.value) {
                    syncLibrary(priorityBatchSize = 10)
                }
                val user = _accountUser.value
                if (!skipAutoSyncForTesting && user.isSignedIn && cloudSyncJob?.isActive != true) {
                    cloudSyncJob = viewModelScope.launch {
                        val pending = cloudSyncRepo?.computePendingSummary(user.uid)?.totalCount ?: 0
                        if (pending > 0) {
                            triggerCloudSyncInternal(user = user, isExplicitBackup = false)
                        } else {
                            refreshPendingAndGuestCounts()
                        }
                    }
                }
            }

            override fun onLost(network: Network) {
                _isOnline.value = checkOnlineNow()
            }
        }
        connectivityCallback = cb
        try {
            cm.registerDefaultNetworkCallback(cb)
        } catch (_: Exception) {
        }
    }

    override fun onCleared() {
        adminDataJob?.cancel()
        cloudSyncJob?.cancel()
        startTrackJob?.cancel()
        bufferingWatchdogJob?.cancel()
        progressSaveJob?.cancel()
        sleepTimerJob?.cancel()
        backgroundExpansionJob?.cancel()
        mediaSyncJobByType.values.forEach { it.cancel() }
        mediaSyncJobByType.clear()
        connectivityCallback?.let { cb ->
            try {
                getApplication<Application>()
                    .getSystemService(ConnectivityManager::class.java)
                    ?.unregisterNetworkCallback(cb)
            } catch (_: Exception) {
            }
        }
        runCatching { mediaController?.removeListener(playerListener) }
        runCatching { mediaController?.release() }
        mediaController = null
        controllerFuture?.let { runCatching { MediaController.releaseFuture(it) } }
        super.onCleared()
    }

    companion object {
        private const val KEY_LAST_CATALOG_SYNC_MS = "last_catalog_sync_at_ms"
        private const val KEY_LAST_ACCOUNT_SYNC_PREFIX = "last_account_sync_"
        private const val KEY_LAST_ACCOUNT_BACKUP_PREFIX = "last_account_backup_"
        private const val KEY_GUEST_PROMPT_DISMISSED_PREFIX = "guest_prompt_dismissed_"
        private const val CATALOG_SYNC_COOLDOWN_MS = 12L * 60L * 60L * 1000L
        internal const val MAX_PLAY_QUEUE_SIZE = 120
        internal const val BUFFERING_TIMEOUT_MS = 25_000L

        internal fun buildBoundedPlayQueue(
            audio: DhammaAudio,
            queueList: List<DhammaAudio>,
            maxQueueSize: Int = MAX_PLAY_QUEUE_SIZE
        ): Pair<List<DhammaAudio>, Int> {
            val safeCap = maxQueueSize.coerceAtLeast(1)
            val cleanQueue = buildList {
                val seenIds = HashSet<String>()
                val seenUrls = HashSet<String>()
                val audioCanon = DhammaDownloadScraper.canonicalizeUrl(audio.audioUrl)
                val rawOrdered = if (queueList.any { it.id == audio.id }) queueList else listOf(audio) + queueList
                for (item in rawOrdered) {
                    val canon = DhammaDownloadScraper.canonicalizeUrl(item.audioUrl)
                    if (item.id != audio.id && audioCanon.isNotBlank() && canon == audioCanon) continue
                    val idOk = seenIds.add(item.id)
                    val urlOk = canon.isBlank() || seenUrls.add(canon)
                    if (idOk && urlOk) add(item)
                }
            }
            if (cleanQueue.isEmpty()) return listOf(audio) to 0
            val rawIdx = cleanQueue.indexOfFirst { it.id == audio.id }.coerceAtLeast(0)
            val boundedQueue = if (cleanQueue.size <= safeCap) {
                cleanQueue
            } else {
                val start = (rawIdx - safeCap / 2).coerceIn(0, cleanQueue.size - safeCap)
                cleanQueue.subList(start, start + safeCap)
            }
            val boundedIdx = boundedQueue.indexOfFirst { it.id == audio.id }.coerceAtLeast(0)
            return boundedQueue to boundedIdx
        }

        @Volatile
        internal var skipAutoSyncForTesting: Boolean = false

        @Volatile
        internal var skipMediaControllerForTesting: Boolean = false
    }
}
