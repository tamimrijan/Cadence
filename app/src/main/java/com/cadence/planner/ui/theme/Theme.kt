package com.cadence.planner.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.cadence.planner.R
import com.cadence.planner.domain.ThemeMode

val InterFontFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

/**
 * Minimalist flagship palette: Obsidian Ink on Warm Paper (Light) and
 * Crisp Ivory on Matte Charcoal (Dark). Clean neutral surfaces let
 * course colors, deadlines, and status badges stand out with high clarity.
 */
private val LightColors = lightColorScheme(
    primary = Color(0xFF18181B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE7E7E2),
    onPrimaryContainer = Color(0xFF18181B),
    secondary = Color(0xFF52525B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFECECE8),
    onSecondaryContainer = Color(0xFF27272A),
    tertiary = Color(0xFF9A5B13),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFAF0DC),
    onTertiaryContainer = Color(0xFF3D2200),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFEECEB),
    onErrorContainer = Color(0xFF7F1D1D),
    background = Color(0xFFF4F4F1),
    onBackground = Color(0xFF141416),
    surface = Color(0xFFF4F4F1),
    onSurface = Color(0xFF141416),
    surfaceVariant = Color(0xFFE7E7E2),
    onSurfaceVariant = Color(0xFF57575F),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAF9F7),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFECECE8),
    surfaceContainerHighest = Color(0xFFE3E3DE),
    outline = Color(0xFF71717A),
    outlineVariant = Color(0xFFDCDCD6),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFF4F4F5),
    onPrimary = Color(0xFF111113),
    primaryContainer = Color(0xFF27272C),
    onPrimaryContainer = Color(0xFFF4F4F5),
    secondary = Color(0xFFA1A1AA),
    onSecondary = Color(0xFF18181B),
    secondaryContainer = Color(0xFF232329),
    onSecondaryContainer = Color(0xFFE4E4E7),
    tertiary = Color(0xFFF3C37A),
    onTertiary = Color(0xFF382200),
    tertiaryContainer = Color(0xFF332614),
    onTertiaryContainer = Color(0xFFFAF0DC),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF3B1818),
    onErrorContainer = Color(0xFFFEE2E2),
    background = Color(0xFF0B0B0D),
    onBackground = Color(0xFFF4F4F5),
    surface = Color(0xFF0B0B0D),
    onSurface = Color(0xFFF4F4F5),
    surfaceVariant = Color(0xFF242429),
    onSurfaceVariant = Color(0xFFA1A1AA),
    surfaceContainerLowest = Color(0xFF070709),
    surfaceContainerLow = Color(0xFF121215),
    surfaceContainer = Color(0xFF16161A),
    surfaceContainerHigh = Color(0xFF1F1F25),
    surfaceContainerHighest = Color(0xFF282830),
    outline = Color(0xFF63636E),
    outlineVariant = Color(0xFF2A2A32),
)

@Immutable
data class StatusColors(
    val overdue: Color,
    val onOverdue: Color,
    val overdueContainer: Color,
    val onOverdueContainer: Color,
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val examEvent: Color,
    val examEventOnSelected: Color,
    val examEventContainer: Color,
    val onExamEventContainer: Color,
    val assignmentEvent: Color,
    val assignmentEventOnSelected: Color,
    val assignmentEventContainer: Color,
    val onAssignmentEventContainer: Color,
    val classEvent: Color,
    val classEventOnSelected: Color,
    val classEventContainer: Color,
    val onClassEventContainer: Color,
)

private val LightStatusColors = StatusColors(
    overdue = Color(0xFFDC2626),
    onOverdue = Color(0xFFFFFFFF),
    overdueContainer = Color(0xFFFEECEB),
    onOverdueContainer = Color(0xFF7F1D1D),
    success = Color(0xFF15803D),
    onSuccess = Color(0xFFFFFFFF),
    successContainer = Color(0xFFE6F6EC),
    onSuccessContainer = Color(0xFF14532D),
    warning = Color(0xFFB45309),
    warningContainer = Color(0xFFFEF3C7),
    onWarningContainer = Color(0xFF78350F),
    examEvent = Color(0xFFD93848),
    examEventOnSelected = Color(0xFFFB7185),
    examEventContainer = Color(0xFFFFE4E8),
    onExamEventContainer = Color(0xFF9F1239),
    assignmentEvent = Color(0xFF2563EB),
    assignmentEventOnSelected = Color(0xFF60A5FA),
    assignmentEventContainer = Color(0xFFEFF6FF),
    onAssignmentEventContainer = Color(0xFF1D4ED8),
    classEvent = Color(0xFF0D9488),
    classEventOnSelected = Color(0xFF2DD4BF),
    classEventContainer = Color(0xFFE6FAF5),
    onClassEventContainer = Color(0xFF0F766E),
)

private val DarkStatusColors = StatusColors(
    overdue = Color(0xFFF87171),
    onOverdue = Color(0xFF450A0A),
    overdueContainer = Color(0xFF3B1818),
    onOverdueContainer = Color(0xFFFEE2E2),
    success = Color(0xFF4ADE80),
    onSuccess = Color(0xFF052E16),
    successContainer = Color(0xFF132E1E),
    onSuccessContainer = Color(0xFFDCFCE7),
    warning = Color(0xFFFBBF24),
    warningContainer = Color(0xFF332612),
    onWarningContainer = Color(0xFFFEF3C7),
    examEvent = Color(0xFFFB7185),
    examEventOnSelected = Color(0xFFBE123C),
    examEventContainer = Color(0xFF3D161E),
    onExamEventContainer = Color(0xFFFFCBD4),
    assignmentEvent = Color(0xFF60A5FA),
    assignmentEventOnSelected = Color(0xFF1D4ED8),
    assignmentEventContainer = Color(0xFF172554),
    onAssignmentEventContainer = Color(0xFFBFDBFE),
    classEvent = Color(0xFF2DD4BF),
    classEventOnSelected = Color(0xFF0F766E),
    classEventContainer = Color(0xFF112E2B),
    onClassEventContainer = Color(0xFF99F6E4),
)

val LocalStatusColors = staticCompositionLocalOf { LightStatusColors }

/** Balanced jewel-toned course colors that stand out cleanly on neutral surfaces. */
val CoursePalette: List<Long> = listOf(
    0xFF2563EBL, // Crisp Blue
    0xFF059669L, // Emerald
    0xFF7C3AEDL, // Violet
    0xFFD97706L, // Amber
    0xFFDB2777L, // Rose
    0xFF0891B2L, // Cyan
    0xFFEA580CL, // Tangerine
    0xFF4F46E5L, // Indigo
)

val BigNumberStyle = TextStyle(
    fontFamily = InterFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 32.sp,
    lineHeight = 38.sp,
    letterSpacing = (-0.8).sp,
    fontFeatureSettings = "tnum",
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

val AppTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.4).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 19.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.1).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
)

@Composable
fun CadenceTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }
    val statusColors = if (darkTheme) DarkStatusColors else LightStatusColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalStatusColors provides statusColors) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            shapes = AppShapes,
            typography = AppTypography,
            content = content,
        )
    }
}
