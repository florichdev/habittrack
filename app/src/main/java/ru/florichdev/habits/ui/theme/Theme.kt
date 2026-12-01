package ru.florichdev.habits.ui.theme

import android.app.Activity
import android.graphics.Color as AndroidColor
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import ru.florichdev.habits.R
import ru.florichdev.habits.domain.model.AccentPreset
import ru.florichdev.habits.domain.model.ThemeMode
import ru.florichdev.habits.domain.model.UserSettings

val MontserratFontFamily = FontFamily(
    Font(R.font.montserrat_regular, FontWeight.Normal),
    Font(R.font.montserrat_medium, FontWeight.Medium),
    Font(R.font.montserrat_semibold, FontWeight.SemiBold),
    Font(R.font.montserrat_bold, FontWeight.Bold),
    Font(R.font.montserrat_extrabold, FontWeight.ExtraBold)
)

data class HabitSemanticColors(
    val done: Color,
    val minDone: Color,
    val frozen: Color,
    val missed: Color,
    val emptyCell: Color,
    val cardSurface: Color,
    val cardSurfaceElevated: Color,
    val subtleOutline: Color
)

data class UiTokens(
    val scale: Float = 1f,
    val cardRadius: Dp = 24.dp,
    val innerRadius: Dp = 7.dp,
    val bubbleRadius: Dp = 12.dp,
    val cardPadding: Dp = 20.dp,
    val cardHorizontalPadding: Dp = 20.dp,
    val cardVerticalPadding: Dp = 18.dp,
    val itemGap: Dp = 14.dp,
    val bubbleSize: Dp = 38.dp,
    val glassIntensity: Float = 0.60f,
    val isDark: Boolean = true,
    val useAmoled: Boolean = false
)

val LocalSemanticColors = staticCompositionLocalOf {
    HabitSemanticColors(
        done = Color(0xFF00BFA5),
        minDone = Color(0xFFF59E0B),
        frozen = Color(0xFF38BDF8),
        missed = Color(0xFFFB7185),
        emptyCell = Color(0xFF1F2B38),
        cardSurface = Color(0xFF161F29),
        cardSurfaceElevated = Color(0xFF1F2B38),
        subtleOutline = Color(0xFF283747)
    )
}

val LocalUiTokens = staticCompositionLocalOf { UiTokens() }

val HabitPaletteColors = listOf(
    0xFF00BFA5L,
    0xFF0EA5E9L,
    0xFF6366F1L,
    0xFFA855F7L,
    0xFFEC4899L,
    0xFFF97316L,
    0xFF22C55EL,
    0xFFEAB308L
)

fun AccentPreset.swatchColor(): Color = when (this) {
    AccentPreset.EMERALD -> Color(0xFF00BFA5)
    AccentPreset.OCEAN -> Color(0xFF0EA5E9)
    AccentPreset.INDIGO -> Color(0xFF6366F1)
    AccentPreset.VIOLET -> Color(0xFFA855F7)
    AccentPreset.CORAL -> Color(0xFFEC4899)
    AccentPreset.AMBER -> Color(0xFFF97316)
    AccentPreset.MINT -> Color(0xFF22C55E)
    AccentPreset.MONOCHROME -> Color(0xFF64748B)
}

fun contrastingOnColor(bg: Color): Color =
    if (bg.luminance() > 0.42f) Color(0xFF061312) else Color(0xFFFFFFFF)

private data class AccentTones(
    val pLight: Color,
    val pContLight: Color,
    val onPContLight: Color,
    val pDark: Color,
    val pContDark: Color,
    val onPContDark: Color
)

private fun tonesFromCustomArgb(argb: Long): AccentTones {
    val hsv = FloatArray(3)
    AndroidColor.colorToHSV(argb.toInt(), hsv)
    val h = hsv[0]
    val s = hsv[1]

    fun c(sat: Float, v: Float): Color {
        val i = AndroidColor.HSVToColor(floatArrayOf(h, sat.coerceIn(0f, 1f), v.coerceIn(0f, 1f)))
        return Color(i.toLong() and 0xFFFFFFFFL)
    }

    val isAchromatic = s < 0.08f
    return if (isAchromatic) {
        AccentTones(
            pLight = Color(0xFF334155),
            pContLight = Color(0xFFE2E8F0),
            onPContLight = Color(0xFF0F172A),
            pDark = Color(0xFFCBD5E1),
            pContDark = Color(0xFF334155),
            onPContDark = Color(0xFFF8FAFC)
        )
    } else {
        AccentTones(
            pLight = c((s * 0.92f).coerceAtLeast(0.58f), 0.72f),
            pContLight = c((s * 0.24f).coerceIn(0.12f, 0.28f), 0.97f),
            onPContLight = c((s * 0.95f).coerceAtLeast(0.55f), 0.24f),
            pDark = c((s * 0.78f).coerceIn(0.45f, 0.88f), 0.92f),
            pContDark = c((s * 0.82f).coerceIn(0.45f, 0.88f), 0.34f),
            onPContDark = c((s * 0.22f).coerceIn(0.10f, 0.26f), 0.97f)
        )
    }
}

