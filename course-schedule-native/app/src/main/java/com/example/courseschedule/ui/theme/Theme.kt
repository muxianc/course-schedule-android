package com.example.courseschedule.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.courseschedule.R
import com.example.courseschedule.domain.AppStyle

/*
 * 两套界面风格，用户在「我的 · 外观」里选择（AppStyle，保存在 DataStore 的 app_style）：
 *
 * 活力撞色（默认）：亮蓝、亮黄与墨黑的高对比配色。
 *   配色：浅灰蓝底 #F3F4F8 + 白卡片，主色亮蓝 #2F5BFF，亮黄 #FFC83D 只标记「今天 / 当前选中」，墨黑 #14151A 做正文；
 *   夜晚近黑底 #0F1013，蓝提亮为 #7D9BFF，黄为 #FFCF5C。
 *   网站的黄和红直接做小字对比度不够：tertiary（星标、成绩等文字/图标）浅色下用加深的琥珀 #8A5A00，
 *   error 浅色下用 #C9363B（网站 #E5484D 在白底上只有 3.9:1）。
 *   外观：墨黑粗描边 + 硬阴影（见 Brutal.kt），标题用得意黑（Smiley Sans）。
 *
 * 纸质文具：2.2.1 及以前的样子。方格本纸色打底，钢笔墨水蓝主色，荧光笔黄标记「今天 / 当前选中」，
 *   衬线标题，细描边、无硬阴影。
 *
 * 两套都分浅色 / 深色，语义层级相同；正文与主要文字对比度均 >= 4.5:1。
 */

// ---------- 活力撞色 ----------
private val VibrantLightColors = lightColorScheme(
    primary = Color(0xFF2F5BFF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE6ECFF),
    onPrimaryContainer = Color(0xFF1A3BB8),
    secondary = Color(0xFF5F626C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEEF0F6),
    onSecondaryContainer = Color(0xFF14151A),
    tertiary = Color(0xFF8A5A00),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFC83D),
    onTertiaryContainer = Color(0xFF14151A),
    background = Color(0xFFF3F4F8),
    onBackground = Color(0xFF14151A),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFEEF0F6),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFEEF0F6),
    surfaceContainerHigh = Color(0xFFE7E9F0),
    surfaceContainerHighest = Color(0xFFDFE1E8),
    onSurface = Color(0xFF14151A),
    onSurfaceVariant = Color(0xFF5F626C),
    outline = Color(0xFF80838E),
    outlineVariant = Color(0xFFDFE1E8),
    error = Color(0xFFC9363B),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFDECEC),
    onErrorContainer = Color(0xFF8C1D22),
    inverseSurface = Color(0xFF14151A),
    inverseOnSurface = Color(0xFFF3F4F8),
    inversePrimary = Color(0xFF7D9BFF),
    surfaceTint = Color(0xFF2F5BFF),
    scrim = Color(0xFF000000)
)

private val VibrantDarkColors = darkColorScheme(
    primary = Color(0xFF7D9BFF),
    onPrimary = Color(0xFF0B1230),
    primaryContainer = Color(0xFF1D2547),
    onPrimaryContainer = Color(0xFFDDE5FF),
    secondary = Color(0xFFA3A6B0),
    onSecondary = Color(0xFF191A1F),
    secondaryContainer = Color(0xFF23252C),
    onSecondaryContainer = Color(0xFFF1F1F3),
    tertiary = Color(0xFFFFCF5C),
    onTertiary = Color(0xFF14151A),
    tertiaryContainer = Color(0xFF382E14),
    onTertiaryContainer = Color(0xFFFFE7A6),
    background = Color(0xFF0F1013),
    onBackground = Color(0xFFF1F1F3),
    surface = Color(0xFF191A1F),
    surfaceVariant = Color(0xFF23252C),
    surfaceContainerLowest = Color(0xFF0B0C0E),
    surfaceContainerLow = Color(0xFF15161A),
    surfaceContainer = Color(0xFF191A1F),
    surfaceContainerHigh = Color(0xFF23252C),
    surfaceContainerHighest = Color(0xFF2D2F37),
    onSurface = Color(0xFFF1F1F3),
    onSurfaceVariant = Color(0xFFA3A6B0),
    outline = Color(0xFF767A85),
    outlineVariant = Color(0xFF2D2F37),
    error = Color(0xFFFF7B7F),
    onError = Color(0xFF3A0A0C),
    errorContainer = Color(0xFF331A1C),
    onErrorContainer = Color(0xFFFFD9DA),
    inverseSurface = Color(0xFFF1F1F3),
    inverseOnSurface = Color(0xFF191A1F),
    inversePrimary = Color(0xFF2F5BFF),
    surfaceTint = Color(0xFF7D9BFF),
    scrim = Color(0xFF000000)
)

