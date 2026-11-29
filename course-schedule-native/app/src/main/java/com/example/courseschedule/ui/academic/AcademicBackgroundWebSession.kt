package com.example.courseschedule.ui.academic

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import java.io.IOException
import java.net.URI
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private const val SCHOOL_ORIGIN = "https://jw.cdut.edu.cn"
private const val SCHOOL_ENTRY = "$SCHOOL_ORIGIN/jsxsd/"
private const val BACKGROUND_RESULT = "AcademicBackgroundResult"

@SuppressLint("SetJavaScriptEnabled")
internal suspend fun loadAcademicInBackground(context: Context): String = withContext(Dispatchers.Main) {
    if (!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
        throw IOException("Android System WebView does not support origin-scoped messages")
    }

    val result = CompletableDeferred<String>()
    val webView = WebView(context)
    var loginCheck: Job? = null
    try {
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            userAgentString = ACADEMIC_WEB_USER_AGENT
            useWideViewPort = true
            loadWithOverviewMode = true
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        }
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, false)
        WebViewCompat.addWebMessageListener(webView, BACKGROUND_RESULT, setOf(SCHOOL_ORIGIN)) { view, message, _, main, _ ->
            if (!result.isCompleted && main && academicBackgroundPage(view.url.orEmpty()) == AcademicBackgroundPage.PORTAL) {
                result.complete(sanitizeAcademicPayload(message.data.orEmpty()))
            }
        }
        webView.webViewClient = object : WebViewClient() {
            private var scannedUrl: String? = null

            override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                loginCheck?.cancel()
                scannedUrl = null
            }

            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val url = request.url.toString()
                val secureUrl = academicBackgroundHttpsUpgrade(url)
                if (request.isForMainFrame && secureUrl != null) {
                    view.loadUrl(secureUrl)
                    return true
                }
                return when (academicBackgroundPage(url)) {
                    AcademicBackgroundPage.PORTAL -> false
                    AcademicBackgroundPage.SIGN_IN -> !request.isForMainFrame
                    AcademicBackgroundPage.BLOCKED -> {
                        if (request.isForMainFrame) {
                            result.completeExceptionally(IOException("The academic entry redirected away from the school portal"))
                        }
                        true
                    }
                }
            }

            override fun onPageFinished(view: WebView, url: String) {
                if (result.isCompleted || view.url != url) return
                when (academicBackgroundPage(url)) {
                    AcademicBackgroundPage.SIGN_IN -> {
                        loginCheck?.cancel()
                        loginCheck = launch {
                            // School SSO may return to the portal using its existing browser session.
                            delay(2_500)
                            if (result.isCompleted || view.url != url) return@launch
                            view.evaluateJavascript(LOGIN_FORM_PRESENT) { present ->
                                if (present == "true" && !result.isCompleted && view.url == url) {
                                    result.completeExceptionally(AcademicSessionExpired())
                                }
                            }
                        }
                    }
                    AcademicBackgroundPage.PORTAL -> {
                        if (scannedUrl == url) return
                        scannedUrl = url
                        val script = academicInfoScript(
                            reportResult = "window.$BACKGROUND_RESULT.postMessage(JSON.stringify(results));"
                        )
                        view.evaluateJavascript(script, null)
                    }
                    AcademicBackgroundPage.BLOCKED -> Unit
                }
            }

            override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, response: WebResourceResponse) {
                if (!request.isForMainFrame) return
                val error = if (response.statusCode == 401) AcademicSessionExpired()
                else IOException("The academic entry returned HTTP ${response.statusCode}")
                result.completeExceptionally(error)
            }

            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                if (request.isForMainFrame) result.completeExceptionally(IOException("The academic entry is unavailable"))
            }

            override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                result.completeExceptionally(IOException("The academic WebView stopped"))
                return true
            }
        }
        webView.loadUrl(SCHOOL_ENTRY)
        withTimeoutOrNull(55_000) { result.await() } ?: throw IOException("The academic check timed out")
    } finally {
        loginCheck?.cancel()
        result.cancel()
        webView.stopLoading()
        WebViewCompat.removeWebMessageListener(webView, BACKGROUND_RESULT)
        webView.destroy()
    }
}

internal enum class AcademicBackgroundPage { PORTAL, SIGN_IN, BLOCKED }

internal fun academicBackgroundPage(url: String): AcademicBackgroundPage {
    if (!isTrustedAcademicUrl(url)) return AcademicBackgroundPage.BLOCKED
    val uri = URI(url)
    val path = uri.path.orEmpty().substringBefore(';').trimEnd('/')
    return when {
        uri.host == "cas.paas.cdut.edu.cn" && path == "/cas/login" -> AcademicBackgroundPage.SIGN_IN
        uri.host != "jw.cdut.edu.cn" -> AcademicBackgroundPage.BLOCKED
        // The school's SSO hands the existing portal session off through /Logon.do.
        path == "/sso/login.jsp" || path == "/Logon.do" || path == "/jsxsd/xk/LoginToXk" ->
            AcademicBackgroundPage.SIGN_IN
        path == "/jsxsd" || path.startsWith("/jsxsd/") -> AcademicBackgroundPage.PORTAL
        else -> AcademicBackgroundPage.BLOCKED
    }
}

/** The school's CAS service parameter can still specify an HTTP callback. */
internal fun academicBackgroundHttpsUpgrade(url: String): String? {
    if (!url.startsWith("http://")) return null
    val secure = "https://" + url.removePrefix("http://")
    if (academicBackgroundPage(secure) == AcademicBackgroundPage.BLOCKED) return null
    return secure.takeIf { URI(it).host == "jw.cdut.edu.cn" }
}

private const val LOGIN_FORM_PRESENT = """
    (function() {
        function visible(element) {
            return element.getClientRects().length > 0 &&
                getComputedStyle(element).visibility !== 'hidden';
        }
        if (Array.from(document.querySelectorAll('input[type="password"], input[autocomplete="current-password"]'))
            .some(visible)) return true;
        return Array.from(document.querySelectorAll('button, input[type="submit"]')).some(function(button) {
            return visible(button) && /^(登录|立即登录|扫码登录)$/.test((button.innerText || button.value || '').trim());
        });
    })();
"""
