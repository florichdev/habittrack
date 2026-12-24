package ru.florichdev.habits.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import ru.florichdev.habits.domain.logic.LogicalClock
import ru.florichdev.habits.domain.model.AccentPreset
import ru.florichdev.habits.domain.model.AppIconStyle
import ru.florichdev.habits.domain.model.AppLanguage
import ru.florichdev.habits.domain.model.CardDensity
import ru.florichdev.habits.domain.model.CornerStyle
import ru.florichdev.habits.domain.model.HomeViewMode
import ru.florichdev.habits.domain.model.ThemeMode
import ru.florichdev.habits.domain.model.UiScale
import ru.florichdev.habits.domain.model.UserSettings
import ru.florichdev.habits.widget.HabitWidgetReceiver

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "habitflow_prefs")

class SettingsStore(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme_mode")
        val AMOLED = booleanPreferencesKey("amoled_black")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val ACCENT = stringPreferencesKey("accent_preset")
        val CUSTOM_ACCENT = longPreferencesKey("custom_accent_argb")
        val GLASS_INTENSITY = floatPreferencesKey("glass_intensity")
        val UI_SCALE = stringPreferencesKey("ui_scale")
        val CORNER_STYLE = stringPreferencesKey("corner_style")
        val CARD_DENSITY = stringPreferencesKey("card_density")
        val APP_ICON = stringPreferencesKey("app_icon_style")
        val LANGUAGE = stringPreferencesKey("language")
        val CUTOFF = intPreferencesKey("day_cutoff_hour")
        val VIEW_MODE = stringPreferencesKey("home_view_mode")
        val AUTO_UPDATES = booleanPreferencesKey("auto_check_updates")
        val LAST_UPDATE_CHECK = longPreferencesKey("last_update_check_epoch_ms")
        val LAST_BACKUP_DAY = longPreferencesKey("last_backup_epoch_day")
        val SAF_BACKUP_URI = stringPreferencesKey("saf_backup_tree_uri")
        val LAST_SAF_BACKUP_DAY = longPreferencesKey("last_saf_backup_epoch_day")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        val savedTheme = runCatching {
            ThemeMode.valueOf(prefs[Keys.THEME] ?: ThemeMode.SYSTEM.name)
        }.getOrDefault(ThemeMode.SYSTEM)
        val migratedTheme = if (savedTheme == ThemeMode.AMOLED) ThemeMode.DARK else savedTheme
        val defaultAmoled = savedTheme == ThemeMode.AMOLED

        UserSettings(
            themeMode = migratedTheme,
            amoledBlack = prefs[Keys.AMOLED] ?: defaultAmoled,
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            accentPreset = enumPref(prefs[Keys.ACCENT], AccentPreset.EMERALD),
            customAccentArgb = prefs[Keys.CUSTOM_ACCENT],
            glassIntensity = (prefs[Keys.GLASS_INTENSITY] ?: 0.60f).coerceIn(0f, 1f),
            uiScale = enumPref(prefs[Keys.UI_SCALE], UiScale.NORMAL),
            cornerStyle = enumPref(prefs[Keys.CORNER_STYLE], CornerStyle.EXPRESSIVE),
            cardDensity = enumPref(prefs[Keys.CARD_DENSITY], CardDensity.COMFORTABLE),
            appIconStyle = enumPref(prefs[Keys.APP_ICON], AppIconStyle.EXPRESSIVE_2026),
            language = enumPref(prefs[Keys.LANGUAGE], AppLanguage.SYSTEM),
            dayCutoffHour = (prefs[Keys.CUTOFF] ?: 0)
                .coerceIn(LogicalClock.MIN_CUTOFF_HOUR, LogicalClock.MAX_CUTOFF_HOUR),
            homeViewMode = enumPref(prefs[Keys.VIEW_MODE], HomeViewMode.WEEK),
            autoCheckUpdates = prefs[Keys.AUTO_UPDATES] ?: false,
            lastUpdateCheckEpochMs = prefs[Keys.LAST_UPDATE_CHECK] ?: 0L,
            lastBackupEpochDay = prefs[Keys.LAST_BACKUP_DAY],
            safBackupTreeUri = prefs[Keys.SAF_BACKUP_URI],
            lastSafBackupEpochDay = prefs[Keys.LAST_SAF_BACKUP_DAY]
        )
    }

    suspend fun getCurrent(): UserSettings = settingsFlow.first()

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME] = mode.name }
        HabitWidgetReceiver.requestUpdate(context)
    }

    suspend fun setAmoledBlack(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AMOLED] = enabled }
        HabitWidgetReceiver.requestUpdate(context)
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setAccentPreset(preset: AccentPreset) {
        context.dataStore.edit {
            it[Keys.ACCENT] = preset.name
            it.remove(Keys.CUSTOM_ACCENT)
        }
    }

    suspend fun setCustomAccentArgb(argb: Long?) {
        context.dataStore.edit {
            if (argb == null) it.remove(Keys.CUSTOM_ACCENT)
            else it[Keys.CUSTOM_ACCENT] = argb
        }
    }

    suspend fun setGlassIntensity(intensity: Float) {
        context.dataStore.edit { it[Keys.GLASS_INTENSITY] = intensity.coerceIn(0f, 1f) }
        HabitWidgetReceiver.requestUpdate(context)
    }

    suspend fun setUiScale(scale: UiScale) {
        context.dataStore.edit { it[Keys.UI_SCALE] = scale.name }
    }

    suspend fun setCornerStyle(style: CornerStyle) {
        context.dataStore.edit { it[Keys.CORNER_STYLE] = style.name }
    }

    suspend fun setCardDensity(density: CardDensity) {
        context.dataStore.edit { it[Keys.CARD_DENSITY] = density.name }
    }

    suspend fun setAppIconStyle(style: AppIconStyle) {
        context.dataStore.edit { it[Keys.APP_ICON] = style.name }
    }

    suspend fun setLanguage(lang: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = lang.name }
        HabitWidgetReceiver.requestUpdate(context)
    }

    suspend fun setDayCutoffHour(hour: Int) {
        context.dataStore.edit {
            it[Keys.CUTOFF] = hour.coerceIn(LogicalClock.MIN_CUTOFF_HOUR, LogicalClock.MAX_CUTOFF_HOUR)
        }
        HabitWidgetReceiver.requestUpdate(context)
    }

    suspend fun setHomeViewMode(mode: HomeViewMode) {
        context.dataStore.edit { it[Keys.VIEW_MODE] = mode.name }
    }

    suspend fun setAutoCheckUpdates(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_UPDATES] = enabled }
    }

    suspend fun setLastUpdateCheckEpochMs(epochMs: Long) {
        context.dataStore.edit { it[Keys.LAST_UPDATE_CHECK] = epochMs }
    }

    suspend fun setLastBackupEpochDay(epochDay: Long) {
        context.dataStore.edit { it[Keys.LAST_BACKUP_DAY] = epochDay }
    }

    suspend fun setSafBackupTreeUri(uri: String?) {
        context.dataStore.edit {
            if (uri.isNullOrBlank()) it.remove(Keys.SAF_BACKUP_URI)
            else it[Keys.SAF_BACKUP_URI] = uri
        }
    }

    suspend fun setLastSafBackupEpochDay(epochDay: Long) {
        context.dataStore.edit { it[Keys.LAST_SAF_BACKUP_DAY] = epochDay }
    }

    private inline fun <reified T : Enum<T>> enumPref(raw: String?, fallback: T): T {
        if (raw.isNullOrBlank()) return fallback
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
    }
}
