package com.dhammaaudiopro.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.LruCache
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dhammaaudiopro.data.model.DhammaAudio
import com.dhammaaudiopro.data.model.DhammaBookmark
import com.dhammaaudiopro.data.model.DhammaDisplayFormatter
import com.dhammaaudiopro.data.model.DownloadRecord
import com.dhammaaudiopro.data.remote.DhammaDownloadScraper
import com.dhammaaudiopro.data.remote.DhammaWebsiteApi
import com.dhammaaudiopro.ui.theme.CardCoolWhite
import com.dhammaaudiopro.ui.theme.DeepTealPrimary
import com.dhammaaudiopro.ui.theme.EmeraldDone
import com.dhammaaudiopro.ui.theme.HairlineTeal
import com.dhammaaudiopro.ui.theme.InkCharcoal
import com.dhammaaudiopro.ui.theme.LightGoldAccent
import com.dhammaaudiopro.ui.theme.MistSurface
import com.dhammaaudiopro.ui.theme.MistSurfaceLow
import com.dhammaaudiopro.ui.theme.SlateSecondary
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private sealed interface PdfLoadState {
    data class Loading(val progressPct: Int, val label: String) : PdfLoadState
    data class Ready(
        val renderer: PdfRenderer,
        val pfd: ParcelFileDescriptor,
        val totalPages: Int,
        val isOffline: Boolean
    ) : PdfLoadState
    data class Error(val message: String) : PdfLoadState
}

private data class PdfSearchHit(
    val page1Based: Int,
    val snippet: String
)

