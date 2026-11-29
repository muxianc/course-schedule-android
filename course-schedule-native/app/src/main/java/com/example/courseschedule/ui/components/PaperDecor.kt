package com.example.courseschedule.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 虚线描边：用于「这里还可以放东西」的空位（空节次、空日期），
 * 和实线的真实内容在视觉上区分开，像课程本上留白待填的格子。
 *
 * 必须搭配透明底色的容器使用，否则会被容器自己的背景盖住。
 */
fun Modifier.dashedBorder(
    color: Color,
    cornerRadius: Dp = 14.dp,
    strokeWidth: Dp = 1.dp,
    dash: Dp = 6.dp,
    gap: Dp = 5.dp
): Modifier = drawBehind {
    val sw = strokeWidth.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(sw / 2f, sw / 2f),
        size = Size(size.width - sw, size.height - sw),
        cornerRadius = CornerRadius(cornerRadius.toPx()),
        style = Stroke(
            width = sw,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash.toPx(), gap.toPx()))
        )
    )
}
