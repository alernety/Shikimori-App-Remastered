package com.gnoemes.shikimori.ui.auth

import android.annotation.SuppressLint
import android.annotation.TargetApi
import android.graphics.Bitmap
import android.os.Build
import android.view.View
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import com.gnoemes.shikimori.BuildConfig

const val AUTH_WEB_VIEW_TAG = "auth_web_view"

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun AuthScreen(
    viewModel: AuthViewModel,
    onFinished: () -> Unit = {},
    onWebViewCreated: (WebView) -> Unit = {},
) {
    val context = LocalContext.current
    val webViewVisible by viewModel.webViewVisible.collectAsState()
    val progressVisible by viewModel.progressVisible.collectAsState()

    val webView = remember(viewModel, context) { WebView(context) }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = {
                webView.apply {
                    if (BuildConfig.DEBUG) WebView.setWebContentsDebuggingEnabled(true)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    webViewClient = AuthWebViewClient(viewModel)
                    loadUrl(viewModel.initialUrl)
                    onWebViewCreated(this)
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .testTag(AUTH_WEB_VIEW_TAG),
            update = { it.visibility = if (webViewVisible) View.VISIBLE else View.GONE },
        )
        if (progressVisible) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }

    DisposableEffect(webView) {
        onDispose {
            webView.stopLoading()
            webView.destroy()
        }
    }

    LaunchedEffect(webView) {
        for (command in viewModel.commands) {
            when (command) {
                is Command.LoadUrl -> webView.loadUrl(command.url)
                is Command.ScrapeHtml ->
                    webView.evaluateJavascript(command.script) { viewModel.onHtmlScraped(it) }
                is Command.ShowMessage ->
                    Toast.makeText(context, command.message, Toast.LENGTH_LONG).show()
                Command.Finish -> onFinished()
            }
        }
    }
}

private class AuthWebViewClient(private val viewModel: AuthViewModel) : WebViewClient() {
    // Pre-API-24 fallback; the WebResourceRequest overload below covers 24+.
    @Suppress("OVERRIDE_DEPRECATION")
    override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
        viewModel.onNavigationRequested(url)
        return false
    }

    @TargetApi(Build.VERSION_CODES.LOLLIPOP)
    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
        viewModel.onNavigationRequested(request?.url?.toString())
        return false
    }

    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
        super.onPageStarted(view, url, favicon)
        viewModel.onPageStarted(url)
    }

    override fun onPageFinished(view: WebView?, url: String?) {
        super.onPageFinished(view, url)
        viewModel.onPageFinished(url)
    }
}