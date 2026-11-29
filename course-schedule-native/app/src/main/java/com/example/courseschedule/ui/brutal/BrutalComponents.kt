package com.example.courseschedule.ui.brutal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonElevation
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CardElevation
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.courseschedule.ui.theme.Brutal
import com.example.courseschedule.ui.theme.hardShadow

/*
 * 与 Material3 同名、同参数的组件包装。页面里只需把 `import androidx.compose.material3.X`
 * 换成 `import com.example.courseschedule.ui.brutal.X`，调用代码不用改。需要原版时写全名 androidx.compose.material3.X。
 *
 * 「活力撞色」（Brutal.enabled）下统一套上网站的墨黑粗描边 + 硬阴影：
 * - Card：描边一律换成 Brutal.edge，去掉柔和投影，加 4dp 硬阴影，可点击的卡片按下会压进阴影；
 * - Button / FilledTonalButton / OutlinedButton：12dp 圆角、墨黑描边、3dp 硬阴影；禁用时不画阴影；
 *   OutlinedButton 改为白底；调用处传入的 border（如删除按钮的红框）保留；
 * - FilterChip：墨黑描边，选中为亮黄底；
 * - AlertDialog：墨黑描边 + 4dp 硬阴影，去掉色调抬升；
 * - ModalBottomSheet：顶部墨黑描边。
 * 「纸质文具」下所有参数原样交给 Material3，和 2.2.1 一模一样。
 */

private val NoCardElevation: CardElevation
    @Composable get() = CardDefaults.cardElevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        focusedElevation = 0.dp,
        hoveredElevation = 0.dp,
        draggedElevation = 0.dp,
        disabledElevation = 0.dp
    )

@Composable
fun Card(
    modifier: Modifier = Modifier,
    shape: Shape = CardDefaults.shape,
    colors: CardColors = CardDefaults.cardColors(),
    elevation: CardElevation = CardDefaults.cardElevation(),
    border: BorderStroke? = null,
    shadow: Dp = Brutal.CardShadow,
    content: @Composable ColumnScope.() -> Unit
) {
    val brutal = Brutal.enabled
    androidx.compose.material3.Card(
        modifier = modifier.hardShadow(shape, shadow),
        shape = shape,
        colors = colors,
        elevation = if (brutal) NoCardElevation else elevation,
        border = if (brutal) Brutal.border() else border,
        content = content
    )
}

@Composable
fun Card(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = CardDefaults.shape,
    colors: CardColors = CardDefaults.cardColors(),
    elevation: CardElevation = CardDefaults.cardElevation(),
    border: BorderStroke? = null,
    interactionSource: MutableInteractionSource? = null,
    shadow: Dp = Brutal.CardShadow,
    content: @Composable ColumnScope.() -> Unit
) {
    val brutal = Brutal.enabled
    val source = interactionSource ?: remember { MutableInteractionSource() }
    androidx.compose.material3.Card(
        onClick = onClick,
        modifier = modifier.hardShadow(shape, shadow, interactionSource = source, enabled = enabled),
        enabled = enabled,
        shape = shape,
        colors = colors,
        elevation = if (brutal) NoCardElevation else elevation,
        border = if (brutal) Brutal.border() else border,
        interactionSource = source,
        content = content
    )
}


/**
 * Material 按钮可见高度 40dp，但会自己在外面补到 48dp 触摸区（上下各空 4dp）。
 * 硬阴影要贴着「看得见的按钮」画，所以活力撞色下：
 * 外层 Box 接管调用方的 modifier 并保证 48dp 触摸区，里面关掉按钮自带的补齐，阴影只套在按钮本体上。
 * Box 传递最小约束，调用方的 fillMaxWidth / heightIn / weight 照样作用在按钮上。
 */
@Composable
private fun BrutalButtonFrame(
    modifier: Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier.minimumInteractiveComponentSize(),
        contentAlignment = Alignment.Center,
        propagateMinConstraints = true
    ) {
        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
            content()
        }
    }
}

@Composable
private fun brutalButtonBorder(border: BorderStroke?, enabled: Boolean): BorderStroke =
    border ?: if (enabled) {
        Brutal.border()
    } else {
        BorderStroke(Brutal.EdgeWidth, Brutal.edge.copy(alpha = 0.38f))
    }

@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape? = null,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    elevation: ButtonElevation? = ButtonDefaults.buttonElevation(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) {
    val brutal = Brutal.enabled
    val resolvedShape = shape ?: if (brutal) Brutal.ButtonShape else ButtonDefaults.shape
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val button: @Composable (Modifier) -> Unit = { buttonModifier ->
        androidx.compose.material3.Button(
            onClick = onClick,
            modifier = buttonModifier,
            enabled = enabled,
            shape = resolvedShape,
            colors = colors,
            elevation = if (brutal) null else elevation,
            border = if (brutal) brutalButtonBorder(border, enabled) else border,
            contentPadding = contentPadding,
            interactionSource = source,
            content = content
        )
    }
    if (brutal) {
        BrutalButtonFrame(modifier) {
            button(Modifier.hardShadow(resolvedShape, Brutal.ButtonShadow, interactionSource = source, enabled = enabled))
        }
    } else {
        button(modifier)
    }
}

