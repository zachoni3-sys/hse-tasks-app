package dz.hse.tasks.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dz.hse.tasks.MainActivity
import dz.hse.tasks.R
import dz.hse.tasks.data.SettingsStore
import dz.hse.tasks.data.TaskPriority
import dz.hse.tasks.data.TaskRepository

object NotificationHelper {
    const val CHANNEL_REMINDERS = "hse_reminders_channel"
    const val CHANNEL_PERSISTENT = "hse_persistent_status_channel"

    private const val NOTIF_ID_REMINDER = 9001
    private const val NOTIF_ID_PERSISTENT = 9002

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val audioAttrs = AudioAttributes.Builder()
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .build()

        val reminderChannel = NotificationChannel(
            CHANNEL_REMINDERS,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notification_channel_desc)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 250, 150, 250)
            setSound(soundUri, audioAttrs)
        }

        val ongoingChannel = NotificationChannel(
            CHANNEL_PERSISTENT,
            context.getString(R.string.ongoing_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.ongoing_channel_desc)
            setShowBadge(true)
            enableVibration(false)
            setSound(null, null)
        }

        manager.createNotificationChannel(reminderChannel)
        manager.createNotificationChannel(ongoingChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun showReminderNotification(context: Context, isTest: Boolean = false) {
        createChannels(context)
        if (!hasNotificationPermission(context)) return

        val repo = TaskRepository(context)
        val store = SettingsStore(context)
        val settings = store.loadSettings()
        val incomplete = repo.getIncompleteTasksForReminder()

        if (incomplete.isEmpty() && !isTest) {
            cancelPersistentNotification(context)
            return
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("open_tab", "tasks")
        }
        val openPending = PendingIntent.getActivity(
            context,
            100,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val avgProgress = if (incomplete.isNotEmpty()) {
            incomplete.map { it.progress }.average().toInt()
        } else 100

        val urgentCount = incomplete.count { it.priority == TaskPriority.URGENT }

        val title = when {
            isTest && incomplete.isEmpty() -> "تجربة الإشعار — كل المهام مكتملة ✅"
            isTest -> "تجربة التذكير (HSE): ${incomplete.size} مهام غير مكتملة"
            urgentCount > 0 -> "تذكير HSE عاجل: ${incomplete.size} مهام قيد المتابعة ($urgentCount عاجلة)"
            else -> "تذكير مصلحة الوقاية والأمن: ${incomplete.size} مهام غير مكتملة"
        }

        val summaryText = if (incomplete.isEmpty()) {
            "الإشعارات تعمل بشكل صحيح! التذكير القادم سيكون ضمن ساعات العمل (${settings.formattedRange()})."
        } else {
            "متوسط التقدم: $avgProgress% • التذكير كل ${settings.intervalHours} ساعات (${settings.formattedRange()})"
        }

        val inboxStyle = NotificationCompat.InboxStyle()
            .setBigContentTitle(title)
            .setSummaryText("Service HSE · مصلحة الوقاية والأمن")

        if (incomplete.isEmpty()) {
            inboxStyle.addLine("لا توجد مهام غير مكتملة حالياً.")
        } else {
            incomplete.take(7).forEach { task ->
                val prioMark = when (task.priority) {
                    TaskPriority.URGENT -> "🔴"
                    TaskPriority.HIGH -> "🟠"
                    TaskPriority.MEDIUM -> "🟡"
                    TaskPriority.LOW -> "⚪"
                }
                val zonePart = if (task.zone.isNotBlank()) " — ${task.zone}" else ""
                inboxStyle.addLine("$prioMark [${task.progress}%] ${task.title}$zonePart")
            }
            if (incomplete.size > 7) {
                inboxStyle.addLine("+ ${incomplete.size - 7} مهام أخرى غير مكتملة داخل التطبيق...")
            }
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_notification_shield)
            .setColor(0x0F2942)
            .setContentTitle(title)
            .setContentText(summaryText)
            .setStyle(inboxStyle)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .addAction(0, "فتح المهام وتحديث التقدم", openPending)

        try {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_REMINDER, builder.build())
            if (!isTest) {
                store.setLastReminderMillis(System.currentTimeMillis())
                refreshPersistentNotification(context)
            }
        } catch (_: SecurityException) {
            // Permission revoked mid-flight
        }
    }

    /**
     * Keeps a quiet persistent ongoing notification visible during work hours (08:00-16:00)
     * whenever there are incomplete tasks, fulfilling "تذكير دائم". Automatically clears
     * after 16:00, on Fri/Sat, or when all tasks reach 100%.
     */
    fun refreshPersistentNotification(context: Context) {
        createChannels(context)
        if (!hasNotificationPermission(context)) return

        val store = SettingsStore(context)
        val settings = store.loadSettings()
        if (!settings.notificationsEnabled || !settings.persistentOngoingEnabled) {
            cancelPersistentNotification(context)
            return
        }

        if (!ReminderScheduler.isCurrentlyWorkingTime(settings)) {
            cancelPersistentNotification(context)
            return
        }

        val incomplete = TaskRepository(context).getIncompleteTasksForReminder()
        if (incomplete.isEmpty()) {
            cancelPersistentNotification(context)
            return
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("open_tab", "tasks")
        }
        val openPending = PendingIntent.getActivity(
            context,
            101,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val avgProgress = incomplete.map { it.progress }.average().toInt()
        val nextText = ReminderScheduler.formatNextReminder(store.getNextReminderMillis())

        val firstTasks = incomplete.take(3).joinToString(" • ") { "${it.title} (${it.progress}%)" }

        val ongoing = NotificationCompat.Builder(context, CHANNEL_PERSISTENT)
            .setSmallIcon(R.drawable.ic_notification_shield)
            .setColor(0x059669)
            .setContentTitle("متابعة HSE: ${incomplete.size} مهام غير مكتملة ($avgProgress%)")
            .setContentText(firstTasks)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("$firstTasks\nالتذكير الصوتي القادم: $nextText")
            )
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openPending)
            .setProgress(100, avgProgress, false)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_PERSISTENT, ongoing)
        } catch (_: SecurityException) {
            // Permission revoked
        }
    }

    fun cancelPersistentNotification(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIF_ID_PERSISTENT)
    }
}
