package com.example.courseschedule.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * 记录「现在离开会丢东西」的页面：没保存的课程编辑、设置，或正在进行的教务同步。
 * 从小组件跳转前先问一下用户，避免直接把这些页面关掉。
 */
@Stable
class LeaveGuard {
    private val reasons = mutableStateMapOf<Any, String>()

    /** 离开会丢失什么；为 null 表示可以直接离开。 */
    val reason: String? get() = reasons.values.firstOrNull()

    internal fun set(owner: Any, reason: String?) {
        if (reason == null) reasons.remove(owner) else reasons[owner] = reason
    }
}

val LocalLeaveGuard = staticCompositionLocalOf { LeaveGuard() }

/** 页面在 [reason] 不为 null 期间阻止直接离开；页面关闭时自动解除。 */
@Composable
fun GuardLeaving(reason: String?) {
    val guard = LocalLeaveGuard.current
    val owner = remember { Any() }
    DisposableEffect(guard, reason) {
        guard.set(owner, reason)
        onDispose { guard.set(owner, null) }
    }
}
