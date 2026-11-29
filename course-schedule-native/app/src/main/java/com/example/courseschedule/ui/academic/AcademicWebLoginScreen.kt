package com.example.courseschedule.ui.academic

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.webkit.WebChromeClient
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.util.Log
import org.json.JSONObject
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import com.example.courseschedule.ui.brutal.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.example.courseschedule.ui.brutal.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.core.content.ContextCompat
import androidx.compose.material3.Switch
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import android.webkit.WebResourceRequest
import android.webkit.WebResourceError
import com.example.courseschedule.data.settings.AcademicCredentialStore
import com.example.courseschedule.ui.GuardLeaving
import com.example.courseschedule.data.settings.AcademicCredentials
import com.example.courseschedule.data.settings.AcademicAutoSyncStatus
import com.example.courseschedule.domain.CAMPUS_TIME_ZONE
import java.io.IOException
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.UUID
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.courseschedule.ui.icons.ExpandMore
import com.example.courseschedule.ui.icons.School
import com.example.courseschedule.ui.icons.Sync

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AcademicWebLoginScreen(
    state: AcademicLoginUiState,
    onSessionCaptured: (String) -> Unit,
    onAcademicSync: suspend (cookieHeader: String, load: suspend () -> String) -> Unit,
    onAutoSyncChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    onWebSessionConnected: suspend (load: suspend () -> String) -> Unit
) {
    val context = LocalContext.current
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        onAutoSyncChange(true)
    }
    val credentialStore = remember { AcademicCredentialStore(context.applicationContext) }
    val scope = rememberCoroutineScope()
    val credentialWriteMutex = remember { Mutex() }
    var rememberAccount by remember { mutableStateOf(credentialStore.enabled) }
    var savedCredentials by remember { mutableStateOf<AcademicCredentials?>(null) }
    var credentialsReady by remember { mutableStateOf(false) }
    var accountMessage by remember { mutableStateOf("登录后，下次自动填入账号密码") }
    LaunchedEffect(Unit) {
        savedCredentials = withContext(Dispatchers.IO) { credentialStore.read() }
        if (savedCredentials != null) accountMessage = "账号密码已加密保存在本机"
        credentialsReady = true
    }
    var currentUrl by remember { mutableStateOf("https://jw.cdut.edu.cn/jsxsd/") }
    var status by remember { mutableStateOf("正在打开学校登录页...") }
    var cookieHeader by remember { mutableStateOf("") }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var webProbeResult by remember { mutableStateOf("") }
    var diagnosticsExpanded by rememberSaveable { mutableStateOf(false) }
    var showSchoolPage by remember { mutableStateOf(false) }
    var isPageLoading by remember { mutableStateOf(true) }
    var activeOperation by remember { mutableStateOf<AcademicWebOperation?>(null) }
    var pendingSync by remember { mutableStateOf<AcademicWebSyncRequest?>(null) }
    val canUseAcademicSession = isLikelyLoggedInAcademicUrl(currentUrl)
    val connectedWebSession = canUseAcademicSession && !isPageLoading && cookieHeader.isNotBlank()
    val recoverOnConnection = state.autoSyncEnabled && state.autoSyncStatus.canRecoverWithConnectedSession
    val isBusy = isPageLoading || activeOperation != null || state.isSyncing

    suspend fun readAcademicSnapshot(view: WebView): String {
        val request = AcademicWebSyncRequest()
        pendingSync = request
        try {
            val token = JSONObject.quote(request.id)
            val script = academicInfoScript(
                reportResult = "window.AcademicProbe.onSyncResult($token, JSON.stringify(results));"
            )
            view.evaluateJavascript(script, null)
            return withTimeoutOrNull(48_000) { request.result.await() }
                ?: throw IOException("教务同步超时，请检查网络后重试")
        } finally {
            pendingSync = null
        }
    }

    LaunchedEffect(connectedWebSession, recoverOnConnection) {
        if (!connectedWebSession || !recoverOnConnection || isBusy) return@LaunchedEffect
        val view = webView ?: return@LaunchedEffect
        activeOperation = AcademicWebOperation.SYNC
        try {
            onWebSessionConnected { readAcademicSnapshot(view) }
        } finally {
            activeOperation = null
        }
    }
    // 同步要用这个页面里的网页读取教务数据，页面关掉同步就断了
    GuardLeaving(
        if (activeOperation == AcademicWebOperation.SYNC || state.isSyncing) {
            "教务正在同步，离开会中断这次同步。"
        } else {
            null
        }
    )
    LaunchedEffect(webView, credentialsReady) {
        if (credentialsReady && isTrustedAcademicUrl(webView?.url.orEmpty())) {
            webView?.evaluateJavascript(academicAutofillScript(savedCredentials), null)
        }
    }
    LaunchedEffect(activeOperation) {
        if (activeOperation == AcademicWebOperation.PROBE) {
            delay(60000)
            activeOperation = null
            status = "连接超时，请检查网络后重试"
        }
    }
    val diagnosticsArrowRotation by animateFloatAsState(
        targetValue = if (diagnosticsExpanded) 180f else 0f,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "academic-diagnostics-arrow"
    )

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("教务系统", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回"
                        )
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (canUseAcademicSession) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            },
                            contentColor = if (canUseAcademicSession) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            }
                        ) {
                            Box(
                                modifier = Modifier.size(44.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (canUseAcademicSession) {
                                        Icons.Default.CheckCircle
                                    } else {
                                        Icons.Default.School
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    canUseAcademicSession -> "已连接教务系统"
                                    isPageLoading -> "正在打开登录页"
                                    else -> "登录学校账号"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = when {
                                    state.isSyncing -> "正在同步课表、考试和成绩…"
                                    canUseAcademicSession -> state.message ?: status
                                    isPageLoading -> "正在加载成都理工大学教务网页"
                                    else -> "请在上方学校官网完成登录"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(onClick = { diagnosticsExpanded = !diagnosticsExpanded }) {
                            Text("详情")
                            Icon(
                                imageVector = Icons.Default.ExpandMore,
                                contentDescription = if (diagnosticsExpanded) "收起详情" else "展开详情",
                                modifier = Modifier
                                    .size(18.dp)
                                    .rotate(diagnosticsArrowRotation)
                            )
                        }
                    }

                    if (isBusy) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("记住账号密码", style = MaterialTheme.typography.labelLarge)
                            Text(accountMessage, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = rememberAccount, onCheckedChange = { enabled ->
                            rememberAccount = enabled
                            if (!enabled) savedCredentials = null
                            scope.launch {
                                runCatching { credentialWriteMutex.withLock { withContext(Dispatchers.IO) { credentialStore.setEnabled(enabled) } } }
                                    .onSuccess { accountMessage = if (enabled) "登录时自动保存，仅保存在本机" else "已清除本机保存的账号密码" }
                                    .onFailure { accountMessage = "保存设置失败，请重试" }
                            }
                        })
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("自动同步教务", style = MaterialTheme.typography.labelLarge)
                            Text(
                                state.autoSyncSummary(connectedWebSession),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = state.autoSyncEnabled,
                            modifier = Modifier.semantics { contentDescription = "自动同步教务" },
                            onCheckedChange = { enabled ->
                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                                    PackageManager.PERMISSION_GRANTED
                                ) {
                                    notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onAutoSyncChange(enabled)
                                }
                            }
                        )
                    }

                    AnimatedVisibility(
                        visible = diagnosticsExpanded,
                        enter = expandVertically(
                            animationSpec = tween(220, easing = FastOutSlowInEasing),
                            expandFrom = Alignment.Top
                        ) + fadeIn(animationSpec = tween(160, delayMillis = 30)),
                        exit = shrinkVertically(
                            animationSpec = tween(190, easing = FastOutSlowInEasing),
                            shrinkTowards = Alignment.Top
                        ) + fadeOut(animationSpec = tween(120))
                    ) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "会话详情",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                TextButton(onClick = { showSchoolPage = !showSchoolPage }) {
                                    Text(if (showSchoolPage) "返回同步概览" else "查看学校网页")
                                }
                                Text(
                                    text = currentUrl,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (webProbeResult.isNotBlank()) {
                                    Text(
                                        text = webProbeResult,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            webView?.let { view ->
                                                activeOperation = AcademicWebOperation.PROBE
                                                status = "正在网页会话内检测..."
                                                view.evaluateJavascript(WEB_PROBE_SCRIPT, null)
                                            }
                                        },
                                        enabled = canUseAcademicSession && !isBusy,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("检测接口")
                                    }
                                    TextButton(
                                        onClick = { onSessionCaptured(cookieHeader) },
                                        enabled = cookieHeader.isNotBlank() && activeOperation == null,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("仅接管会话")
                                    }
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            webView?.let { view ->
                                activeOperation = AcademicWebOperation.SYNC
                                status = "正在读取课表、成绩和考试信息..."
                                scope.launch {
                                    try {
                                        onAcademicSync(cookieHeader) { readAcademicSnapshot(view) }
                                    } finally {
                                        activeOperation = null
                                    }
                                }
                            }
                        },
                        enabled = canUseAcademicSession && !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Sync,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            when {
                                activeOperation == AcademicWebOperation.SYNC || state.isSyncing -> "正在同步..."
                                canUseAcademicSession -> "同步课程、成绩与考试"
                                else -> "登录后即可同步"
                            }
                        )
                    }
                    TextButton(onClick = { AcademicUpdateNotifier.openSettings(context) }) {
                        Text("教务通知设置")
                    }
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
        AndroidView(
            factory = { context ->
                WebView(context).apply {
                    webView = this
                    configureForAcademicLogin()
                    if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
                        WebViewCompat.addWebMessageListener(this, "AcademicCredentials", ACADEMIC_LOGIN_ORIGINS) { _, message, origin, isMainFrame, _ ->
                            if (isMainFrame && isTrustedAcademicUrl(origin.toString()) && rememberAccount) {
                                val credentials = runCatching {
                                    val json = JSONObject(message.data.orEmpty())
                                    AcademicCredentials(json.getString("username").trim(), json.getString("password"))
                                }.getOrNull()
                                if (credentials != null && credentials.username.length in 1..128 &&
                                    credentials.password.length in 1..512 && credentials != savedCredentials) {
                                    savedCredentials = credentials
                                    scope.launch {
                                        runCatching { credentialWriteMutex.withLock { withContext(Dispatchers.IO) { credentialStore.save(credentials) } } }
                                            .onSuccess { accountMessage = "账号密码已加密保存在本机" }
                                            .onFailure { accountMessage = "账号保存失败，请重新输入后重试" }
                                    }
                                }
                            }
                        }
                    } else {
                        accountMessage = "请更新 Android System WebView 以启用记住密码"
                    }
                    addJavascriptInterface(
                        AcademicProbeBridge(
                            handleProbeResult = { rawResult ->
                                webProbeResult = rawResult.toProbeDisplayText()
                                status = "网页会话检测完成"
                                activeOperation = null
                            },
                            handleInfoResult = { id, rawResult ->
                                pendingSync?.takeIf { it.id == id }?.result?.complete(rawResult)
                            }
                        ),
                        "AcademicProbe"
                    )
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                            if (request.url.scheme == "http" && request.url.host == "jw.cdut.edu.cn") {
                                view.loadUrl(request.url.buildUpon().scheme("https").build().toString())
                                return true
                            }
                            return !isTrustedAcademicUrl(request.url.toString())
                        }

                        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                            if (request.isForMainFrame) {
                                isPageLoading = false
                                if (activeOperation == AcademicWebOperation.PROBE) activeOperation = null
                                pendingSync?.result?.completeExceptionally(IOException("学校网页暂时无法连接"))
                                status = "学校网页暂时无法连接，请返回后重试"
                            }
                        }
                        override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
                            super.onPageStarted(view, url, favicon)
                            currentUrl = url
                            isPageLoading = true
                            status = "正在加载..."
                        }

                        override fun onPageFinished(view: WebView, url: String) {
                            super.onPageFinished(view, url)
                            currentUrl = url
                            isPageLoading = false
                            if (!isTrustedAcademicUrl(url)) return
                            if (credentialsReady) view.evaluateJavascript(academicAutofillScript(savedCredentials), null)
                            val cookies = listOf(
                                CookieManager.getInstance()
                                    .getCookie("https://jw.cdut.edu.cn/")
                                    .orEmpty(),
                                CookieManager.getInstance()
                                    .getCookie("https://jw.cdut.edu.cn/jsxsd/")
                                    .orEmpty(),
                                CookieManager.getInstance().getCookie(url).orEmpty()
                            ).mergeCookieHeaders()
                            if (isLikelyLoggedInAcademicUrl(url) && cookies.isNotBlank()) {
                                CookieManager.getInstance().flush()
                                cookieHeader = cookies
                                status = "可以同步最新课表、成绩和考试安排"
                            } else {
                                cookieHeader = ""
                                status = "请完成学校账号登录"
                            }
                        }
                    }
                    webChromeClient = WebChromeClient()
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)
                    loadUrl("https://jw.cdut.edu.cn/jsxsd/")
                }
            },
            modifier = Modifier
                .fillMaxSize(),
            onRelease = { releasedWebView ->
                CookieManager.getInstance().flush()
                webView = null
                releasedWebView.stopLoading()
                releasedWebView.removeJavascriptInterface("AcademicProbe")
                releasedWebView.destroy()
            },
            update = { view ->
                webView = view
            }
        )
        if (canUseAcademicSession && !showSchoolPage) {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()).padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                        Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Default.School, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
                            Text("教务已连接", style = MaterialTheme.typography.headlineSmall)
                            Text("成都理工大学", style = MaterialTheme.typography.bodyLarge)
                            Text("同步后可离线查看课程与学习安排。", style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                    Text("本次同步内容", style = MaterialTheme.typography.titleMedium)
                    listOf("课程表" to "课程、教室与上课时间", "课程成绩" to "学期成绩与绩点", "考试安排" to "考试时间、考场与座位").forEach { (title, subtitle) ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Icon(Icons.Default.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(title, style = MaterialTheme.typography.titleMedium)
                                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

private enum class AcademicWebOperation {
    PROBE,
    SYNC
}

private class AcademicWebSyncRequest {
    val id: String = UUID.randomUUID().toString()
    val result = CompletableDeferred<String>()
}

private val academicSyncTime = DateTimeFormatter.ofPattern("MM-dd HH:mm").withZone(CAMPUS_TIME_ZONE)

private fun AcademicLoginUiState.autoSyncSummary(connectedWebSession: Boolean): String {
    if (autoSyncSettingError) return "设置未保存，请重试"
    if (!autoSyncEnabled) return "打开 App 时检查，后台约每 6 小时检查"
    return when (autoSyncStatus) {
        AcademicAutoSyncStatus.WAITING -> "已开启，等待检查"
        AcademicAutoSyncStatus.COMPLETE -> "最近同步 ${academicSyncTime.format(Instant.ofEpochMilli(lastSyncAt))}"
        AcademicAutoSyncStatus.PARTIAL -> "部分项目暂未同步，已保留上次数据"
        AcademicAutoSyncStatus.LOGIN_REQUIRED -> if (connectedWebSession) {
            "教务已连接，等待重新检查"
        } else {
            "已暂停，请重新登录"
        }
        AcademicAutoSyncStatus.UNAVAILABLE -> if (connectedWebSession) {
            "教务已连接，可重试同步"
        } else {
            "暂时无法同步，下次检查时重试"
        }
    }
}

private fun List<String>.mergeCookieHeaders(): String =
    flatMap { it.split(";") }
        .map { it.trim() }
        .filter { it.contains("=") }
        .distinctBy { it.substringBefore("=") }
        .joinToString("; ")

private fun isLikelyLoggedInAcademicUrl(url: String): Boolean =
    isTrustedAcademicUrl(url) && android.net.Uri.parse(url).host == "jw.cdut.edu.cn" &&
        android.net.Uri.parse(url).path.orEmpty().startsWith("/jsxsd/") &&
        !url.endsWith("/jsxsd/") &&
        !url.contains("/xk/LoginToXk") &&
        !url.contains("framework/xsMainV.jsp;") &&
        !url.contains("verifycode.servlet")

private class AcademicProbeBridge(
    private val handleProbeResult: (String) -> Unit,
    private val handleInfoResult: (String, String) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onProbeResult(result: String) {
        mainHandler.post {
            handleProbeResult(sanitizeAcademicPayload(result))
        }
    }

    @JavascriptInterface
    fun onSyncResult(id: String, result: String) {
        mainHandler.post {
            handleInfoResult(id, sanitizeAcademicPayload(result))
        }
    }
}

private val ALLOWED_ACADEMIC_PAGE_NAMES = setOf(
    "课表", "课表新版", "成绩", "成绩查询", "考试安排", "考试查询", "读取超时", "读取失败"
)
private const val MAX_ACADEMIC_PAGES = 12
private const val MAX_ACADEMIC_ROWS = 800
private const val MAX_ACADEMIC_NAME_LEN = 32

/**
 * Validates and sanitizes the JSON produced by the WebView `@JavascriptInterface` callbacks.
 * Defends against a compromised school page invoking the sync bridge
 * with attacker-controlled data:
 *  - the payload must be a JSON array of pages;
 *  - every page must carry a known `name` plus well-typed fields;
 *  - array sizes are bounded to avoid resource exhaustion.
 * Returns a sanitized JSON array; malformed or fully-rejected input yields `"[]"`.
 */
internal fun sanitizeAcademicPayload(rawResult: String): String {
    if (rawResult.length > 1_500_000) return "[]"
    return runCatching {
        val source = JSONArray(rawResult)
        val sanitized = JSONArray()
        var dropped = 0
        val limit = minOf(source.length(), MAX_ACADEMIC_PAGES)
        for (index in 0 until limit) {
            val item = source.optJSONObject(index)
            if (item == null || !isAllowedAcademicPage(item)) {
                dropped++
                continue
            }
            sanitized.put(item)
        }
        if (dropped > 0) {
            Log.w("AcademicProbe", "Dropped $dropped suspicious academic payload item(s)")
        }
        sanitized.toString()
    }.getOrElse {
        Log.w("AcademicProbe", "Rejected malformed academic payload")
        "[]"
    }
}

private fun isAllowedAcademicPage(item: JSONObject): Boolean {
    val name = item.optString("name")
    if (name.isBlank() || name.length > MAX_ACADEMIC_NAME_LEN) return false
    if (name !in ALLOWED_ACADEMIC_PAGE_NAMES) return false
    item.opt("status")?.let { if (it !is Number) return false }
    item.opt("login")?.let { if (it !is Boolean) return false }
    item.opt("title")?.let { if (it !is String) return false }
    item.opt("path")?.let { if (it !is String) return false }
    item.opt("rows")?.let { if (it !is JSONArray) return false }
    item.opt("courses")?.let { if (it !is JSONArray) return false }
    item.opt("candidates")?.let { if (it !is JSONArray) return false }
    if (name !in setOf("读取超时", "读取失败")) {
        val rows = item.optJSONArray("rows")
        if (rows != null && rows.length() > MAX_ACADEMIC_ROWS) return false
    }
    return true
}

private fun String.toProbeDisplayText(): String =
    runCatching {
        val array = JSONArray(this)
        buildString {
            append("网页内检测：")
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                append('\n')
                append(item.optString("name"))
                append(" HTTP ")
                append(item.optInt("status"))
                append(' ')
                append(if (item.optBoolean("login")) "需要登录" else "可读取")
                val title = item.optString("title")
                if (title.isNotBlank()) {
                    append(" ")
                    append(title)
                }
            }
        }
    }.getOrElse {
        "网页内检测失败：$this"
    }

@SuppressLint("SetJavaScriptEnabled")
private fun WebView.configureForAcademicLogin() {
    WebView.setWebContentsDebuggingEnabled(com.example.courseschedule.BuildConfig.DEBUG)
    settings.javaScriptEnabled = true
    settings.allowFileAccess = false
    settings.allowContentAccess = false
    settings.domStorageEnabled = true
    settings.databaseEnabled = true
    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
    settings.cacheMode = WebSettings.LOAD_DEFAULT
    settings.useWideViewPort = true
    settings.loadWithOverviewMode = true
    settings.builtInZoomControls = true
    settings.displayZoomControls = false
    settings.javaScriptCanOpenWindowsAutomatically = true
    settings.userAgentString = ACADEMIC_WEB_USER_AGENT
}

private val WEB_PROBE_SCRIPT = """
    (function() {
      const probes = [
        {name:'课表', path:'/jsxsd/xskb/xskb_list.do'},
        {name:'课表新版', path:'/jsxsd/xskb/xskb_list.do?Ves632DSdyV=NEW_XSD_PYGL'},
        {name:'成绩', path:'/jsxsd/kscj/cjcx_frm'},
        {name:'成绩查询', path:'/jsxsd/kscj/cjcx_query'},
        {name:'考试安排', path:'/jsxsd/xsks/xsksap_list'},
        {name:'考试查询', path:'/jsxsd/xsks/xsksap_query'}
      ];
      function titleOf(text) {
        const match = text.match(/<title[^>]*>([\s\S]*?)<\/title>/i);
        return match ? match[1].replace(/\s+/g, ' ').trim() : '';
      }
      function isLogin(text) {
        return text.indexOf('loginForm') >= 0 ||
          (text.indexOf('userAccount') >= 0 && text.indexOf('RANDOMCODE') >= 0) ||
          text.indexOf('用户登录') >= 0;
      }
      (async function() {
        const results = [];
        for (const probe of probes) {
          try {
            const response = await fetch(probe.path, {
              credentials: 'include',
              redirect: 'follow',
              cache: 'no-store'
            });
            const text = await response.text();
            results.push({
              name: probe.name,
              path: probe.path,
              status: response.status,
              url: response.url,
              title: titleOf(text),
              login: isLogin(text)
            });
          } catch (error) {
            results.push({
              name: probe.name,
              path: probe.path,
              status: 0,
              url: probe.path,
              title: String(error),
              login: true
            });
          }
        }
        window.AcademicProbe.onProbeResult(JSON.stringify(results));
      })();
    })();
""".trimIndent()

internal const val ACADEMIC_GRADE_SCAN_ROW_LIMIT = 240

internal fun academicInfoScript(
    today: java.time.LocalDate = java.time.LocalDate.now(CAMPUS_TIME_ZONE),
    reportResult: String
): String = """
    (function() {
      var currentTerm = ${JSONObject.quote(currentAcademicTerm(today))};
      var summerTermAllowed = ${today.monthValue == 7};
      var sent = false;
      var results = [];
      function send(results) {
        if (sent) return;
        sent = true;
        $reportResult
      }
      setTimeout(function() {
        send(results.concat([{
          name:'读取超时',
          path:'',
          status:0,
          title:'网页脚本超过 45 秒没有完成',
          login:true,
          rows:[]
        }]));
      }, 45000);
      var pages = [
        {
          name:'课表',
          requests:[
            {path:'/jsxsd/xskb/xskb_list.do'}
          ]
        },
        {
          name:'成绩',
          requests:[
            {path:'/jsxsd/kscj/cjcx_list'},
            {
              path:'/jsxsd/kscj/cjcx_list',
              method:'POST',
              body:'kksj=&kcxz=&kcmc=&xsfs=all'
            },
            {path:'/jsxsd/kscj/cjcx_frm'}
          ]
        },
        {
          name:'考试安排',
          requests:[
            {path:'/jsxsd/xsks/xsksap_query'}
          ]
        }
      ];
      function clean(text) {
        return String(text || '').replace(/\s+/g, ' ').trim();
      }
      function titleOf(doc) {
        const title = doc.querySelector('title');
        return clean(title ? title.textContent : '');
      }
      function tableRows(doc, maxRows) {
        var rowLimit = maxRows || 80;
        var rows = [];
        var tables = Array.from(doc.querySelectorAll('table'));
        for (var tableIndex = 0; tableIndex < tables.length; tableIndex++) {
          var table = tables[tableIndex];
          var trs = Array.from(table.querySelectorAll('tr'));
          for (var trIndex = 0; trIndex < trs.length; trIndex++) {
            var cells = Array.from(trs[trIndex].querySelectorAll('th,td'))
              .map(function(cell) { return clean(cell.textContent); })
              .slice(0, 12);
            var nonBlankCount = cells.filter(Boolean).length;
            if (nonBlankCount >= 2 && !isNoiseRow(cells)) {
              rows.push(cells.map(function(cell) {
                return cell.length > 160 ? cell.slice(0, 160) + '…' : cell;
              }));
            }
            if (rows.length >= rowLimit) break;
          }
          if (rows.length >= rowLimit) break;
        }
        return rows;
      }
      function sectionTextOf(row) {
        if (row.length && row[0] && row[0].indexOf('节') >= 0) {
          return row[0];
        }
        var first = row.find(function(cell) {
          return cell && /\d{1,2}\s*([-~—－至]|节)/.test(cell);
        });
        return first || '';
      }
      function scheduleCourses(doc) {
        var courses = [];
        var tables = Array.from(doc.querySelectorAll('table'));
        for (var tableIndex = 0; tableIndex < tables.length; tableIndex++) {
          var table = tables[tableIndex];
          var elementRows = Array.from(table.querySelectorAll('tr')).map(function(tr) {
            return Array.from(tr.querySelectorAll('th,td'));
          });
          var plainRows = elementRows.map(function(row) {
            return row.map(function(cell) { return clean(cell.textContent); });
          });
          var joined = plainRows.map(function(row) { return row.join(' '); }).join(' ');
          if (joined.indexOf('星期') < 0 && joined.indexOf('周一') < 0) continue;

          for (var rowIndex = 0; rowIndex < elementRows.length; rowIndex++) {
            var row = elementRows[rowIndex];
            var plainRow = plainRows[rowIndex];
            var sectionText = sectionTextOf(plainRow);
            if (!sectionText) continue;
            // Remarks rows ("备注: 课程 教师 1-18周;…") carry week/teacher notes,
            // not a section schedule; feeding them forward used to produce
            // bogus all-day Monday courses.
            if ((plainRow[0] || '').indexOf('备注') >= 0) continue;
            var dataCells = row.slice(1, 8);
            for (var dayIndex = 0; dayIndex < dataCells.length; dayIndex++) {
              var text = String(dataCells[dayIndex].innerText || dataCells[dayIndex].textContent || '')
                .split(/\n+/)
                .map(clean)
                .filter(Boolean)
                .join('\n');
              if (!text || text === '&nbsp;' || text.indexOf('暂无') >= 0) continue;
              if (text.indexOf('星期') >= 0 || text.indexOf('节') === 0) continue;
              courses.push({
                weekday: dayIndex + 1,
                section: sectionText,
                text: text
              });
            }
          }
        }
        return courses;
      }
      function isNoiseRow(cells) {
        var joined = cells.join(' ');
        return joined === '查询 重置' ||
          joined.indexOf('学年学期') >= 0 && joined.indexOf('课程性质') >= 0 ||
          joined.indexOf('请输入课程名称') >= 0 ||
          joined.indexOf('button') >= 0;
      }
      function isLogin(text) {
        return text.indexOf('loginForm') >= 0 ||
          (text.indexOf('userAccount') >= 0 && text.indexOf('RANDOMCODE') >= 0) ||
          text.indexOf('用户登录') >= 0;
      }
      function academicTermOf(doc) {
        var selectors = [
          'select[name="xnxq01id"]',
          'select#xnxq01id',
          'select[name="xnxq01"]',
          'select#xnxq01',
          'select[name="xnxqid"]',
          'select#xnxqid',
          'input[name="xnxq01id"]',
          'input#xnxq01id',
          'input[name="xnxq01"]',
          'input#xnxq01',
          'input[name="xnxqid"]',
          'input#xnxqid'
        ];
        for (var i = 0; i < selectors.length; i++) {
          var node = doc.querySelector(selectors[i]);
          if (!node) continue;
          var value = normalizedAcademicTerm(node.value || '');
          if (value) return value;
        }
        // Dropdown text contains every offered term, usually starting with next term.
        // Only visible page labels may serve as a fallback for a missing term field.
        var body = doc.body ? doc.body.cloneNode(true) : null;
        if (body) Array.from(body.querySelectorAll('select,script,style')).forEach(function(node) { node.remove(); });
        var text = clean(body ? body.textContent : '');
        var match = text.match(/20\d{2}\s*-\s*20\d{2}\s*-\s*[123]/);
        return match ? match[0].replace(/\s+/g, '') : '';
      }
      function normalizedAcademicTerm(value) {
        var match = clean(value).match(/20\d{2}\s*-\s*20\d{2}\s*-\s*[123]/);
        return match ? match[0].replace(/\s+/g, '') : '';
      }
      function academicTermKey(term) {
        var parts = term.split('-').map(Number);
        return parts.length >= 3 ? parts[0] * 10 + parts[2] : -1;
      }
      function scheduleTermChoices(doc) {
        var field = doc.querySelector('select[name="xnxq01id"],select#xnxq01id,select[name="xnxq01"],select#xnxq01,select[name="xnxqid"],select#xnxqid');
        var ceiling = academicTermKey(currentTerm) + (summerTermAllowed ? 1 : 0);
        var terms = field ? Array.from(field.options).map(function(option) {
          return normalizedAcademicTerm(option.value);
        }).filter(function(term) { return term && academicTermKey(term) <= ceiling; }) : [currentTerm];
        terms = terms.filter(function(term, index) { return terms.indexOf(term) === index; });
        terms.sort(function(a, b) { return academicTermKey(b) - academicTermKey(a); });
        // Never walk arbitrary history or import the next offered semester.
        return terms.slice(0, 2);
      }
      function scheduleQueryBody(doc, term) {
        var field = doc.querySelector('[name="xnxq01id"],#xnxq01id,[name="xnxq01"],#xnxq01,[name="xnxqid"],#xnxqid');
        var form = field && field.form;
        var fields = form ? Array.from(form.elements).filter(function(item) {
          return item.name && !item.disabled && !/^(button|submit|reset|file)$/i.test(item.type) &&
            (!/^(checkbox|radio)$/i.test(item.type) || item.checked);
        }) : [];
        var termName = field && field.name ? field.name : 'xnxq01id';
        var values = fields.filter(function(item) { return item.name !== termName; }).map(function(item) {
          return encodeURIComponent(item.name) + '=' + encodeURIComponent(item.value || '');
        });
        values.push(encodeURIComponent(termName) + '=' + encodeURIComponent(term));
        return values.join('&');
      }
      async function fetchSchedule(request, initialResponse, initialText, initialDoc, parser) {
        var choices = scheduleTermChoices(initialDoc);
        var last = null;
        for (var index = 0; index < choices.length; index++) {
          var term = choices[index];
          var response = initialResponse;
          var text = initialText;
          var doc = initialDoc;
          if (academicTermOf(initialDoc) !== term) {
            response = await fetchWithTimeout({path:request.path, method:'POST', body:scheduleQueryBody(initialDoc, term)});
            text = await response.text();
            doc = parser.parseFromString(text, 'text/html');
          }
          var returnedTerm = academicTermOf(doc);
          last = {
            name:'课表', path:request.path, status:response.status, title:titleOf(doc),
            term:returnedTerm, login:isLogin(text), rows:tableRows(doc), courses:scheduleCourses(doc)
          };
          if (last.login || response.status < 200 || response.status >= 300) return last;
          if (returnedTerm !== term) {
            last.scheduleError = '教务系统未返回所查询学期（' + term + '）的课表';
            return last;
          }
          if (last.courses.length) return last;
        }
        return last || {name:'课表', path:request.path, status:200, login:false, rows:[], courses:[],
          scheduleError:'尚未查询到当前或最近学期的课表'};
      }
      function latestGradeRows(rows) {
        var headerIndex = rows.findIndex(function(row) {
          return row.some(function(cell) { return cell.indexOf('学期') >= 0; }) &&
            row.some(function(cell) { return cell.indexOf('课程') >= 0; });
        });
        if (headerIndex < 0) return {term:'', rows:rows};

        var header = rows[headerIndex];
        var termIndex = header.findIndex(function(cell) {
          return cell === '开课学期' || cell === '学年学期' || cell === '学期' ||
            cell.indexOf('学期') >= 0;
        });
        if (termIndex < 0) return {term:'', rows:rows};

        var terms = rows.slice(headerIndex + 1)
          .map(function(row) { return normalizedAcademicTerm(row[termIndex] || ''); })
          .filter(Boolean);
        if (!terms.length) return {term:'', rows:rows};

        terms.sort(function(a, b) { return academicTermKey(b) - academicTermKey(a); });
        var latestTerm = terms[0];
        return {
          term: latestTerm,
          rows: rows.filter(function(row, rowIndex) {
            if (rowIndex <= headerIndex) return true;
            return normalizedAcademicTerm(row[termIndex] || '') === latestTerm;
          })
        };
      }
      function queryFormBodyOf(doc) {
        var form = doc.querySelector('form[name="ksapQueryForm"], form#ksapQueryForm');
        if (!form) return '';
        return Array.from(form.elements)
          .filter(function(field) {
            return field.name && !field.disabled &&
              field.type !== 'button' && field.type !== 'submit';
          })
          .map(function(field) {
            return encodeURIComponent(field.name) + '=' + encodeURIComponent(field.value || '');
          })
          .join('&');
      }
      function fetchWithTimeout(request) {
        var init = {
          credentials: 'include',
          redirect: 'follow',
          cache: 'no-store'
        };
        if (request.method) {
          init.method = request.method;
        }
        if (request.body) {
          init.body = request.body;
          init.headers = {
            'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8'
          };
        }
        return Promise.race([
          fetch(request.path, init),
          new Promise(function(_, reject) {
            setTimeout(function() { reject(new Error('fetch timeout')); }, 6000);
          })
        ]);
      }
      function scoreResult(result) {
        if (result.login || result.status < 200 || result.status >= 300 || result.dataVerified === false) return -1;
        var score = result.rows.length * 10;
        var header = result.rows.length ? result.rows[0].join(' ') : '';
        if (header.indexOf('成绩') >= 0 || header.indexOf('课程') >= 0) score += 5;
        if (header.indexOf('考试') >= 0 || header.indexOf('时间') >= 0) score += 5;
        return score;
      }
      function hasAcademicTable(name, rows, doc) {
        if (name === '课表') return true;
        var text = clean(doc.body ? doc.body.textContent : '');
        if (name === '成绩') {
          return rows.some(function(row) {
            return row.some(function(cell) { return cell.indexOf('学期') >= 0; }) &&
              row.some(function(cell) { return cell.indexOf('课程') >= 0; }) &&
              row.some(function(cell) { return cell.indexOf('成绩') >= 0; });
          }) || /暂无成绩|没有成绩记录|未查询到成绩/.test(text);
        }
        return rows.some(function(row) {
          return row.some(function(cell) { return cell.indexOf('课程名称') >= 0; }) &&
            row.some(function(cell) { return cell.indexOf('考试时间') >= 0; });
        }) || /暂无考试安排|没有考试安排|未查询到考试|无考试安排/.test(text);
      }
      function candidateSummaries(candidates) {
        return candidates.map(function(candidate) {
          return {
            path: candidate.path,
            status: candidate.status,
            title: candidate.title,
            term: candidate.term,
            login: candidate.login,
            rowCount: candidate.rows ? candidate.rows.length : 0
          };
        });
      }
      (async function() {
        var parser = new DOMParser();
        for (var pageIndex = 0; pageIndex < pages.length; pageIndex++) {
          var page = pages[pageIndex];
          var candidates = [];
          for (var requestIndex = 0; requestIndex < page.requests.length; requestIndex++) {
            var request = page.requests[requestIndex];
            try {
              var response = await fetchWithTimeout(request);
              var text = await response.text();
              var doc = parser.parseFromString(text, 'text/html');
              if (page.name === '课表' && response.status >= 200 && response.status < 300 && !isLogin(text)) {
                candidates.push(await fetchSchedule(request, response, text, doc, parser));
                continue;
              }
              var rows = tableRows(doc, page.name === '成绩' ? ${ACADEMIC_GRADE_SCAN_ROW_LIMIT} : 80);
              candidates.push({
                name: page.name,
                path: request.path,
                status: response.status,
                title: titleOf(doc),
                term: academicTermOf(doc),
                login: isLogin(text),
                rows: rows,
                dataVerified: hasAcademicTable(page.name, rows, doc),
                courses: page.name.indexOf('课表') >= 0 ? scheduleCourses(doc) : [],
                queryBody: page.name.indexOf('考试') >= 0 ? queryFormBodyOf(doc) : ''
              });
            } catch (error) {
              candidates.push({
                name: page.name,
                path: request.path,
                status: 0,
                title: String(error),
                login: true,
                rows: []
              });
            }
          }
          if (page.name.indexOf('考试') >= 0) {
            var queryCandidate = candidates.find(function(candidate) {
              return candidate.queryBody;
            });
            if (queryCandidate) {
              try {
                var examResponse = await fetchWithTimeout({
                  path:'/jsxsd/xsks/xsksap_list',
                  method:'POST',
                  body:queryCandidate.queryBody
                });
                var examText = await examResponse.text();
                var examDoc = parser.parseFromString(examText, 'text/html');
                var examRows = tableRows(examDoc);
                candidates.push({
                  name: page.name,
                  path: '/jsxsd/xsks/xsksap_list',
                  status: examResponse.status,
                  title: titleOf(examDoc),
                  term: academicTermOf(examDoc) || queryCandidate.term,
                  login: isLogin(examText),
                  rows: examRows,
                  dataVerified: hasAcademicTable(page.name, examRows, examDoc),
                  courses: []
                });
              } catch (error) {
                candidates.push({
                  name: page.name,
                  path: '/jsxsd/xsks/xsksap_list',
                  status: 0,
                  title: String(error),
                  term: queryCandidate.term,
                  login: true,
                  rows: []
                });
              }
            }
          }
          candidates.sort(function(a, b) {
            return scoreResult(b) - scoreResult(a);
          });
          var best = candidates[0];
          var hasOnlyHeader = best &&
            page.name.indexOf('考试') >= 0 &&
            best.rows.length <= 1;
          if (!best || best.rows.length === 0 || hasOnlyHeader) {
            var first = best || {path:'', status:0, title:'没有返回结果', login:false};
            var emptyText = page.name.indexOf('考试') >= 0
              ? '当前未查询到考试安排记录'
              : '未查询到可显示记录';
            results.push({
              name: page.name,
              path: first.path,
              status: first.status,
              title: first.title,
              term: first.term || '',
              scheduleError: first.scheduleError || '',
              login: first.login,
              dataVerified: first.dataVerified !== false,
              candidates: candidateSummaries(candidates),
              rows: [['状态', emptyText, '接口：' + first.path]]
            });
          } else {
            if (page.name.indexOf('成绩') >= 0) {
              var latestGrade = latestGradeRows(best.rows || []);
              if (latestGrade.term) {
                best.term = latestGrade.term;
                best.rows = latestGrade.rows;
              }
            }
            best.candidates = candidateSummaries(candidates);
            results.push(best);
          }
          continue;
          /*
          try {
            var response = await Promise.race([
              fetch(page.path, {
                credentials: 'include',
                redirect: 'follow',
                cache: 'no-store'
              }),
              new Promise(function(_, reject) {
                setTimeout(function() { reject(new Error('fetch timeout')); }, 6000);
              })
            ]);
            var text = await response.text();
            var doc = parser.parseFromString(text, 'text/html');
            results.push({
              name: page.name,
              path: page.path,
              status: response.status,
              title: titleOf(doc),
              login: isLogin(text),
              rows: tableRows(doc)
            });
          } catch (error) {
            results.push({
              name: page.name,
              path: page.path,
              status: 0,
              title: String(error),
              login: true,
              rows: []
            });
          }
          */
        }
        send(results);
      })().catch(function(error) {
        send([{
          name:'读取失败',
          path:'',
          status:0,
          title:String(error),
          login:true,
          rows:[]
        }]);
      });
    })();
""".trimIndent()
