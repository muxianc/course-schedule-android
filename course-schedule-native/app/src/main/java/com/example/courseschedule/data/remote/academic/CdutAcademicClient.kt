package com.example.courseschedule.data.remote.academic

import android.util.Log
import java.io.IOException
import java.net.CookieManager
import java.net.CookiePolicy
import java.net.HttpCookie
import java.net.URI
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.JavaNetCookieJar
import okhttp3.OkHttpClient
import okhttp3.Request

data class CaptchaImage(
    val bytes: ByteArray,
    val loadedAtMillis: Long = System.currentTimeMillis()
)

data class AcademicLoginSession(
    val username: String
)

data class AcademicPageProbe(
    val name: String,
    val path: String,
    val accessible: Boolean,
    val statusCode: Int,
    val finalUrl: String,
    val title: String,
    val message: String
)

sealed interface AcademicLoginResult {
    data class Success(val session: AcademicLoginSession) : AcademicLoginResult
    data class Failure(val message: String) : AcademicLoginResult
}

private val SCHOOL_COOKIE_POLICY = CookiePolicy { uri, _ ->
    uri != null && uri.host == "jw.cdut.edu.cn"
}

class CdutAcademicClient {
    @Volatile
    private var importedCookieHeader: String = ""

    private val cookieManager = CookieManager().apply {
        // Only accept cookies that belong to the school domain; reject any third-party response
        // cookies (e.g. from embedded cross-origin resources) to limit session leakage.
        setCookiePolicy(SCHOOL_COOKIE_POLICY)
    }

