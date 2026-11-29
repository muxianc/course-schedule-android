package com.example.courseschedule.data.settings

enum class AcademicAutoSyncStatus {
    WAITING,
    COMPLETE,
    PARTIAL,
    LOGIN_REQUIRED,
    UNAVAILABLE
}

internal data class AcademicStoredState(
    val snapshot: String,
    val lastSyncAt: Long,
    val autoSyncEnabled: Boolean,
    val autoSyncStatus: AcademicAutoSyncStatus
)