private fun buildColorScheme(tones: AccentTones, dark: Boolean): ColorScheme {
    val (pLight, pContLight, onPContLight, pDark, pContDark, onPContDark) = tones
    return if (dark) {
        darkColorScheme(
            primary = pDark,
            onPrimary = contrastingOnColor(pDark),
            primaryContainer = pContDark,
            onPrimaryContainer = onPContDark,
            secondary = pDark.copy(alpha = 0.85f),
            onSecondary = contrastingOnColor(pDark),
            secondaryContainer = pContDark.copy(alpha = 0.72f),
            onSecondaryContainer = onPContDark,
            background = Color(0xFF0B1016),
            onBackground = Color(0xFFF1F5F9),
            surface = Color(0xFF161F29),
            onSurface = Color(0xFFF1F5F9),
            surfaceVariant = Color(0xFF1F2B38),
            onSurfaceVariant = Color(0xFF9EB0C0),
            surfaceContainerLowest = Color(0xFF090D12),
            surfaceContainerLow = Color(0xFF121922),
            surfaceContainer = Color(0xFF161F29),
            surfaceContainerHigh = Color(0xFF1F2B38),
            surfaceContainerHighest = Color(0xFF283747),
            outline = Color(0xFF3A4E61),
            outlineVariant = Color(0xFF273545),
            error = Color(0xFFFB7185)
        )
    } else {
        lightColorScheme(
            primary = pLight,
            onPrimary = contrastingOnColor(pLight),
            primaryContainer = pContLight,
            onPrimaryContainer = onPContLight,
            secondary = pLight.copy(alpha = 0.88f),
            onSecondary = contrastingOnColor(pLight),
            secondaryContainer = pContLight.copy(alpha = 0.72f),
            onSecondaryContainer = onPContLight,
            background = Color(0xFFEAF1F7),
            onBackground = Color(0xFF0F172A),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFFE4EDF5),
            onSurfaceVariant = Color(0xFF4E6070),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF8FBFE),
            surfaceContainer = Color(0xFFFFFFFF),
            surfaceContainerHigh = Color(0xFFF0F6FB),
            surfaceContainerHighest = Color(0xFFE0EAF3),
            outline = Color(0xFFCBD5E1),
            outlineVariant = Color(0xFFD6E2EC),
            error = Color(0xFFE11D48)
        )
    }
}

private fun presetScheme(preset: AccentPreset, dark: Boolean): ColorScheme {
    val tones = when (preset) {
        AccentPreset.EMERALD -> AccentTones(
            Color(0xFF00A892), Color(0xFFD0FAF1), Color(0xFF003830),
            Color(0xFF00D4B8), Color(0xFF0B3E39), Color(0xFF9BFCEB)
        )
        AccentPreset.OCEAN -> AccentTones(
            Color(0xFF0284C7), Color(0xFFD2ECFF), Color(0xFF002642),
            Color(0xFF38BDF8), Color(0xFF0B3A5B), Color(0xFFCDEAFF)
        )
        AccentPreset.INDIGO -> AccentTones(
            Color(0xFF4F46E5), Color(0xFFE0E2FF), Color(0xFF141164),
            Color(0xFF818CF8), Color(0xFF25286B), Color(0xFFE0E2FF)
        )
        AccentPreset.VIOLET -> AccentTones(
            Color(0xFF9333EA), Color(0xFFF0E1FF), Color(0xFF320660),
            Color(0xFFC084FC), Color(0xFF431870), Color(0xFFF0E1FF)
        )
        AccentPreset.CORAL -> AccentTones(
            Color(0xFFE11D48), Color(0xFFFFDCE5), Color(0xFF4A0419),
            Color(0xFFFB7185), Color(0xFF6B142C), Color(0xFFFFDCE5)
        )
        AccentPreset.AMBER -> AccentTones(
            Color(0xFFD97706), Color(0xFFFFE7C2), Color(0xFF3B1E00),
            Color(0xFFFBBF24), Color(0xFF5A3504), Color(0xFFFFE7C2)
        )
        AccentPreset.MINT -> AccentTones(
            Color(0xFF16A34A), Color(0xFFDCFCE7), Color(0xFF052E16),
            Color(0xFF4ADE80), Color(0xFF124727), Color(0xFFDCFCE7)
        )
        AccentPreset.MONOCHROME -> AccentTones(
            Color(0xFF334155), Color(0xFFE2E8F0), Color(0xFF0F172A),
            Color(0xFFCBD5E1), Color(0xFF293545), Color(0xFFF1F5F9)
        )
    }
    return buildColorScheme(tones, dark)
}

