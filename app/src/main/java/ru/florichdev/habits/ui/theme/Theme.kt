package ru.florichdev.habits.ui.theme

import android.graphics.Color as AndroidColor
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    val innerRadius: Dp = 6.dp,
    val bubbleRadius: Dp = 12.dp,
    val cardPadding: Dp = 16.dp,
    val itemGap: Dp = 12.dp,
    val bubbleSize: Dp = 38.dp,
    val glassIntensity: Float = 0.55f,
    val isDark: Boolean = true,
    val useAmoled: Boolean = false
)

val LocalSemanticColors = staticCompositionLocalOf {
    HabitSemanticColors(
        done = Color(0xFF00BFA5),
        minDone = Color(0xFFF59E0B),
        frozen = Color(0xFF38BDF8),
        missed = Color(0xFFFB7185),
        emptyCell = Color(0xFF1E262C),
        cardSurface = Color(0xFF141A1E),
        cardSurfaceElevated = Color(0xFF1D262C),
        subtleOutline = Color(0xFF253038)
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
    AccentPreset.OCEAN -> Color(0xFF0284C7)
    AccentPreset.INDIGO -> Color(0xFF4F46E5)
    AccentPreset.VIOLET -> Color(0xFF9333EA)
    AccentPreset.CORAL -> Color(0xFFE11D48)
    AccentPreset.AMBER -> Color(0xFFD97706)
    AccentPreset.MINT -> Color(0xFF16A34A)
    AccentPreset.MONOCHROME -> Color(0xFF64748B)
}

fun contrastingOnColor(bg: Color): Color =
    if (bg.luminance() > 0.42f) Color(0xFF081014) else Color(0xFFFFFFFF)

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
            pLight = c((s * 0.92f).coerceAtLeast(0.55f), 0.68f),
            pContLight = c((s * 0.26f).coerceIn(0.12f, 0.30f), 0.97f),
            onPContLight = c((s * 0.95f).coerceAtLeast(0.55f), 0.24f),
            pDark = c((s * 0.68f).coerceIn(0.35f, 0.78f), 0.95f),
            pContDark = c((s * 0.82f).coerceIn(0.45f, 0.88f), 0.40f),
            onPContDark = c((s * 0.25f).coerceIn(0.10f, 0.28f), 0.97f)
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
            surface = Color(0xFF141B23),
            onSurface = Color(0xFFF1F5F9),
            surfaceVariant = Color(0xFF1F2A36),
            onSurfaceVariant = Color(0xFF9EB0C0),
            surfaceContainerLowest = Color(0xFF090D12),
            surfaceContainerLow = Color(0xFF121820),
            surfaceContainer = Color(0xFF17202A),
            surfaceContainerHigh = Color(0xFF1F2B38),
            surfaceContainerHighest = Color(0xFF283645),
            outline = Color(0xFF334454),
            outlineVariant = Color(0xFF23303C),
            error = Color(0xFFFF8A9B)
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
            background = Color(0xFFEEF4F8),
            onBackground = Color(0xFF0F172A),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFFE3ECF2),
            onSurfaceVariant = Color(0xFF4B5C6B),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF7FAFC),
            surfaceContainer = Color(0xFFFFFFFF),
            surfaceContainerHigh = Color(0xFFE7EFF5),
            surfaceContainerHighest = Color(0xFFDBE6EE),
            outline = Color(0xFFCBD5E1),
            outlineVariant = Color(0xFFDAE4EC),
            error = Color(0xFFDC2626)
        )
    }
}

private fun presetScheme(preset: AccentPreset, dark: Boolean): ColorScheme {
    val tones = when (preset) {
        AccentPreset.EMERALD -> AccentTones(
            Color(0xFF006B5E), Color(0xFFBDF5E8), Color(0xFF00201B),
            Color(0xFF4CE0C6), Color(0xFF005046), Color(0xFFBDF5E8)
        )
        AccentPreset.OCEAN -> AccentTones(
            Color(0xFF006399), Color(0xFFCDE5FF), Color(0xFF001D32),
            Color(0xFF7CC8FF), Color(0xFF004B73), Color(0xFFCDE5FF)
        )
        AccentPreset.INDIGO -> AccentTones(
            Color(0xFF4355B9), Color(0xFFDEE1FF), Color(0xFF00105C),
            Color(0xFFBAC3FF), Color(0xFF293CA0), Color(0xFFDEE1FF)
        )
        AccentPreset.VIOLET -> AccentTones(
            Color(0xFF7C3AED), Color(0xFFEDE0FF), Color(0xFF260058),
            Color(0xFFD5BAFF), Color(0xFF5B21B6), Color(0xFFEDE0FF)
        )
        AccentPreset.CORAL -> AccentTones(
            Color(0xFFBE123C), Color(0xFFFFD9DF), Color(0xFF400010),
            Color(0xFFFF8AA0), Color(0xFF881337), Color(0xFFFFD9DF)
        )
        AccentPreset.AMBER -> AccentTones(
            Color(0xFF9A5600), Color(0xFFFFE0B2), Color(0xFF321900),
            Color(0xFFFFB95C), Color(0xFF753F00), Color(0xFFFFE0B2)
        )
        AccentPreset.MINT -> AccentTones(
            Color(0xFF15803D), Color(0xFFDCFCE7), Color(0xFF052E16),
            Color(0xFF6EE7B7), Color(0xFF166534), Color(0xFFDCFCE7)
        )
        AccentPreset.MONOCHROME -> AccentTones(
            Color(0xFF334155), Color(0xFFE2E8F0), Color(0xFF0F172A),
            Color(0xFFCBD5E1), Color(0xFF334155), Color(0xFFF1F5F9)
        )
    }
    return buildColorScheme(tones, dark)
}

