package com.dhammaaudiopro

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Looper
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dhammaaudiopro.data.local.DhammaAudioEntity
import com.dhammaaudiopro.data.local.DhammaDatabase
import com.dhammaaudiopro.data.local.SayadawEntity
import com.dhammaaudiopro.data.model.AppTab
import com.dhammaaudiopro.data.model.DhammaCatalogConstants
import com.dhammaaudiopro.data.model.DhammaDisplayFormatter
import com.dhammaaudiopro.data.model.LibraryStats
import com.dhammaaudiopro.data.model.SayadawSortOption
import com.dhammaaudiopro.data.model.Teacher
import com.dhammaaudiopro.data.model.UserAppSettings
import com.dhammaaudiopro.data.repository.DhammaRepository
import com.dhammaaudiopro.service.DhammaPlaybackService
import com.dhammaaudiopro.ui.components.DhammaSplashOverlay
import com.dhammaaudiopro.ui.screens.SettingsScreen
import com.dhammaaudiopro.ui.screens.TeachersScreen
import com.dhammaaudiopro.ui.screens.parittaSectionItems
import com.dhammaaudiopro.ui.theme.CoolWhiteBg
import com.dhammaaudiopro.ui.theme.DhammaAudioTheme
import com.dhammaaudiopro.viewmodel.DhammaViewModel
import com.dhammaaudiopro.viewmodel.TeacherDetailUiState
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.android.controller.ServiceController
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DhammaDisplayLightModeAdminTest {

    private lateinit var context: Context
    private lateinit var db: DhammaDatabase
    private lateinit var repo: DhammaRepository
    private var svcController: ServiceController<DhammaPlaybackService>? = null

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, DhammaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = DhammaRepository(db)

        val controller = Robolectric.buildService(DhammaPlaybackService::class.java).create()
        val svc = controller.get()
        val svcComponent = ComponentName(context, DhammaPlaybackService::class.java)
        Shadows.shadowOf(context as DhammaApplication).setComponentNameAndServiceForBindService(
            svcComponent,
            svc.onBind(Intent("androidx.media3.session.MediaSessionService").setPackage(context.packageName))
        )
        svcController = controller
    }

    @After
    fun teardown() {
        DhammaViewModel.skipAutoSyncForTesting = false
        svcController?.destroy()
        db.close()
    }

    private fun collectSemanticsNodes(root: SemanticsNode): List<SemanticsNode> {
        val result = mutableListOf(root)
        root.children.forEach { child -> result.addAll(collectSemanticsNodes(child)) }
        return result
    }

    private fun findRootSemantics(view: ViewGroup): SemanticsNode? {
        for (i in 0 until view.childCount) {
            val child = view.getChildAt(i)
            if (child is RootForTest) {
                return child.semanticsOwner.unmergedRootSemanticsNode
            }
            if (child is ViewGroup) {
                val nested = findRootSemantics(child)
                if (nested != null) return nested
            }
        }
        return null
    }

    @Test
    @Config(qualifiers = "night")
    fun lightModeOnly_enforcedUnderSystemNightModeAndLegacyDarkDbSetting() = runBlocking {
        val nightMask = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        assertEquals(Configuration.UI_MODE_NIGHT_YES, nightMask)

        // Seed Room app_settings with legacy darkTheme = true (simulating user upgrade)
        val appDb = DhammaDatabase.getInstance(context)
        DhammaRepository(appDb).saveSettings(UserAppSettings(darkTheme = true, updatedAt = 123L))

        DhammaViewModel.skipAutoSyncForTesting = true
        val vm = DhammaViewModel(context as DhammaApplication)
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(100, TimeUnit.MILLISECONDS)

        // ViewModel settings stream must force darkTheme = false even if legacy DB row is true
        assertFalse(vm.settings.first().darkTheme)

        // Attempting updateSettings with darkTheme = true must still persist/emit false
        vm.updateSettings { it.copy(darkTheme = true, audioQuality = "standard") }
        val updated = withTimeout(5_000L) {
            var current = vm.settings.first()
            while (current.audioQuality != "standard") {
                Shadows.shadowOf(Looper.getMainLooper()).idleFor(50, TimeUnit.MILLISECONDS)
                yield()
                current = vm.settings.first()
            }
            current
        }
        assertFalse(updated.darkTheme)
        assertEquals("standard", updated.audioQuality)

        // DhammaAudioTheme must resolve CoolWhiteBg (Light Mode) even if darkTheme = true is passed
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        try {
            val activity = controller.get()
            var resolvedBgLuminance = 0f
            var resolvedBgColor = androidx.compose.ui.graphics.Color.Black
            val composeView = ComposeView(activity).apply {
                setContent {
                    DhammaAudioTheme(darkTheme = true) {
                        resolvedBgColor = MaterialTheme.colorScheme.background
                        resolvedBgLuminance = resolvedBgColor.luminance()
                    }
                }
            }
            activity.setContentView(composeView)
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(50, TimeUnit.MILLISECONDS)

            assertEquals(CoolWhiteBg, resolvedBgColor)
            assertTrue("Expected Light Mode luminance > 0.5f, got $resolvedBgLuminance", resolvedBgLuminance > 0.5f)
        } finally {
            controller.pause().stop().destroy()
        }
    }

    @Test
    fun settingsScreen_containsNoDarkModeSwitchAndNoAdminUnlockTrigger() {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        try {
            val activity = controller.get()
            val composeView = ComposeView(activity).apply {
                setContent {
                    DhammaAudioTheme {
                        SettingsScreen(
                            settings = UserAppSettings(darkTheme = false),
                            stats = LibraryStats(totalAudios = 100, totalSayadaws = 10),
                            categoryCount = 5,
                            downloadCount = 2,
                            downloadedBytes = 1024L,
                            searchHistoryCount = 3,
                            bottomPaddingDp = 80,
                            onUpdateSettings = {},
                            onToggleNotifications = {},
                            onClearCache = {},
                            onShareApp = {},
                            onContactDeveloper = {},
                            onCopySupportEmail = {},
                            onOpenSupportEmail = { _, _ -> },
                            onManageOfflineStorage = {}
                        )
                    }
                }
            }
            activity.setContentView(composeView)
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(100, TimeUnit.MILLISECONDS)

            val root = findRootSemantics(composeView)
            checkNotNull(root) { "Expected SemanticsNode root from SettingsScreen ComposeView" }
            val nodes = collectSemanticsNodes(root)
            val tags = nodes.mapNotNull { it.config.getOrNull(SemanticsProperties.TestTag) }
            val allText = nodes.flatMap { node ->
                node.config.getOrNull(SemanticsProperties.Text)?.map { it.text }.orEmpty()
            }.joinToString("\n")

            assertFalse("Dark mode toggle tag must be removed", tags.contains("settings_dark_switch"))
            assertFalse("Admin version unlock tag must be removed", tags.contains("about_version_admin_unlock"))
            assertFalse("Dark mode label must be removed", allText.contains("Dark Mode", ignoreCase = true))
            assertFalse("Dark mode Myanmar label must be removed", allText.contains("ညဘက်မြင်ကွင်း"))
            assertFalse("Admin text must not appear in Settings UI", allText.contains("Admin", ignoreCase = true))
            assertTrue("Notification setting remains intact", tags.contains("settings_notification_switch"))
        } finally {
            controller.pause().stop().destroy()
        }
    }

    @Test
    fun displayFormatter_cleansFilenamesResolvesVerifiedSayadawsWithoutFabrication() {
        assertEquals(
            "ဆရာတော်ကြီး ဦးသီလာနန္ဒာဘိဝံသ",
            DhammaDisplayFormatter.formatSayadawName("Venerable Sayadaw Dr. Silananda")
        )
        assertEquals(
            "သီတဂူဆရာတော် ဒေါက်တာအရှင်ဉာဏိဿရ",
            DhammaDisplayFormatter.formatSayadawName("Sayadaw Dr. Nyanissara", "sitagu")
        )
        assertEquals(
            "ဝတ်ရွတ်စဉ်တရားတော်များ",
            DhammaDisplayFormatter.formatSayadawName("Chanting")
        )
        // Strips redundant English parenthetical from Myanmar Sayadaw & talk titles
        assertEquals(
            "သီတဂူဆရာတော်",
            DhammaDisplayFormatter.formatSayadawName("သီတဂူဆရာတော် (Sitagu Sayadaw)")
        )
        assertEquals(
            "တုဝဋ္ဋကသုတ်",
            DhammaDisplayFormatter.formatAudioTitle("တုဝဋ္ဋကသုတ် (Tuvattaka Sutta)")
        )
        // Unknown / unverified names remain clean without inventing Myanmar names
        assertEquals(
            "Ven. Bodhi",
            DhammaDisplayFormatter.formatSayadawName("Ven. Bodhi")
        )
        // Existing Myanmar Sayadaw names are preserved cleanly
        assertEquals(
            "ပါမောက္ခချုပ်ဆရာတော် ဒေါက်တာဘဒ္ဒန္တနန္ဒမာလာဘိဝံသ",
            DhammaDisplayFormatter.formatSayadawName("ပါမောက္ခချုပ်ဆရာတော် ဒေါက်တာဘဒ္ဒန္တနန္ဒမာလာဘိဝံသ")
        )

        // Audio titles: English-only section must NOT be prepended; Myanmar section is prepended
        assertEquals("Introduction", DhammaDisplayFormatter.formatAudioTitle("01d Introduction.mp3"))
        assertEquals(
            "Introduction",
            DhammaDisplayFormatter.formatAudioTitle("01d Introduction.mp3", section = "Abhidhamma")
        )
        assertEquals(
            "အဘိဓမ္မာတရားတော် — Introduction",
            DhammaDisplayFormatter.formatAudioTitle("01d Introduction.mp3", section = "အဘိဓမ္မာတရားတော်")
        )
        assertEquals("Lecture 4-1", DhammaDisplayFormatter.formatAudioTitle("07) Lecture 4-1"))
        // Preserve Myanmar suttas & date-containing titles cleanly
        assertEquals(
            "၂၁-၉-၂၀၁၃ မဟာသတိပဋ္ဌာနသုတ် အပိုင်း (၁၀)",
            DhammaDisplayFormatter.formatAudioTitle("၂၁-၉-၂၀၁၃ မဟာသတိပဋ္ဌာနသုတ် အပိုင်း (၁၀)")
        )
        // Raw website URLs must never appear verbatim in visible titles or sections
        val rawUrlTitle = "http://dhammadownload.com/Audio-Library/MayDaWaTi-SayadawGyi-Banddanta-Yaewata/02-Bhaddanta-Yaewata-MahaThamayaThoat-PaHtaWeZayaMandan-PaRiMateTaZarHtaThoat"
        val cleanedUrlTitle = DhammaDisplayFormatter.formatAudioTitle(rawUrlTitle)
        assertFalse(cleanedUrlTitle.contains("http", ignoreCase = true))
        assertFalse(cleanedUrlTitle.contains("dhammadownload", ignoreCase = true))
        assertEquals(
            "Bhaddanta Yaewata MahaThamayaThoat PaHtaWeZayaMandan PaRiMateTaZarHtaThoat",
            cleanedUrlTitle
        )
        assertEquals(null, DhammaDisplayFormatter.formatSectionName("https://dhammadownload.com/Audio-Library/foo"))
    }

    @Test
    fun repository_formatsDisplayNamesWhilePreservingUrlsAndNaturalSorting() = runBlocking {
        val dao = db.catalogDao()
        dao.insertSayadawsIgnore(
            listOf(
                SayadawEntity(
                    id = "s-silananda",
                    name = "Venerable Sayadaw Dr. Silananda",
                    englishSlug = "silananda",
                    featured = true,
                    indexed = true,
                    totalAudioCount = 3
                )
            )
        )
        dao.insertAudiosIgnoreDuplicates(
            listOf(
                DhammaAudioEntity(
                    id = "sil-intro",
                    canonicalUrl = "dhammadownload.com/mp3/silananda/01d_intro.mp3",
                    title = "01d Introduction.mp3",
                    sayadawId = "s-silananda",
                    sayadawName = "Venerable Sayadaw Dr. Silananda",
                    section = "Abhidhamma Series",
                    audioUrl = "https://www.dhammadownload.com/MP3/Silananda/01d%20Introduction.mp3",
                    categoryId = "cat-abhidhamma",
                    categoryName = "အဘိဓမ္မာတရား",
                    publishedDate = 5000L,
                    searchBlob = "01d introduction silananda abhidhamma"
                ),
                DhammaAudioEntity(
                    id = "sil-p10",
                    canonicalUrl = "dhammadownload.com/mp3/silananda/lecture_p10.mp3",
                    title = "Abhidhamma Discourse Part 10",
                    sayadawId = "s-silananda",
                    sayadawName = "Venerable Sayadaw Dr. Silananda",
                    section = "Abhidhamma Series",
                    audioUrl = "https://www.dhammadownload.com/MP3/Silananda/Lecture%20Part%2010.mp3",
                    categoryId = "cat-abhidhamma",
                    categoryName = "အဘိဓမ္မာတရား",
                    publishedDate = 4000L,
                    searchBlob = "abhidhamma discourse part 10"
                ),
                DhammaAudioEntity(
                    id = "sil-p2",
                    canonicalUrl = "dhammadownload.com/mp3/silananda/lecture_p2.mp3",
                    title = "Abhidhamma Discourse Part 2",
                    sayadawId = "s-silananda",
                    sayadawName = "Venerable Sayadaw Dr. Silananda",
                    section = "Abhidhamma Series",
                    audioUrl = "https://www.dhammadownload.com/MP3/Silananda/Lecture%20Part%202.mp3",
                    categoryId = "cat-abhidhamma",
                    categoryName = "အဘိဓမ္မာတရား",
                    publishedDate = 2000L,
                    searchBlob = "abhidhamma discourse part 2"
                ),
                DhammaAudioEntity(
                    id = "sil-lec",
                    canonicalUrl = "dhammadownload.com/mp3/silananda/07_lecture_4_1.mp3",
                    title = "07) Lecture 4-1",
                    sayadawId = "s-silananda",
                    sayadawName = "Venerable Sayadaw Dr. Silananda",
                    section = "Abhidhamma Series",
                    audioUrl = "https://www.dhammadownload.com/MP3/Silananda/07)%20Lecture%204-1.mp3",
                    categoryId = "cat-abhidhamma",
                    categoryName = "အဘိဓမ္မာတရား",
                    publishedDate = 1000L,
                    searchBlob = "07 lecture 4-1 silananda abhidhamma"
                )
            )
        )

        val teacherAudios = repo.getAudiosForSayadaw("s-silananda")
        assertEquals(listOf("sil-intro", "sil-p2", "sil-p10", "sil-lec"), teacherAudios.map { it.id })
        assertEquals("Introduction", teacherAudios[0].title)
        assertEquals("Lecture 4-1", teacherAudios[3].title)
        assertEquals("ဆရာတော်ကြီး ဦးသီလာနန္ဒာဘိဝံသ", teacherAudios[0].teacherName)
        // Original audioUrl must remain 100% untouched
        assertEquals(
            "https://www.dhammadownload.com/MP3/Silananda/01d%20Introduction.mp3",
            teacherAudios[0].audioUrl
        )
        assertEquals(
            "https://www.dhammadownload.com/MP3/Silananda/07)%20Lecture%204-1.mp3",
            teacherAudios[3].audioUrl
        )

        // Searching by formatted Myanmar Sayadaw name must still match
        val (mySearchHits, total) = repo.queryAudios("all", "ဦးသီလာနန္ဒ", "latest", 20, 0)
        assertEquals(4, total)
        assertEquals("ဆရာတော်ကြီး ဦးသီလာနန္ဒာဘိဝံသ", mySearchHits.first().teacherName)
    }

    @Test
    fun repository_excludesEnglishCatalogSourcesAndUiOmitsEnglishSubtitles() = runBlocking {
        val dao = db.catalogDao()
        dao.insertSayadawsIgnore(
            listOf(
                SayadawEntity(
                    id = "s-mm",
                    name = "မဟာစည်ဆရာတော်ဘုရားကြီး",
                    englishSlug = "Mahasi Sayadaw",
                    sourceId = "dhammadownload-mm",
                    language = "my",
                    indexed = true,
                    featured = true,
                    totalAudioCount = 1
                ),
                SayadawEntity(
                    id = "s-en-only",
                    name = "Ven. English Archive Monk",
                    englishSlug = "Ven English Archive Monk",
                    sourceId = "dhammadownload-en",
                    language = "en",
                    indexed = true,
                    featured = true,
                    totalAudioCount = 5
                )
            )
        )
        dao.insertAudiosIgnoreDuplicates(
            listOf(
                DhammaAudioEntity(
                    id = "mm-1",
                    canonicalUrl = "dhammadownload.com/mm/vipassana.mp3",
                    title = "ဝိပဿနာတရားတော်",
                    sayadawId = "s-mm",
                    sayadawName = "မဟာစည်ဆရာတော်ဘုရားကြီး",
                    audioUrl = "https://www.dhammadownload.com/MP3/Mahasi/vipassana.mp3",
                    categoryId = "cat-vipassana",
                    categoryName = "ဝိပဿနာတရား",
                    sourceId = "dhammadownload-mm",
                    publishedDate = 2000L
                ),
                DhammaAudioEntity(
                    id = "en-1",
                    canonicalUrl = "dhammadownload.com/en/english-talk.mp3",
                    title = "English Dhamma Discourse",
                    sayadawId = "s-en-only",
                    sayadawName = "Ven. English Archive Monk",
                    audioUrl = "https://www.dhammadownload.com/MP3/English/talk.mp3",
                    categoryId = "cat-discourse",
                    categoryName = "တရားပွဲအသံဖိုင်များ",
                    sourceId = "dhammadownload-en",
                    publishedDate = 3000L
                )
            )
        )

        val allTeachers = repo.allSayadawsFlow.first()
        assertEquals(listOf("s-mm"), allTeachers.map { it.id })
        val featured = repo.featuredSayadawsFlow.first()
        assertEquals(listOf("s-mm"), featured.map { it.id })
        val latest = repo.latestAudiosFlow.first()
        assertEquals(listOf("mm-1"), latest.map { it.id })
        val (queried, totalCount) = repo.queryAudios("all", "", "latest", 20, 0)
        assertEquals(1, totalCount)
        assertEquals(listOf("mm-1"), queried.map { it.id })

        // Verify TeachersScreen detail and ParittaReaderSheet do not display English slugs / Romanized Pali titles
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        try {
            val activity = controller.get()
            val teacherObj = Teacher(
                id = "s-mm",
                name = "မဟာစည်ဆရာတော်ဘုရားကြီး",
                englishSlug = "Mahasi Sayadaw",
                audioCount = 1,
                lastSyncedAt = 1_700_000_000_000L
            )
            val teachersCompose = ComposeView(activity).apply {
                setContent {
                    DhammaAudioTheme {
                        TeachersScreen(
                            allSayadaws = listOf(teacherObj),
                            categories = DhammaCatalogConstants.CANONICAL_CATEGORIES,
                            dirQuery = "",
                            dirSort = SayadawSortOption.POPULAR,
                            detailState = TeacherDetailUiState(teacher = teacherObj),
                            favoriteTeacherIds = emptySet(),
                            favoriteAudioIds = emptySet(),
                            downloadsById = emptyMap(),
                            playlists = emptyList(),
                            currentAudioId = null,
                            isPlaying = false,
                            isSyncing = false,
                            bottomPaddingDp = 80,
                            onDirQueryChange = {},
                            onDirSortChange = {},
                            onSelectTeacher = {},
                            onCloseDetail = {},
                            onRefreshDetail = {},
                            onDetailQueryChange = {},
                            onDetailCategoryChange = {},
                            onToggleFavoriteTeacher = {},
                            onToggleFavoriteAudio = {},
                            onPlayAudio = { _, _ -> },
                            onDownload = {},
                            onCancelDownload = {},
                            onBatchDownload = {},
                            onShareTeacher = {},
                            onAddToPlaylist = { _, _ -> },
                            onCreatePlaylistWithAudio = { _, _ -> }
                        )
                    }
                }
            }
            activity.setContentView(teachersCompose)
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(100, TimeUnit.MILLISECONDS)

            val teacherNodes = collectSemanticsNodes(checkNotNull(findRootSemantics(teachersCompose)))
            val teacherText = teacherNodes.flatMap {
                it.config.getOrNull(SemanticsProperties.Text)?.map { t -> t.text }.orEmpty()
            }.joinToString("\n")
            assertTrue(teacherText.contains("မဟာစည်ဆရာတော်ဘုရားကြီး"))
            assertFalse("englishSlug must not render in Teachers UI", teacherText.contains("Mahasi Sayadaw"))

            val mangala = DhammaCatalogConstants.PARITTA_11_SUTTAS.first()
            val parittaCompose = ComposeView(activity).apply {
                setContent {
                    DhammaAudioTheme {
                        LazyColumn {
                            parittaSectionItems(
                                fullSetAudios = emptyList(),
                                bySutta = emptyMap(),
                                loading = false,
                                openTextId = mangala.id,
                                expandedAudioId = null,
                                onToggleOpenText = {},
                                onToggleExpandedAudio = {},
                                currentAudioId = null,
                                isPlaying = false,
                                favoriteAudioIds = emptySet(),
                                downloadsById = emptyMap(),
                                onPlayAudio = { _, _ -> },
                                onToggleFavorite = {},
                                onDownload = {},
                                onCancelDownload = {},
                                onAddToPlaylist = {}
                            )
                        }
                    }
                }
            }
            activity.setContentView(parittaCompose)
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(100, TimeUnit.MILLISECONDS)

            val parittaNodes = collectSemanticsNodes(checkNotNull(findRootSemantics(parittaCompose)))
            val parittaText = parittaNodes.flatMap {
                it.config.getOrNull(SemanticsProperties.Text)?.map { t -> t.text }.orEmpty()
            }.joinToString("\n")
            assertTrue(parittaText.contains(mangala.name))
            assertFalse("Romanized paliName must not render in Paritta UI", parittaText.contains(mangala.paliName))
        } finally {
            controller.pause().stop().destroy()
        }
    }

    @Test
    fun mainActivity_normalLaunchKeepsAdminClosed_whileAuthorizedPrivateIntentOpensAuthGate() {
        DhammaViewModel.skipAutoSyncForTesting = true

        // 1. Standard launcher launch does NOT open Admin
        val mainController = Robolectric.buildActivity(MainActivity::class.java, Intent(Intent.ACTION_MAIN)).setup()
        try {
            val act = mainController.get()
            val vm = androidx.lifecycle.ViewModelProvider(act)[DhammaViewModel::class.java]
            assertFalse(vm.adminState.value.isOpen)

            // 2. Unauthorized/missing extra action does NOT open Admin
            mainController.newIntent(Intent(MainActivity.ACTION_OPEN_ADMIN_PORTAL))
            assertFalse(vm.adminState.value.isOpen)

            // 3. Explicit authorized admin launch opens AdminAuthGate (separate from user UI)
            val adminIntent = Intent(context, MainActivity::class.java).apply {
                action = MainActivity.ACTION_OPEN_ADMIN_PORTAL
                putExtra(MainActivity.EXTRA_AUTHORIZED_ADMIN, true)
            }
            mainController.newIntent(adminIntent)
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(100, TimeUnit.MILLISECONDS)
            assertTrue(vm.adminState.value.isOpen)
            // Must require authentication (no bypassed active session)
            assertTrue(vm.adminState.value.session == null)
        } finally {
            mainController.pause().stop().destroy()
        }
    }

    @Test
    fun splashScreen_usesAppIconAndAutoFinishes_whileLauncherIconUnchanged() {
        val pkg = context.packageName
        val res = context.resources
        assertTrue(res.getIdentifier("dhamma_launcher_logo", "drawable", pkg) != 0)
        assertTrue(res.getIdentifier("ic_launcher_foreground", "drawable", pkg) != 0)
        assertTrue(res.getIdentifier("ic_launcher_background", "drawable", pkg) != 0)

        var finishedCount = 0
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        try {
            val activity = controller.get()
            val splashCompose = ComposeView(activity).apply {
                setContent {
                    DhammaAudioTheme {
                        DhammaSplashOverlay(
                            visible = true,
                            onFinished = { finishedCount++ }
                        )
                    }
                }
            }
            activity.setContentView(splashCompose)
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(100, TimeUnit.MILLISECONDS)

            val root = checkNotNull(findRootSemantics(splashCompose))
            val nodes = collectSemanticsNodes(root)
            val tags = nodes.mapNotNull { it.config.getOrNull(SemanticsProperties.TestTag) }
            val texts = nodes.flatMap {
                it.config.getOrNull(SemanticsProperties.Text)?.map { t -> t.text }.orEmpty()
            }
            assertTrue(tags.contains("dhamma_splash_overlay"))
            assertTrue(tags.contains("dhamma_splash_title"))
            assertTrue(texts.contains("DHAMMA AUDIO"))

            // Auto-finishes smoothly without delaying startup
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(1500, TimeUnit.MILLISECONDS)
            assertTrue("Splash should auto-dismiss quickly", finishedCount >= 1)
        } finally {
            controller.pause().stop().destroy()
        }
    }

    @Test
    fun glassBottomNavBar_rendersAllFiveTabsEvenlyWithHomeFirst() {
        DhammaViewModel.skipAutoSyncForTesting = true
        val mainController = Robolectric.buildActivity(MainActivity::class.java, Intent(Intent.ACTION_MAIN)).setup()
        try {
            val act = mainController.get()
            val vm = androidx.lifecycle.ViewModelProvider(act)[DhammaViewModel::class.java]
            // Advance past splash auto-dismiss
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(1500, TimeUnit.MILLISECONDS)

            val contentView = act.window.decorView.findViewById<ViewGroup>(android.R.id.content)
            val root = checkNotNull(findRootSemantics(contentView))
            val nodes = collectSemanticsNodes(root)
            val tags = nodes.mapNotNull { it.config.getOrNull(SemanticsProperties.TestTag) }

            assertTrue(tags.contains("floating_bottom_nav"))
            assertTrue(tags.contains("nav_tab_home"))
            assertTrue(tags.contains("nav_tab_dhamma"))
            assertTrue(tags.contains("nav_tab_teachers"))
            assertTrue(tags.contains("nav_tab_saved"))
            assertTrue(tags.contains("nav_tab_settings"))

            val homeNode = nodes.first { it.config.getOrNull(SemanticsProperties.TestTag) == "nav_tab_home" }
            val dhammaTabNode = nodes.first { it.config.getOrNull(SemanticsProperties.TestTag) == "nav_tab_dhamma" }
            val settingsNode = nodes.first { it.config.getOrNull(SemanticsProperties.TestTag) == "nav_tab_settings" }
            assertTrue("Home tab stays in original leftmost slot", homeNode.boundsInRoot.left < dhammaTabNode.boundsInRoot.left)
            assertTrue("Settings tab stays rightmost", dhammaTabNode.boundsInRoot.left < settingsNode.boundsInRoot.left)
            assertEquals("Tabs align on same vertical baseline", homeNode.boundsInRoot.top, dhammaTabNode.boundsInRoot.top, 2f)

            dhammaTabNode.config.getOrNull(SemanticsActions.OnClick)?.action?.invoke()
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(100, TimeUnit.MILLISECONDS)
            assertEquals(AppTab.DHAMMA, vm.activeTab.value)
        } finally {
            mainController.pause().stop().destroy()
        }
    }
}
