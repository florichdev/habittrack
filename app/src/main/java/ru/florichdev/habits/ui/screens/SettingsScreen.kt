package ru.florichdev.habits.ui.screens

import android.os.Build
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import ru.florichdev.habits.ui.components.argbToHex6
import ru.florichdev.habits.ui.i18n.LocalStrings
import ru.florichdev.habits.ui.i18n.cornerLabel
import ru.florichdev.habits.ui.i18n.densityLabel
import ru.florichdev.habits.ui.i18n.scaleLabel
import ru.florichdev.habits.ui.i18n.themeLabel
import ru.florichdev.habits.ui.theme.LocalSemanticColors
import ru.florichdev.habits.ui.theme.contrastingOnColor
import ru.florichdev.habits.ui.theme.swatchColor
import ru.florichdev.habits.ui.util.DateFormatting
import ru.florichdev.habits.ui.viewmodel.HabitsUiState
import kotlin.math.PI
import kotlin.math.cos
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
    onSetUiScale: (UiScale) -> Unit,
    onSetCornerStyle: (CornerStyle) -> Unit,
    onSetCardDensity: (CardDensity) -> Unit,
    onSetAppIcon: (AppIconStyle) -> Unit,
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
    onExportCsv: () -> Unit
) {
    val strings = LocalStrings.current
    val sem = LocalSemanticColors.current
    val context = LocalContext.current
    val s = state.settings
    val supportsDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val sampleSystemDate = remember(state.today) {
        DateFormatting.formatSystemShortDate(context, state.today)
    }

    var showCustomColorDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = strings.settingsTitle,
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            )
        }

        // =========================================================================
        // 1. APPEARANCE & UI CUSTOMIZATION
        // =========================================================================
        item { ExpressiveSectionHeader(strings.appearanceSection) }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                // Theme Mode
                ExpressiveCard(position = ExpressiveGroupPos.TOP) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ExpressiveIconBadge(Icons.Rounded.Star)
                        Spacer(Modifier.width(12.dp))
                        Text(strings.themeTitle, style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK).forEach { m ->
                            val selected = s.themeMode == m || (m == ThemeMode.DARK && s.themeMode == ThemeMode.AMOLED)
                            FilterChip(
                                selected = selected,
                                onClick = { onSetTheme(m) },
                                label = { Text(strings.themeLabel(m), maxLines = 1, softWrap = false) }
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
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(strings.amoledTitle, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = strings.amoledDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = s.amoledBlack, onCheckedChange = onSetAmoled)
                    }
                }

                // Dynamic Material You Switch (Android 12+)
                if (supportsDynamic) {
                    ExpressiveCard(position = ExpressiveGroupPos.MIDDLE) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(strings.dynamicColorTitle, style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(2.dp))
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

                // Custom Accent Palette + Interactive Color Wheel / HEX Picker
                if (!supportsDynamic || !s.dynamicColor) {
                    ExpressiveCard(position = ExpressiveGroupPos.MIDDLE, horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = strings.accentPaletteTitle,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(12.dp))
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
                                            contentDescription = null,
                                            tint = contrastingOnColor(col),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        val customColor = s.customAccentArgb?.let { Color(it) }
                        Surface(
                            shape = CircleShape,
                            color = if (customColor != null) customColor.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .clip(CircleShape)
                                .border(
                                    width = if (customColor != null) 2.dp else 1.dp,
                                    color = customColor ?: MaterialTheme.colorScheme.outlineVariant,
                                    shape = CircleShape
                                )
                                .clickable { showCustomColorDialog = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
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
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (s.customAccentArgb != null) {
                                        "${strings.customColorBtn} · #${argbToHex6(s.customAccentArgb)}"
                                    } else {
                                        strings.customColorBtn
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontFamily = if (s.customAccentArgb != null) FontFamily.Monospace else FontFamily.Default,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // UI Scale, Corner Style & Density (centered chips)
                ExpressiveCard(position = ExpressiveGroupPos.MIDDLE) {
                    Text(strings.uiScaleTitle, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        UiScale.entries.forEach { sc ->
                            FilterChip(
                                selected = s.uiScale == sc,
                                onClick = { onSetUiScale(sc) },
                                label = { Text(strings.scaleLabel(sc), maxLines = 1, softWrap = false) }
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(strings.cornerStyleTitle, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CornerStyle.entries.forEach { cs ->
                            FilterChip(
                                selected = s.cornerStyle == cs,
                                onClick = { onSetCornerStyle(cs) },
                                label = { Text(strings.cornerLabel(cs), maxLines = 1, softWrap = false) }
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(strings.densityTitle, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CardDensity.entries.forEach { d ->
                            FilterChip(
                                selected = s.cardDensity == d,
                                onClick = { onSetCardDensity(d) },
                                label = { Text(strings.densityLabel(d), maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                }

                // App Icon Switcher — 4 centered icon previews WITHOUT text labels beneath!
                ExpressiveCard(position = ExpressiveGroupPos.BOTTOM) {
                    Text(strings.appIconTitle, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = strings.appIconDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIconStyle.entries.forEach { style ->
                            val selected = s.appIconStyle == style
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                        else Color.Transparent
                                    )
                                    .clickable { onSetAppIcon(style) }
                                    .padding(6.dp)
                            ) {
                                IconPreviewSwatch(style = style, selected = selected)
                            }
                        }
                    }
                }
            }
        }

        // =========================================================================
        // 2. LANGUAGE & CALENDAR (CIS Mon–Sun + System Date Format)
        // =========================================================================
        item { ExpressiveSectionHeader(strings.calendarAndLangSection) }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                ExpressiveCard(position = ExpressiveGroupPos.TOP) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ExpressiveIconBadge(Icons.Rounded.Settings)
                        Spacer(Modifier.width(12.dp))
                        Text(strings.languageTitle, style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = s.language == AppLanguage.SYSTEM,
                            onClick = { onSetLanguage(AppLanguage.SYSTEM) },
                            label = { Text(strings.langSystem, maxLines = 1, softWrap = false) }
                        )
                        FilterChip(
                            selected = s.language == AppLanguage.RU,
                            onClick = { onSetLanguage(AppLanguage.RU) },
                            label = { Text("Русский", maxLines = 1, softWrap = false) }
                        )
                        FilterChip(
                            selected = s.language == AppLanguage.EN,
                            onClick = { onSetLanguage(AppLanguage.EN) },
                            label = { Text("English", maxLines = 1, softWrap = false) }
                        )
                    }
                }

                ExpressiveCard(position = ExpressiveGroupPos.BOTTOM) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ExpressiveIconBadge(Icons.Rounded.DateRange)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.dayCutoffTitle, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = strings.dayCutoffDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (0..5).forEach { h ->
                            FilterChip(
                                selected = s.dayCutoffHour == h,
                                onClick = { onSetCutoffHour(h) },
                                label = { Text("${h.toString().padStart(2, '0')}:00", maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "${strings.dateFormatHint} $sampleSystemDate",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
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
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                ExpressiveCard(position = ExpressiveGroupPos.TOP) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = onExportJson,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(strings.exportJson, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                        }
                        OutlinedButton(
                            onClick = onImportJson,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(strings.importJson, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                        }
                        OutlinedButton(
                            onClick = onExportCsv,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(strings.exportCsv, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                        }
                    }
                }

                ExpressiveCard(position = ExpressiveGroupPos.BOTTOM) {
                    Text(strings.archivedTitle, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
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
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { onRestoreArchived(h.id) }) { Text(strings.restore) }
                                TextButton(onClick = { onDeleteArchived(h.id) }) {
                                    Text(strings.delete, color = sem.missed)
                                }
                            }
                        }
                    }
                }
            }
        }

        // =========================================================================
        // 4. UPDATES & ABOUT (GitHub Releases in `github` flavor / 100% Offline in `rustore`)
        // =========================================================================
        item { ExpressiveSectionHeader(strings.updatesSection) }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                if (BuildConfig.ENABLE_GITHUB_UPDATES) {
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
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "GitHub · ${BuildConfig.GITHUB_REPO}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(strings.autoCheckUpdatesTitle, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = strings.autoCheckUpdatesDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = s.autoCheckUpdates, onCheckedChange = onSetAutoCheckUpdates)
                        }

                        Spacer(Modifier.height(12.dp))

                        Button(
                            onClick = onCheckUpdatesNow,
                            enabled = updateState !is UpdateCheckResult.Checking,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (updateState is UpdateCheckResult.Checking) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(strings.checkingUpdates, textAlign = TextAlign.Center)
                            } else {
                                Text(strings.checkUpdatesBtn, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                            }
                        }

                        Spacer(Modifier.height(8.dp))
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
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenReleaseDialog(updateState.release) }
                                ) {
                                    Text(
                                        text = "${strings.updateAvailableTitle}: ${updateState.release.tagName} →",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(12.dp)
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
                                Text(strings.openGithubRepo, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = strings.githubPrivacyDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { onOpenUrl("https://github.com/${BuildConfig.GITHUB_REPO}") },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("github.com/${BuildConfig.GITHUB_REPO}", fontSize = 13.sp, textAlign = TextAlign.Center)
                        }
                    }
                } else {
                    ExpressiveCard(
                        position = ExpressiveGroupPos.SINGLE,
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ExpressiveIconBadge(Icons.Rounded.Info)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${strings.rustoreOfflineTitle} · v${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = strings.rustoreOfflineDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Open Source: github.com/${BuildConfig.GITHUB_REPO}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCustomColorDialog) {
        val seed = s.customAccentArgb ?: (s.accentPreset.swatchColor().value shr 32).toLong()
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
            .size(58.dp)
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
                    val chk = Path().apply {
                        moveTo(w * 0.35f, h * 0.52f)
                        lineTo(w * 0.46f, h * 0.63f)
                        lineTo(w * 0.67f, h * 0.40f)
                    }
                    drawPath(
                        chk,
                        Color.White,
                        style = Stroke(width = w * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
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
                    val chk = Path().apply {
                        moveTo(w * 0.36f, h * 0.51f)
                        lineTo(w * 0.46f, h * 0.61f)
                        lineTo(w * 0.66f, h * 0.40f)
                    }
                    drawPath(
                        chk,
                        Color(0xFF1E293B),
                        style = Stroke(width = w * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                AppIconStyle.SUNSET -> {
                    drawRect(Color(0xFFFDF2F8))
                    val pad = w * 0.16f
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(Color(0xFF7C3AED), Color(0xFFEC4899), Color(0xFFFB7185))
                        ),
                        topLeft = Offset(pad, pad),
                        size = Size(w - pad * 2, h - pad * 2),
                        cornerRadius = CornerRadius(w * 0.22f, w * 0.22f)
                    )
                    val chk = Path().apply {
                        moveTo(w * 0.35f, h * 0.52f)
                        lineTo(w * 0.46f, h * 0.62f)
                        lineTo(w * 0.67f, h * 0.40f)
                    }
                    drawPath(
                        chk,
                        Color.White,
                        style = Stroke(width = w * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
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
                    val chk = Path().apply {
                        moveTo(w * 0.36f, h * 0.51f)
                        lineTo(w * 0.46f, h * 0.61f)
                        lineTo(w * 0.66f, h * 0.40f)
                    }
                    drawPath(
                        chk,
                        Color(0xFFF8FAFC),
                        style = Stroke(width = w * 0.078f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
        }
    }
}
