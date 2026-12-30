package dz.hse.tasks.data

import android.content.Context
import android.content.SharedPreferences

class SettingsStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSettings(): WorkScheduleSettings {
        val rawDays = prefs.getString(KEY_WORK_DAYS, null)
        val parsedDays = rawDays
            ?.split(",")
            ?.mapNotNull { it.trim().toIntOrNull() }
            ?.filter { it in 1..7 }
            ?.toSet()
            ?.takeIf { it.isNotEmpty() }
            ?: WorkScheduleSettings.DEFAULT_WORK_DAYS

        return WorkScheduleSettings(
            notificationsEnabled = prefs.getBoolean(KEY_NOTIF_ENABLED, true),
            persistentOngoingEnabled = prefs.getBoolean(KEY_PERSISTENT_ENABLED, true),
            startHour = prefs.getInt(KEY_START_HOUR, 8),
            startMinute = prefs.getInt(KEY_START_MINUTE, 0),
            endHour = prefs.getInt(KEY_END_HOUR, 16),
            endMinute = prefs.getInt(KEY_END_MINUTE, 0),
            intervalHours = prefs.getInt(KEY_INTERVAL_HOURS, 2),
            workDays = parsedDays,
            factoryName = prefs.getString(
                KEY_FACTORY_NAME,
                "مصلحة الوقاية والأمن الصناعي (Service HSE)"
            ) ?: "مصلحة الوقاية والأمن الصناعي (Service HSE)",
            supervisorName = prefs.getString(KEY_SUPERVISOR_NAME, "") ?: ""
        )
    }

    fun saveSettings(settings: WorkScheduleSettings) {
        prefs.edit()
            .putBoolean(KEY_NOTIF_ENABLED, settings.notificationsEnabled)
            .putBoolean(KEY_PERSISTENT_ENABLED, settings.persistentOngoingEnabled)
            .putInt(KEY_START_HOUR, settings.startHour)
            .putInt(KEY_START_MINUTE, settings.startMinute)
            .putInt(KEY_END_HOUR, settings.endHour)
            .putInt(KEY_END_MINUTE, settings.endMinute)
            .putInt(KEY_INTERVAL_HOURS, settings.intervalHours.coerceIn(1, 8))
            .putString(KEY_WORK_DAYS, settings.workDays.sorted().joinToString(","))
            .putString(KEY_FACTORY_NAME, settings.factoryName.trim())
            .putString(KEY_SUPERVISOR_NAME, settings.supervisorName.trim())
            .apply()
    }

    fun getLastReminderMillis(): Long = prefs.getLong(KEY_LAST_REMINDER, 0L)

    fun setLastReminderMillis(millis: Long) {
        prefs.edit().putLong(KEY_LAST_REMINDER, millis).apply()
    }

    fun getNextReminderMillis(): Long = prefs.getLong(KEY_NEXT_REMINDER, 0L)

    fun setNextReminderMillis(millis: Long) {
        prefs.edit().putLong(KEY_NEXT_REMINDER, millis).apply()
    }

    fun isPersistentDismissedForCurrentSlot(): Long = prefs.getLong(KEY_DISMISSED_SLOT_DAY, 0L)

    fun setPersistentDismissedForSlot(timestamp: Long) {
        prefs.edit().putLong(KEY_DISMISSED_SLOT_DAY, timestamp).apply()
    }

    companion object {
        private const val PREFS_NAME = "hse_settings_prefs"
        private const val KEY_NOTIF_ENABLED = "notif_enabled"
        private const val KEY_PERSISTENT_ENABLED = "persistent_enabled"
        private const val KEY_START_HOUR = "start_hour"
        private const val KEY_START_MINUTE = "start_minute"
        private const val KEY_END_HOUR = "end_hour"
        private const val KEY_END_MINUTE = "end_minute"
        private const val KEY_INTERVAL_HOURS = "interval_hours"
        private const val KEY_WORK_DAYS = "work_days"
        private const val KEY_FACTORY_NAME = "factory_name"
        private const val KEY_SUPERVISOR_NAME = "supervisor_name"
        private const val KEY_LAST_REMINDER = "last_reminder"
        private const val KEY_NEXT_REMINDER = "next_reminder"
        private const val KEY_DISMISSED_SLOT_DAY = "dismissed_slot_day"
    }
}
