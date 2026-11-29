package com.example.courseschedule.ui.academic

import com.example.courseschedule.data.settings.AcademicAutoSyncStatus

internal val AcademicAutoSyncStatus.canRecoverWithConnectedSession: Boolean
    get() = this == AcademicAutoSyncStatus.LOGIN_REQUIRED || this == AcademicAutoSyncStatus.UNAVAILABLE

/** UI-ready information returned by one academic-system page. */
data class AcademicInfoPage(
    val name: String,
    val title: String,
    val rows: List<List<String>>,
    val sections: List<AcademicInfoSection> = emptyList()
)

data class AcademicInfoSection(
    val title: String,
    val rows: List<List<String>>,
    val summary: String = ""
)

data class AcademicLoginUiState(
    val isSyncing: Boolean = false,
    val lastSyncAt: Long = 0L,
    val autoSyncEnabled: Boolean = false,
    val autoSyncStatus: AcademicAutoSyncStatus = AcademicAutoSyncStatus.WAITING,
    val autoSyncSettingError: Boolean = false,
    val username: String = "",
    val password: String = "",
    val captchaCode: String = "",
    val captchaBytes: ByteArray? = null,
    val isLoadingCaptcha: Boolean = false,
    val isLoggingIn: Boolean = false,
    val isProbing: Boolean = false,
    val isLoggedIn: Boolean = false,
    val academicPages: List<AcademicInfoPage> = emptyList(),
    val debugText: String = "",
    val message: String? = null
)
