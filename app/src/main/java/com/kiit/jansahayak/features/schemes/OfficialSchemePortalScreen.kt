package com.kiit.jansahayak.features.schemes

import android.content.Intent
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView

private const val MYSCHEME_URL = "https://www.myscheme.gov.in/search"
private val officialHosts = setOf(
    "myscheme.gov.in",
    "www.myscheme.gov.in",
    "search.myscheme.gov.in"
)

@Composable
fun OfficialSchemePortalScreen(
    onBack: () -> Unit,
    selectedLanguage: String = "English"
) {
    val context = LocalContext.current
    val hindi = selectedLanguage.equals("Hindi", true)
    var webView by remember { mutableStateOf<WebView?>(null) }
    var pageFailed by remember { mutableStateOf(false) }

    BackHandler(enabled = webView?.canGoBack() == true) {
        webView?.goBack()
    }
    DisposableEffect(Unit) {
        onDispose {
            webView?.apply {
                stopLoading()
                destroy()
            }
            webView = null
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(onClick = onBack) {
                Text(if (hindi) "← वापस" else "← Back")
            }
            TextButton(onClick = { pageFailed = false; webView?.reload() }) {
                Text(if (hindi) "रीफ़्रेश" else "Refresh")
            }
        }
        if (pageFailed) {
            Text(
                if (hindi) "myScheme अभी उपलब्ध नहीं है। इंटरनेट जाँचें और फिर प्रयास करें।"
                else "myScheme is unavailable. Check your connection and try again."
            )
        }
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
                        override fun shouldOverrideUrlLoading(
                            view: WebView,
                            request: WebResourceRequest
                        ): Boolean {
                            val uri = request.url
                            if (uri.scheme == "https" && uri.host in officialHosts) {
                                return false
                            }
                            if (uri.scheme == "https") {
                                context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                            }
                            return true
                        }

                        override fun onReceivedError(
                            view: WebView,
                            request: WebResourceRequest,
                            error: android.webkit.WebResourceError
                        ) {
                            if (request.isForMainFrame) pageFailed = true
                        }
                    }
                    webView = this
                    loadUrl(MYSCHEME_URL)
                }
            }
        )
    }
}
