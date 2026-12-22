package com.example.ui.vault

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.HairlineOutline
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.VaultCyan
import com.example.ui.theme.VaultCyanBright
import com.example.ui.theme.VaultCyanContainer
import com.example.ui.theme.VaultError
import com.example.ui.theme.VaultTextPrimary
import com.example.ui.theme.VaultTextSecondary
import com.example.ui.theme.VaultTextTertiary
import kotlinx.coroutines.delay

private const val DEFAULT_HOME_URL = "https://duckduckgo.com"

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PrivateBrowserScreen(
    onDownloadRequest: (url: String, userAgent: String?, contentDisposition: String?, mimetype: String?, onStatus: (String) -> Unit) -> Unit,
    onClose: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    var urlInput by remember { mutableStateOf(DEFAULT_HOME_URL) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var progress by remember { mutableIntStateOf(0) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(statusBanner) {
        if (statusBanner != null && statusBanner != "Saving privately to Vault...") {
            delay(3500)
            statusBanner = null
        }
    }

    fun clearBrowserData(webView: WebView?) {
        runCatching {
            webView?.stopLoading()
            webView?.loadUrl("about:blank")
            webView?.clearHistory()
            webView?.clearCache(true)
            webView?.clearFormData()
            WebStorage.getInstance().deleteAllData()
            val cookieManager = CookieManager.getInstance()
            cookieManager.removeAllCookies(null)
            cookieManager.flush()
        }
    }

    fun closeAndWipe() {
        clearBrowserData(webViewRef)
        onClose()
    }

    fun navigateToInput(rawInput: String) {
        val target = resolveSafeBrowserUrl(rawInput)
        if (target != null) {
            urlInput = target
            focusManager.clearFocus()
            webViewRef?.loadUrl(target)
        }
    }

    BackHandler {
        val wv = webViewRef
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            closeAndWipe()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            clearBrowserData(webViewRef)
            webViewRef?.destroy()
            webViewRef = null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Top Address & Control Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CharcoalSurface)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it },
                placeholder = {
                    Text(
                        text = "Search or enter URL",
                        fontSize = 13.sp,
                        color = VaultTextTertiary
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = "Private session",
                        tint = VaultCyanBright,
                        modifier = Modifier.size(18.dp)
                    )
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall.copy(color = VaultTextPrimary),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Go
                ),
                keyboardActions = KeyboardActions(
                    onGo = { navigateToInput(urlInput) }
                ),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = ObsidianBackground,
                    unfocusedContainerColor = ObsidianBackground,
                    focusedBorderColor = VaultCyan,
                    unfocusedBorderColor = HairlineOutline,
                    focusedTextColor = VaultTextPrimary,
                    unfocusedTextColor = VaultTextPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("private_browser_url_input")
            )

            Button(
                onClick = { closeAndWipe() },
                colors = ButtonDefaults.buttonColors(
                    containerColor = VaultError,
                    contentColor = ObsidianBackground
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("private_browser_close_button")
            ) {
                Text(
                    text = "Close",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Compact Navigation Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CharcoalSurface)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { webViewRef?.goBack() },
                enabled = canGoBack,
                modifier = Modifier.testTag("private_browser_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back",
                    tint = if (canGoBack) VaultTextPrimary else VaultTextTertiary
                )
            }
            IconButton(
                onClick = { webViewRef?.goForward() },
                enabled = canGoForward,
                modifier = Modifier.testTag("private_browser_forward_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = "Forward",
                    tint = if (canGoForward) VaultTextPrimary else VaultTextTertiary
                )
            }
            IconButton(
                onClick = { webViewRef?.reload() },
                modifier = Modifier.testTag("private_browser_reload_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = "Reload",
                    tint = VaultCyanBright
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Incognito · Wipes on close",
                style = MaterialTheme.typography.labelSmall,
                color = VaultTextSecondary
            )
        }

        if (isLoading) {
            LinearProgressIndicator(
                progress = { (progress.coerceIn(0, 100)) / 100f },
                color = VaultCyanBright,
                trackColor = HairlineOutline,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
            )
        }

        statusBanner?.let { message ->
            Surface(
                color = VaultCyanContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("private_browser_download_status")
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = VaultCyanBright,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }

        // Hardened Private WebView
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("private_browser_webview"),
            factory = { context ->
                WebView(context).apply {
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = false
                        databaseEnabled = false
                        @Suppress("DEPRECATION")
                        saveFormData = false
                        cacheMode = WebSettings.LOAD_NO_CACHE
                        allowFileAccess = false
                        allowContentAccess = false
                        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            safeBrowsingEnabled = true
                        }
                    }

                    val cookieManager = CookieManager.getInstance()
                    cookieManager.setAcceptCookie(false)
                    cookieManager.setAcceptThirdPartyCookies(this, false)

                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            progress = newProgress
                            isLoading = newProgress < 100
                        }
                    }

                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val scheme = request?.url?.scheme?.lowercase()
                            return scheme != "https" && scheme != "http"
                        }

                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            isLoading = true
                            if (!url.isNullOrBlank() && url != "about:blank") {
                                urlInput = url
                            }
                            canGoBack = view?.canGoBack() == true
                            canGoForward = view?.canGoForward() == true
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            isLoading = false
                            if (!url.isNullOrBlank() && url != "about:blank") {
                                urlInput = url
                            }
                            canGoBack = view?.canGoBack() == true
                            canGoForward = view?.canGoForward() == true
                        }
                    }

                    setDownloadListener { url, userAgent, contentDisposition, mimetype, _ ->
                        onDownloadRequest(url, userAgent, contentDisposition, mimetype) { status ->
                            statusBanner = status
                        }
                    }

                    loadUrl(DEFAULT_HOME_URL)
                    webViewRef = this
                }
            }
        )
    }
}

private fun resolveSafeBrowserUrl(rawInput: String): String? {
    val trimmed = rawInput.trim()
    if (trimmed.isEmpty()) return null

    val hasExplicitScheme = trimmed.contains("://")
    if (hasExplicitScheme) {
        val parsed = Uri.parse(trimmed)
        val scheme = parsed.scheme?.lowercase()
        return if (scheme == "https" || scheme == "http") {
            trimmed
        } else {
            null
        }
    }

    // Block dangerous inline schemes without //
    val lower = trimmed.lowercase()
    if (lower.startsWith("javascript:") ||
        lower.startsWith("file:") ||
        lower.startsWith("data:") ||
        lower.startsWith("content:") ||
        lower.startsWith("intent:")
    ) {
        return null
    }

    val looksLikeDomain = !trimmed.contains(' ') && trimmed.contains('.')
    return if (looksLikeDomain) {
        "https://$trimmed"
    } else {
        "https://duckduckgo.com/?q=${Uri.encode(trimmed)}"
    }
}
