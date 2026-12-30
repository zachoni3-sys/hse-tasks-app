package dz.hse.tasks.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dz.hse.tasks.data.SettingsStore

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val appCtx = context.applicationContext
        val store = SettingsStore(appCtx)
        val settings = store.loadSettings()

        when (action) {
            ReminderScheduler.ACTION_REMINDER_TICK -> {
                if (settings.notificationsEnabled &&
                    ReminderScheduler.isWithinWorkWindow(System.currentTimeMillis(), settings, toleranceMinutes = 10)
                ) {
                    NotificationHelper.showReminderNotification(appCtx, isTest = false)
                } else {
                    NotificationHelper.cancelPersistentNotification(appCtx)
                }
                ReminderScheduler.scheduleNext(appCtx)
            }

            ReminderScheduler.ACTION_END_SHIFT_CLEANUP -> {
                NotificationHelper.cancelPersistentNotification(appCtx)
                ReminderScheduler.scheduleNext(appCtx)
            }

            ReminderScheduler.ACTION_DISMISS_PERSISTENT -> {
                NotificationHelper.cancelPersistentNotification(appCtx)
            }

            Intent.ACTION_BOOT_COMPLETED,
            "android.intent.action.QUICKBOOT_POWERON",
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED" -> {
                NotificationHelper.createChannels(appCtx)
                ReminderScheduler.scheduleNext(appCtx)
                NotificationHelper.refreshPersistentNotification(appCtx)
            }
        }
    }
}
