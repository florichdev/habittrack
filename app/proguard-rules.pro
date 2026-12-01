# Open-source transparency: keep shrinking & resource optimization active,
# but avoid aggressive identifier obfuscation that triggers false-positive heuristics.
-dontobfuscate

# Room & local DB
-keep class ru.florichdev.habits.data.db.** { *; }
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# Native AppWidgetProvider & BroadcastReceivers
-keep class ru.florichdev.habits.widget.** { *; }
-keep class ru.florichdev.habits.notifications.** { *; }
-keep class * extends android.appwidget.AppWidgetProvider { *; }
-keep class * extends android.content.BroadcastReceiver { *; }
