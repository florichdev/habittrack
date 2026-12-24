package ru.florichdev.habits

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.florichdev.habits.data.update.GitHubReleaseInfo
import ru.florichdev.habits.domain.logic.BackupSerializer
import ru.florichdev.habits.domain.model.AppIconStyle
import ru.florichdev.habits.domain.model.Habit
import ru.florichdev.habits.ui.components.FormattedReleaseNotes
import ru.florichdev.habits.ui.components.TabStatsIcon
import ru.florichdev.habits.ui.components.TabTodayIcon
import ru.florichdev.habits.ui.components.TabVacationIcon
import ru.florichdev.habits.ui.components.formatCisReleaseDate
import ru.florichdev.habits.ui.components.liquidGlassSurface
import ru.florichdev.habits.ui.i18n.LocalStrings
import ru.florichdev.habits.ui.i18n.resolveStrings
import ru.florichdev.habits.ui.screens.HabitDetailScreen
import ru.florichdev.habits.ui.screens.HabitEditorScreen
import ru.florichdev.habits.ui.screens.HomeScreen
import ru.florichdev.habits.ui.screens.SettingsScreen
import ru.florichdev.habits.ui.screens.StatsOverviewScreen
import ru.florichdev.habits.ui.screens.VacationScreen
import ru.florichdev.habits.ui.theme.HabitTrackTheme
import ru.florichdev.habits.ui.theme.LiquidGlassBackdrop
import ru.florichdev.habits.ui.theme.LocalUiTokens
import ru.florichdev.habits.ui.util.AppIconManager
import ru.florichdev.habits.ui.viewmodel.HabitsViewModel
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.util.Locale

private enum class BottomTab { TODAY, STATS, VACATION, SETTINGS }

private sealed interface OverlayRoute {
    data object None : OverlayRoute
    data class Detail(val habitId: Long) : OverlayRoute
    data class Editor(val habit: Habit?, val returnToDetailId: Long? = null) : OverlayRoute
}

class MainActivity : ComponentActivity() {

    private val viewModel: HabitsViewModel by viewModels {
        val c = (application as HabitsApp).container
        HabitsViewModel.Factory(c.repository, c.settingsStore)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            HabitTrackRoot(viewModel = viewModel)
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshToday()
    }
}

