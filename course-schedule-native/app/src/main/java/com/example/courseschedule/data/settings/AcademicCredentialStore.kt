package com.example.courseschedule.data.settings

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import org.json.JSONObject

data class AcademicCredentials(val username: String, val password: String)

/** Device-only credentials. The encryption key never leaves Android Keystore. */
class AcademicCredentialStore(context: Context) {
    private val preferences = context.getSharedPreferences("academic_credentials", Context.MODE_PRIVATE)

    val enabled: Boolean get() = preferences.getBoolean("remember", true)

    @Synchronized
    fun setEnabled(remember: Boolean) {
        val editor = preferences.edit().putBoolean("remember", remember)
        if (!remember) editor.remove("encrypted")
        check(editor.commit()) { "账号设置保存失败，请重试" }
    }

    @Synchronized
    fun read(): AcademicCredentials? {
        if (!enabled) return null
        val raw = preferences.getString("encrypted", null) ?: return null
        return runCatching {
            val parts = raw.split(':', limit = 2)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, Base64.decode(parts[0], Base64.NO_WRAP)))
            val json = JSONObject(String(cipher.doFinal(Base64.decode(parts[1], Base64.NO_WRAP)), Charsets.UTF_8))
            AcademicCredentials(json.getString("username"), json.getString("password"))
        }.getOrElse {
            preferences.edit().remove("encrypted").commit()
            null
        }
    }

    @Synchronized
    fun save(credentials: AcademicCredentials) {
        if (!enabled || credentials.username.isBlank() || credentials.password.isBlank()) return
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val json = JSONObject().put("username", credentials.username).put("password", credentials.password)
        val ciphertext = cipher.doFinal(json.toString().toByteArray(Charsets.UTF_8))
        val encoded = Base64.encodeToString(cipher.iv, Base64.NO_WRAP) + ":" +
            Base64.encodeToString(ciphertext, Base64.NO_WRAP)
        check(preferences.edit().putString("encrypted", encoded).commit()) { "账号保存失败，请重试" }
    }

    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build())
        }.generateKey()
    }

    private companion object { const val KEY_ALIAS = "course_schedule_academic_v1" }
}