private fun scaledTypography(factor: Float): Typography {
    fun s(base: Float) = (base * factor).sp
    return Typography(
        headlineMedium = TextStyle(fontFamily = MontserratFontFamily, fontSize = s(23f), lineHeight = s(30f), fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.4).sp),
        headlineSmall = TextStyle(fontFamily = MontserratFontFamily, fontSize = s(20f), lineHeight = s(26f), fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.3).sp),
        titleLarge = TextStyle(fontFamily = MontserratFontFamily, fontSize = s(17.5f), lineHeight = s(24f), fontWeight = FontWeight.Bold, letterSpacing = (-0.1).sp),
        titleMedium = TextStyle(fontFamily = MontserratFontFamily, fontSize = s(15f), lineHeight = s(21f), fontWeight = FontWeight.Bold),
        titleSmall = TextStyle(fontFamily = MontserratFontFamily, fontSize = s(12.5f), lineHeight = s(18f), fontWeight = FontWeight.ExtraBold, letterSpacing = 0.2.sp),
        bodyLarge = TextStyle(fontFamily = MontserratFontFamily, fontSize = s(14.5f), lineHeight = s(21f), fontWeight = FontWeight.Normal),
        bodyMedium = TextStyle(fontFamily = MontserratFontFamily, fontSize = s(13.5f), lineHeight = s(19.5f), fontWeight = FontWeight.Normal),
        bodySmall = TextStyle(fontFamily = MontserratFontFamily, fontSize = s(12f), lineHeight = s(17f), fontWeight = FontWeight.Normal),
        labelLarge = TextStyle(fontFamily = MontserratFontFamily, fontSize = s(12.5f), lineHeight = s(17.5f), fontWeight = FontWeight.SemiBold),
        labelMedium = TextStyle(fontFamily = MontserratFontFamily, fontSize = s(11.5f), lineHeight = s(15.5f), fontWeight = FontWeight.SemiBold),
        labelSmall = TextStyle(fontFamily = MontserratFontFamily, fontSize = s(10.5f), lineHeight = s(14f), fontWeight = FontWeight.Medium)
    )
}

/**
 * Luminous ambient Liquid Glass aurora backdrop rendered behind the app Scaffold.
 * Scales smoothly with glassIntensity (0f = clean flat background, 1f = vivid crystal depth).
 */
@Composable
fun LiquidGlassBackdrop(modifier: Modifier = Modifier) {
    val tokens = LocalUiTokens.current
    val cs = MaterialTheme.colorScheme
    val g = tokens.glassIntensity.coerceIn(0f, 1f)

    Box(modifier = modifier.fillMaxSize().background(cs.background)) {
        if (g > 0.01f) {
            val orbScale = if (tokens.useAmoled) g * 0.42f else g
            val primaryOrbAlpha = (if (tokens.isDark) 0.34f else 0.26f) * orbScale
            val secondaryOrbAlpha = (if (tokens.isDark) 0.26f else 0.20f) * orbScale
            val accentColor = cs.primary
            val complementColor = if (tokens.isDark) Color(0xFF6366F1) else Color(0xFF6366F1)

            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentColor.copy(alpha = primaryOrbAlpha), Color.Transparent),
                        center = Offset(w * 0.12f, h * 0.08f),
                        radius = w * 0.90f
                    ),
                    radius = w * 0.90f,
                    center = Offset(w * 0.12f, h * 0.08f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(complementColor.copy(alpha = secondaryOrbAlpha), Color.Transparent),
                        center = Offset(w * 0.90f, h * 0.34f),
                        radius = w * 0.82f
                    ),
                    radius = w * 0.82f,
                    center = Offset(w * 0.90f, h * 0.34f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentColor.copy(alpha = secondaryOrbAlpha * 0.85f), Color.Transparent),
                        center = Offset(w * 0.28f, h * 0.84f),
                        radius = w * 0.85f
                    ),
                    radius = w * 0.85f,
                    center = Offset(w * 0.28f, h * 0.84f)
                )
            }
        }
    }
}