private fun scaledTypography(factor: Float): Typography {
    fun s(base: Float) = (base * factor).sp
    return Typography(
        headlineMedium = TextStyle(fontFamily = MontserratFontFamily, fontSize = s(23f), lineHeight = s(30f), fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.4).sp),
        headlineSmall = TextStyle(fontFamily = MontserratFontFamily, fontSize = s(19.5f), lineHeight = s(26f), fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.2).sp),
        titleLarge = TextStyle(fontFamily = MontserratFontFamily, fontSize = s(17.5f), lineHeight = s(24f), fontWeight = FontWeight.Bold, letterSpacing = (-0.1).sp),
        titleMedium = TextStyle(fontFamily = MontserratFontFamily, fontSize = s(15f), lineHeight = s(21f), fontWeight = FontWeight.SemiBold),
        titleSmall = TextStyle(fontFamily = MontserratFontFamily, fontSize = s(12.5f), lineHeight = s(18f), fontWeight = FontWeight.Bold, letterSpacing = 0.2.sp),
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
 * Scales smoothly with glassIntensity (0f = flat solid background, 1f = vivid crystal depth).
 */
@Composable
fun LiquidGlassBackdrop(modifier: Modifier = Modifier) {
    val tokens = LocalUiTokens.current
    val cs = MaterialTheme.colorScheme
    val g = tokens.glassIntensity.coerceIn(0f, 1f)

    Box(modifier = modifier.fillMaxSize().background(cs.background)) {
        if (g > 0.01f) {
            val orbScale = if (tokens.useAmoled) g * 0.42f else g
            val primaryOrbAlpha = (if (tokens.isDark) 0.30f else 0.24f) * orbScale
            val secondaryOrbAlpha = (if (tokens.isDark) 0.24f else 0.18f) * orbScale
            val accentColor = cs.primary
            val complementColor = if (tokens.isDark) Color(0xFF6366F1) else Color(0xFF38BDF8)

            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentColor.copy(alpha = primaryOrbAlpha), Color.Transparent),
                        center = Offset(w * 0.14f, h * 0.10f),
                        radius = w * 0.85f
                    ),
                    radius = w * 0.85f,
                    center = Offset(w * 0.14f, h * 0.10f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(complementColor.copy(alpha = secondaryOrbAlpha), Color.Transparent),
                        center = Offset(w * 0.88f, h * 0.36f),
                        radius = w * 0.78f
                    ),
                    radius = w * 0.78f,
                    center = Offset(w * 0.88f, h * 0.36f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentColor.copy(alpha = secondaryOrbAlpha * 0.8f), Color.Transparent),
                        center = Offset(w * 0.32f, h * 0.84f),
                        radius = w * 0.80f
                    ),
                    radius = w * 0.80f,
                    center = Offset(w * 0.32f, h * 0.84f)
                )
            }
        }
    }
}

@Composable
fun HabitTrackTheme(
    settings: UserSettings,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val sysDark = isSystemInDarkTheme()
    val isDark = when (settings.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
        ThemeMode.SYSTEM -> sysDark
    }
    val useAmoled = isDark && (settings.amoledBlack || settings.themeMode == ThemeMode.AMOLED)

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
            surface = Color(0xFF0D1014),
            surfaceContainerLowest = Color(0xFF000000),
            surfaceContainerLow = Color(0xFF0B0E12),
            surfaceContainer = Color(0xFF11161C),
            surfaceContainerHigh = Color(0xFF182028),
            surfaceContainerHighest = Color(0xFF202A34),
            surfaceVariant = Color(0xFF171E25),
            outlineVariant = Color(0xFF1E2832)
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
            emptyCell = if (useAmoled) Color(0xFF171E25) else colorScheme.surfaceContainerHigh,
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
            emptyCell = colorScheme.surfaceContainerHigh,
            cardSurface = colorScheme.surfaceContainer,
            cardSurfaceElevated = colorScheme.surfaceContainerHigh,
            subtleOutline = colorScheme.outlineVariant
        )
    }

    val scale = settings.uiScale.factor
    val uiTokens = UiTokens(
        scale = scale,
        cardRadius = settings.cornerStyle.cardDp.dp,
        innerRadius = settings.cornerStyle.innerDp.dp,
        bubbleRadius = settings.cornerStyle.bubbleDp.dp,
        cardPadding = settings.cardDensity.padDp.dp,
        itemGap = settings.cardDensity.gapDp.dp,
        bubbleSize = (38f * scale).dp,
        glassIntensity = settings.glassIntensity.coerceIn(0f, 1f),
        isDark = isDark,
        useAmoled = useAmoled
    )

    CompositionLocalProvider(
        LocalSemanticColors provides semantic,
        LocalUiTokens provides uiTokens
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = scaledTypography(scale),
            content = content
        )
    }
}
