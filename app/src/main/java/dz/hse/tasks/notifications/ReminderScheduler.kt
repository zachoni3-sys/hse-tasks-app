package dz.hse.tasks.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import dz.hse.tasks.data.AlgerianLocale
import dz.hse.tasks.data.SettingsStore
import dz.hse.tasks.data.WorkScheduleSettings
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object ReminderScheduler {
    const val ACTION_REMINDER_TICK = "dz.hse.tasks.ACTION_REMINDER_TICK"
    const val ACTION_END_SHIFT_CLEANUP = "dz.hse.tasks.ACTION_END_SHIFT_CLEANUP"
    const val ACTION_DISMISS_PERSISTENT = "dz.hse.tasks.ACTION_DISMISS_PERSISTENT"

    private const val REQ_CODE_REMINDER = 4101
    private const val REQ_CODE_END_SHIFT = 4102

    fun scheduleNext(context: Context) {
        val appCtx = context.applicationContext
        val store = SettingsStore(appCtx)
        val settings = store.loadSettings()
        val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        cancelAlarms(appCtx, alarmManager)

        if (!settings.notificationsEnabled || settings.workDays.isEmpty()) {
            store.setNextReminderMillis(0L)
            NotificationHelper.cancelPersistentNotification(appCtx)
            return
        }

        val now = System.currentTimeMillis()
        val nextSlot = computeNextSlotMillis(now, settings)
        if (nextSlot != null) {
            store.setNextReminderMillis(nextSlot)
            val intent = Intent(appCtx, ReminderReceiver::class.java).apply {
                action = ACTION_REMINDER_TICK
            }
            val pending = PendingIntent.getBroadcast(
                appCtx,
                REQ_CODE_REMINDER,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            setExactSafe(alarmManager, nextSlot, pending)
        } else {
            store.setNextReminderMillis(0L)
        }

        // Also schedule end-of-shift cleanup (1 minute after end time) to hide persistent status
        val nextCleanup = computeNextEndShiftCleanupMillis(now, settings)
        if (nextCleanup != null) {
            val cleanupIntent = Intent(appCtx, ReminderReceiver::class.java).apply {
                action = ACTION_END_SHIFT_CLEANUP
            }
            val cleanupPending = PendingIntent.getBroadcast(
                appCtx,
                REQ_CODE_END_SHIFT,
                cleanupIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            setExactSafe(alarmManager, nextCleanup, cleanupPending)
        }
    }

    private fun cancelAlarms(context: Context, alarmManager: AlarmManager) {
        val tickPending = PendingIntent.getBroadcast(
            context,
            REQ_CODE_REMINDER,
            Intent(context, ReminderReceiver::class.java).apply { action = ACTION_REMINDER_TICK },
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (tickPending != null) alarmManager.cancel(tickPending)

        val cleanupPending = PendingIntent.getBroadcast(
            context,
            REQ_CODE_END_SHIFT,
            Intent(context, ReminderReceiver::class.java).apply { action = ACTION_END_SHIFT_CLEANUP },
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (cleanupPending != null) alarmManager.cancel(cleanupPending)
    }

    private fun setExactSafe(alarmManager: AlarmManager, triggerAtMillis: Long, pending: PendingIntent) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pending
                    )
                } else {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pending
                    )
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pending
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pending
            )
        }
    }

    fun computeNextSlotMillis(nowMillis: Long, settings: WorkScheduleSettings): Long? {
        if (settings.workDays.isEmpty()) return null
        val slots = settings.slotMinutesForDay()
        if (slots.isEmpty()) return null

        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val minTrigger = nowMillis + 15_000L // avoid immediate re-triggering on same slot

        for (dayOffset in 0..8) {
            val dayCal = (cal.clone() as Calendar).apply {
                if (dayOffset > 0) add(Calendar.DAY_OF_YEAR, dayOffset)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val dow = dayCal.get(Calendar.DAY_OF_WEEK)
            if (dow !in settings.workDays) continue

            for (slotMinutes in slots) {
                dayCal.set(Calendar.HOUR_OF_DAY, slotMinutes / 60)
                dayCal.set(Calendar.MINUTE, slotMinutes % 60)
                if (dayCal.timeInMillis >= minTrigger) {
                    return dayCal.timeInMillis
                }
            }
        }
        return null
    }

    fun computeNextEndShiftCleanupMillis(nowMillis: Long, settings: WorkScheduleSettings): Long? {
        if (settings.workDays.isEmpty()) return null
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val endMinutes = settings.endTotalMinutes + 2 // 16:02 after the 16:00 final notification

        for (dayOffset in 0..8) {
            val dayCal = (cal.clone() as Calendar).apply {
                if (dayOffset > 0) add(Calendar.DAY_OF_YEAR, dayOffset)
                set(Calendar.HOUR_OF_DAY, (endMinutes / 60).coerceAtMost(23))
                set(Calendar.MINUTE, endMinutes % 60)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (dayCal.get(Calendar.DAY_OF_WEEK) in settings.workDays &&
                dayCal.timeInMillis > nowMillis + 10_000L
            ) {
                return dayCal.timeInMillis
            }
        }
        return null
    }

    /**
     * Checks if the given timestamp is within the configured working day & working hours window.
     * Grants a small tolerance (+/- 5 min) so drifted AlarmManager ticks at 08:00 or 16:00 still pass.
     */
    fun isWithinWorkWindow(millis: Long, settings: WorkScheduleSettings, toleranceMinutes: Int = 5): Boolean {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        if (dow !in settings.workDays) return false
        val totalMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        return totalMinutes >= (settings.startTotalMinutes - toleranceMinutes) &&
            totalMinutes <= (settings.endTotalMinutes + toleranceMinutes)
    }

    fun isCurrentlyWorkingTime(settings: WorkScheduleSettings): Boolean =
        isWithinWorkWindow(System.currentTimeMillis(), settings, toleranceMinutes = 0)

    fun canScheduleExactAlarms(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun formatNextReminder(millis: Long): String {
        if (millis <= 0L) return "غير مجدول"
        val target = Calendar.getInstance().apply { timeInMillis = millis }
        val today = Calendar.getInstance()
        val tomorrow = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }

        val timeStr = SimpleDateFormat("HH:mm", Locale.US).format(Date(millis))
        return when {
            sameDay(target, today) -> "اليوم الساعة $timeStr"
            sameDay(target, tomorrow) -> "غداً الساعة $timeStr"
            else -> {
                val dayName = AlgerianLocale.dayNamesAr[target.get(Calendar.DAY_OF_WEEK)] ?: ""
                val dateStr = SimpleDateFormat("dd/MM", Locale.US).format(Date(millis))
                "$dayName $dateStr الساعة $timeStr"
            }
        }
    }

    private fun sameDay(a: Calendar, b: Calendar): Boolean =
        a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
}
