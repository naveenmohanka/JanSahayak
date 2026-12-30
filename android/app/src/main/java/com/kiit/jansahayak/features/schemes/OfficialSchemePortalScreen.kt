package com.kiit.jansahayak.features.schemes

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView

private const val MYSCHEME_URL = "https://www.myscheme.gov.in/search"
private val officialHosts = setOf(
    "myscheme.gov.in", "www.myscheme.gov.in", "search.myscheme.gov.in"
)

private fun Uri.isOfficialPortal(): Boolean = scheme == "https" && host in officialHosts

@Composable
fun OfficialSchemePortalScreen(
    onBack: () -> Unit,
    selectedLanguage: String = "English"
) {
    val context = LocalContext.current
    val hindi = selectedLanguage.equals("Hindi", true) || selectedLanguage in setOf("हिंदी", "हिन्दी")
    var webView by remember { mutableStateOf<WebView?>(null) }
    var pageFailed by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var canGoBack by remember { mutableStateOf(false) }
    var browserError by remember { mutableStateOf(false) }

    fun openExternal(uri: Uri) {
        browserError = runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
        }.isFailure
    }

    BackHandler(enabled = canGoBack) { webView?.goBack() }
    DisposableEffect(Unit) {
        onDispose {
            webView?.apply { stopLoading(); destroy() }
            webView = null
        }
    }

    OfficialPortalContent(
        hindi = hindi, loading = loading, pageFailed = pageFailed, browserError = browserError,
        onBack = onBack, onRefresh = {
            pageFailed = false
            browserError = false
            loading = true
            webView?.reload()
        },
        onOpenBrowser = {
            val current = webView?.url?.let(Uri::parse)?.takeIf { it.isOfficialPortal() }
            openExternal(current ?: Uri.parse(MYSCHEME_URL))
        }
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.setSupportMultipleWindows(false)
                    settings.javaScriptCanOpenWindowsAutomatically = false
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                            val uri = request.url
                            if (uri.isOfficialPortal()) return false
                            if (uri.scheme == "https" && request.isForMainFrame) openExternal(uri)
                            return true
                        }

                        override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                            loading = true
                            pageFailed = false
                            canGoBack = view.canGoBack()
                        }

                        override fun onPageFinished(view: WebView, url: String?) {
                            loading = false
                            canGoBack = view.canGoBack()
                        }

                        override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
                            canGoBack = view.canGoBack()
                        }

                        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                            if (request.isForMainFrame) {
                                pageFailed = true
                                loading = false
                            }
                        }

                        override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, errorResponse: WebResourceResponse) {
                            if (request.isForMainFrame) {
                                pageFailed = true
                                loading = false
                            }
                        }
                    }
                    webView = this
                    loadUrl(MYSCHEME_URL)
                }
            }
        )
    }
}
