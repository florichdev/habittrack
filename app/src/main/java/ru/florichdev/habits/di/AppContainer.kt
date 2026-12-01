package ru.florichdev.habits.di

import android.content.Context
import ru.florichdev.habits.data.db.HabitsDatabase
import ru.florichdev.habits.data.prefs.SettingsStore
import ru.florichdev.habits.data.repository.HabitRepository

class AppContainer(context: Context) {
    val database: HabitsDatabase = HabitsDatabase.create(context)
    val settingsStore: SettingsStore = SettingsStore(context)
    val repository: HabitRepository = HabitRepository(context.applicationContext, database)
}