// ---------- 纸质文具（2.2.1 原配色） ----------
private val PaperLightColors = lightColorScheme(
    primary = Color(0xFF2C4A7C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDDE5F3),
    onPrimaryContainer = Color(0xFF14284A),
    secondary = Color(0xFF5B6270),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE6E8EC),
    onSecondaryContainer = Color(0xFF262B36),
    tertiary = Color(0xFF7A5C00),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF8E9A8),
    onTertiaryContainer = Color(0xFF3A2D00),
    background = Color(0xFFF3F4EF),
    onBackground = Color(0xFF1D2230),
    surface = Color(0xFFFAFAF6),
    surfaceVariant = Color(0xFFE6E8E1),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFAF6),
    surfaceContainer = Color(0xFFEDEEE8),
    surfaceContainerHigh = Color(0xFFE6E8E1),
    surfaceContainerHighest = Color(0xFFDFE1D9),
    onSurface = Color(0xFF1D2230),
    onSurfaceVariant = Color(0xFF5B6270),
    outline = Color(0xFF8A909B),
    outlineVariant = Color(0xFFD9DBD3),
    error = Color(0xFFB3382C),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDA),
    onErrorContainer = Color(0xFF410E0B),
    inverseSurface = Color(0xFF2A2F3B),
    inverseOnSurface = Color(0xFFEDEEF2),
    inversePrimary = Color(0xFFA9C0EA),
    surfaceTint = Color(0xFF2C4A7C),
    scrim = Color(0xFF000000)
)

private val PaperDarkColors = darkColorScheme(
    primary = Color(0xFFA9C0EA),
    onPrimary = Color(0xFF112243),
    primaryContainer = Color(0xFF26365A),
    onPrimaryContainer = Color(0xFFDDE5F7),
    secondary = Color(0xFFB4BAC6),
    onSecondary = Color(0xFF232832),
    secondaryContainer = Color(0xFF2B303A),
    onSecondaryContainer = Color(0xFFDCE0E8),
    tertiary = Color(0xFFE6D28C),
    onTertiary = Color(0xFF3A2D00),
    tertiaryContainer = Color(0xFF4A3C0A),
    onTertiaryContainer = Color(0xFFF8E9A8),
    background = Color(0xFF14161B),
    onBackground = Color(0xFFE6E8EC),
    surface = Color(0xFF1A1D23),
    surfaceVariant = Color(0xFF2A2F37),
    surfaceContainerLowest = Color(0xFF0F1115),
    surfaceContainerLow = Color(0xFF1E2127),
    surfaceContainer = Color(0xFF23272E),
    surfaceContainerHigh = Color(0xFF2A2F37),
    surfaceContainerHighest = Color(0xFF333840),
    onSurface = Color(0xFFE6E8EC),
    onSurfaceVariant = Color(0xFFA9B0BB),
    outline = Color(0xFF7C8491),
    outlineVariant = Color(0xFF343A44),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    inverseSurface = Color(0xFFE6E8EC),
    inverseOnSurface = Color(0xFF23272E),
    inversePrimary = Color(0xFF2C4A7C),
    surfaceTint = Color(0xFFA9C0EA),
    scrim = Color(0xFF000000)
)

/** 纸质文具：圆角按层级递增，纸片/便签偏小，整页卡片略大。 */
private val PaperShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

/** 活力撞色：和网站一样更圆一些（卡片 18dp、按钮 12dp）。 */
private val VibrantShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