@Composable
fun PdfReaderOverlay(
    item: DhammaAudio,
    initialPage: Int,
    offlineFilePath: String?,
    downloadRecord: DownloadRecord?,
    isFavorite: Boolean,
    initialContinuousMode: Boolean = true,
    bookmarks: List<DhammaBookmark> = emptyList(),
    onPageProgress: (page1Based: Int, totalPages: Int) -> Unit,
    onToggleContinuousMode: (Boolean) -> Unit = {},
    onAddBookmark: (pageNumber: Int, note: String) -> Unit = { _, _ -> },
    onDeleteBookmark: (String) -> Unit = {},
    onToggleFavorite: () -> Unit,
    onStartDownload: () -> Unit,
    onPauseDownload: () -> Unit = {},
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val latestSaveProgress by rememberUpdatedState(onPageProgress)
    val latestOnClose by rememberUpdatedState(onClose)

    var retryNonce by remember(item.id) { mutableIntStateOf(0) }
    var loadState by remember(item.id, offlineFilePath, retryNonce) {
        mutableStateOf<PdfLoadState>(PdfLoadState.Loading(0, "တရားစာပေ ပြင်ဆင်နေပါသည်..."))
    }
    var currentPage1Based by remember(item.id) { mutableIntStateOf(initialPage.coerceAtLeast(1)) }
    var zoomScale by remember(item.id) { mutableFloatStateOf(1f) }
    var isContinuousMode by remember(item.id) { mutableStateOf(initialContinuousMode) }

    var showJumpDialog by remember(item.id) { mutableStateOf(false) }
    var showBookmarksDialog by remember(item.id) { mutableStateOf(false) }
    var showSearchDialog by remember(item.id) { mutableStateOf(false) }
    var bookmarkNoteInput by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var searchInProgress by remember { mutableStateOf(false) }
    var searchStatusNote by remember { mutableStateOf("") }
    var searchHits by remember { mutableStateOf<List<PdfSearchHit>>(emptyList()) }

    val renderMutex = remember(item.id, offlineFilePath, retryNonce) { Mutex() }
    val maxCacheBytes = remember(context) {
        if (com.dhammaaudiopro.LowRamProfile.isLowRamDevice(context)) {
            20 * 1024 * 1024 // 20 MB on low-RAM devices
        } else {
            32 * 1024 * 1024 // 32 MB on mid/high-RAM devices (e.g. Redmi Note 12 Pro 5G)
        }
    }
    val bitmapCache = remember(item.id, offlineFilePath, retryNonce, maxCacheBytes) {
        object : LruCache<String, Bitmap>(maxCacheBytes) {
            override fun sizeOf(key: String, value: Bitmap): Int =
                value.allocationByteCount.coerceAtLeast(1)

            override fun entryRemoved(evicted: Boolean, key: String?, oldValue: Bitmap?, newValue: Bitmap?) {
                if (evicted && oldValue != null && !oldValue.isRecycled && oldValue !== newValue) {
                    oldValue.recycle()
                }
            }
        }
    }

    val listState = rememberLazyListState()
    val horizontalScrollState = rememberScrollState()

    // Open offline file or valid preview cache; only download over HTTPS when missing/corrupt
    LaunchedEffect(item.id, offlineFilePath, retryNonce) {
        loadState = PdfLoadState.Loading(0, "တရားစာပေ ဖွင့်နေပါသည်...")
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val safeId = item.id.replace(Regex("[^a-zA-Z0-9_-]"), "").ifBlank { "book" }
                val localOffline = offlineFilePath?.takeIf { it.isNotBlank() }?.let { File(it) }
                    ?.takeIf { it.exists() && it.length() >= 128L }

                val openValidated: (File, Boolean) -> PdfLoadState.Ready = { file, usingOffline ->
                    val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                    try {
                        val renderer = PdfRenderer(pfd)
                        if (renderer.pageCount <= 0) {
                            renderer.close()
                            pfd.close()
                            throw IOException("စာမျက်နှာ မတွေ့ရှိပါ")
                        }
                        PdfLoadState.Ready(
                            renderer = renderer,
                            pfd = pfd,
                            totalPages = renderer.pageCount,
                            isOffline = usingOffline
                        )
                    } catch (e: Exception) {
                        runCatching { pfd.close() }
                        throw e
                    }
                }

                if (localOffline != null) {
                    if (!hasValidPdfMagic(localOffline)) {
                        throw IOException("အော့ဖ်လိုင်း စာပေဖိုင် ပျက်စီးနေပါသည်")
                    }
                    openValidated(localOffline, true)
                } else {
                    val cacheDir = File(context.cacheDir, "dhamma_pdf_cache").apply { mkdirs() }
                    val cachedFile = File(cacheDir, "$safeId.pdf")
                    val reportProgress: (Int) -> Unit = { pct ->
                        scope.launch(Dispatchers.Main.immediate) {
                            if (loadState is PdfLoadState.Loading) {
                                loadState = PdfLoadState.Loading(
                                    progressPct = pct,
                                    label = if (pct > 0) "တရားစာပေ ရယူနေပါသည် ($pct%)" else "တရားစာပေ ချိတ်ဆက်နေပါသည်..."
                                )
                            }
                        }
                    }

                    // Reuse valid preview cache immediately without hitting the network
                    if (cachedFile.exists() && cachedFile.length() >= 128L && hasValidPdfMagic(cachedFile)) {
                        val cachedOpen = runCatching { openValidated(cachedFile, false) }
                        if (cachedOpen.isSuccess) {
                            runCatching { cachedFile.setLastModified(System.currentTimeMillis()) }
                            return@runCatching cachedOpen.getOrThrow()
                        } else {
                            // Auto-recover: delete ONLY the corrupted cache entry (never offline downloads)
                            cachedFile.delete()
                            File(cacheDir, "$safeId.pdf.part").delete()
                        }
                    } else if (cachedFile.exists()) {
                        cachedFile.delete()
                    }

                    trimPdfPreviewCache(cacheDir, maxBytes = PDF_PREVIEW_CACHE_MAX_BYTES, excludeName = cachedFile.name)
                    val remoteUrl = DhammaWebsiteApi.normalizeAudioStreamUrl(item.audioUrl)
                    downloadPdfToCacheWithResume(remoteUrl, cachedFile, reportProgress)
                    openValidated(cachedFile, false)
                }
            }
        }
        loadState = result.fold(
            onSuccess = { it },
            onFailure = { err ->
                PdfLoadState.Error(
                    err.message?.takeIf { it.isNotBlank() }
                        ?: "တရားစာပေ ဖွင့်၍ မရပါ — ကွန်ရက်စစ်ဆေးပြီး ပြန်ကြိုးစားပါ"
                )
            }
        )
    }

    // Release PdfRenderer, PFD, and recycled bitmaps when closed or reloaded
    DisposableEffect(loadState) {
        val ready = loadState as? PdfLoadState.Ready
        onDispose {
            val page = currentPage1Based
            val total = ready?.totalPages ?: item.pageCount
            if (total > 0) {
                latestSaveProgress(page.coerceIn(1, total), total)
            }
            bitmapCache.evictAll()
            if (ready != null) {
                runCatching { ready.renderer.close() }
                runCatching { ready.pfd.close() }
            }
        }
    }

    // Restore initial read page once Ready
    LaunchedEffect(loadState, isContinuousMode) {
        val ready = loadState as? PdfLoadState.Ready ?: return@LaunchedEffect
        val targetIndex = (currentPage1Based - 1).coerceIn(0, ready.totalPages - 1)
        currentPage1Based = targetIndex + 1
        if (isContinuousMode && targetIndex > 0) {
            listState.scrollToItem(targetIndex)
        }
        latestSaveProgress(targetIndex + 1, ready.totalPages)
    }

    // Track current visible page in Continuous Vertical mode
    LaunchedEffect(loadState, listState, isContinuousMode) {
        val ready = loadState as? PdfLoadState.Ready ?: return@LaunchedEffect
        if (!isContinuousMode) return@LaunchedEffect
        snapshotFlow { listState.firstVisibleItemIndex + 1 }
            .distinctUntilChanged()
            .collect { page1 ->
                val clamped = page1.coerceIn(1, ready.totalPages)
                currentPage1Based = clamped
                latestSaveProgress(clamped, ready.totalPages)
            }
    }

    BackHandler {
        val ready = loadState as? PdfLoadState.Ready
        if (ready != null) {
            latestSaveProgress(currentPage1Based.coerceIn(1, ready.totalPages), ready.totalPages)
        }
        latestOnClose()
    }

    val displayTitle = remember(item.title, item.section, item.categoryName) {
        DhammaDisplayFormatter.formatAudioTitle(item.title, item.section, item.categoryName)
    }
    val displayTeacher = remember(item.teacherName) {
        DhammaDisplayFormatter.formatSayadawName(item.teacherName)
    }

    fun jumpToPage(page1Based: Int) {
        val ready = loadState as? PdfLoadState.Ready ?: return
        val target = page1Based.coerceIn(1, ready.totalPages)
        currentPage1Based = target
        latestSaveProgress(target, ready.totalPages)
        if (isContinuousMode) {
            scope.launch { listState.scrollToItem(target - 1) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MistSurfaceLow)
            .testTag("pdf_reader_overlay")
    ) {
        // Light Sanctuary Top Reader Toolbar
        Surface(
            color = CardCoolWhite,
            shadowElevation = 2.dp
        ) {
            Column(modifier = Modifier.statusBarsPadding()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { latestOnClose() },
                        modifier = Modifier.testTag("pdf_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "ပြန်ထွက်မည်",
                            tint = InkCharcoal
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = InkCharcoal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = displayTeacher,
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = { showSearchDialog = true },
                        modifier = Modifier.testTag("pdf_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "စာသားရှာမည်",
                            tint = InkCharcoal
                        )
                    }

                    IconButton(
                        onClick = {
                            val next = !isContinuousMode
                            isContinuousMode = next
                            onToggleContinuousMode(next)
                        },
                        modifier = Modifier.testTag("pdf_layout_mode_button")
                    ) {
                        Icon(
                            imageVector = if (isContinuousMode) Icons.AutoMirrored.Rounded.MenuBook else Icons.Rounded.ViewAgenda,
                            contentDescription = if (isContinuousMode) "စာမျက်နှာတစ်ခုချင်းဖတ်မည်" else "ဆက်တိုက်ဆွဲဖတ်မည်",
                            tint = DeepTealPrimary
                        )
                    }

                    IconButton(
                        onClick = { showBookmarksDialog = true },
                        modifier = Modifier.testTag("pdf_bookmarks_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bookmarks,
                            contentDescription = "မှတ်သားချက်များ",
                            tint = if (bookmarks.isNotEmpty()) LightGoldAccent else InkCharcoal
                        )
                    }

                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.testTag("pdf_favorite_button")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "နှစ်သက်ရာ",
                            tint = if (isFavorite) LightGoldAccent else InkCharcoal
                        )
                    }

                    IconButton(
                        onClick = {
                            when (downloadRecord?.status) {
                                "downloading" -> onPauseDownload()
                                "completed" -> Unit
                                else -> onStartDownload()
                            }
                        },
                        modifier = Modifier.testTag("pdf_download_button")
                    ) {
                        val isSaved = !offlineFilePath.isNullOrBlank() || downloadRecord?.status == "completed"
                        val isDownloading = downloadRecord?.status == "downloading"
                        when {
                            isSaved -> Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "အော့ဖ်လိုင်း သိမ်းဆည်းပြီး",
                                tint = EmeraldDone
                            )
                            isDownloading -> Text(
                                text = "${downloadRecord?.progress ?: 0}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = DeepTealPrimary
                            )
                            else -> Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = "အော့ဖ်လိုင်း သိမ်းမည်",
                                tint = DeepTealPrimary
                            )
                        }
                    }
                }

                // Compact secondary toolbar: Zoom + Reading mode indicator
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isContinuousMode) "ဆက်တိုက်ဖတ်ရှုမှုပုံစံ" else "တစ်မျက်နှာချင်းဖတ်ရှုမှုပုံစံ",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateSecondary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { zoomScale = (zoomScale - 0.25f).coerceIn(1f, 3f) },
                            enabled = zoomScale > 1f,
                            modifier = Modifier.testTag("pdf_zoom_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ZoomOut,
                                contentDescription = "ချုံ့မည်",
                                tint = if (zoomScale > 1f) InkCharcoal else SlateSecondary.copy(alpha = 0.4f)
                            )
                        }
                        Text(
                            text = "${(zoomScale * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = DeepTealPrimary
                        )
                        IconButton(
                            onClick = { zoomScale = (zoomScale + 0.25f).coerceIn(1f, 3f) },
                            enabled = zoomScale < 3f,
                            modifier = Modifier.testTag("pdf_zoom_in_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ZoomIn,
                                contentDescription = "ချဲ့မည်",
                                tint = if (zoomScale < 3f) InkCharcoal else SlateSecondary.copy(alpha = 0.4f)
                            )
                        }
                    }
                }
                HorizontalDivider(color = HairlineTeal)
            }
        }

        // Main Reader Content
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (val st = loadState) {
                is PdfLoadState.Loading -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp)
                            .testTag("pdf_loading_state"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = DeepTealPrimary)
                        Text(
                            text = st.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkCharcoal
                        )
                        if (st.progressPct > 0) {
                            LinearProgressIndicator(
                                progress = { (st.progressPct / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier.width(220.dp),
                                color = DeepTealPrimary
                            )
                        }
                    }
                }

                is PdfLoadState.Error -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(28.dp)
                            .testTag("pdf_error_state"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = LightGoldAccent,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = st.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkCharcoal
                        )
                        Button(
                            onClick = { retryNonce += 1 },
                            colors = ButtonDefaults.buttonColors(containerColor = DeepTealPrimary),
                            modifier = Modifier.testTag("pdf_retry_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("ပြန်ကြိုးစားမည်")
                        }
                    }
                }

                is PdfLoadState.Ready -> {
                    val density = LocalDensity.current
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(st.totalPages) {
                                detectTransformGestures { _, _, zoom, _ ->
                                    if (zoom != 1f) {
                                        zoomScale = (zoomScale * zoom).coerceIn(1f, 3f)
                                    }
                                }
                            }
                    ) {
                        val baseWidthDp = (maxWidth - 24.dp).coerceAtLeast(220.dp)
                        val zoomedWidthDp = baseWidthDp * zoomScale
                        val targetWidthPx = with(density) { zoomedWidthDp.toPx().roundToInt() }
                            .coerceIn(480, 2200)
                        val scrollModifier = if (zoomScale > 1.02f) {
                            Modifier.horizontalScroll(horizontalScrollState)
                        } else {
                            Modifier
                        }

                        if (isContinuousMode) {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(scrollModifier)
                                    .testTag("pdf_pages_list"),
                                contentPadding = PaddingValues(
                                    start = 12.dp,
                                    end = 12.dp,
                                    top = 12.dp,
                                    bottom = 88.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                items(
                                    count = st.totalPages,
                                    key = { pageIdx -> pageIdx }
                                ) { pageIdx ->
                                    PdfPageCard(
                                        renderer = st.renderer,
                                        renderMutex = renderMutex,
                                        pageIndex = pageIdx,
                                        targetWidthPx = targetWidthPx,
                                        displayWidthDp = zoomedWidthDp,
                                        bitmapCache = bitmapCache
                                    )
                                }
                            }
                        } else {
                            val pagerState = rememberPagerState(
                                initialPage = (currentPage1Based - 1).coerceIn(0, st.totalPages - 1),
                                pageCount = { st.totalPages }
                            )
                            LaunchedEffect(currentPage1Based) {
                                val targetIdx = (currentPage1Based - 1).coerceIn(0, st.totalPages - 1)
                                if (pagerState.currentPage != targetIdx) {
                                    pagerState.scrollToPage(targetIdx)
                                }
                            }
                            LaunchedEffect(pagerState) {
                                snapshotFlow { pagerState.currentPage + 1 }
                                    .distinctUntilChanged()
                                    .collect { page1 ->
                                        val clamped = page1.coerceIn(1, st.totalPages)
                                        currentPage1Based = clamped
                                        latestSaveProgress(clamped, st.totalPages)
                                    }
                            }
                            HorizontalPager(
                                state = pagerState,
                                userScrollEnabled = zoomScale <= 1.05f,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("pdf_single_page_pager")
                            ) { pageIdx ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                        .then(scrollModifier)
                                        .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 88.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    PdfPageCard(
                                        renderer = st.renderer,
                                        renderMutex = renderMutex,
                                        pageIndex = pageIdx,
                                        targetWidthPx = targetWidthPx,
                                        displayWidthDp = zoomedWidthDp,
                                        bitmapCache = bitmapCache
                                    )
                                }
                            }
                        }
                    }

                    // Bottom floating Page Counter & Jump / Add Bookmark pill
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 14.dp)
                            .testTag("pdf_page_counter_pill"),
                        shape = RoundedCornerShape(999.dp),
                        color = InkCharcoal.copy(alpha = 0.90f),
                        shadowElevation = 6.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "စာမျက်နှာ $currentPage1Based / ${st.totalPages}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = CardCoolWhite,
                                modifier = Modifier
                                    .clickable { showJumpDialog = true }
                                    .padding(vertical = 8.dp, horizontal = 4.dp)
                            )
                            if (st.isOffline) {
                                Text(
                                    text = "အော့ဖ်လိုင်း",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF91ECE6)
                                )
                            }
                            IconButton(
                                onClick = { showBookmarksDialog = true },
                                modifier = Modifier.testTag("pdf_quick_bookmark_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.BookmarkAdd,
                                    contentDescription = "စာမျက်နှာ မှတ်သားမည်",
                                    tint = LightGoldAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val readyState = loadState as? PdfLoadState.Ready
    if (showJumpDialog && readyState != null) {
        var pageInput by remember(currentPage1Based) { mutableStateOf(currentPage1Based.toString()) }
        AlertDialog(
            onDismissRequest = { showJumpDialog = false },
            title = { Text("စာမျက်နှာသို့ သွားမည်") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "စုစုပေါင်း စာမျက်နှာ ၁ မှ ${readyState.totalPages} အတွင်း ရိုက်ထည့်ပါ",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateSecondary
                    )
                    OutlinedTextField(
                        value = pageInput,
                        onValueChange = { raw -> pageInput = raw.filter { it.isDigit() } },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        label = { Text("စာမျက်နှာ နံပါတ်") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pdf_jump_input")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val target = pageInput.toIntOrNull()?.coerceIn(1, readyState.totalPages) ?: currentPage1Based
                        showJumpDialog = false
                        jumpToPage(target)
                    },
                    modifier = Modifier.testTag("pdf_jump_confirm")
                ) {
                    Text("သွားမည်")
                }
            },
            dismissButton = {
                TextButton(onClick = { showJumpDialog = false }) {
                    Text("မလုပ်တော့ပါ")
                }
            }
        )
    }

    if (showBookmarksDialog && readyState != null) {
        AlertDialog(
            onDismissRequest = { showBookmarksDialog = false },
            title = { Text("မှတ်သားချက်များ (${bookmarks.size})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = bookmarkNoteInput,
                        onValueChange = { bookmarkNoteInput = it },
                        label = { Text("မှတ်ချက် (မထည့်လည်းရပါသည်)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pdf_bookmark_note_input")
                    )
                    Button(
                        onClick = {
                            onAddBookmark(currentPage1Based.coerceIn(1, readyState.totalPages), bookmarkNoteInput.trim())
                            bookmarkNoteInput = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DeepTealPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pdf_save_bookmark_button")
                    ) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("စာမျက်နှာ $currentPage1Based ကို မှတ်သားမည်")
                    }
                    if (bookmarks.isEmpty()) {
                        Text(
                            text = "သိမ်းဆည်းထားသော မှတ်သားချက် မရှိသေးပါ",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateSecondary
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 220.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(bookmarks, key = { it.id }) { bm ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MistSurface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            showBookmarksDialog = false
                                            jumpToPage(bm.pageNumber.coerceAtLeast(1))
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "စာမျက်နှာ ${bm.pageNumber}",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = DeepTealPrimary
                                            )
                                            if (bm.note.isNotBlank()) {
                                                Text(
                                                    text = bm.note,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = InkCharcoal,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Delete,
                                                contentDescription = "Bookmark ဖျက်မည်",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBookmarksDialog = false }) {
                    Text("ပြီးပြီ")
                }
            }
        )
    }

    if (showSearchDialog && readyState != null) {
        AlertDialog(
            onDismissRequest = { showSearchDialog = false },
            title = { Text("တရားစာပေ စာသား ရှာဖွေရန်") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        label = { Text("ရှာလိုသော စကားလုံး") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pdf_search_input")
                    )
                    Button(
                        onClick = {
                            val clean = searchQuery.trim()
                            if (clean.isEmpty()) return@Button
                            searchInProgress = true
                            searchStatusNote = ""
                            searchHits = emptyList()
                            scope.launch {
                                val (hits, supported) = searchPdfPagesText(
                                    renderer = readyState.renderer,
                                    renderMutex = renderMutex,
                                    totalPages = readyState.totalPages,
                                    query = clean
                                )
                                searchInProgress = false
                                searchHits = hits
                                searchStatusNote = when {
                                    !supported -> "Scanned PDF သို့မဟုတ် Android ဗားရှင်းကြောင့် စာသားရှာဖွေ၍မရပါ — စာမျက်နှာနံပါတ်ဖြင့် ခုန်ဖတ်နိုင်ပါသည်"
                                    hits.isEmpty() -> "\"$clean\" ကို စာအုပ်အတွင်း မတွေ့ရှိပါ"
                                    else -> "စာမျက်နှာ ${hits.size} ခုတွင် တွေ့ရှိပါသည်"
                                }
                            }
                        },
                        enabled = !searchInProgress && searchQuery.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = DeepTealPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pdf_search_execute_button")
                    ) {
                        Text(if (searchInProgress) "ရှာဖွေနေပါသည်..." else "ရှာဖွေမည်")
                    }
                    if (searchStatusNote.isNotBlank()) {
                        Text(
                            text = searchStatusNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateSecondary
                        )
                    }
                    if (searchHits.isNotEmpty()) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 200.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(searchHits, key = { it.page1Based }) { hit ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MistSurface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            showSearchDialog = false
                                            jumpToPage(hit.page1Based)
                                        }
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = "စာမျက်နှာ ${hit.page1Based}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = DeepTealPrimary
                                        )
                                        Text(
                                            text = hit.snippet,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkCharcoal,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSearchDialog = false }) {
                    Text("ပိတ်မည်")
                }
            }
        )
    }
}

private suspend fun searchPdfPagesText(
    renderer: PdfRenderer,
    renderMutex: Mutex,
    totalPages: Int,
    query: String
): Pair<List<PdfSearchHit>, Boolean> = withContext(Dispatchers.IO) {
    val getTextMethod = runCatching {
        PdfRenderer.Page::class.java.getMethod("getTextContents")
    }.getOrNull() ?: return@withContext emptyList<PdfSearchHit>() to false

    val hits = mutableListOf<PdfSearchHit>()
    val limitPages = minOf(totalPages, 120)
    var anyTextExtracted = false
    renderMutex.withLock {
        for (i in 0 until limitPages) {
            runCatching {
                renderer.openPage(i).use { page ->
                    val textContents = getTextMethod.invoke(page) as? List<*> ?: emptyList<Any>()
                    val pageText = buildString {
                        textContents.forEach { block ->
                            if (block == null) return@forEach
                            val getter = block.javaClass.methods.firstOrNull { it.name == "getText" && it.parameterCount == 0 }
                            val str = getter?.invoke(block) as? String
                            if (!str.isNullOrBlank()) {
                                if (isNotEmpty()) append(' ')
                                append(str)
                            }
                        }
                    }
                    if (pageText.isNotBlank()) anyTextExtracted = true
                    val idx = pageText.indexOf(query, ignoreCase = true)
                    if (idx >= 0) {
                        val start = (idx - 30).coerceAtLeast(0)
                        val end = (idx + query.length + 50).coerceAtMost(pageText.length)
                        hits += PdfSearchHit(
                            page1Based = i + 1,
                            snippet = pageText.substring(start, end).replace('\n', ' ').trim()
                        )
                    }
                }
            }
            if (hits.size >= 25) break
        }
    }
    hits to (anyTextExtracted || hits.isNotEmpty())
}

@Composable
private fun PdfPageCard(
    renderer: PdfRenderer,
    renderMutex: Mutex,
    pageIndex: Int,
    targetWidthPx: Int,
    displayWidthDp: androidx.compose.ui.unit.Dp,
    bitmapCache: LruCache<String, Bitmap>
) {
    val bucketWidth = ((targetWidthPx + 119) / 120) * 120
    val cacheKey = "${pageIndex}_$bucketWidth"

    val renderedBitmap by produceState<Bitmap?>(
        initialValue = bitmapCache.get(cacheKey),
        key1 = cacheKey
    ) {
        val cached = bitmapCache.get(cacheKey)
        if (cached != null && !cached.isRecycled) {
            value = cached
            return@produceState
        }
        val bmp = withContext(Dispatchers.IO) {
            renderMutex.withLock {
                bitmapCache.get(cacheKey)?.takeIf { !it.isRecycled } ?: runCatching {
                    renderer.openPage(pageIndex).use { page ->
                        val aspect = if (page.width > 0) page.height.toFloat() / page.width.toFloat() else 1.414f
                        val w = bucketWidth.coerceIn(480, 1800)
                        val h = (w * aspect).roundToInt().coerceIn(480, 2600)
                        Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565).also { out ->
                            Canvas(out).drawColor(android.graphics.Color.WHITE)
                            page.render(out, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            bitmapCache.put(cacheKey, out)
                        }
                    }
                }.getOrNull()
            }
        }
        if (bmp != null) {
            value = bmp
        }
    }

    Surface(
        modifier = Modifier.width(displayWidthDp),
        shape = RoundedCornerShape(10.dp),
        color = Color.White,
        shadowElevation = 2.dp
    ) {
        val bmp = renderedBitmap
        if (bmp != null && !bmp.isRecycled) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "စာမျက်နှာ ${pageIndex + 1}",
                contentScale = ContentScale.FillWidth,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp)
                    .background(MistSurface),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(
                        color = DeepTealPrimary,
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 2.5.dp
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "စာမျက်နှာ ${pageIndex + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateSecondary
                    )
                }
            }
        }
    }
}

