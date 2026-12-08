package com.dhammaaudiopro

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

/**
 * Android wrapper for the published Google AI Studio DHAMMA AUDIO website.
 * The website remains the single source of truth for its UI, catalogue and content.
 */
private const val DHAMMA_WEBSITE_URL = "https://dhamma-audio-pro.ai.studio/"

class MainActivity : ComponentActivity() {
    private var dhammaWebView: WebView? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            val loading = remember { mutableStateOf(true) }
            val canGoBack = remember { mutableStateOf(false) }

            BackHandler(enabled = canGoBack.value) {
                dhammaWebView?.goBack()
            }

            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { context ->
                            WebView(context).apply {
                                dhammaWebView = this
                                setBackgroundColor(android.graphics.Color.WHITE)
                                overScrollMode = View.OVER_SCROLL_NEVER

                                settings.apply {
                                    javaScriptEnabled = true
                                    domStorageEnabled = true
                                    databaseEnabled = true
                                    loadsImagesAutomatically = true
                                    mediaPlaybackRequiresUserGesture = true
                                    cacheMode = WebSettings.LOAD_DEFAULT
                                    builtInZoomControls = false
                                    displayZoomControls = false
                                    setSupportZoom(false)
                                    allowFileAccess = false
                                    allowContentAccess = false
                                    javaScriptCanOpenWindowsAutomatically = false
                                    setSupportMultipleWindows(false)
                                }

                                webChromeClient = object : WebChromeClient() {
                                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                        loading.value = newProgress < 100
                                        canGoBack.value = view?.canGoBack() == true
                                    }
                                }

                                webViewClient = object : WebViewClient() {
                                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                        loading.value = true
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        loading.value = false
                                        canGoBack.value = view?.canGoBack() == true
                                    }

                                    override fun shouldOverrideUrlLoading(
                                        view: WebView,
                                        request: WebResourceRequest
                                    ): Boolean {
                                        val uri = request.url
                                        return if (uri.scheme == "http" || uri.scheme == "https") {
                                            false
                                        } else {
                                            try {
                                                startActivity(Intent(Intent.ACTION_VIEW, uri))
                                            } catch (_: Exception) {
                                                // Ignore unsupported external schemes safely.
                                            }
                                            true
                                        }
                                    }

                                    override fun onReceivedError(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                        error: WebResourceError?
                                    ) {
                                        if (request?.isForMainFrame == true) loading.value = false
                                    }
                                }

                                if (savedInstanceState != null) {
                                    restoreState(savedInstanceState)
                                } else {
                                    loadUrl(DHAMMA_WEBSITE_URL)
                                }
                            }
                        },
                        update = { view ->
                            dhammaWebView = view
                            canGoBack.value = view.canGoBack()
                        }
                    )

                    if (loading.value) {
                        CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }
            }

            DisposableEffect(Unit) {
                onDispose { /* WebView is released in Activity lifecycle below. */ }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        dhammaWebView?.saveState(outState)
        super.onSaveInstanceState(outState)
    }

    override fun onResume() {
        super.onResume()
        dhammaWebView?.onResume()
    }

    override fun onPause() {
        dhammaWebView?.onPause()
        super.onPause()
    }

    override fun onDestroy() {
        dhammaWebView?.apply {
            stopLoading()
            loadUrl("about:blank")
            clearHistory()
            removeAllViews()
            destroy()
        }
        dhammaWebView = null
        super.onDestroy()
    }
}