/** 衬线体：纸质文具风格的日期、标题与数字。 */
val PaperSerif: FontFamily = FontFamily.Serif

/**
 * 得意黑（Smiley Sans，SIL OFL 1.1）：活力撞色的标题字体，文件在 res/font/smiley_sans.ttf。
 * 字体只有一个字重，这里把同一个文件登记到常用字重上，页面里写 FontWeight.Bold 时不会再被系统加粗一遍。
 * 字体里没有的字（生僻字）系统会自动用默认字体补上。
 */
val VibrantDisplay: FontFamily = FontFamily(
    Font(R.font.smiley_sans, FontWeight.Normal),
    Font(R.font.smiley_sans, FontWeight.Medium),
    Font(R.font.smiley_sans, FontWeight.SemiBold),
    Font(R.font.smiley_sans, FontWeight.Bold),
    Font(R.font.smiley_sans, FontWeight.ExtraBold)
)

private fun appTypography(display: FontFamily): Typography {
    val base = Typography()
    return Typography(
        displaySmall = base.displaySmall.copy(fontFamily = display, fontWeight = FontWeight.Bold),
        headlineLarge = base.headlineLarge.copy(fontFamily = display, fontWeight = FontWeight.Bold),
        headlineMedium = base.headlineMedium.copy(fontFamily = display, fontWeight = FontWeight.Bold),
        headlineSmall = base.headlineSmall.copy(fontFamily = display, fontWeight = FontWeight.Bold),
        titleLarge = base.titleLarge.copy(fontFamily = display, fontWeight = FontWeight.Bold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold)
    )
}

private val PaperTypography = appTypography(PaperSerif)
private val VibrantTypography = appTypography(VibrantDisplay)

/** 顶栏与页面同为底色，不再浮起一层不同的底色。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun paperTopBarColors(): TopAppBarColors = TopAppBarDefaults.topAppBarColors(
    containerColor = MaterialTheme.colorScheme.background,
    scrolledContainerColor = MaterialTheme.colorScheme.background,
    navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
    titleContentColor = MaterialTheme.colorScheme.onBackground,
    actionIconContentColor = MaterialTheme.colorScheme.primary
)

private val LocalAppDarkTheme = staticCompositionLocalOf { false }
private val LocalAppStyle = staticCompositionLocalOf { AppStyle.DEFAULT }

/**
 * 当前 App 实际使用的深浅色。用户可以在「我的 · 外观」里固定浅色或深色，
 * 所以界面里不要再直接调用 isSystemInDarkTheme()，而是用这个函数。
 */
@Composable
@ReadOnlyComposable
fun isAppInDarkTheme(): Boolean = LocalAppDarkTheme.current

/** 当前界面风格。 */
@Composable
@ReadOnlyComposable
fun currentAppStyle(): AppStyle = LocalAppStyle.current

/** 当前风格的标题字体：活力撞色为得意黑，纸质文具为衬线体。页面里需要单独指定标题字体时用它。 */
val AppDisplayFont: FontFamily
    @Composable
    @ReadOnlyComposable
    get() = if (LocalAppStyle.current == AppStyle.VIBRANT) VibrantDisplay else PaperSerif

@Composable
fun CourseScheduleTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    style: AppStyle = AppStyle.DEFAULT,
    content: @Composable () -> Unit
) {
    val vibrant = style == AppStyle.VIBRANT
    val colors = when {
        vibrant && darkTheme -> VibrantDarkColors
        vibrant -> VibrantLightColors
        darkTheme -> PaperDarkColors
        else -> PaperLightColors
    }
    val brutal = when {
        !vibrant -> NoBrutalColors
        darkTheme -> DarkBrutalColors
        else -> LightBrutalColors
    }
    CompositionLocalProvider(
        LocalAppDarkTheme provides darkTheme,
        LocalAppStyle provides style,
        LocalBrutalColors provides brutal
    ) {
        MaterialTheme(
            colorScheme = colors,
            typography = if (vibrant) VibrantTypography else PaperTypography,
            shapes = if (vibrant) VibrantShapes else PaperShapes,
            content = content
        )
    }
}