internal fun hasValidPdfMagic(file: File): Boolean {
    val buf = ByteArray(32)
    val n = try {
        file.inputStream().use { it.read(buf) }
    } catch (_: Exception) {
        return false
    }
    if (n < 5) return false
    var offset = 0
    if (n >= 3 &&
        (buf[0].toInt() and 0xFF) == 0xEF &&
        (buf[1].toInt() and 0xFF) == 0xBB &&
        (buf[2].toInt() and 0xFF) == 0xBF
    ) {
        offset = 3
    }
    if (n - offset < 5) return false
    val text = String(buf, offset, n - offset, Charsets.ISO_8859_1)
        .trimStart('\r', '\n', ' ', '\t')
    return text.startsWith("%PDF-")
}

private const val PDF_PREVIEW_CACHE_MAX_BYTES = 120L * 1024L * 1024L

internal fun trimPdfPreviewCache(cacheDir: File, maxBytes: Long, excludeName: String = "") {
    if (!cacheDir.exists() || !cacheDir.isDirectory) return
    val files = cacheDir.listFiles()?.filter { it.isFile && it.name != excludeName && !it.name.endsWith(".part") }
        ?: return
    var total = files.sumOf { it.length().coerceAtLeast(0L) }
    if (total <= maxBytes) return
    val oldestFirst = files.sortedBy { it.lastModified() }
    for (f in oldestFirst) {
        if (total <= maxBytes) break
        val len = f.length().coerceAtLeast(0L)
        if (runCatching { f.delete() }.getOrDefault(false)) {
            total -= len
        }
    }
}