@Composable
private fun HabitTrackRoot(viewModel: HabitsViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val strings = remember(state.settings.language) { resolveStrings(state.settings.language) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var currentTab by rememberSaveable { mutableStateOf(BottomTab.TODAY) }
    val tabHistory = remember { mutableStateListOf<BottomTab>() }
    var overlayKind by rememberSaveable { mutableStateOf("NONE") }
    var overlayHabitId by rememberSaveable { mutableStateOf<Long?>(null) }
    var overlayReturnToDetailId by rememberSaveable { mutableStateOf<Long?>(null) }

    val overlay: OverlayRoute = when (overlayKind) {
        "DETAIL" -> overlayHabitId?.let { OverlayRoute.Detail(it) } ?: OverlayRoute.None
        "EDITOR" -> {
            val editHabit = overlayHabitId?.let { id ->
                state.activeHabits.firstOrNull { it.habit.id == id }?.habit
                    ?: state.archivedHabits.firstOrNull { it.id == id }
            }
            OverlayRoute.Editor(editHabit, overlayReturnToDetailId)
        }
        else -> OverlayRoute.None
    }

    fun setOverlayRoute(route: OverlayRoute) {
        when (route) {
            OverlayRoute.None -> {
                overlayKind = "NONE"
                overlayHabitId = null
                overlayReturnToDetailId = null
            }
            is OverlayRoute.Detail -> {
                overlayKind = "DETAIL"
                overlayHabitId = route.habitId
                overlayReturnToDetailId = null
            }
            is OverlayRoute.Editor -> {
                overlayKind = "EDITOR"
                overlayHabitId = route.habit?.id
                overlayReturnToDetailId = route.returnToDetailId
            }
        }
    }
    var releaseDialogInfo by remember { mutableStateOf<GitHubReleaseInfo?>(null) }
    var pendingIconStyle by remember { mutableStateOf<AppIconStyle?>(null) }
    var pendingImport by remember { mutableStateOf<Pair<String, ru.florichdev.habits.domain.model.BackupPayload>?>(null) }

    fun navigateTab(next: BottomTab) {
        if (next == currentTab) return
        tabHistory.remove(next)
        tabHistory.add(currentTab)
        if (tabHistory.size > 6) tabHistory.removeAt(0)
        currentTab = next
    }

    val canGoBack = overlay != OverlayRoute.None ||
        tabHistory.isNotEmpty() ||
        currentTab != BottomTab.TODAY ||
        state.weekOffset < 0 ||
        state.selectedCategory != null

    BackHandler(enabled = canGoBack) {
        when (val curOverlay = overlay) {
            is OverlayRoute.Editor -> {
                setOverlayRoute(
                    if (curOverlay.returnToDetailId != null) {
                        OverlayRoute.Detail(curOverlay.returnToDetailId)
                    } else {
                        OverlayRoute.None
                    }
                )
            }
            is OverlayRoute.Detail -> {
                setOverlayRoute(OverlayRoute.None)
            }
            OverlayRoute.None -> {
                when {
                    currentTab == BottomTab.TODAY && state.weekOffset < 0 -> viewModel.resetToCurrentWeek()
                    currentTab == BottomTab.TODAY && state.selectedCategory != null -> viewModel.selectCategory(null)
                    tabHistory.isNotEmpty() -> {
                        val prev = tabHistory.removeAt(tabHistory.lastIndex)
                        currentTab = prev
                    }
                    currentTab != BottomTab.TODAY -> {
                        currentTab = BottomTab.TODAY
                    }
                }
            }
        }
    }

    val openUrl: (String) -> Unit = { url ->
        runCatching {
            val parsed = Uri.parse(url)
            val host = parsed.host?.lowercase(Locale.US) ?: ""
            val allowedHost = host == "github.com" || host.endsWith(".github.com") || host.endsWith(".githubusercontent.com")
            if (parsed.scheme == "https" && allowedHost) {
                context.startActivity(Intent(Intent.ACTION_VIEW, parsed))
            }
        }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* graceful fallback */ }

    val requestNotifIfNeeded: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = viewModel.exportJson()
                    withContext(Dispatchers.IO) {
                        val out = context.contentResolver.openOutputStream(uri)
                            ?: error("Cannot open output stream")
                        out.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                    }
                    viewModel.markBackupDone()
                    snackbarHostState.showSnackbar(strings.backupExported)
                }.onFailure {
                    snackbarHostState.showSnackbar(strings.backupError)
                }
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching {
                        val bytes = context.contentResolver.openInputStream(uri)?.use { inp ->
                            val baos = ByteArrayOutputStream()
                            val chunk = ByteArray(8192)
                            var total = 0
                            while (true) {
                                val n = inp.read(chunk)
                                if (n == -1) break
                                total += n
                                require(total <= BackupSerializer.MAX_IMPORT_BYTES) { "File too large" }
                                baos.write(chunk, 0, n)
                            }
                            baos.toByteArray()
                        } ?: error("Cannot open stream")
                        bytes.toString(Charsets.UTF_8)
                    }
                }
                val raw = res.getOrNull()
                if (raw == null) {
                    snackbarHostState.showSnackbar(strings.backupError)
                } else {
                    val previewRes = withContext(Dispatchers.IO) { BackupSerializer.fromJson(raw) }
                    previewRes.onSuccess { payload ->
                        pendingImport = raw to payload
                    }.onFailure {
                        snackbarHostState.showSnackbar(strings.backupError)
                    }
                }
            }
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val csv = viewModel.exportCsv()
                    withContext(Dispatchers.IO) {
                        val out = context.contentResolver.openOutputStream(uri)
                            ?: error("Cannot open output stream")
                        out.use { it.write(csv.toByteArray(Charsets.UTF_8)) }
                    }
                    snackbarHostState.showSnackbar(strings.csvExported)
                }.onFailure {
                    snackbarHostState.showSnackbar(strings.backupError)
                }
            }
        }
    }

    val safTreeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            val isEn = strings.appTitle == "HabitTrack"
            runCatching {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(uri, flags)
            }
            viewModel.setSafBackupTreeUri(uri.toString())
            scope.launch {
                val res = viewModel.runSafBackupNow(context)
                res.onSuccess { fileName ->
                    snackbarHostState.showSnackbar(
                        if (isEn) "Auto-backup enabled: $fileName" else "Автобэкап включён: $fileName"
                    )
                }.onFailure {
                    snackbarHostState.showSnackbar(strings.backupError)
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.runSafAutoBackupIfDue(context)
    }

    CompositionLocalProvider(LocalStrings provides strings) {
        HabitTrackTheme(settings = state.settings) {
            val tokens = LocalUiTokens.current

            Box(modifier = Modifier.fillMaxSize()) {
                // Ambient Liquid Glass Aurora Background
                LiquidGlassBackdrop()

                Scaffold(
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onBackground,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    floatingActionButton = {
                        if (overlay == OverlayRoute.None && currentTab == BottomTab.TODAY) {
                            FloatingActionButton(
                                onClick = { setOverlayRoute(OverlayRoute.Editor(null, null)) },
                                shape = RoundedCornerShape(20.dp),
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                elevation = FloatingActionButtonDefaults.elevation(
                                    defaultElevation = 8.dp,
                                    pressedElevation = 12.dp
                                ),
                                modifier = Modifier
                                    .border(
                                        width = 1.dp,
                                        color = Color.White.copy(alpha = 0.35f),
                                        shape = RoundedCornerShape(20.dp)
                                    )
                            ) {
                                Icon(
                                    Icons.Rounded.Add,
                                    contentDescription = strings.addHabit,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    },
                    bottomBar = {
                        if (overlay == OverlayRoute.None) {
                            FloatingGlassBottomBar(
                                currentTab = currentTab,
                                onSelectTab = ::navigateTab
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (val r = overlay) {
                            is OverlayRoute.Editor -> {
                                val closeEditor: () -> Unit = {
                                    setOverlayRoute(
                                        if (r.returnToDetailId != null) {
                                            OverlayRoute.Detail(r.returnToDetailId)
                                        } else {
                                            OverlayRoute.None
                                        }
                                    )
                                }
                                HabitEditorScreen(
                                    initialHabit = r.habit,
                                    today = state.today,
                                    onRequestNotificationPermission = requestNotifIfNeeded,
                                    onBack = closeEditor,
                                    onSave = { h ->
                                        viewModel.saveHabit(h)
                                        closeEditor()
                                    }
                                )
                            }

                            is OverlayRoute.Detail -> {
                                val item = state.activeHabits.firstOrNull { it.habit.id == r.habitId }
                                if (item == null) {
                                    LaunchedEffect(r.habitId) {
                                        setOverlayRoute(OverlayRoute.None)
                                    }
                                } else {
                                    HabitDetailScreen(
                                        item = item,
                                        today = state.today,
                                        pauses = state.pauses,
                                        skipReasons = state.skipReasons,
                                        language = state.settings.language,
                                        onBack = { setOverlayRoute(OverlayRoute.None) },
                                        onEdit = { setOverlayRoute(OverlayRoute.Editor(item.habit, returnToDetailId = item.habit.id)) },
                                        onArchive = {
                                            val archivedId = item.habit.id
                                            val isEn = strings.appTitle == "HabitTrack"
                                            viewModel.setArchived(archivedId, true)
                                            setOverlayRoute(OverlayRoute.None)
                                            scope.launch {
                                                val res = snackbarHostState.showSnackbar(
                                                    message = if (isEn) "Moved to archive" else "Перенесено в архив",
                                                    actionLabel = if (isEn) "Undo" else "Отменить"
                                                )
                                                if (res == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                                                    viewModel.setArchived(archivedId, false)
                                                }
                                            }
                                        },
                                        onDelete = {
                                            viewModel.deleteHabit(item.habit.id)
                                            setOverlayRoute(OverlayRoute.None)
                                        },
                                        onSetDayStatus = { ep, st, cv, sr, nt ->
                                            viewModel.setDayStatus(item.habit.id, ep, st, cv, sr, nt)
                                        },
                                        onAddSkipReason = viewModel::addSkipReason
                                    )
                                }
                            }

                            OverlayRoute.None -> {
                                when (currentTab) {
                                    BottomTab.TODAY -> HomeScreen(
                                        state = state,
                                        updateState = updateState,
                                        onQuickTapDay = viewModel::quickTapDay,
                                        onSetDayStatus = viewModel::setDayStatus,
                                        onAddSkipReason = viewModel::addSkipReason,
                                        onSelectCategory = viewModel::selectCategory,
                                        onToggleViewMode = viewModel::toggleViewMode,
                                        onPreviousWeek = viewModel::previousWeek,
                                        onNextWeek = viewModel::nextWeek,
                                        onResetWeek = viewModel::resetToCurrentWeek,
                                        onOpenDetail = { id -> setOverlayRoute(OverlayRoute.Detail(id)) },
                                        onCreateHabit = { setOverlayRoute(OverlayRoute.Editor(null, null)) },
                                        onCreateTemplate = viewModel::createStarterTemplate,
                                        onAcceptProgression = viewModel::acceptProgression,
                                        onDismissProgression = viewModel::dismissProgression,
                                        onMoveHabit = viewModel::moveHabit,
                                        onOpenReleaseDialog = { rel -> releaseDialogInfo = rel }
                                    )

                                    BottomTab.STATS -> StatsOverviewScreen(
                                        state = state,
                                        onOpenHabitDetail = { id -> setOverlayRoute(OverlayRoute.Detail(id)) }
                                    )

                                    BottomTab.VACATION -> VacationScreen(
                                        state = state,
                                        onAddPause = viewModel::addPause,
                                        onDeletePause = viewModel::deletePause
                                    )

                                    BottomTab.SETTINGS -> SettingsScreen(
                                        state = state,
                                        updateState = updateState,
                                        onSetTheme = viewModel::setThemeMode,
                                        onSetAmoled = viewModel::setAmoledBlack,
                                        onSetDynamicColor = viewModel::setDynamicColor,
                                        onSetAccentPreset = viewModel::setAccentPreset,
                                        onSetCustomAccent = viewModel::setCustomAccent,
                                        onPreviewGlassIntensity = viewModel::previewGlassIntensity,
                                        onCommitGlassIntensity = viewModel::commitGlassIntensity,
                                        onSetUiScale = viewModel::setUiScale,
                                        onSetCornerStyle = viewModel::setCornerStyle,
                                        onSetCardDensity = viewModel::setCardDensity,
                                        onRequestAppIconChange = { iconStyle -> pendingIconStyle = iconStyle },
                                        onSetLanguage = viewModel::setLanguage,
                                        onSetCutoffHour = viewModel::setDayCutoff,
                                        onSetAutoCheckUpdates = viewModel::setAutoCheckUpdates,
                                        onCheckUpdatesNow = { viewModel.checkForUpdates(silent = false) },
                                        onOpenReleaseDialog = { rel -> releaseDialogInfo = rel },
                                        onOpenUrl = openUrl,
                                        onRestoreArchived = { id -> viewModel.setArchived(id, false) },
                                        onDeleteArchived = viewModel::deleteHabit,
                                        onExportJson = {
                                            exportJsonLauncher.launch("habittrack_backup_${LocalDate.now()}.json")
                                        },
                                        onImportJson = {
                                            importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                        },
                                        onExportCsv = {
                                            exportCsvLauncher.launch("habittrack_history_${LocalDate.now()}.csv")
                                        },
                                        onPickSafFolder = {
                                            safTreeLauncher.launch(null)
                                        },
                                        onRunSafBackupNow = {
                                            val isEn = strings.appTitle == "HabitTrack"
                                            scope.launch {
                                                val res = viewModel.runSafBackupNow(context)
                                                res.onSuccess { fileName ->
                                                    snackbarHostState.showSnackbar(
                                                        if (isEn) "Backup saved: $fileName" else "Бэкап сохранён: $fileName"
                                                    )
                                                }.onFailure {
                                                    snackbarHostState.showSnackbar(strings.backupError)
                                                }
                                            }
                                        },
                                        onClearSafFolder = {
                                            val isEn = strings.appTitle == "HabitTrack"
                                            viewModel.setSafBackupTreeUri(null)
                                            scope.launch {
                                                snackbarHostState.showSnackbar(
                                                    if (isEn) "Auto-backup disabled" else "Автобэкап отключён"
                                                )
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Update Available Modal: formatted release notes (no raw ###), CIS dd.MM.yyyy date, centered buttons!
                releaseDialogInfo?.let { rel ->
                    AlertDialog(
                        onDismissRequest = { releaseDialogInfo = null },
                        shape = RoundedCornerShape(28.dp),
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                        textContentColor = MaterialTheme.colorScheme.onSurface,
                        title = {
                            Text(
                                text = "${strings.updateAvailableTitle}: ${rel.tagName}",
                                style = MaterialTheme.typography.titleLarge,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        },
                        text = {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val cisDate = rel.publishedAt.takeIf { it.isNotBlank() }?.let { formatCisReleaseDate(it) }
                                val sizeSuffix = rel.apkSizeBytes?.let { b ->
                                    val unitMb = if (strings.appTitle == "HabitTrack") "MB" else "МБ"
                                    val mb = String.format(Locale.US, "%.1f $unitMb", b / (1024.0 * 1024.0))
                                    " · $mb"
                                } ?: ""
                                val metaLine = buildString {
                                    append(rel.title)
                                    if (!cisDate.isNullOrBlank()) append(" · $cisDate")
                                    append(sizeSuffix)
                                }
                                Text(
                                    text = metaLine,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (rel.changelog.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    FormattedReleaseNotes(markdown = rel.changelog)
                                }
                                Spacer(Modifier.height(10.dp))
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            openUrl(rel.apkDownloadUrl ?: rel.releasePageUrl)
                                            releaseDialogInfo = null
                                        },
                                        shape = CircleShape,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = if (rel.apkDownloadUrl != null) strings.updateDownloadApk else strings.updateOpenGithub,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                    TextButton(
                                        onClick = {
                                            openUrl(rel.releasePageUrl)
                                            releaseDialogInfo = null
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = strings.updateOpenGithub,
                                            textAlign = TextAlign.Center,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        },
                        confirmButton = {}
                    )
                }

                // Import JSON Confirmation Dialog (prevents accidental overwrite of entire DB)
                pendingImport?.let { (rawJson, payload) ->
                    val isEn = strings.appTitle == "HabitTrack"
                    val isEmptyBackup = payload.habits.isEmpty()
                    val title = if (isEn) "Restore backup?" else "Восстановить из бэкапа?"
                    val body = if (isEmptyBackup) {
                        if (isEn) "This backup file contains 0 habits. Replacing will erase all current data."
                        else "В этом файле 0 привычек. Замена удалит все текущие данные."
                    } else {
                        if (isEn) {
                            "Found:\nHabits: ${payload.habits.size}\nEntries: ${payload.entries.size}\nPauses: ${payload.pauses.size}\n\nMerge adds missing habits and newer/non-empty entries without erasing existing data."
                        } else {
                            "Найдено:\nПривычек: ${payload.habits.size}\nЗаписей: ${payload.entries.size}\nПауз: ${payload.pauses.size}\n\nСлияние добавит недостающие привычки и более свежие записи без удаления текущих данных."
                        }
                    }
                    AlertDialog(
                        onDismissRequest = { pendingImport = null },
                        shape = RoundedCornerShape(28.dp),
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                        textContentColor = MaterialTheme.colorScheme.onSurface,
                        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(body, style = MaterialTheme.typography.bodyMedium)
                                if (!isEmptyBackup) {
                                    OutlinedButton(
                                        shape = CircleShape,
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = {
                                            pendingImport = null
                                            scope.launch {
                                                val imported = viewModel.importJson(rawJson)
                                                imported.onSuccess { count ->
                                                    snackbarHostState.showSnackbar("${strings.backupImportedPrefix}$count")
                                                }.onFailure {
                                                    snackbarHostState.showSnackbar(strings.backupError)
                                                }
                                            }
                                        }
                                    ) {
                                        Text(
                                            if (isEn) "Replace all data" else "Заменить все данные",
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            if (isEmptyBackup) {
                                Button(
                                    shape = CircleShape,
                                    onClick = {
                                        pendingImport = null
                                        scope.launch {
                                            val imported = viewModel.importJson(rawJson)
                                            imported.onSuccess { count ->
                                                snackbarHostState.showSnackbar("${strings.backupImportedPrefix}$count")
                                            }.onFailure {
                                                snackbarHostState.showSnackbar(strings.backupError)
                                            }
                                        }
                                    }
                                ) {
                                    Text(if (isEn) "Replace" else "Заменить", fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Button(
                                    shape = CircleShape,
                                    onClick = {
                                        pendingImport = null
                                        scope.launch {
                                            val merged = viewModel.mergeJson(rawJson)
                                            merged.onSuccess { count ->
                                                val msg = if (isEn) "Merged (+$count records)" else "Объединено (+$count записей)"
                                                snackbarHostState.showSnackbar(msg)
                                            }.onFailure {
                                                snackbarHostState.showSnackbar(strings.backupError)
                                            }
                                        }
                                    }
                                ) {
                                    Text(if (isEn) "Merge" else "Объединить", fontWeight = FontWeight.Bold)
                                }
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { pendingImport = null }) {
                                Text(strings.cancel)
                            }
                        }
                    )
                }

                // Samsung One UI / Android Launcher Icon Switch Confirmation Dialog
                pendingIconStyle?.let { targetIcon ->
                    AlertDialog(
                        onDismissRequest = { pendingIconStyle = null },
                        shape = RoundedCornerShape(28.dp),
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                        textContentColor = MaterialTheme.colorScheme.onSurface,
                        title = {
                            Text(
                                text = strings.iconApplyTitle,
                                style = MaterialTheme.typography.titleLarge,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        },
                        text = {
                            Text(
                                text = strings.iconApplyMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        },
                        confirmButton = {
                            Button(
                                shape = CircleShape,
                                onClick = {
                                    pendingIconStyle = null
                                    scope.launch {
                                        viewModel.setAppIconStyleImmediate(targetIcon)
                                        AppIconManager.applyIcon(context, targetIcon)
                                    }
                                }
                            ) {
                                Text(strings.iconApplyConfirm, fontWeight = FontWeight.Bold)
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { pendingIconStyle = null }) {
                                Text(strings.cancel)
                            }
                        }
                    )
                }
            }
        }
    }
}

/**
 * Floating icon-only Liquid Glass pill navigation bar.
 * Keeps strictly constant layout geometry across glassIntensity 0%..100% so sliding
 * the Liquid Glass transparency control never causes jumps, clipping, or double insets.
 */
@Composable
private fun FloatingGlassBottomBar(
    currentTab: BottomTab,
    onSelectTab: (BottomTab) -> Unit
) {
    val strings = LocalStrings.current
    val tokens = LocalUiTokens.current
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .shadow(
                    elevation = if (tokens.isDark) 14.dp else 10.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = if (tokens.isDark) 0.45f else 0.14f),
                    spotColor = Color.Black.copy(alpha = if (tokens.isDark) 0.45f else 0.14f)
                )
                .liquidGlassSurface(
                    shape = CircleShape,
                    baseColor = cs.surfaceContainer
                )
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val items = listOf(
                BottomTab.TODAY to strings.tabToday,
                BottomTab.STATS to strings.tabStats,
                BottomTab.VACATION to strings.tabVacation,
                BottomTab.SETTINGS to strings.tabSettings
            )
            items.forEach { (tab, desc) ->
                val selected = currentTab == tab
                val activeBg = if (selected) {
                    cs.primary.copy(alpha = if (tokens.isDark) 0.22f else 0.16f)
                } else {
                    Color.Transparent
                }
                val iconTint = if (selected) cs.primary else cs.onSurfaceVariant

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(activeBg)
                        .semantics { contentDescription = desc }
                        .clickable(role = Role.Tab) {
                            if (!selected) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectTab(tab)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    when (tab) {
                        BottomTab.TODAY -> TabTodayIcon(tint = iconTint, selected = selected)
                        BottomTab.STATS -> TabStatsIcon(tint = iconTint, selected = selected)
                        BottomTab.VACATION -> TabVacationIcon(tint = iconTint, selected = selected)
                        BottomTab.SETTINGS -> Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}
