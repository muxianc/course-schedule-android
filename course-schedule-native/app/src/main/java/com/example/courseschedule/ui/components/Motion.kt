package com.example.courseschedule.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay

/**
 * 全 App 统一的动效节奏，改这里即可整体调速。
 *
 * 系统「动画时长缩放」设为关闭时，Compose 的 tween / spring 会自动跳到终点，
 * 因此这里不需要额外处理「减少动态效果」。
 */
object Motion {
    /** 每个列表项入场之间的错峰间隔。 */
    const val STAGGER_MS = 45L

    /** 只给前几项加错峰，更靠后的项一起出现，避免长列表等太久。 */
    const val STAGGER_LIMIT = 7

    const val ENTER_MS = 320
    const val SWAP_MS = 260
    val Standard = FastOutSlowInEasing
}

/**
 * 像一张张纸牌依次落下：透明度 0→1、向上浮入并轻微放大。
 * [index] 决定延迟，超过 [Motion.STAGGER_LIMIT] 后不再继续累加。
 */
fun Modifier.staggeredEntrance(
    index: Int,
    offsetPx: Float = 36f,
    seen: MutableSet<Any>? = null,
    key: Any? = null
): Modifier = composed {
    // 在 LazyColumn 里，滚出屏幕再滚回来会重新组合；用 seen 记住已播放过的项，只入场一次。
    val alreadySeen = remember { key != null && seen?.contains(key) == true }
    val progress = remember { Animatable(if (alreadySeen) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (alreadySeen) return@LaunchedEffect
        if (key != null) seen?.add(key)
        delay(index.coerceIn(0, Motion.STAGGER_LIMIT) * Motion.STAGGER_MS)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.78f,
                stiffness = Spring.StiffnessLow
            )
        )
    }
    graphicsLayer {
        val p = progress.value
        alpha = (p * 1.6f).coerceIn(0f, 1f)
        translationY = (1f - p) * offsetPx
        val s = 0.97f + 0.03f * p
        scaleX = s
        scaleY = s
    }
}

/** 页面级的一次性淡入，用于标题块等不属于列表的内容。 */
@Composable
fun rememberEntranceAlpha(delayMs: Long = 0L): Float {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(delayMs)
        a.animateTo(1f, tween(Motion.ENTER_MS, easing = Motion.Standard))
    }
    return a.value
}
