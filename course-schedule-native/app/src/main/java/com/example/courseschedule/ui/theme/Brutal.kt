package com.example.courseschedule.ui.theme

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 「新粗野主义」外观：墨黑粗描边 + 不模糊的硬阴影（向右下偏移）。只在「活力撞色」下生效，
 * 「纸质文具」下 [Brutal.enabled] 为 false，所有描边回到各处原来的细线，[hardShadow] 什么都不画。
 *
 * 数值取自网站 CSS：描边 1.6px（重点卡片 2.4px），卡片阴影 4px，按钮 3px，小徽标 2px。
 * 浅色：描边与阴影都是 #14151A；深色：描边 #3B3E48、阴影纯黑（与网站暗色主题一致）。
 */
@Immutable
data class BrutalColors(val enabled: Boolean, val edge: Color, val shade: Color)

internal val LightBrutalColors = BrutalColors(enabled = true, edge = Color(0xFF14151A), shade = Color(0xFF14151A))
internal val DarkBrutalColors = BrutalColors(enabled = true, edge = Color(0xFF3B3E48), shade = Color(0xFF000000))
internal val NoBrutalColors = BrutalColors(enabled = false, edge = Color.Transparent, shade = Color.Transparent)

internal val LocalBrutalColors = staticCompositionLocalOf { NoBrutalColors }

object Brutal {
    val EdgeWidth: Dp = 1.6.dp
    val StrongEdgeWidth: Dp = 2.4.dp
    val CardShadow: Dp = 4.dp
    val ButtonShadow: Dp = 3.dp
    val BadgeShadow: Dp = 2.dp
    val ButtonShape: Shape = RoundedCornerShape(12.dp)

    /** 当前是否是活力撞色（要画粗描边和硬阴影）。 */
    val enabled: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalBrutalColors.current.enabled

    /** 描边色：浅色墨黑，深色是比卡片亮一档的灰。 */
    val edge: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalBrutalColors.current.edge

    /** 硬阴影色。 */
    val shade: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalBrutalColors.current.shade

    /** 活力撞色的粗描边。只在确定是活力撞色时直接用；不确定时用 [borderOr]。 */
    @Composable
    @ReadOnlyComposable
    fun border(width: Dp = EdgeWidth): BorderStroke = BorderStroke(width, LocalBrutalColors.current.edge)

    /** 活力撞色返回粗描边，纸质文具返回 [fallback]（也就是这个位置原来的描边，可以是 null）。 */
    @Composable
    @ReadOnlyComposable
    fun borderOr(fallback: BorderStroke?, width: Dp = EdgeWidth): BorderStroke? =
        if (LocalBrutalColors.current.enabled) BorderStroke(width, LocalBrutalColors.current.edge) else fallback
}

/**
 * 在 [shape] 右下方画一块偏移 [offset] 的实色「硬阴影」。纸质文具风格下不画、也不占位置。
 *
 * - 阴影画在控件自己的边界里：这个修饰符会在右边和下边各留出 [offset] 的位置给阴影，
 *   后面的内容（卡片背景、描边）画在剩下的区域。所以不会被 animateContentSize、列表、
 *   横向滚动等父容器裁掉，代价是控件看起来会窄 / 矮 [offset]。
 * - 只画露在形状外面的那一截（ClipOp.Difference），半透明的卡片底下不会透出黑块；
 * - 传入 [interactionSource] 时，按下会把内容往右下「压进」阴影里，和网站 :active 效果一致。
 * - [visible] 为 false 时照样留出阴影的位置但不画（例如已结束的课程），保证和旁边的卡片右边对齐。
 * - 放在尺寸修饰符（size / fillMaxWidth / height）之前时，尺寸里包含阴影；放在之后时，阴影额外占位。
 */
fun Modifier.hardShadow(
    shape: Shape,
    offset: Dp = Brutal.CardShadow,
    interactionSource: InteractionSource? = null,
    enabled: Boolean = true,
    color: Color = Color.Unspecified,
    visible: Boolean = true
): Modifier = if (!enabled || offset <= 0.dp) {
    this
} else {
    this.then(
        Modifier.composed {
            val brutal = LocalBrutalColors.current
            if (!brutal.enabled) {
                Modifier
            } else {
                val shade = if (color.isSpecified) color else brutal.shade
                val pressed = visible && interactionSource?.collectIsPressedAsState()?.value == true
                val sink by animateDpAsState(
                    targetValue = if (pressed) offset - 1.dp else 0.dp,
                    animationSpec = tween(durationMillis = 90),
                    label = "hard_shadow_sink"
                )
                Modifier
                    // 阴影固定在右下；内容按下时往阴影方向移动，把阴影挡住
                    .drawBehind {
                        if (!visible) return@drawBehind
                        val off = offset.toPx()
                        val inner = Size(size.width - off, size.height - off)
                        if (inner.width > 0f && inner.height > 0f) {
                            val outline = shape.createOutline(inner, layoutDirection, this).toPath()
                            val sinkPx = sink.toPx()
                            // 挖掉的区域往里缩 1dp，阴影垫到描边下面：
                            // 两条抗锯齿边如果正好重合，会在描边和阴影之间漏出一道浅色细缝
                            val tuck = 1.dp.toPx().coerceAtMost(minOf(inner.width, inner.height) / 4f)
                            val hole = shape.createOutline(
                                Size(inner.width - tuck * 2, inner.height - tuck * 2),
                                layoutDirection,
                                this
                            ).toPath()
                            val content = Path().apply { addPath(hole, Offset(sinkPx + tuck, sinkPx + tuck)) }
                            clipPath(content, clipOp = ClipOp.Difference) {
                                translate(left = off, top = off) {
                                    drawPath(outline, color = shade)
                                }
                            }
                        }
                    }
                    .graphicsLayer {
                        val px = sink.toPx()
                        translationX = px
                        translationY = px
                    }
                    .padding(end = offset, bottom = offset)
            }
        }
    )
}

private fun Outline.toPath(): Path = when (this) {
    is Outline.Rectangle -> Path().apply { addRect(rect) }
    is Outline.Rounded -> Path().apply { addRoundRect(roundRect) }
    is Outline.Generic -> path
}
