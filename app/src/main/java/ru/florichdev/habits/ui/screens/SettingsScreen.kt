package ru.florichdev.habits.ui.screens

import android.net.Uri
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.florichdev.habits.BuildConfig
import ru.florichdev.habits.data.update.GitHubReleaseInfo
import ru.florichdev.habits.data.update.UpdateCheckResult
import ru.florichdev.habits.domain.model.AccentPreset
import ru.florichdev.habits.domain.model.AppIconStyle
import ru.florichdev.habits.domain.model.AppLanguage
import ru.florichdev.habits.domain.model.CardDensity
import ru.florichdev.habits.domain.model.CornerStyle
import ru.florichdev.habits.domain.model.ThemeMode
import ru.florichdev.habits.domain.model.UiScale
import ru.florichdev.habits.ui.components.ColorPickerDialog
import ru.florichdev.habits.ui.components.ExpressiveCard
import ru.florichdev.habits.ui.components.ExpressiveGroupPos
import ru.florichdev.habits.ui.components.ExpressiveIconBadge
import ru.florichdev.habits.ui.components.ExpressiveSectionHeader
import ru.florichdev.habits.ui.components.LiquidPillChip
import ru.florichdev.habits.ui.components.argbToHex6
import ru.florichdev.habits.ui.i18n.LocalStrings
import ru.florichdev.habits.ui.i18n.cornerLabel
import ru.florichdev.habits.ui.i18n.densityLabel
import ru.florichdev.habits.ui.i18n.scaleLabel
import ru.florichdev.habits.ui.i18n.themeLabel
import ru.florichdev.habits.ui.theme.LocalSemanticColors
import ru.florichdev.habits.ui.theme.LocalUiTokens
import ru.florichdev.habits.ui.theme.contrastingOnColor
import ru.florichdev.habits.ui.theme.swatchColor
import ru.florichdev.habits.ui.util.AppIconManager
import ru.florichdev.habits.ui.util.DateFormatting
import ru.florichdev.habits.ui.viewmodel.HabitsUiState
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: HabitsUiState,
    updateState: UpdateCheckResult,
    onSetTheme: (ThemeMode) -> Unit,
    onSetAmoled: (Boolean) -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
    onSetAccentPreset: (AccentPreset) -> Unit,
    onSetCustomAccent: (Long?) -> Unit,
    onPreviewGlassIntensity: (Float) -> Unit,
    onCommitGlassIntensity: (Float) -> Unit,
    onSetUiScale: (UiScale) -> Unit,
    onSetCornerStyle: (CornerStyle) -> Unit,
    onSetCardDensity: (CardDensity) -> Unit,
    onRequestAppIconChange: (AppIconStyle) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetCutoffHour: (Int) -> Unit,
    onSetAutoCheckUpdates: (Boolean) -> Unit,
    onCheckUpdatesNow: () -> Unit,
    onOpenReleaseDialog: (GitHubReleaseInfo) -> Unit,
    onOpenUrl: (String) -> Unit,
    onRestoreArchived: (Long) -> Unit,
    onDeleteArchived: (Long) -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onExportCsv: () -> Unit,
    onPickSafFolder: () -> Unit,
    onRunSafBackupNow: () -> Unit,
    onClearSafFolder: () -> Unit
) {
    val strings = LocalStrings.current
    val isEn = strings.appTitle == "HabitTrack"
    val sem = LocalSemanticColors.current
    val tokens = LocalUiTokens.current
    val context = LocalContext.current
    val s = state.settings
    val supportsDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val sampleSystemDate = remember(state.today) {
        DateFormatting.formatSystemShortDate(context, state.today)
    }
    val realActiveIcon = remember(s.appIconStyle) {
        runCatching { AppIconManager.getActiveIcon(context) }.getOrDefault(s.appIconStyle)
    }

    var showCustomColorDialog by remember { mutableStateOf(false) }
    var pendingDeleteHabitId by remember { mutableStateOf<Long?>(null) }
    var showAdvancedAppearance by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = strings.settingsTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            )
        }

        // =========================================================================
        // 1. APPEARANCE, LIQUID GLASS & ICON CUSTOMIZATION
        // =========================================================================
        item { ExpressiveSectionHeader(strings.appearanceSection) }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                // Theme Mode
                ExpressiveCard(position = ExpressiveGroupPos.TOP) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ExpressiveIconBadge(Icons.Rounded.Star)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            strings.themeTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK).forEach { m ->
                            val selected = s.themeMode == m || (m == ThemeMode.DARK && s.themeMode == ThemeMode.AMOLED)
                            LiquidPillChip(
                                text = strings.themeLabel(m),
                                selected = selected,
                                onClick = { onSetTheme(m) }
                            )
                        }
                    }
                }

                // Liquid Glass Transparency Slider (0% Off .. 100% Crystal Glass, silky 120fps preview)
                ExpressiveCard(position = ExpressiveGroupPos.MIDDLE) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            strings.glassTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f).padding(end = 10.dp)
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = if (tokens.isDark) 0.22f else 0.14f))
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${(s.glassIntensity * 100f).roundToInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = strings.glassDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Slider(
                        value = s.glassIntensity,
                        onValueChange = onPreviewGlassIntensity,
                        onValueChangeFinished = { onCommitGlassIntensity(s.glassIntensity) },
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = sem.emptyCell
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val presets = listOf(
                            0f to strings.glassOff,
                            0.3f to strings.glassLight,
                            0.6f to strings.glassMedium,
                            1.0f to strings.glassMax
                        )
                        presets.forEach { (v, lbl) ->
                            LiquidPillChip(
                                text = lbl,
                                selected = abs(s.glassIntensity - v) < 0.08f,
                                onClick = { onCommitGlassIntensity(v) },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                // Pure Black AMOLED Switch
                ExpressiveCard(position = ExpressiveGroupPos.MIDDLE) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 14.dp)) {
                            Text(
                                strings.amoledTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = strings.amoledDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = s.amoledBlack, onCheckedChange = onSetAmoled)
                    }
                }

                // Dynamic Wallpaper Colors Switch (Android 12+)
                if (supportsDynamic) {
                    ExpressiveCard(position = ExpressiveGroupPos.MIDDLE) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 14.dp)) {
                                Text(
                                    strings.dynamicColorTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = strings.dynamicColorDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = s.dynamicColor, onCheckedChange = onSetDynamicColor)
                        }
                    }
                }

                // Custom Accent Palette + 2D Color Picker & HEX
                if (!supportsDynamic || !s.dynamicColor) {
                    ExpressiveCard(position = ExpressiveGroupPos.MIDDLE, horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = strings.accentPaletteTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(14.dp))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AccentPreset.entries.forEach { preset ->
                                val selected = s.customAccentArgb == null && s.accentPreset == preset
                                val col = preset.swatchColor()
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(col)
                                        .border(
                                            width = if (selected) 3.dp else 0.dp,
                                            color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                            shape = CircleShape
                                        )
                                        .clickable { onSetAccentPreset(preset) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = preset.name,
                                            tint = contrastingOnColor(col),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        val customColor = s.customAccentArgb?.let { Color(it) }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (customColor != null) customColor.copy(alpha = 0.20f)
                                    else sem.emptyCell
                                )
                                .border(
                                    width = if (customColor != null) 2.dp else 1.dp,
                                    color = customColor ?: MaterialTheme.colorScheme.outlineVariant,
                                    shape = CircleShape
                                )
                                .clickable { showCustomColorDialog = true }
                                .padding(horizontal = 18.dp, vertical = 10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(
                                            brush = if (customColor != null) {
                                                Brush.linearGradient(listOf(customColor, customColor))
                                            } else {
                                                Brush.sweepGradient(
                                                    listOf(
                                                        Color(0xFFFF0055),
                                                        Color(0xFFFFBB00),
                                                        Color(0xFF00E676),
                                                        Color(0xFF00B0FF),
                                                        Color(0xFFAA00FF),
                                                        Color(0xFFFF0055)
                                                    )
                                                )
                                            }
                                        )
                                )
                                Spacer(Modifier.width(9.dp))
                                Text(
                                    text = if (s.customAccentArgb != null) {
                                        "${strings.customColorBtn} · #${argbToHex6(s.customAccentArgb)}"
                                    } else {
                                        strings.customColorBtn
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontFamily = if (s.customAccentArgb != null) FontFamily.Monospace else FontFamily.Default,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Collapsible Advanced Appearance toggle (UI Scale, Corner Style, Density, App Icon)
                ExpressiveCard(
                    position = if (showAdvancedAppearance) ExpressiveGroupPos.MIDDLE else ExpressiveGroupPos.BOTTOM,
                    modifier = Modifier.clickable { showAdvancedAppearance = !showAdvancedAppearance }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = if (isEn) "Advanced" else "Дополнительно",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (isEn) "Scale, corner roundness, density & app icon" else "Масштаб, скругление, плотность и иконка",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = if (showAdvancedAppearance) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // UI Scale, Corner Style, Density & App Icon (expanded)
                AnimatedVisibility(visible = showAdvancedAppearance) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        ExpressiveCard(position = ExpressiveGroupPos.MIDDLE) {
                    Text(
                        strings.uiScaleTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        UiScale.entries.forEach { sc ->
                            LiquidPillChip(
                                text = strings.scaleLabel(sc),
                                selected = s.uiScale == sc,
                                onClick = { onSetUiScale(sc) }
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Text(
                        strings.cornerStyleTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CornerStyle.entries.forEach { cs ->
                            LiquidPillChip(
                                text = strings.cornerLabel(cs),
                                selected = s.cornerStyle == cs,
                                onClick = { onSetCornerStyle(cs) }
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Text(
                        strings.densityTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CardDensity.entries.forEach { d ->
                            LiquidPillChip(
                                text = strings.densityLabel(d),
                                selected = s.cardDensity == d,
                                onClick = { onSetCardDensity(d) }
                            )
                        }
                    }
                }

                // 8 Switchable App Icons (2 centered rows of 4, NO text titles under icons!)
                ExpressiveCard(position = ExpressiveGroupPos.BOTTOM) {
                    Text(
                        strings.appIconTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = strings.appIconDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        AppIconStyle.entries.chunked(4).forEach { rowStyles ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                rowStyles.forEach { style ->
                                    val selected = realActiveIcon == style
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(
                                                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = if (tokens.isDark) 0.22f else 0.16f)
                                                else Color.Transparent
                                            )
                                            .clickable {
                                                if (!selected) onRequestAppIconChange(style)
                                            }
                                            .padding(6.dp)
                                    ) {
                                        IconPreviewSwatch(style = style, selected = selected)
                                    }
                                }
                            }
                        }
                    }
                }
                    }
                }
            }
        }

        // =========================================================================
        // 2. LANGUAGE & CALENDAR
        // =========================================================================
        item { ExpressiveSectionHeader(strings.calendarAndLangSection) }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ExpressiveCard(position = ExpressiveGroupPos.TOP) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ExpressiveIconBadge(Icons.Rounded.Settings)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            strings.languageTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LiquidPillChip(
                            text = strings.langSystem,
                            selected = s.language == AppLanguage.SYSTEM,
                            onClick = { onSetLanguage(AppLanguage.SYSTEM) }
                        )
                        LiquidPillChip(
                            text = "Русский",
                            selected = s.language == AppLanguage.RU,
                            onClick = { onSetLanguage(AppLanguage.RU) }
                        )
                        LiquidPillChip(
                            text = "English",
                            selected = s.language == AppLanguage.EN,
                            onClick = { onSetLanguage(AppLanguage.EN) }
                        )
                    }
                }

                ExpressiveCard(position = ExpressiveGroupPos.BOTTOM) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ExpressiveIconBadge(Icons.Rounded.DateRange)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                strings.dayCutoffTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = strings.dayCutoffDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        (0..5).forEach { h ->
                            LiquidPillChip(
                                text = "${h.toString().padStart(2, '0')}:00",
                                selected = s.dayCutoffHour == h,
                                onClick = { onSetCutoffHour(h) },
                                contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "${strings.dateFormatHint} $sampleSystemDate",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // =========================================================================
        // 3. BACKUP, EXPORT & ARCHIVE
        // =========================================================================
        item { ExpressiveSectionHeader(strings.backupTitle) }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ExpressiveCard(position = ExpressiveGroupPos.TOP) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val todayEp = state.today.toEpochDay()
                        val lastBackup = s.lastBackupEpochDay
                        val daysSinceBackup = lastBackup?.let { todayEp - it }
                        val lastBackupLabel = if (lastBackup != null) {
                            val dStr = DateFormatting.formatSystemShortDate(context, java.time.LocalDate.ofEpochDay(lastBackup))
                            if (isEn) "Last JSON backup: $dStr" else "Последний JSON-бэкап: $dStr"
                        } else {
                            if (isEn) "No manual JSON backup saved yet" else "Резервная копия JSON ещё не сохранялась"
                        }
                        Text(
                            text = lastBackupLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (state.activeHabits.isNotEmpty() && (daysSinceBackup == null || daysSinceBackup >= 14L)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(sem.frozen.copy(alpha = 0.14f))
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = if (daysSinceBackup == null) {
                                        if (isEn) "Tip: save a local JSON backup to protect your habit history."
                                        else "Совет: сохраните локальный JSON-бэкап, чтобы защитить историю."
                                    } else {
                                        if (isEn) "Reminder: $daysSinceBackup d since last backup. Consider saving a fresh copy."
                                        else "Напоминание: прошло $daysSinceBackup дн. без бэкапа. Стоит обновить копию."
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = sem.frozen
                                )
                            }
                        }

                        FilledTonalButton(
                            onClick = onExportJson,
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth().height(46.dp)
                        ) {
                            Text(strings.exportJson, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        }
                        OutlinedButton(
                            onClick = onImportJson,
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth().height(46.dp)
                        ) {
                            Text(strings.importJson, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                        }
                        OutlinedButton(
                            onClick = onExportCsv,
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth().height(46.dp)
                        ) {
                            Text(strings.exportCsv, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                        }

                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (isEn) "Weekly Auto-Backup (local SAF folder)" else "Автобэкап раз в неделю (локальная папка)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val safSummary = if (s.safBackupTreeUri != null) {
                            val decoded = Uri.decode(s.safBackupTreeUri).substringAfterLast(':').ifBlank { s.safBackupTreeUri }
                            val lastSaf = s.lastSafBackupEpochDay?.let {
                                DateFormatting.formatSystemShortDate(context, java.time.LocalDate.ofEpochDay(it))
                            }
                            if (isEn) {
                                "Folder: $decoded (keeps last 5 files)" + (lastSaf?.let { " · Last: $it" } ?: "")
                            } else {
                                "Папка: $decoded (ротация 5 файлов)" + (lastSaf?.let { " · Посл.: $it" } ?: "")
                            }
                        } else {
                            if (isEn) "Not configured. Automatically rotates last 5 JSON files locally."
                            else "Не настроено. Локально хранит 5 последних JSON-файлов."
                        }
                        Text(
                            text = safSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onPickSafFolder,
                                shape = CircleShape,
                                modifier = Modifier.weight(1f).height(44.dp)
                            ) {
                                Text(
                                    if (s.safBackupTreeUri == null) {
                                        if (isEn) "Pick folder" else "Выбрать папку"
                                    } else {
                                        if (isEn) "Change" else "Сменить"
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (s.safBackupTreeUri != null) {
                                OutlinedButton(
                                    onClick = onRunSafBackupNow,
                                    shape = CircleShape,
                                    modifier = Modifier.weight(1f).height(44.dp)
                                ) {
                                    Text(if (isEn) "Run now" else "Сейчас", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = onClearSafFolder,
                                    shape = CircleShape,
                                    modifier = Modifier.height(44.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = if (isEn) "Disable auto-backup" else "Отключить автобэкап",
                                        tint = sem.missed
                                    )
                                }
                            }
                        }
                    }
                }

                ExpressiveCard(position = ExpressiveGroupPos.BOTTOM) {
                    Text(
                        strings.archivedTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                    if (state.archivedHabits.isEmpty()) {
                        Text(
                            text = strings.noArchived,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        state.archivedHabits.forEach { h ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = h.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { onRestoreArchived(h.id) }) { Text(strings.restore) }
                                TextButton(onClick = { pendingDeleteHabitId = h.id }) {
                                    Text(strings.delete, color = sem.missed)
                                }
                            }
                        }
                    }
                }
            }
        }

        // =========================================================================
        // 4. UPDATES & ABOUT
        // =========================================================================
        item { ExpressiveSectionHeader(strings.updatesSection) }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (BuildConfig.ENABLE_UPDATER) {
                    ExpressiveCard(position = ExpressiveGroupPos.TOP) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ExpressiveIconBadge(Icons.Rounded.Refresh)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${strings.currentVersionLabel}: v${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "GitHub · ${BuildConfig.GITHUB_REPO}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 14.dp)) {
                                Text(
                                    strings.autoCheckUpdatesTitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = strings.autoCheckUpdatesDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = s.autoCheckUpdates, onCheckedChange = onSetAutoCheckUpdates)
                        }

                        Spacer(Modifier.height(14.dp))

                        Button(
                            onClick = onCheckUpdatesNow,
                            enabled = updateState !is UpdateCheckResult.Checking,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp)
                        ) {
                            if (updateState is UpdateCheckResult.Checking) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    strings.checkingUpdates,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Text(
                                    strings.checkUpdatesBtn,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        when (updateState) {
                            is UpdateCheckResult.UpToDate -> {
                                Text(
                                    text = "✓ ${strings.updateUpToDate} (v${updateState.currentVersion})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            is UpdateCheckResult.UpdateAvailable -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = if (tokens.isDark) 0.22f else 0.14f))
                                        .clickable { onOpenReleaseDialog(updateState.release) }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${strings.updateAvailableTitle}: ${updateState.release.tagName} →",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                            is UpdateCheckResult.Error -> {
                                Text(
                                    text = "${strings.updateErrorPrefix}${updateState.message}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = sem.missed,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            else -> {}
                        }
                    }

                    ExpressiveCard(position = ExpressiveGroupPos.BOTTOM) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ExpressiveIconBadge(Icons.Rounded.Info)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    strings.openGithubRepo,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = strings.githubPrivacyDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = { onOpenUrl("https://github.com/${BuildConfig.GITHUB_REPO}") },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp)
                        ) {
                            Text(
                                text = "github.com/${BuildConfig.GITHUB_REPO}",
                                style = MaterialTheme.typography.labelLarge,
                                fontSize = 12.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    ExpressiveCard(position = ExpressiveGroupPos.SINGLE) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ExpressiveIconBadge(Icons.Rounded.Info)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${strings.offlinePrivacyTitle} · v${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = strings.offlinePrivacyDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDeleteHabitId?.let { id ->
        AlertDialog(
            onDismissRequest = { pendingDeleteHabitId = null },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            title = { Text(strings.confirmDeleteTitle) },
            text = { Text(strings.confirmDeleteMsg) },
            confirmButton = {
                TextButton(onClick = {
                    pendingDeleteHabitId = null
                    onDeleteArchived(id)
                }) {
                    Text(strings.delete, color = sem.missed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteHabitId = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    if (showCustomColorDialog) {
        val seed = s.customAccentArgb ?: (s.accentPreset.swatchColor().toArgb().toLong() and 0xFFFFFFFFL)
        ColorPickerDialog(
            initialColorArgb = seed,
            title = strings.colorPickerTitle,
            hexLabel = strings.hexCodeLabel,
            confirmText = strings.save,
            cancelText = strings.cancel,
            onDismiss = { showCustomColorDialog = false },
            onConfirm = { chosenArgb ->
                onSetCustomAccent(chosenArgb)
                showCustomColorDialog = false
            }
        )
    }
}

@Composable
private fun IconPreviewSwatch(style: AppIconStyle, selected: Boolean) {
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(17.dp))
            .border(if (selected) 2.5.dp else 1.dp, borderColor, RoundedCornerShape(17.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.5f

            when (style) {
                AppIconStyle.EXPRESSIVE_2026 -> {
                    drawRect(Color(0xFFECFDF8))
                    val path = Path()
                    val rBase = w * 0.34f
                    val amp = w * 0.028f
                    for (i in 0..180) {
                        val a = (i / 180.0) * 2.0 * PI
                        val r = rBase + cos(a * 8.0).toFloat() * amp
                        val x = cx + cos(a).toFloat() * r
                        val y = cy + sin(a).toFloat() * r
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    path.close()
                    drawPath(
                        path = path,
                        brush = Brush.linearGradient(
                            colors = listOf(Color(0xFF10E5B2), Color(0xFF06B6D4), Color(0xFF2563EB))
                        )
                    )
                    drawCheck(w, h, Color.White, w * 0.09f)
                }

                AppIconStyle.LIQUID_GLASS -> {
                    drawRect(
                        brush = Brush.linearGradient(
                            listOf(Color(0xFF0C2442), Color(0xFF1A1744), Color(0xFF0A3A4A))
                        )
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xCC38BDF8), Color.Transparent),
                            center = Offset(w * 0.28f, h * 0.26f),
                            radius = w * 0.42f
                        ),
                        radius = w * 0.42f,
                        center = Offset(w * 0.28f, h * 0.26f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xCCA855F7), Color.Transparent),
                            center = Offset(w * 0.76f, h * 0.74f),
                            radius = w * 0.44f
                        ),
                        radius = w * 0.44f,
                        center = Offset(w * 0.76f, h * 0.74f)
                    )
                    drawCircle(
                        brush = Brush.linearGradient(
                            listOf(Color(0x66FFFFFF), Color(0x22E0F2FE), Color(0x447DD3FC))
                        ),
                        radius = w * 0.34f,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = Color(0xCCFFFFFF),
                        radius = w * 0.34f,
                        center = Offset(cx, cy),
                        style = Stroke(width = w * 0.03f)
                    )
                    drawCheck(w, h, Color.White, w * 0.085f)
                }

                AppIconStyle.METAL -> {
                    drawRect(
                        brush = Brush.linearGradient(
                            listOf(Color(0xFF475569), Color(0xFF1E293B), Color(0xFF334155), Color(0xFF0F172A))
                        )
                    )
                    drawCircle(
                        brush = Brush.linearGradient(
                            listOf(Color(0xFFF8FAFC), Color(0xFF94A3B8), Color(0xFFE2E8F0), Color(0xFF64748B))
                        ),
                        radius = w * 0.33f,
                        center = Offset(cx, cy),
                        style = Stroke(width = w * 0.08f)
                    )
                    drawCheck(w, h, Color(0xFFF8FAFC), w * 0.085f)
                }

                AppIconStyle.GOOGLE_QUAD -> {
                    drawRect(Color.White)
                    val pad = w * 0.19f
                    val arcSize = Size(w - pad * 2, h - pad * 2)
                    val sw = Stroke(width = w * 0.09f, cap = StrokeCap.Round)
                    drawArc(Color(0xFF4285F4), -90f, 72f, false, Offset(pad, pad), arcSize, style = sw)
                    drawArc(Color(0xFF34A853), 10f, 80f, false, Offset(pad, pad), arcSize, style = sw)
                    drawArc(Color(0xFFFBBC05), 112f, 72f, false, Offset(pad, pad), arcSize, style = sw)
                    drawArc(Color(0xFFEA4335), 206f, 48f, false, Offset(pad, pad), arcSize, style = sw)
                    drawCheck(w, h, Color(0xFF1E293B), w * 0.085f)
                }

                AppIconStyle.SUNSET -> {
                    drawRect(Color(0xFFFDF2F8))
                    val pad = w * 0.16f
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            listOf(Color(0xFF7C3AED), Color(0xFFEC4899), Color(0xFFFB7185))
                        ),
                        topLeft = Offset(pad, pad),
                        size = Size(w - pad * 2, h - pad * 2),
                        cornerRadius = CornerRadius(w * 0.22f, w * 0.22f)
                    )
                    drawCheck(w, h, Color.White, w * 0.085f)
                }

                AppIconStyle.NEON_CYBER -> {
                    drawRect(Color(0xFF090D16))
                    val pad = w * 0.20f
                    drawArc(
                        brush = Brush.linearGradient(
                            listOf(Color(0xFF00F5D4), Color(0xFF38BDF8), Color(0xFFC084FC))
                        ),
                        startAngle = -40f,
                        sweepAngle = 310f,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = Size(w - pad * 2, h - pad * 2),
                        style = Stroke(width = w * 0.08f, cap = StrokeCap.Round)
                    )
                    drawCheck(w, h, Color(0xFFECFEFF), w * 0.082f)
                }

                AppIconStyle.VELVET_GOLD -> {
                    drawRect(Color(0xFF14100B))
                    val pad = w * 0.17f
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            listOf(Color(0xFFFEF08A), Color(0xFFF59E0B), Color(0xFFB45309))
                        ),
                        topLeft = Offset(pad, pad),
                        size = Size(w - pad * 2, h - pad * 2),
                        cornerRadius = CornerRadius(w * 0.20f, w * 0.20f)
                    )
                    drawCheck(w, h, Color(0xFF1A130B), w * 0.085f)
                }

                AppIconStyle.AMOLED -> {
                    drawRect(Color.Black)
                    val pad = w * 0.20f
                    drawArc(
                        color = Color(0xFF2DD4BF),
                        startAngle = -40f,
                        sweepAngle = 310f,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = Size(w - pad * 2, h - pad * 2),
                        style = Stroke(width = w * 0.075f, cap = StrokeCap.Round)
                    )
                    drawCheck(w, h, Color(0xFFF8FAFC), w * 0.078f)
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCheck(
    w: Float,
    h: Float,
    color: Color,
    strokeWidth: Float
) {
    val chk = Path().apply {
        moveTo(w * 0.35f, h * 0.515f)
        lineTo(w * 0.455f, h * 0.62f)
        lineTo(w * 0.67f, h * 0.395f)
    }
    drawPath(
        path = chk,
        color = color,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}
