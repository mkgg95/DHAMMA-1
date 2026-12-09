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
import com.dhammaaudiopro.ui.components.GoogleAuthManager
import com.dhammaaudiopro.ui.components.coverDrawableForCategory
import com.dhammaaudiopro.data.local.DhammaDatabase
import com.dhammaaudiopro.data.model.AppTab
import com.dhammaaudiopro.data.model.AudioSortOption
import com.dhammaaudiopro.data.model.DhammaAudio
import com.dhammaaudiopro.data.model.DhammaCatalogConstants
import com.dhammaaudiopro.data.model.DhammaCategory
import com.dhammaaudiopro.data.model.DownloadRecord
import com.dhammaaudiopro.data.model.FavoriteItem
import com.dhammaaudiopro.data.model.LibraryStats
import com.dhammaaudiopro.data.model.PlaybackProgress
import com.dhammaaudiopro.data.model.Playlist
import com.dhammaaudiopro.data.model.RepeatMode
import com.dhammaaudiopro.data.model.SayadawSortOption
import com.dhammaaudiopro.data.model.SleepMode
import com.dhammaaudiopro.data.model.Teacher
import com.dhammaaudiopro.data.model.UserAppSettings
import com.dhammaaudiopro.data.remote.BilingualSearchMap
import com.dhammaaudiopro.data.remote.CloudAccountState
import com.dhammaaudiopro.data.remote.FirebaseSyncRepository
import com.dhammaaudiopro.data.repository.DhammaRepository
import com.dhammaaudiopro.service.DhammaPlaybackService
import com.dhammaaudiopro.worker.DhammaDownloadManager
import com.google.common.util.concurrent.ListenableFuture
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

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

data class LibraryUiState(
    val query: String = "",
    val categoryId: String = "all",
    val sortBy: AudioSortOption = AudioSortOption.LATEST,
    val isGrid: Boolean = false,
    val items: List<DhammaAudio> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    val isLoading: Boolean = false,
    val parittaFullSet: List<DhammaAudio> = emptyList(),
    val parittaBySutta: Map<String, List<DhammaAudio>> = emptyMap(),
    val parittaLoading: Boolean = false
)

data class TeacherDetailUiState(
    val teacher: Teacher? = null,
    val allAudios: List<DhammaAudio> = emptyList(),
    val query: String = "",
    val categoryId: String = "all",
    val isLoading: Boolean = false
)

class DhammaViewModel(application: Application) : AndroidViewModel(application) {
    private val db = DhammaDatabase.getInstance(application)
    private val repo = DhammaRepository(db)
    private val downloadManager = DhammaDownloadManager(application)
    private val cloudSync = runCatching { FirebaseSyncRepository(application) }.getOrNull()

    private val _cloudAccount = MutableStateFlow(CloudAccountState())
    val cloudAccount: StateFlow<CloudAccountState> = _cloudAccount.asStateFlow()
    private val activeCloudRegistrations = mutableListOf<ListenerRegistration>()
    private var cloudSyncJob: Job? = null
    private var authStateListener: FirebaseAuth.AuthStateListener? = null