@Composable
fun HabitTrackTheme(
    settings: UserSettings,
    glassIntensityOverride: Float? = null,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val sysDark = isSystemInDarkTheme()
    val isDark = when (settings.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
        ThemeMode.SYSTEM -> sysDark
    }
    val useAmoled = isDark && (settings.amoledBlack || settings.themeMode == ThemeMode.AMOLED)

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val ctrl = WindowCompat.getInsetsController(window, view)
                ctrl.isAppearanceLightStatusBars = !isDark
                ctrl.isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    val baseScheme = when {
        settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        settings.customAccentArgb != null -> {
            buildColorScheme(tonesFromCustomArgb(settings.customAccentArgb), isDark)
        }
        else -> {
            presetScheme(settings.accentPreset, isDark)
        }
    }

    val colorScheme = if (useAmoled) {
        baseScheme.copy(
            background = Color(0xFF000000),
            onBackground = Color(0xFFF1F5F9),
            surface = Color(0xFF0E1319),
            onSurface = Color(0xFFF1F5F9),
            surfaceContainerLowest = Color(0xFF000000),
            surfaceContainerLow = Color(0xFF0B0F14),
            surfaceContainer = Color(0xFF10151B),
            surfaceContainerHigh = Color(0xFF181F28),
            surfaceContainerHighest = Color(0xFF202A34),
            surfaceVariant = Color(0xFF171E25),
            outlineVariant = Color(0xFF202B36)
        )
    } else {
        baseScheme
    }

    val semantic = if (isDark) {
        HabitSemanticColors(
            done = colorScheme.primary,
            minDone = Color(0xFFF59E0B),
            frozen = Color(0xFF38BDF8),
            missed = Color(0xFFFB7185),
            emptyCell = if (useAmoled) Color(0xFF1A222B) else Color(0xFF23303E),
            cardSurface = colorScheme.surfaceContainer,
            cardSurfaceElevated = colorScheme.surfaceContainerHigh,
            subtleOutline = colorScheme.outlineVariant
        )
    } else {
        HabitSemanticColors(
            done = colorScheme.primary,
            minDone = Color(0xFFD97706),
            frozen = Color(0xFF0284C7),
            missed = Color(0xFFE11D48),
            emptyCell = Color(0xFFE5EEF5),
            cardSurface = colorScheme.surfaceContainer,
            cardSurfaceElevated = colorScheme.surfaceContainerHigh,
            subtleOutline = colorScheme.outlineVariant
        )
    }

    val scale = settings.uiScale.factor
    val cardRadiusDp = settings.cornerStyle.cardDp.dp
    val basePad = settings.cardDensity.padDp.dp
    // Corner-aware padding guarantees text and buttons never hug curved card borders!
    val safeHorizontalPad = maxOf(basePad, (cardRadiusDp * 0.78f).coerceAtLeast(18.dp))
    val safeVerticalPad = maxOf((basePad - 2.dp).coerceAtLeast(14.dp), (cardRadiusDp * 0.68f).coerceAtLeast(16.dp))
    val activeGlass = (glassIntensityOverride ?: settings.glassIntensity).coerceIn(0f, 1f)

    val uiTokens = UiTokens(
        scale = scale,
        cardRadius = cardRadiusDp,
        innerRadius = settings.cornerStyle.innerDp.dp,
        bubbleRadius = settings.cornerStyle.bubbleDp.dp,
        cardPadding = safeHorizontalPad,
        cardHorizontalPadding = safeHorizontalPad,
        cardVerticalPadding = safeVerticalPad,
        itemGap = settings.cardDensity.gapDp.dp,
        bubbleSize = (38f * scale).dp,
        glassIntensity = activeGlass,
        isDark = isDark,
        useAmoled = useAmoled
    )

    CompositionLocalProvider(
        LocalSemanticColors provides semantic,
        LocalUiTokens provides uiTokens
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = scaledTypography(scale)
        ) {
            CompositionLocalProvider(
                LocalContentColor provides colorScheme.onSurface,
                content = content
            )
        }
    }
}
