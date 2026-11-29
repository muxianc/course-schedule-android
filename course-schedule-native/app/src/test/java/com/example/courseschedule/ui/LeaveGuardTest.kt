package com.example.courseschedule.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LeaveGuardTest {
    @Test
    fun reasonIsClearedPerOwner() {
        val guard = LeaveGuard()
        val editor = Any()
        val sync = Any()

        guard.set(editor, "课程的修改还没保存")
        guard.set(sync, "教务正在同步")
        guard.set(editor, null)
        assertEquals("教务正在同步", guard.reason)

        guard.set(sync, null)
        assertNull(guard.reason)
    }
}