    // ----- Navigation State -----
    private val _activeTab = MutableStateFlow(AppTab.HOME)
    val activeTab: StateFlow<AppTab> = _activeTab.asStateFlow()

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
        combine(_syncInProgress, _syncError) { a, b -> a to b }
    ) { totalS, indexedS, withPhotos, totalA, (syncing, err) ->
        LibraryStats(
            totalSayadaws = totalS,
            indexedSayadaws = indexedS,
            sayadawsWithPhotos = withPhotos,
            totalAudios = totalA,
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

    val continueListening: StateFlow<PlaybackProgress?> = repo.continueListeningFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val recentlyPlayed: StateFlow<List<PlaybackProgress>> = repo.recentlyPlayedFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchHistory: StateFlow<List<String>> = repo.searchHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<UserAppSettings> = repo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserAppSettings())

    private val _savedAudioCache = MutableStateFlow<Map<String, DhammaAudio>>(emptyMap())
    val savedAudioCache: StateFlow<Map<String, DhammaAudio>> = _savedAudioCache.asStateFlow()

    // ----- Library Screen State -----
    private val _libraryState = MutableStateFlow(LibraryUiState())
    val libraryState: StateFlow<LibraryUiState> = _libraryState.asStateFlow()
    private var libraryQueryJob: Job? = null

    // ----- Teachers Screen State -----
    private val _teacherDirQuery = MutableStateFlow("")
    val teacherDirQuery: StateFlow<String> = _teacherDirQuery.asStateFlow()

    private val _teacherDirSort = MutableStateFlow(SayadawSortOption.POPULAR)
    val teacherDirSort: StateFlow<SayadawSortOption> = _teacherDirSort.asStateFlow()

    private val _teacherDetail = MutableStateFlow(TeacherDetailUiState())
    val teacherDetail: StateFlow<TeacherDetailUiState> = _teacherDetail.asStateFlow()

    // ----- Player State & MediaController -----
    private val _playerState = MutableStateFlow(PlayerUiState())
    val playerState: StateFlow<PlayerUiState> = _playerState.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var pendingSeekSec: Int? = null
    private var pendingPlaybackRequest: Pair<DhammaAudio, Int>? = null
    private var backgroundExpansionJob: Job? = null
    private var lastProgressSavedAt: Long = 0L
    private var sleepTimerJob: Job? = null
    private var connectivityCallback: ConnectivityManager.NetworkCallback? = null

    init {
        registerConnectivityCallback()
        registerFirebaseAuthObserver()
        connectMediaController()
        startProgressTicker()
        observeSavedAudioLookup()

        viewModelScope.launch {
            val savedSettings = repo.settingsFlow.first()
            _playerState.update { it.copy(speed = savedSettings.defaultSpeed) }
            repo.ensureCanonicalCategories()
            repo.reconcileDownloadsWithDisk { audioId ->
                downloadManager.getVerifiedLocalFile(audioId) != null
            }
            syncLibrary(priorityBatchSize = 10)
        }
    }

    private fun registerFirebaseAuthObserver() {
        runCatching {
            val auth = Firebase.auth
            val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                val user = firebaseAuth.currentUser
                if (user != null) {
                    onUserSignedIn(user)
                } else {
                    detachCloudListeners()
                    _cloudAccount.update {
                        CloudAccountState(isSignedIn = false, isAuthBusy = false)
                    }
                }
            }
            authStateListener = listener
            auth.addAuthStateListener(listener)
        }
    }

    private fun detachCloudListeners() {
        cloudSyncJob?.cancel()
        activeCloudRegistrations.forEach { reg ->
            runCatching { reg.remove() }
        }
        activeCloudRegistrations.clear()
    }

    private fun onUserSignedIn(user: FirebaseUser) {
        val currentUid = _cloudAccount.value.uid
        _cloudAccount.update {
            it.copy(
                isSignedIn = true,
                uid = user.uid,
                displayName = user.displayName.orEmpty().ifBlank { user.email?.substringBefore("@").orEmpty() },
                email = user.email.orEmpty(),
                photoUrl = user.photoUrl?.toString().orEmpty(),
                isAuthBusy = false
            )
        }
        if (currentUid != user.uid || activeCloudRegistrations.isEmpty()) {
            startCloudSyncForUser(user)
        }
    }

    private fun startCloudSyncForUser(user: FirebaseUser) {
        val syncRepo = cloudSync ?: return
        detachCloudListeners()
        cloudSyncJob = viewModelScope.launch {
            _cloudAccount.update { it.copy(isSyncing = true, syncStatusMessage = "Cloud Data ချိတ်ဆက်နေသည်...") }
            syncRepo.ensureUserProfile(user)

            // Attach owner-only real-time snapshot listeners
            val regs = syncRepo.attachUserSyncListeners(
                uid = user.uid,
                onFavorites = { remoteFavs ->
                    viewModelScope.launch { repo.mergeRemoteFavorites(remoteFavs) }
                },
                onPlaylists = { remotePlaylists ->
                    viewModelScope.launch { repo.mergeRemotePlaylists(remotePlaylists) }
                },
                onHistory = { remoteHistory ->
                    viewModelScope.launch { repo.mergeRemoteHistory(remoteHistory) }
                },
                onSettings = { remoteSettings ->
                    if (remoteSettings != null) {
                        viewModelScope.launch { repo.mergeRemoteSettings(remoteSettings) }
                    }
                },
                onError = { err ->
                    _cloudAccount.update {
                        it.copy(isSyncing = false, syncStatusMessage = "Sync သတိပေးချက်: ${err.localizedMessage ?: "error"}")
                    }
                }
            )
            activeCloudRegistrations.addAll(regs)

            // Push existing local records up to Firestore without overwriting local effort
            pushLocalSnapshotToCloud(user.uid, syncRepo)
        }
    }

    private suspend fun pushLocalSnapshotToCloud(uid: String, syncRepo: FirebaseSyncRepository) {
        runCatching {
            repo.getAllFavoritesOnce().forEach { fav ->
                syncRepo.pushFavorite(uid, fav)
            }
            repo.getAllPlaylistsOnce().forEach { pl ->
                syncRepo.pushPlaylist(uid, pl)
            }
            repo.getAllHistoryOnce().take(25).forEach { prog ->
                syncRepo.pushHistory(uid, prog)
            }
            repo.getAllDownloadsOnce().filter { it.status == "completed" }.forEach { dl ->
                syncRepo.pushDownloadMetadata(uid, dl)
            }
            syncRepo.pushSettings(uid, repo.getSettingsOnce())
        }.onSuccess {
            _cloudAccount.update {
                it.copy(
                    isSyncing = false,
                    lastSyncedAtMs = System.currentTimeMillis(),
                    syncStatusMessage = "Cloud Sync အောင်မြင်စွာ ချိတ်ဆက်ပြီးပါပြီ"
                )
            }
        }.onFailure { err ->
            _cloudAccount.update {
                it.copy(
                    isSyncing = false,
                    syncStatusMessage = err.localizedMessage ?: "Cloud Sync မအောင်မြင်ပါ"
                )
            }
        }
    }

    fun signInWithGoogle(context: Context) {
        if (_cloudAccount.value.isAuthBusy) return
        viewModelScope.launch {
            _cloudAccount.update { it.copy(isAuthBusy = true, syncStatusMessage = null) }
            val result = GoogleAuthManager.signInWithGoogle(context)
            result.onSuccess { user ->
                onUserSignedIn(user)
                showSnackbar("Google အကောင့်ဖြင့် ဝင်ရောက်ပြီးပါပြီ")
            }.onFailure { err ->
                _cloudAccount.update { it.copy(isAuthBusy = false) }
                if (err.message != "SIGN_IN_CANCELLED") {
                    showSnackbar(err.message ?: "အကောင့်ဝင်ရောက်၍ မရပါ")
                }
            }
        }
    }

    fun syncCloudNow() {
        val user = runCatching { Firebase.auth.currentUser }.getOrNull()
        val syncRepo = cloudSync
        if (user == null || syncRepo == null) {
            showSnackbar("Cloud Sync အသုံးပြုရန် Google အကောင့်ဖြင့် အရင်ဝင်ရောက်ပါ")
            return
        }
        viewModelScope.launch {
            _cloudAccount.update { it.copy(isSyncing = true) }
            pushLocalSnapshotToCloud(user.uid, syncRepo)
            showSnackbar("Cloud Data များကို စင့်ခ်လုပ်ပြီးပါပြီ")
        }
    }

    fun signOutAccount(context: Context) {
        if (_cloudAccount.value.isAuthBusy) return
        viewModelScope.launch {
            _cloudAccount.update { it.copy(isAuthBusy = true) }
            GoogleAuthManager.signOut(context) {
                detachCloudListeners()
            }
            _cloudAccount.value = CloudAccountState(isSignedIn = false, isAuthBusy = false)
            showSnackbar("အကောင့်မှ ထွက်ခွာပြီးပါပြီ (Offline ဖိုင်များ စက်ထဲတွင် ဆက်ရှိနေပါသည်)")
        }
    }

    suspend fun submitSupportFeedback(
        senderName: String,
        senderEmail: String,
        category: String,
        subject: String,
        message: String
    ): Result<String> {
        val user = runCatching { Firebase.auth.currentUser }.getOrNull()
        val syncRepo = cloudSync
        if (user == null || syncRepo == null) {
            return Result.failure(IllegalStateException("SIGN_IN_REQUIRED"))
        }
        return syncRepo.submitFeedback(
            uid = user.uid,
            senderName = senderName,
            senderEmail = senderEmail.ifBlank { user.email.orEmpty() },
            category = category,
            subject = subject,
            message = message,
            appVersion = DhammaCatalogConstants.APP_VERSION_NAME
        )
    }

    private fun observeSavedAudioLookup() {
        viewModelScope.launch {
            combine(favoriteAudioIds, playlists) { favIds, pls ->
                val allIds = linkedSetOf<String>()
                allIds.addAll(favIds)
                pls.forEach { allIds.addAll(it.audioIds) }
                allIds.toList()
            }.collect { ids ->
                if (ids.isEmpty()) {
                    _savedAudioCache.value = emptyMap()
                } else {
                    val found = repo.getAudiosByIds(ids).associateBy { it.id }
                    _savedAudioCache.value = found
                }
            }
        }
    }

    fun syncLibrary(priorityBatchSize: Int = 10) {
        if (_syncInProgress.value) return
        viewModelScope.launch {
            _syncInProgress.value = true
            _syncError.value = null
            val result = repo.syncDirectoryAndPrioritySayadaws(priorityBatchSize)
            if (result.isFailure) {
                _syncError.value = result.exceptionOrNull()?.message ?: "ချိတ်ဆက်၍ မရပါ"
            }
            _syncInProgress.value = false
            refreshLibraryQuery(resetPage = true)
            if (_libraryState.value.categoryId == "cat-paritta") {
                loadParittaMatches()
            }
            if (result.isSuccess && backgroundExpansionJob?.isActive != true) {
                backgroundExpansionJob = viewModelScope.launch {
                    val extra = repo.syncRemainingCatalogBatches()
                    if (extra > 0) {
                        refreshLibraryQuery(resetPage = true)
                    }
                }
            }
        }
    }

    fun indexMoreSayadaws() {
        syncLibrary(priorityBatchSize = 12)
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
        refreshLibraryQuery(resetPage = true)
    }

    fun openCategoryFromHome(categoryId: String) {
        _activeTab.value = AppTab.DHAMMA
        setLibraryCategory(categoryId)
    }

    fun requestExitDialog() {
        _showExitDialog.value = true
    }

    fun dismissExitDialog() {
        _showExitDialog.value = false
    }

    fun openTeacher(teacher: Teacher) {
        _activeTab.value = AppTab.TEACHERS
        _teacherDetail.value = TeacherDetailUiState(teacher = teacher, isLoading = true)
        viewModelScope.launch {
            val existingAudios = repo.getAudiosForSayadaw(teacher.id)
            if (existingAudios.isNotEmpty()) {
                _teacherDetail.update { it.copy(allAudios = existingAudios, isLoading = !teacher.indexed) }
            }
            val updated = repo.indexSayadawIfNeeded(teacher.id) ?: teacher
            val audios = repo.getAudiosForSayadaw(teacher.id)
            _teacherDetail.update {
                if (it.teacher?.id == teacher.id) {
                    it.copy(teacher = updated, allAudios = audios, isLoading = false)
                } else it
            }
        }
    }

    fun refreshSelectedTeacher() {
        val current = _teacherDetail.value.teacher ?: return
        _teacherDetail.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            val updated = repo.indexSayadawIfNeeded(current.id, forceRefresh = true) ?: current
            val audios = repo.getAudiosForSayadaw(current.id)
            _teacherDetail.update {
                if (it.teacher?.id == current.id) {
                    it.copy(teacher = updated, allAudios = audios, isLoading = false)
                } else it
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

    fun setLibraryQuery(q: String) {
        _libraryState.update { it.copy(query = q) }
        libraryQueryJob?.cancel()
        libraryQueryJob = viewModelScope.launch {
            delay(260L)
            refreshLibraryQuery(resetPage = true)
        }
    }

    fun submitLibrarySearch(term: String) {
        val clean = term.trim()
        if (clean.isNotEmpty()) {
            viewModelScope.launch { repo.addSearchHistory(clean) }
        }
        _libraryState.update { it.copy(query = clean) }
        refreshLibraryQuery(resetPage = true)
    }

    fun setLibraryCategory(categoryId: String) {
        _libraryState.update { it.copy(categoryId = categoryId, page = 1) }
        if (categoryId == "cat-paritta") {
            loadParittaMatches()
        } else {
            refreshLibraryQuery(resetPage = true)
        }
    }

    fun setLibrarySort(sort: AudioSortOption) {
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
        if (st.categoryId == "cat-paritta") return
        val page = if (resetPage) 1 else st.page
        val pageSize = 30

        if (st.sortBy == AudioSortOption.OFFLINE) {
            val qNorm = BilingualSearchMap.normalizeNfc(st.query)
            val completed = downloads.value.filter { it.status == "completed" }.map { d ->
                DhammaAudio(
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
                    publishedAt = d.downloadedAt
                )
            }.filter { a ->
                qNorm.isEmpty() ||
                    BilingualSearchMap.normalizeNfc(a.title).contains(qNorm) ||
                    BilingualSearchMap.normalizeNfc(a.teacherName).contains(qNorm)
            }
            _libraryState.update {
                it.copy(
                    items = completed.take(page * pageSize),
                    total = completed.size,
                    page = page,
                    isLoading = false
                )
            }
            return
        }

        viewModelScope.launch {
            _libraryState.update { curr ->
                if (resetPage) curr.copy(items = emptyList(), isLoading = true)
                else curr.copy(isLoading = true)
            }
            val sortKey = when (st.sortBy) {
                AudioSortOption.TITLE -> "title"
                AudioSortOption.SAYADAW -> "sayadaw"
                else -> "latest"
            }
            val (fetched, total) = repo.queryAudios(
                categoryId = st.categoryId,
                query = st.query,
                sort = sortKey,
                limit = pageSize,
                offset = (page - 1) * pageSize
            )
            _libraryState.update { curr ->
                val combined = if (resetPage) {
                    fetched
                } else {
                    val seen = curr.items.mapTo(hashSetOf()) { it.id }
                    curr.items + fetched.filter { seen.add(it.id) }
                }
                curr.copy(items = combined, total = total, page = page, isLoading = false)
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
                    }
                } catch (_: Exception) {
                }
            },
            ContextCompat.getMainExecutor(ctx)
        )
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _playerState.update { it.copy(isPlaying = isPlaying) }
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
                val isOffline = downloadManager.getVerifiedLocalFile(track.id) != null
                _playerState.update {
                    it.copy(
                        currentIndex = newIdx,
                        isOfflineSource = isOffline,
                        positionSec = 0,
                        durationSec = track.durationSec,
                        errorMessage = null
                    )
                }
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val ctrl = mediaController
            when (playbackState) {
                Player.STATE_BUFFERING -> _playerState.update { it.copy(isBuffering = true, errorMessage = null) }
                Player.STATE_READY -> {
                    val durMs = ctrl?.duration ?: 0L
                    val durSec = if (durMs > 0L) (durMs / 1000L).toInt() else 0
                    val seek = pendingSeekSec
                    if (seek != null && seek > 0) {
                        pendingSeekSec = null
                        ctrl?.seekTo(seek * 1000L)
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
                    val st = _playerState.value
                    val track = st.currentTrack
                    if (track != null) {
                        viewModelScope.launch {
                            repo.savePlaybackProgress(track, st.durationSec, st.durationSec, completed = true)
                        }
                    }
                    if (st.sleepMode == SleepMode.END_OF_TRACK) {
                        setSleepMode(SleepMode.OFF)
                    }
                    _playerState.update { it.copy(isPlaying = false, isBuffering = false) }
                }
                else -> _playerState.update { it.copy(isBuffering = false) }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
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

    private fun startProgressTicker() {
        viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                val ctrl = mediaController ?: continue
                val st = _playerState.value
                val track = st.currentTrack ?: continue
                if (ctrl.isPlaying || ctrl.playbackState == Player.STATE_READY) {
                    val posSec = (ctrl.currentPosition / 1000L).toInt().coerceAtLeast(0)
                    val durMs = ctrl.duration
                    val durSec = if (durMs > 0L) (durMs / 1000L).toInt() else st.durationSec
                    if (posSec != st.positionSec || durSec != st.durationSec) {
                        _playerState.update { it.copy(positionSec = posSec, durationSec = durSec) }
                    }
                    val now = System.currentTimeMillis()
                    if (ctrl.isPlaying && posSec > 5 && now - lastProgressSavedAt >= 10_000L) {
                        lastProgressSavedAt = now
                        val done = durSec > 0 && posSec >= durSec - 10
                        repo.savePlaybackProgress(track, posSec, durSec, completed = done)
                    }
                }
            }
        }
    }

    fun playAudio(audio: DhammaAudio, queueList: List<DhammaAudio> = listOf(audio), resumeSec: Int = 0) {
        val current = _playerState.value.currentTrack
        if (current != null && current.id == audio.id && resumeSec == 0) {
            togglePlayPause()
            return
        }
        val cleanQueue = if (queueList.any { it.id == audio.id }) queueList else listOf(audio) + queueList
        val idx = cleanQueue.indexOfFirst { it.id == audio.id }.coerceAtLeast(0)
        _playerState.update {
            it.copy(
                queue = cleanQueue.take(120),
                currentIndex = idx,
                positionSec = resumeSec,
                durationSec = audio.durationSec,
                isBuffering = true,
                errorMessage = null
            )
        }
        startTrackAt(audio, resumeSec)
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
                format = progress.format
            )
            if (audio.audioUrl.isBlank() && downloadManager.getVerifiedLocalFile(audio.id) == null) {
                showSnackbar("အသံဖိုင် လင့်ခ် မတွေ့ရှိပါ")
                return@launch
            }
            val startPos = if (progress.completed) 0 else progress.positionSec
            playAudio(audio, listOf(audio), resumeSec = startPos)
        }
    }

    private fun buildMediaItem(track: DhammaAudio): MediaItem {
        val localFile = downloadManager.getVerifiedLocalFile(track.id)
        val safeStreamUrl = com.dhammaaudiopro.data.remote.DhammaWebsiteApi.normalizeAudioStreamUrl(track.audioUrl)
        val uri = if (localFile != null) Uri.fromFile(localFile) else Uri.parse(safeStreamUrl)
        val ctx = getApplication<Application>()
        val artworkUri = if (track.coverUrl.startsWith("https://")) {
            Uri.parse(track.coverUrl)
        } else {
            val fallbackRes = coverDrawableForCategory(track.categoryId)
            Uri.parse("android.resource://${ctx.packageName}/$fallbackRes")
        }

        val metadata = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.teacherName)
            .setAlbumTitle(track.categoryName)
            .setArtworkUri(artworkUri)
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

    private fun startTrackAt(audio: DhammaAudio, resumeSec: Int) {
        val localFile = downloadManager.getVerifiedLocalFile(audio.id)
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
            return
        }

        _playerState.update { it.copy(isOfflineSource = isOffline, isBuffering = !isOffline, errorMessage = null) }
        pendingSeekSec = if (resumeSec > 0) resumeSec else null

        val st = _playerState.value
        val activeQueue = if (st.queue.isNotEmpty()) st.queue else listOf(audio)
        val startIndex = activeQueue.indexOfFirst { it.id == audio.id }.coerceAtLeast(0)
        val mediaItems = activeQueue.map { buildMediaItem(it) }
        val startPosMs = if (resumeSec > 0) resumeSec * 1000L else 0L

        val ctrl = mediaController
        if (ctrl != null) {
            pendingPlaybackRequest = null
            ctrl.setMediaItems(mediaItems, startIndex, startPosMs)
            ctrl.repeatMode = toPlayerRepeatMode(st.repeatMode)
            ctrl.shuffleModeEnabled = st.shuffle
            ctrl.setPlaybackSpeed(st.speed)
            ctrl.prepare()
            ctrl.play()
        } else {
            pendingPlaybackRequest = audio to resumeSec
            viewModelScope.launch {
                repeat(12) {
                    delay(250L)
                    val readyCtrl = mediaController
                    if (readyCtrl != null) {
                        val req = pendingPlaybackRequest
                        if (req != null && req.first.id == audio.id) {
                            pendingPlaybackRequest = null
                            val latestState = _playerState.value
                            val q = if (latestState.queue.isNotEmpty()) latestState.queue else listOf(audio)
                            val idx = q.indexOfFirst { it.id == audio.id }.coerceAtLeast(0)
                            readyCtrl.setMediaItems(q.map { buildMediaItem(it) }, idx, startPosMs)
                            readyCtrl.repeatMode = toPlayerRepeatMode(latestState.repeatMode)
                            readyCtrl.shuffleModeEnabled = latestState.shuffle
                            readyCtrl.setPlaybackSpeed(latestState.speed)
                            readyCtrl.prepare()
                            readyCtrl.play()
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
        val ctrl = mediaController ?: return
        if (ctrl.isPlaying) {
            ctrl.pause()
            persistCurrentPositionNow()
        } else {
            if (ctrl.playbackState == Player.STATE_IDLE || _playerState.value.errorMessage != null) {
                _playerState.value.currentTrack?.let { startTrackAt(it, _playerState.value.positionSec) }
            } else {
                ctrl.play()
            }
        }
    }

    fun retryCurrentTrack() {
        val st = _playerState.value
        val track = st.currentTrack ?: return
        startTrackAt(track, st.positionSec)
    }

    fun seekToSec(sec: Int) {
        val safe = sec.coerceAtLeast(0)
        mediaController?.seekTo(safe * 1000L)
        _playerState.update { it.copy(positionSec = safe) }
    }

    fun seekByDeltaSec(delta: Int) {
        val st = _playerState.value
        val maxDur = if (st.durationSec > 0) st.durationSec else Int.MAX_VALUE
        seekToSec((st.positionSec + delta).coerceIn(0, maxDur))
    }

    fun skipNext(wrapAround: Boolean = true) {
        val st = _playerState.value
        if (st.queue.isEmpty()) return
        val ctrl = mediaController
        if (ctrl != null && ctrl.mediaItemCount == st.queue.size && ctrl.hasNextMediaItem()) {
            ctrl.seekToNextMediaItem()
            return
        }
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
        if (ctrl != null && ctrl.mediaItemCount == st.queue.size && ctrl.hasPreviousMediaItem()) {
            ctrl.seekToPreviousMediaItem()
            return
        }
        val prevIdx = if (st.currentIndex - 1 >= 0) st.currentIndex - 1 else st.queue.lastIndex
        selectQueueIndex(prevIdx)
    }

    fun selectQueueIndex(index: Int) {
        val st = _playerState.value
        val target = st.queue.getOrNull(index) ?: return
        persistCurrentPositionNow()
        val isOffline = downloadManager.getVerifiedLocalFile(target.id) != null
        _playerState.update {
            it.copy(
                currentIndex = index,
                isOfflineSource = isOffline,
                positionSec = 0,
                durationSec = target.durationSec,
                errorMessage = null
            )
        }
        val ctrl = mediaController
        if (ctrl != null && ctrl.mediaItemCount == st.queue.size && index in 0 until ctrl.mediaItemCount) {
            ctrl.seekTo(index, 0L)
            ctrl.prepare()
            ctrl.play()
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
        if (ctrl != null && index in 0 until ctrl.mediaItemCount) {
            ctrl.removeMediaItem(index)
        }
        if (index == st.currentIndex) {
            val nextIdx = index.coerceAtMost(nextQueue.lastIndex)
            _playerState.update { it.copy(queue = nextQueue, currentIndex = nextIdx) }
            if (ctrl == null || ctrl.mediaItemCount != nextQueue.size) {
                startTrackAt(nextQueue[nextIdx], 0)
            }
        } else {
            val adjusted = if (index < st.currentIndex) st.currentIndex - 1 else st.currentIndex
            _playerState.update { it.copy(queue = nextQueue, currentIndex = adjusted) }
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        mediaController?.setPlaybackSpeed(speed)
        _playerState.update { it.copy(speed = speed) }
    }

    fun cycleRepeatMode() {
        _playerState.update {
            val next = when (it.repeatMode) {
                RepeatMode.OFF -> RepeatMode.ALL
                RepeatMode.ALL -> RepeatMode.ONE
                RepeatMode.ONE -> RepeatMode.OFF
            }
            mediaController?.repeatMode = toPlayerRepeatMode(next)
            it.copy(repeatMode = next)
        }
    }

    fun toggleShuffle() {
        _playerState.update {
            val next = !it.shuffle
            mediaController?.shuffleModeEnabled = next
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
                    mediaController?.pause()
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
        sleepTimerJob?.cancel()
        mediaController?.stop()
        mediaController?.clearMediaItems()
        _playerState.value = PlayerUiState(speed = settings.value.defaultSpeed)
    }

    private fun persistCurrentPositionNow() {
        val st = _playerState.value
        val track = st.currentTrack ?: return
        if (st.positionSec > 5) {
            val done = st.durationSec > 0 && st.positionSec >= st.durationSec - 10
            viewModelScope.launch {
                repo.savePlaybackProgress(track, st.positionSec, st.durationSec, completed = done)
                val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
                if (uid != null) {
                    cloudSync?.pushHistory(
                        uid,
                        PlaybackProgress(
                            audioId = track.id,
                            title = track.title,
                            teacherId = track.teacherId,
                            teacherName = track.teacherName,
                            categoryId = track.categoryId,
                            categoryName = track.categoryName,
                            audioUrl = track.audioUrl,
                            coverUrl = track.coverUrl,
                            format = track.format,
                            positionSec = st.positionSec,
                            durationSec = st.durationSec,
                            completed = done
                        )
                    )
                }
            }
        }
    }

    // ----- Favorites, Playlists, Downloads, Settings -----

    fun toggleFavoriteAudio(audio: DhammaAudio) {
        val isFav = favoriteAudioIds.value.contains(audio.id)
        viewModelScope.launch {
            repo.toggleFavoriteAudio(audio, isFav)
            val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
            if (uid != null) {
                val favId = "audio_${audio.id}"
                if (isFav) {
                    cloudSync?.deleteFavorite(uid, favId)
                } else {
                    cloudSync?.pushFavorite(
                        uid,
                        FavoriteItem(favId, "audio", audio.id, audio.title, audio.teacherName)
                    )
                }
            }
        }
    }

    fun toggleFavoriteTeacher(teacher: Teacher) {
        val isFav = favoriteTeacherIds.value.contains(teacher.id)
        viewModelScope.launch {
            repo.toggleFavoriteTeacher(teacher, isFav)
            val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
            if (uid != null) {
                val favId = "teacher_${teacher.id}"
                if (isFav) {
                    cloudSync?.deleteFavorite(uid, favId)
                } else {
                    cloudSync?.pushFavorite(
                        uid,
                        FavoriteItem(favId, "teacher", teacher.id, teacher.name, "${teacher.audioCount} ပုဒ်")
                    )
                }
            }
        }
    }

    fun createPlaylist(name: String, description: String, initialAudioId: String? = null) {
        viewModelScope.launch {
            val created = repo.createPlaylist(name, description, initialAudioId)
            val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
            if (uid != null && created != null) {
                cloudSync?.pushPlaylist(uid, created)
            }
            showSnackbar("Playlist အသစ် ဖန်တီးပြီးပါပြီ")
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            repo.deletePlaylist(playlistId)
            val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
            if (uid != null) cloudSync?.deletePlaylist(uid, playlistId)
        }
    }

    fun addAudioToPlaylist(playlistId: String, audioId: String) {
        viewModelScope.launch {
            repo.addAudioToPlaylist(playlistId, audioId)
            val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
            if (uid != null) {
                repo.getAllPlaylistsOnce().firstOrNull { it.id == playlistId }?.let { pl ->
                    cloudSync?.pushPlaylist(uid, pl)
                }
            }
            showSnackbar("Playlist ထဲသို့ ထည့်သွင်းပြီးပါပြီ")
        }
    }

    fun removeAudioFromPlaylist(playlistId: String, audioId: String) {
        viewModelScope.launch {
            repo.removeAudioFromPlaylist(playlistId, audioId)
            val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
            if (uid != null) {
                repo.getAllPlaylistsOnce().firstOrNull { it.id == playlistId }?.let { pl ->
                    cloudSync?.pushPlaylist(uid, pl)
                }
            }
        }
    }

    fun startDownload(audio: DhammaAudio) {
        val wifiOnly = settings.value.wifiOnlyDownload
        viewModelScope.launch {
            val verifiedFile = downloadManager.getVerifiedLocalFile(audio.id)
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
                    downloadedAt = System.currentTimeMillis()
                )
                repo.upsertDownload(completedRecord)
                val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
                if (uid != null) {
                    cloudSync?.pushDownloadMetadata(uid, completedRecord)
                }
                showSnackbar("Offline သိမ်းဆည်းပြီးသား ဖြစ်ပါသည်")
                return@launch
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
                    totalBytes = currentRec?.totalBytes ?: 0L,
                    downloadedAt = System.currentTimeMillis()
                )
            )
            downloadManager.enqueueSingle(audio.id, audio.audioUrl, wifiOnly = wifiOnly)
        }
    }

    fun batchDownload(audios: List<DhammaAudio>) {
        val existing = downloads.value.associateBy { it.audioId }
        val toQueue = audios.filter { a ->
            val rec = existing[a.id]
            rec == null || rec.status == "failed" || rec.status == "paused"
        }
        if (toQueue.isEmpty()) {
            showSnackbar("အားလုံး Download လုပ်ပြီးသား ဖြစ်ပါသည်")
            return
        }
        toQueue.forEach { startDownload(it) }
        showSnackbar("တရားတော် ${toQueue.size} ပုဒ်ကို Download စီတန်းလိုက်ပါပြီ")
    }

    fun pauseDownload(audioId: String) {
        downloadManager.pause(audioId)
        viewModelScope.launch {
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
        downloadManager.pauseAll()
        viewModelScope.launch { repo.pauseAllActiveDownloadsInDb() }
    }

    fun cancelDownload(audioId: String) {
        downloadManager.cancel(audioId)
        viewModelScope.launch { repo.deleteDownloadRecord(audioId) }
    }

    fun deleteDownload(audioId: String) {
        downloadManager.deleteOfflineFile(audioId)
        viewModelScope.launch {
            repo.deleteDownloadRecord(audioId)
            val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
            if (uid != null) {
                cloudSync?.deleteDownloadMetadata(uid, audioId)
            }
        }
    }

    fun deleteAllDownloads() {
        val currentIds = downloads.value.map { it.audioId }
        downloadManager.deleteAllOfflineFiles()
        viewModelScope.launch {
            repo.deleteAllDownloadRecords()
            val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
            if (uid != null) {
                currentIds.forEach { id -> cloudSync?.deleteDownloadMetadata(uid, id) }
            }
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
                format = record.format
            )
        )
    }

    fun clearSearchHistory() {
        viewModelScope.launch { repo.clearSearchHistory() }
    }

    fun clearCacheAndHistory() {
        viewModelScope.launch {
            repo.clearSearchHistory()
            getApplication<Application>().cacheDir.listFiles()?.forEach { it.deleteRecursively() }
            showSnackbar("ရှာဖွေမှုမှတ်တမ်းနှင့် ယာယီဖိုင်များကို ရှင်းလင်းပြီးပါပြီ")
        }
    }

    fun updateSettings(transform: (UserAppSettings) -> UserAppSettings) {
        val next = transform(settings.value).copy(updatedAt = System.currentTimeMillis())
        viewModelScope.launch {
            repo.saveSettings(next)
            mediaController?.setPlaybackSpeed(next.defaultSpeed)
            _playerState.update { it.copy(speed = next.defaultSpeed) }
            val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
            if (uid != null) {
                cloudSync?.pushSettings(uid, next)
            }
        }
    }

    fun getAvailableStorageBytes(): Long = downloadManager.getAvailableBytes()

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
        backgroundExpansionJob?.cancel()
        detachCloudListeners()
        authStateListener?.let { l ->
            runCatching { Firebase.auth.removeAuthStateListener(l) }
        }
        connectivityCallback?.let { cb ->
            try {
                getApplication<Application>()
                    .getSystemService(ConnectivityManager::class.java)
                    ?.unregisterNetworkCallback(cb)
            } catch (_: Exception) {
            }
        }
        mediaController?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        super.onCleared()
    }
}