    private val client = OkHttpClient.Builder()
        .cookieJar(JavaNetCookieJar(cookieManager))
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    suspend fun loadCaptcha(): CaptchaImage = withContext(Dispatchers.IO) {
        ensureLoginSession()
        val request = baseRequest("https://jw.cdut.edu.cn/jsxsd/verifycode.servlet")
            .url(
                "https://jw.cdut.edu.cn/jsxsd/verifycode.servlet?t=${System.currentTimeMillis()}"
            )
            .header("Referer", LOGIN_URL)
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("验证码加载失败：HTTP ${response.code}")
            }
            CaptchaImage(response.body?.bytes() ?: ByteArray(0))
        }
    }

    suspend fun login(
        username: String,
        password: String,
        captchaCode: String
    ): AcademicLoginResult = withContext(Dispatchers.IO) {
        if (username.isBlank() || password.isBlank() || captchaCode.isBlank()) {
            return@withContext AcademicLoginResult.Failure("请填写账号、密码和验证码")
        }

        val form = FormBody.Builder(StandardCharsets.UTF_8)
            .add("loginMethod", "LoginToXk")
            .add("userAccount", username)
            .add("userPassword", "")
            .add("RANDOMCODE", captchaCode.trim())
            .add("encoded", "${encodeInp(username)}%%%${encodeInp(password)}")
            .build()
        val request = baseRequest("https://jw.cdut.edu.cn/jsxsd/xk/LoginToXk")
            .post(form)
            .header("Origin", "https://jw.cdut.edu.cn")
            .header("Referer", LOGIN_URL)
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                Log.d(
                    TAG,
                    "login post code=${response.code} finalUrl=${response.request.url.redact()}"
                )
                if (!response.isSuccessful) {
                    return@use AcademicLoginResult.Failure("登录失败：HTTP ${response.code}")
                }
                if (isLoggedInResponse(response.request.url.toString(), body)) {
                    return@use AcademicLoginResult.Success(AcademicLoginSession(username))
                }

                if (isLoginPage(body)) {
                    return@use AcademicLoginResult.Failure(parseLoginFailureMessage(body))
                }

                verifyLoggedIn(username) ?: AcademicLoginResult.Failure(
                    parseLoginFailureMessage(body)
                )
            }
        }.getOrElse { error ->
            Log.e(TAG, "login request failed", error)
            AcademicLoginResult.Failure(error.message ?: "网络请求失败")
        }
    }

    suspend fun probeAcademicPages(): List<AcademicPageProbe> = withContext(Dispatchers.IO) {
        PROBE_PATHS.map { (name, path) ->
            val url = "https://jw.cdut.edu.cn$path"
            runCatching {
                val request = baseRequest(url)
                    .header("Referer", MAIN_URL)
                    .build()
                client.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    val title = extractTitle(body)
                    val loginPage = isLoginPage(body)
                    AcademicPageProbe(
                        name = name,
                        path = path,
                        accessible = response.isSuccessful && !loginPage,
                        statusCode = response.code,
                        finalUrl = response.request.url.toString(),
                        title = title,
                        message = when {
                            loginPage -> "需要重新登录"
                            response.isSuccessful -> "可访问"
                            else -> "HTTP ${response.code}"
                        }
                    )
                }
            }.getOrElse { error ->
                AcademicPageProbe(
                    name = name,
                    path = path,
                    accessible = false,
                    statusCode = 0,
                    finalUrl = url,
                    title = "",
                    message = error.message ?: "请求失败"
                )
            }
        }
    }

    fun importWebCookies(cookieHeader: String): Boolean {
        importedCookieHeader = cookieHeader
        val cookies = cookieHeader
            .split(";")
            .mapNotNull { raw ->
                val parts = raw.trim().split("=", limit = 2)
                if (parts.size != 2 || parts[0].isBlank()) {
                    null
                } else {
                    HttpCookie(parts[0], parts[1]).apply {
                        domain = "jw.cdut.edu.cn"
                        path = "/"
                    }
                }
            }
        cookies.forEach { cookie ->
            cookieManager.cookieStore.add(URI("https://jw.cdut.edu.cn/"), cookie)
        }
        return cookies.isNotEmpty()
    }

    private fun verifyLoggedIn(username: String): AcademicLoginResult? {
        val request = baseRequest(MAIN_URL)
            .header("Referer", BASE_URL)
            .build()
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            Log.d(
                TAG,
                "verify main code=${response.code} finalUrl=${response.request.url.redact()}"
            )
            return when {
                response.isSuccessful &&
                    isLoggedInResponse(response.request.url.toString(), body) -> {
                    AcademicLoginResult.Success(AcademicLoginSession(username))
                }

                isLoginPage(body) -> AcademicLoginResult.Failure(parseLoginFailureMessage(body))
                else -> null
            }
        }
    }

    fun clearSession() {
        importedCookieHeader = ""
        cookieManager.cookieStore.removeAll()
    }

    private fun ensureLoginSession() {
        val request = baseRequest(BASE_URL).build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("教务系统访问失败：HTTP ${response.code}")
            }
            Log.d(
                TAG,
                "init login session code=${response.code} finalUrl=${response.request.url.redact()}"
            )
        }
    }

    private fun baseRequest(url: String): Request.Builder =
        Request.Builder()
            .url(url.toHttpUrl())
            .header(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 " +
                    "(KHTML, like Gecko) Chrome/126 Mobile Safari/537.36"
            )
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .header("Accept-Language", "zh-CN,zh;q=0.9")
            .header("Cache-Control", "no-cache")
            .header("Pragma", "no-cache")
            .apply {
                if (importedCookieHeader.isNotBlank()) {
                    header("Cookie", importedCookieHeader)
                }
            }

    private fun isLoggedInResponse(finalUrl: String, body: String): Boolean {
        if (isLoginPage(body)) return false
        return body.contains("xsMain") ||
            body.contains("安全退出") ||
            body.contains("退出") ||
            body.contains("学生个人中心") ||
            body.contains("本研一体化教务系统") && body.contains("注销") ||
            (
                finalUrl.contains("/jsxsd/framework/") &&
                    !finalUrl.endsWith("/framework/xsMainV.jsp")
                )
    }

    private fun isLoginPage(body: String): Boolean =
        body.contains("id=\"loginForm\"") ||
            (
                body.contains("userAccount") &&
                    body.contains("userPassword") &&
                    body.contains("RANDOMCODE")
                )

    private fun parseLoginFailureMessage(body: String): String {
        val pageMessage = extractShowMessage(body)
        if (pageMessage.isNotBlank() && pageMessage != "请先登录系统") {
            return "登录失败：$pageMessage"
        }

        val alertMessage = extractAlertMessage(body)
        if (alertMessage.isNotBlank()) {
            return "登录失败：$alertMessage"
        }

        return when {
            body.contains("验证码") -> "登录失败：验证码错误或已过期，请刷新验证码后重试"
            body.contains("密码") || body.contains("用户名") || body.contains("账号") -> {
                "登录失败：账号或密码错误"
            }
            isLoginPage(body) -> "登录失败：账号、密码或验证码不正确"
            body.isBlank() -> "登录失败：教务系统返回了空页面"
            else -> "登录失败：教务系统未返回明确原因"
        }
    }

    private fun extractShowMessage(body: String): String =
        Regex("""id=["']showMsg["'][^>]*>(.*?)</""", RegexOption.DOT_MATCHES_ALL)
            .find(body)
            ?.groupValues
            ?.getOrNull(1)
            ?.cleanHtmlText()
            .orEmpty()

    private fun extractAlertMessage(body: String): String =
        Regex("""alert\((["'])(.*?)\1\)""", RegexOption.DOT_MATCHES_ALL)
            .find(body)
            ?.groupValues
            ?.getOrNull(2)
            ?.cleanHtmlText()
            .orEmpty()

    private fun extractTitle(body: String): String =
        Regex("""<title[^>]*>(.*?)</title>""", RegexOption.IGNORE_CASE)
            .find(body)
            ?.groupValues
            ?.getOrNull(1)
            ?.cleanHtmlText()
            .orEmpty()

    private fun String.cleanHtmlText(): String =
        replace(Regex("<[^>]+>"), " ")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun encodeInp(input: String): String {
        val result = StringBuilder()
        var index = 0
        while (index < input.length) {
            val chr1 = input[index++].code
            val chr2 = input.getOrNull(index++)?.code
            val chr3 = input.getOrNull(index++)?.code

            val enc1 = chr1 shr 2
            val enc2 = ((chr1 and 3) shl 4) or ((chr2 ?: 0) shr 4)
            val enc3: Int
            val enc4: Int
            if (chr2 == null) {
                enc3 = 64
                enc4 = 64
            } else if (chr3 == null) {
                enc3 = ((chr2 and 15) shl 2)
                enc4 = 64
            } else {
                enc3 = ((chr2 and 15) shl 2) or (chr3 shr 6)
                enc4 = chr3 and 63
            }
            result.append(KEY_STR[enc1])
            result.append(KEY_STR[enc2])
            result.append(KEY_STR[enc3])
            result.append(KEY_STR[enc4])
        }
        return result.toString()
    }

    companion object {
        private const val TAG = "CdutAcademicClient"
        private const val BASE_URL = "https://jw.cdut.edu.cn/jsxsd/"
        private const val LOGIN_URL = "https://jw.cdut.edu.cn/jsxsd/framework/xsMainV.jsp"
        private const val MAIN_URL = "https://jw.cdut.edu.cn/jsxsd/framework/xsMainV.jsp"
        private const val KEY_STR =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/="
        private val PROBE_PATHS = listOf(
        "课表" to "/jsxsd/xskb/xskb_list.do",
        "课表新版" to "/jsxsd/xskb/xskb_list.do?Ves632DSdyV=NEW_XSD_PYGL",
        "成绩" to "/jsxsd/kscj/cjcx_frm",
        "成绩查询" to "/jsxsd/kscj/cjcx_query",
        "考试安排" to "/jsxsd/xsks/xsksap_query",
        "考试查询" to "/jsxsd/xsks/xsksap_query"
    )
}
}
