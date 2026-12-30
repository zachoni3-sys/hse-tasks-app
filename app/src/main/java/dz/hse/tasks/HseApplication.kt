package dz.hse.tasks

import android.app.Application
import dz.hse.tasks.notifications.NotificationHelper
import dz.hse.tasks.notifications.ReminderScheduler

class HseApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
        ReminderScheduler.scheduleNext(this)
        NotificationHelper.refreshPersistentNotification(this)
    }
}
