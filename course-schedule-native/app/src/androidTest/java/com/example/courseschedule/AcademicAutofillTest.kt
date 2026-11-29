package com.example.courseschedule

import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.test.platform.app.InstrumentationRegistry
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.example.courseschedule.data.settings.AcademicCredentials
import com.example.courseschedule.ui.academic.academicAutofillScript
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class AcademicAutofillTest {
    @Test fun localLoginFormRefillsAndCapturesEditedPassword() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val completed = CountDownLatch(1)
        var result: String? = null
        var webView: WebView? = null
        instrumentation.runOnMainSync {
            webView = WebView(instrumentation.targetContext).apply {
                settings.javaScriptEnabled = true
                settings.blockNetworkLoads = true
                assertTrue(WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER))
                WebViewCompat.addWebMessageListener(this, "AcademicCredentials", setOf("https://jw.cdut.edu.cn")) { _, message, _, isMainFrame, _ ->
                    if (isMainFrame) { result = message.data; completed.countDown() }
                }
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView, url: String) {
                        view.evaluateJavascript(academicAutofillScript(AcademicCredentials("test-user", "quote'\\password"))) {
                            view.evaluateJavascript("document.getElementById('userPassword').value += 'X'; document.getElementById('userPassword').dispatchEvent(new Event('input', {bubbles:true}));", null)
                        }
                    }
                }
                loadDataWithBaseURL("https://jw.cdut.edu.cn/", "<html><body><input id='userAccount'><input id='userPassword' type='password'></body></html>", "text/html", "UTF-8", null)
            }
        }
        try {
            assertTrue("Local login form did not report credentials", completed.await(15, TimeUnit.SECONDS))
            val credentials = JSONObject(result!!)
            assertEquals("test-user", credentials.getString("username"))
            assertEquals("quote'\\passwordX", credentials.getString("password"))
        } finally {
            instrumentation.runOnMainSync { webView?.destroy() }
        }
    }
}