private fun downloadPdfToCacheWithResume(
    initialUrl: String,
    targetFile: File,
    onProgressPct: (Int) -> Unit,
    maxAttempts: Int = 2
) {
    var lastError: Exception? = null
    for (attempt in 1..maxAttempts) {
        try {
            downloadPdfToCacheAttempt(initialUrl, targetFile, onProgressPct)
            return
        } catch (e: IOException) {
            lastError = e
            val msg = e.message.orEmpty()
            // Do not retry non-recoverable server/content errors
            if (msg.contains("မတွေ့ရှိပါ") || msg.contains("အစစ် မဟုတ်ပါ") || msg.contains("HTTPS")) {
                throw e
            }
            if (attempt < maxAttempts) {
                try {
                    Thread.sleep(350L * attempt)
                } catch (_: InterruptedException) {
                    Thread.currentThread().interrupt()
                    throw e
                }
            }
        }
    }
    throw lastError ?: IOException("PDF ရယူ၍ မရပါ")
}

private fun downloadPdfToCacheAttempt(
    initialUrl: String,
    targetFile: File,
    onProgressPct: (Int) -> Unit
) {
    val encoded = DhammaDownloadScraper.encodeAnyHttpsUrl(initialUrl) ?: initialUrl
    val partFile = File(targetFile.parentFile, "${targetFile.name}.part")
    val existingBytes = if (partFile.exists() && partFile.isFile) partFile.length().coerceAtLeast(0L) else 0L

    var currentUrl = encoded
    var conn: HttpURLConnection? = null
    for (hop in 0 until 5) {
        val uri = URI(currentUrl)
        if (!uri.scheme.equals("https", ignoreCase = true) || uri.host.isNullOrBlank()) {
            throw IOException("HTTPS PDF URL မဟုတ်ပါ")
        }
        val c = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = false
            setRequestProperty("User-Agent", "DhammaAudioPro/1.0 (Android Native PDF Reader)")
            if (existingBytes > 0L) {
                setRequestProperty("Range", "bytes=$existingBytes-")
            }
        }
        val code = c.responseCode
        if (code in listOf(301, 302, 303, 307, 308)) {
            val loc = c.getHeaderField("Location")?.trim()
            c.disconnect()
            if (loc.isNullOrEmpty()) throw IOException("PDF Redirect မမှန်ကန်ပါ")
            val resolved = URL(URL(currentUrl), loc).toString()
            val upgraded = if (
                resolved.startsWith("http://dhammadownload.com/", ignoreCase = true) ||
                resolved.startsWith("http://www.dhammadownload.com/", ignoreCase = true)
            ) {
                "https://" + resolved.substringAfter("://")
            } else {
                resolved
            }
            currentUrl = DhammaDownloadScraper.encodeAnyHttpsUrl(upgraded) ?: upgraded
            continue
        }
        conn = c
        break
    }

    val activeConn = conn ?: throw IOException("PDF ချိတ်ဆက်မှု မအောင်မြင်ပါ")
    try {
        val code = activeConn.responseCode
        if (code == 416 && existingBytes > 0L) {
            // Range not satisfiable: discard partial and restart cleanly on next attempt
            partFile.delete()
            throw IOException("PDF ပြန်လည်ရယူနေပါသည်")
        }
        if (code !in 200..299) {
            throw IOException("PDF ဖိုင်ကို ဆာဗာတွင် မတွေ့ရှိပါ ($code)")
        }
        val mime = (activeConn.contentType ?: "").lowercase()
        if (mime.contains("text/html")) {
            partFile.delete()
            throw IOException("PDF ဖိုင်အစစ် မဟုတ်ပါ")
        }
        val isResuming = code == HttpURLConnection.HTTP_PARTIAL && existingBytes > 0L
        val remaining = activeConn.contentLengthLong
        val total = if (remaining > 0L) {
            if (isResuming) existingBytes + remaining else remaining
        } else -1L
        var downloaded = if (isResuming) existingBytes else 0L
        var lastPct = if (total > 0L && downloaded > 0L) ((downloaded * 100L) / total).toInt().coerceIn(0, 99) else -1
        if (lastPct > 0) onProgressPct(lastPct)

        BufferedInputStream(activeConn.inputStream, 32 * 1024).use { input ->
            FileOutputStream(partFile, isResuming).use { output ->
                val buf = ByteArray(32 * 1024)
                var read: Int
                while (input.read(buf).also { read = it } != -1) {
                    output.write(buf, 0, read)
                    downloaded += read
                    if (total > 0L) {
                        val pct = ((downloaded * 100L) / total).toInt().coerceIn(0, 99)
                        if (pct != lastPct && pct - lastPct >= 5) {
                            lastPct = pct
                            onProgressPct(pct)
                        }
                    }
                }
                output.fd.sync()
            }
        }
        if (partFile.length() < 128L || !hasValidPdfMagic(partFile)) {
            partFile.delete()
            throw IOException("PDF ဖိုင် ပျက်စီးနေပါသည်")
        }
        if (targetFile.exists()) targetFile.delete()
        if (!partFile.renameTo(targetFile)) {
            throw IOException("PDF cache သိမ်းဆည်း၍ မရပါ")
        }
        onProgressPct(100)
    } catch (e: IOException) {
        // Keep .part file for HTTP Range resume unless it is a corrupt/HTML payload
        val msg = e.message.orEmpty()
        if (msg.contains("ပျက်စီး") || msg.contains("အစစ် မဟုတ်ပါ")) {
            partFile.delete()
        }
        throw e
    } finally {
        activeConn.disconnect()
    }
}