@Composable
fun FilledTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape? = null,
    colors: ButtonColors = ButtonDefaults.filledTonalButtonColors(),
    elevation: ButtonElevation? = ButtonDefaults.filledTonalButtonElevation(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) {
    val brutal = Brutal.enabled
    val resolvedShape = shape ?: if (brutal) Brutal.ButtonShape else ButtonDefaults.filledTonalShape
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val button: @Composable (Modifier) -> Unit = { buttonModifier ->
        androidx.compose.material3.FilledTonalButton(
            onClick = onClick,
            modifier = buttonModifier,
            enabled = enabled,
            shape = resolvedShape,
            colors = colors,
            elevation = if (brutal) null else elevation,
            border = if (brutal) brutalButtonBorder(border, enabled) else border,
            contentPadding = contentPadding,
            interactionSource = source,
            content = content
        )
    }
    if (brutal) {
        BrutalButtonFrame(modifier) {
            button(Modifier.hardShadow(resolvedShape, Brutal.ButtonShadow, interactionSource = source, enabled = enabled))
        }
    } else {
        button(modifier)
    }
}

@Composable
fun OutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape? = null,
    colors: ButtonColors? = null,
    elevation: ButtonElevation? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) {
    val brutal = Brutal.enabled
    val resolvedShape = shape ?: if (brutal) Brutal.ButtonShape else ButtonDefaults.outlinedShape
    val resolvedColors = colors ?: if (brutal) {
        ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surface)
    } else {
        ButtonDefaults.outlinedButtonColors()
    }
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val button: @Composable (Modifier) -> Unit = { buttonModifier ->
        androidx.compose.material3.OutlinedButton(
            onClick = onClick,
            modifier = buttonModifier,
            enabled = enabled,
            shape = resolvedShape,
            colors = resolvedColors,
            elevation = elevation,
            border = if (brutal) brutalButtonBorder(border, enabled) else (border ?: ButtonDefaults.outlinedButtonBorder(enabled)),
            contentPadding = contentPadding,
            interactionSource = source,
            content = content
        )
    }
    if (brutal) {
        BrutalButtonFrame(modifier) {
            button(Modifier.hardShadow(resolvedShape, Brutal.ButtonShadow, interactionSource = source, enabled = enabled))
        }
    } else {
        button(modifier)
    }
}

@Composable
fun FilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    shape: Shape = FilterChipDefaults.shape,
    colors: SelectableChipColors? = null,
    border: BorderStroke? = null,
    interactionSource: MutableInteractionSource? = null
) {
    val brutal = Brutal.enabled
    val scheme = MaterialTheme.colorScheme
    val resolvedColors = colors ?: if (brutal) {
        FilterChipDefaults.filterChipColors(
            containerColor = scheme.surface,
            selectedContainerColor = scheme.tertiaryContainer,
            selectedLabelColor = scheme.onTertiaryContainer,
            selectedLeadingIconColor = scheme.onTertiaryContainer,
            selectedTrailingIconColor = scheme.onTertiaryContainer
        )
    } else {
        FilterChipDefaults.filterChipColors()
    }
    val resolvedBorder = border ?: if (brutal) {
        FilterChipDefaults.filterChipBorder(
            enabled = enabled,
            selected = selected,
            borderColor = Brutal.edge,
            selectedBorderColor = Brutal.edge,
            borderWidth = Brutal.EdgeWidth,
            selectedBorderWidth = Brutal.EdgeWidth
        )
    } else {
        FilterChipDefaults.filterChipBorder(enabled = enabled, selected = selected)
    }
    androidx.compose.material3.FilterChip(
        selected = selected,
        onClick = onClick,
        label = label,
        modifier = modifier,
        enabled = enabled,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        shape = shape,
        colors = resolvedColors,
        border = resolvedBorder,
        interactionSource = interactionSource
    )
}

@Composable
fun AlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    shape: Shape = AlertDialogDefaults.shape,
    containerColor: Color = AlertDialogDefaults.containerColor,
    iconContentColor: Color = AlertDialogDefaults.iconContentColor,
    titleContentColor: Color = AlertDialogDefaults.titleContentColor,
    textContentColor: Color = AlertDialogDefaults.textContentColor,
    tonalElevation: Dp = AlertDialogDefaults.TonalElevation,
    properties: DialogProperties = DialogProperties()
) {
    val brutal = Brutal.enabled
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = confirmButton,
        // 弹窗窗口只有内容那么大；hardShadow 会在右下给阴影留出位置，阴影画在窗口里面
        modifier = if (brutal) {
            modifier
                .hardShadow(shape, Brutal.CardShadow)
                .border(Brutal.EdgeWidth, Brutal.edge, shape)
        } else {
            modifier
        },
        dismissButton = dismissButton,
        icon = icon,
        title = title,
        text = text,
        shape = shape,
        containerColor = containerColor,
        iconContentColor = iconContentColor,
        titleContentColor = titleContentColor,
        textContentColor = textContentColor,
        tonalElevation = if (brutal) 0.dp else tonalElevation,
        properties = properties
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(),
    shape: Shape = BottomSheetDefaults.ExpandedShape,
    content: @Composable ColumnScope.() -> Unit
) {
    val brutal = Brutal.enabled
    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = if (brutal) modifier.border(Brutal.EdgeWidth, Brutal.edge, shape) else modifier,
        sheetState = sheetState,
        shape = shape,
        content = content
    )
}
