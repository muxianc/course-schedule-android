package com.example.courseschedule

import androidx.test.platform.app.InstrumentationRegistry
import com.example.courseschedule.data.settings.AcademicCredentialStore
import com.example.courseschedule.data.settings.AcademicCredentials
import org.junit.Assert.*
import org.junit.Test

class AcademicCredentialStoreTest {
    @Test fun encryptedCredentialsSurviveRecreationAndCanBeForgotten() {
        // Instrumentation runs under the target UID; isolate test preferences explicitly.
        val targetContext = InstrumentationRegistry.getInstrumentation().targetContext
        val context = object : android.content.ContextWrapper(targetContext) {
            override fun getSharedPreferences(name: String, mode: Int): android.content.SharedPreferences =
                super.getSharedPreferences("credential_storage_test", mode)
        }
        val store = AcademicCredentialStore(context)
        val credentials = AcademicCredentials("test-student", "local-test-password")
        try {
            store.setEnabled(true)
            store.save(credentials)
            assertEquals(credentials, AcademicCredentialStore(context).read())
            val raw = context.getSharedPreferences("academic_credentials", 0).getString("encrypted", "")!!
            assertFalse(raw.contains(credentials.password))
            assertFalse(raw.contains(credentials.username))
            store.setEnabled(false)
            assertNull(AcademicCredentialStore(context).read())
            assertFalse(AcademicCredentialStore(context).enabled)
        } finally {
            store.setEnabled(false)
            targetContext.deleteSharedPreferences("credential_storage_test")
        }
    }
}
