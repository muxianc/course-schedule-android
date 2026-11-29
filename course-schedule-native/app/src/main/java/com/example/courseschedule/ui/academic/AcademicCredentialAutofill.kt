package com.example.courseschedule.ui.academic

import com.example.courseschedule.data.settings.AcademicCredentials
import java.net.URI
import org.json.JSONObject

internal const val ACADEMIC_WEB_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 " +
        "(KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

internal val ACADEMIC_LOGIN_ORIGINS = setOf("https://jw.cdut.edu.cn", "https://cas.paas.cdut.edu.cn")

internal fun isTrustedAcademicUrl(url: String): Boolean = runCatching {
    val uri = URI(url)
    "${uri.scheme}://${uri.host}" in ACADEMIC_LOGIN_ORIGINS && (uri.port == -1 || uri.port == 443)
}.getOrDefault(false)

internal fun academicAutofillScript(credentials: AcademicCredentials?): String {
    val data = JSONObject()
        .put("username", credentials?.username.orEmpty())
        .put("password", credentials?.password.orEmpty()).toString()
    return """
        (function() {
          if (['https://jw.cdut.edu.cn', 'https://cas.paas.cdut.edu.cn'].indexOf(location.origin) < 0 || window.top !== window) return;
          var saved = $data;
          function fields() {
            function visible(selector) {
              return Array.from(document.querySelectorAll(selector)).find(function(input) {
                return input.type !== 'hidden' && input.getClientRects().length > 0;
              });
            }
            return [visible('#userAccount, #username, #account, input[name="userAccount"], input[name="username"], input[autocomplete="username"]') || visible('input[type="text"], input[type="tel"]'),
              visible('#userPassword, #password, input[name="userPassword"], input[type="password"]')];
          }
          function fill() {
            var f = fields();
            if (!f[0] || !f[1]) return false;
            function set(input, value) {
              input.value = value;
              input.dispatchEvent(new Event('input', {bubbles:true}));
              input.dispatchEvent(new Event('change', {bubbles:true}));
            }
            if (!f[0].value && saved.username) set(f[0], saved.username);
            if (!f[1].value && f[0].value === saved.username && saved.password) set(f[1], saved.password);
            return true;
          }
          if (!fill() && saved.username) {
            var observer = new MutationObserver(function() { if (fill()) observer.disconnect(); });
            observer.observe(document.documentElement, {childList:true, subtree:true});
            setTimeout(function() { observer.disconnect(); }, 15000);
          }
          if (window.__academicRememberInstalled) return;
          window.__academicRememberInstalled = true;
          function capture() {
            var f = fields();
            if (f[0] && f[1] && f[0].value && f[1].value && window.AcademicCredentials) {
              window.AcademicCredentials.postMessage(JSON.stringify({username:f[0].value, password:f[1].value}));
            }
          }
          document.addEventListener('input', capture, true);
          document.addEventListener('change', capture, true);
          document.addEventListener('submit', capture, true);
          document.addEventListener('click', capture, true);
        })();
    """.trimIndent()
}
