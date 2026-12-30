package dz.hse.tasks.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import dz.hse.tasks.data.TaskDatabaseHelper.Companion.COL_ASSIGNEE
import dz.hse.tasks.data.TaskDatabaseHelper.Companion.COL_CATEGORY
import dz.hse.tasks.data.TaskDatabaseHelper.Companion.COL_COMPLETED_AT
import dz.hse.tasks.data.TaskDatabaseHelper.Companion.COL_CREATED_AT
import dz.hse.tasks.data.TaskDatabaseHelper.Companion.COL_DESCRIPTION
import dz.hse.tasks.data.TaskDatabaseHelper.Companion.COL_DUE_DATE
import dz.hse.tasks.data.TaskDatabaseHelper.Companion.COL_ID
import dz.hse.tasks.data.TaskDatabaseHelper.Companion.COL_LOG_ID
import dz.hse.tasks.data.TaskDatabaseHelper.Companion.COL_LOG_NEW_PROGRESS
import dz.hse.tasks.data.TaskDatabaseHelper.Companion.COL_LOG_NOTE
import dz.hse.tasks.data.TaskDatabaseHelper.Companion.COL_LOG_OLD_PROGRESS
import dz.hse.tasks.data.TaskDatabaseHelper.Companion.COL_LOG_TASK_ID
import dz.hse.tasks.data.TaskDatabaseHelper.Companion.COL_LOG_TIMESTAMP
import dz.hse.tasks.data.TaskDatabaseHelper.Companion.COL_NOTES
import dz.hse.tasks.data.TaskDatabaseHelper.Companion.COL_PRIORITY
import dz.hse.tasks.data.TaskDatabaseHelper.Companion.COL_PROGRESS
import dz.hse.tasks.data.TaskDatabaseHelper.Companion.COL_REMINDER_ENABLED
import dz.hse.tasks.data.TaskDatabaseHelper.Companion.COL_TITLE
import dz.hse.tasks.data.TaskDatabaseHelper.Companion.COL_UPDATED_AT
import dz.hse.tasks.data.TaskDatabaseHelper.Companion.COL_ZONE
import dz.hse.tasks.data.TaskDatabaseHelper.Companion.TABLE_LOGS
import dz.hse.tasks.data.TaskDatabaseHelper.Companion.TABLE_TASKS
import java.util.Calendar

class TaskRepository(context: Context) {
    private val dbHelper = TaskDatabaseHelper(context.applicationContext)

    fun getAllTasks(): List<HseTask> {
        val list = mutableListOf<HseTask>()
        val db = dbHelper.readableDatabase
        db.query(
            TABLE_TASKS,
            null,
            null,
            null,
            null,
            null,
            "CASE WHEN $COL_PROGRESS >= 100 THEN 1 ELSE 0 END ASC, $COL_UPDATED_AT DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(cursor.toTask())
            }
        }
        return list.sortedWith(
            compareBy<HseTask> { if (it.isCompleted) 1 else 0 }
                .thenByDescending { it.priority.level }
                .thenBy { it.dueDateMillis ?: Long.MAX_VALUE }
                .thenByDescending { it.updatedAtMillis }
        )
    }

    fun getIncompleteTasksForReminder(): List<HseTask> {
        val list = mutableListOf<HseTask>()
        val db = dbHelper.readableDatabase
        db.query(
            TABLE_TASKS,
            null,
            "$COL_PROGRESS < 100 AND $COL_REMINDER_ENABLED = 1",
            null,
            null,
            null,
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(cursor.toTask())
            }
        }
        return list.sortedWith(
            compareByDescending<HseTask> { it.priority.level }
                .thenBy { it.dueDateMillis ?: Long.MAX_VALUE }
                .thenBy { it.progress }
        )
    }

    fun getTaskById(id: Long): HseTask? {
        val db = dbHelper.readableDatabase
        db.query(
            TABLE_TASKS,
            null,
            "$COL_ID = ?",
            arrayOf(id.toString()),
            null,
            null,
            null
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.toTask() else null
        }
    }

    fun insertTask(task: HseTask, initialNote: String = ""): Long {
        val now = System.currentTimeMillis()
        val progress = task.progress.coerceIn(0, 100)
        val completedAt = if (progress >= 100) now else null

        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            val values = ContentValues().apply {
                put(COL_TITLE, task.title.trim())
                put(COL_DESCRIPTION, task.description.trim())
                put(COL_CATEGORY, task.category.code)
                put(COL_PRIORITY, task.priority.name)
                put(COL_ZONE, task.zone.trim())
                put(COL_ASSIGNEE, task.assignee.trim())
                put(COL_PROGRESS, progress)
                if (task.dueDateMillis != null) put(COL_DUE_DATE, task.dueDateMillis) else putNull(COL_DUE_DATE)
                put(COL_CREATED_AT, now)
                put(COL_UPDATED_AT, now)
                if (completedAt != null) put(COL_COMPLETED_AT, completedAt) else putNull(COL_COMPLETED_AT)
                put(COL_REMINDER_ENABLED, if (task.reminderEnabled) 1 else 0)
                put(COL_NOTES, task.notes.trim())
            }
            val newId = db.insertOrThrow(TABLE_TASKS, null, values)
            val logNote = initialNote.trim().ifBlank {
                if (progress > 0) "إنشاء المهمة بنسبة إنجاز $progress%" else "إنشاء مهمة جديدة"
            }
            insertLogInternal(db, newId, 0, progress, logNote, now)
            db.setTransactionSuccessful()
            return newId
        } finally {
            db.endTransaction()
        }
    }

    fun updateTask(task: HseTask, progressNote: String = "") {
        val existing = getTaskById(task.id) ?: return
        val now = System.currentTimeMillis()
        val newProgress = task.progress.coerceIn(0, 100)
        val completedAt = when {
            newProgress >= 100 && existing.completedAtMillis != null -> existing.completedAtMillis
            newProgress >= 100 -> now
            else -> null
        }

        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            val values = ContentValues().apply {
                put(COL_TITLE, task.title.trim())
                put(COL_DESCRIPTION, task.description.trim())
                put(COL_CATEGORY, task.category.code)
                put(COL_PRIORITY, task.priority.name)
                put(COL_ZONE, task.zone.trim())
                put(COL_ASSIGNEE, task.assignee.trim())
                put(COL_PROGRESS, newProgress)
                if (task.dueDateMillis != null) put(COL_DUE_DATE, task.dueDateMillis) else putNull(COL_DUE_DATE)
                put(COL_UPDATED_AT, now)
                if (completedAt != null) put(COL_COMPLETED_AT, completedAt) else putNull(COL_COMPLETED_AT)
                put(COL_REMINDER_ENABLED, if (task.reminderEnabled) 1 else 0)
                put(COL_NOTES, task.notes.trim())
            }
            db.update(TABLE_TASKS, values, "$COL_ID = ?", arrayOf(task.id.toString()))
            if (existing.progress != newProgress || progressNote.isNotBlank()) {
                val note = progressNote.trim().ifBlank {
                    when {
                        newProgress >= 100 -> "تم إكمال المهمة بنجاح (100%)"
                        newProgress > existing.progress -> "تقدم في الأشغال من ${existing.progress}% إلى $newProgress%"
                        newProgress < existing.progress -> "تعديل النسبة من ${existing.progress}% إلى $newProgress%"
                        else -> "تحديث بيانات المهمة"
                    }
                }
                insertLogInternal(db, task.id, existing.progress, newProgress, note, now)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun updateTaskProgress(taskId: Long, newProgressRaw: Int, note: String = "") {
        val existing = getTaskById(taskId) ?: return
        val newProgress = newProgressRaw.coerceIn(0, 100)
        if (existing.progress == newProgress && note.isBlank()) return

        val now = System.currentTimeMillis()
        val completedAt = when {
            newProgress >= 100 && existing.completedAtMillis != null -> existing.completedAtMillis
            newProgress >= 100 -> now
            else -> null
        }

        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            val values = ContentValues().apply {
                put(COL_PROGRESS, newProgress)
                put(COL_UPDATED_AT, now)
                if (completedAt != null) put(COL_COMPLETED_AT, completedAt) else putNull(COL_COMPLETED_AT)
                if (note.isNotBlank()) put(COL_NOTES, note.trim())
            }
            db.update(TABLE_TASKS, values, "$COL_ID = ?", arrayOf(taskId.toString()))
            val finalNote = note.trim().ifBlank {
                if (newProgress >= 100) "اكتمال المهمة (100%)"
                else "تحديث نسبة الإنجاز: ${existing.progress}% ← $newProgress%"
            }
            insertLogInternal(db, taskId, existing.progress, newProgress, finalNote, now)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun deleteTask(taskId: Long) {
        dbHelper.writableDatabase.delete(TABLE_TASKS, "$COL_ID = ?", arrayOf(taskId.toString()))
    }

    fun getLogsForTask(taskId: Long): List<TaskProgressLog> {
        val list = mutableListOf<TaskProgressLog>()
        val db = dbHelper.readableDatabase
        db.query(
            TABLE_LOGS,
            null,
            "$COL_LOG_TASK_ID = ?",
            arrayOf(taskId.toString()),
            null,
            null,
            "$COL_LOG_TIMESTAMP DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(cursor.toLog())
            }
        }
        return list
    }

    fun getAllLogs(): Map<Long, List<TaskProgressLog>> {
        val map = mutableMapOf<Long, MutableList<TaskProgressLog>>()
        val db = dbHelper.readableDatabase
        db.query(
            TABLE_LOGS,
            null,
            null,
            null,
            null,
            null,
            "$COL_LOG_TIMESTAMP DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val log = cursor.toLog()
                map.getOrPut(log.taskId) { mutableListOf() }.add(log)
            }
        }
        return map
    }

    fun buildMonthlyReport(year: Int, month1Based: Int): MonthlyReportData {
        val startCal = Calendar.getInstance().apply {
            clear()
            set(year, month1Based - 1, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val monthStart = startCal.timeInMillis
        val endCal = (startCal.clone() as Calendar).apply {
            add(Calendar.MONTH, 1)
            add(Calendar.MILLISECOND, -1)
        }
        val monthEnd = endCal.timeInMillis

        val allTasks = getAllTasks()
        val allLogs = getAllLogs()

        // Include tasks created, updated, or completed in this month, OR unfinished tasks created before monthEnd
        val monthTasks = allTasks.filter { task ->
            val createdInMonth = task.createdAtMillis in monthStart..monthEnd
            val updatedInMonth = task.updatedAtMillis in monthStart..monthEnd
            val completedInMonth = task.completedAtMillis != null && task.completedAtMillis in monthStart..monthEnd
            val hasLogInMonth = allLogs[task.id]?.any { it.timestampMillis in monthStart..monthEnd } == true
            val carriedOverOpen = !task.isCompleted && task.createdAtMillis <= monthEnd &&
                System.currentTimeMillis() >= monthStart
            createdInMonth || updatedInMonth || completedInMonth || hasLogInMonth || carriedOverOpen
        }.sortedWith(
            compareBy<HseTask> { if (it.isCompleted) 1 else 0 }
                .thenByDescending { it.priority.level }
                .thenBy { it.category.ordinal }
                .thenByDescending { it.updatedAtMillis }
        )

        val logsInMonthByTask = monthTasks.associate { task ->
            val logs = allLogs[task.id].orEmpty().filter { it.timestampMillis in monthStart..monthEnd }
            task.id to (if (logs.isNotEmpty()) logs else allLogs[task.id].orEmpty().take(3))
        }

        val total = monthTasks.size
        val completed = monthTasks.count { it.isCompleted }
        val inProgress = monthTasks.count { it.progress in 1..99 }
        val notStarted = monthTasks.count { it.progress <= 0 }
        val overdue = monthTasks.count { it.isOverdue }
        val completionRate = if (total > 0) (completed * 100f / total) else 0f
        val avgProgress = if (total > 0) monthTasks.map { it.progress }.average().toFloat() else 0f

        val catStats = HseCategory.entries.mapNotNull { cat ->
            val catTasks = monthTasks.filter { it.category == cat }
            if (catTasks.isEmpty()) null
            else CategoryStat(
                category = cat,
                total = catTasks.size,
                completed = catTasks.count { it.isCompleted },
                inProgress = catTasks.count { it.progress in 1..99 },
                notStarted = catTasks.count { it.progress <= 0 },
                averageProgress = catTasks.map { it.progress }.average().toFloat()
            )
        }.sortedByDescending { it.total }

        val prioStats = TaskPriority.entries.mapNotNull { prio ->
            val prioTasks = monthTasks.filter { it.priority == prio }
            if (prioTasks.isEmpty()) null
            else PriorityStat(
                priority = prio,
                total = prioTasks.size,
                completed = prioTasks.count { it.isCompleted },
                averageProgress = prioTasks.map { it.progress }.average().toFloat()
            )
        }

        val totalLogs = allLogs.values.flatten().count { it.timestampMillis in monthStart..monthEnd }

        return MonthlyReportData(
            year = year,
            month = month1Based,
            totalTasks = total,
            completedTasks = completed,
            inProgressTasks = inProgress,
            notStartedTasks = notStarted,
            overdueTasks = overdue,
            completionRate = completionRate,
            averageProgress = avgProgress,
            categoryStats = catStats,
            priorityStats = prioStats,
            tasks = monthTasks,
            logsByTask = logsInMonthByTask,
            totalLogEntries = totalLogs
        )
    }

    private fun insertLogInternal(
        db: android.database.sqlite.SQLiteDatabase,
        taskId: Long,
        oldProgress: Int,
        newProgress: Int,
        note: String,
        timestamp: Long
    ) {
        val values = ContentValues().apply {
            put(COL_LOG_TASK_ID, taskId)
            put(COL_LOG_OLD_PROGRESS, oldProgress)
            put(COL_LOG_NEW_PROGRESS, newProgress)
            put(COL_LOG_NOTE, note)
            put(COL_LOG_TIMESTAMP, timestamp)
        }
        db.insert(TABLE_LOGS, null, values)
    }

    private fun Cursor.toTask(): HseTask {
        val dueIdx = getColumnIndexOrThrow(COL_DUE_DATE)
        val completedIdx = getColumnIndexOrThrow(COL_COMPLETED_AT)
        return HseTask(
            id = getLong(getColumnIndexOrThrow(COL_ID)),
            title = getString(getColumnIndexOrThrow(COL_TITLE)),
            description = getString(getColumnIndexOrThrow(COL_DESCRIPTION)),
            category = HseCategory.fromCode(getString(getColumnIndexOrThrow(COL_CATEGORY))),
            priority = TaskPriority.fromName(getString(getColumnIndexOrThrow(COL_PRIORITY))),
            zone = getString(getColumnIndexOrThrow(COL_ZONE)),
            assignee = getString(getColumnIndexOrThrow(COL_ASSIGNEE)),
            progress = getInt(getColumnIndexOrThrow(COL_PROGRESS)).coerceIn(0, 100),
            dueDateMillis = if (isNull(dueIdx)) null else getLong(dueIdx),
            createdAtMillis = getLong(getColumnIndexOrThrow(COL_CREATED_AT)),
            updatedAtMillis = getLong(getColumnIndexOrThrow(COL_UPDATED_AT)),
            completedAtMillis = if (isNull(completedIdx)) null else getLong(completedIdx),
            reminderEnabled = getInt(getColumnIndexOrThrow(COL_REMINDER_ENABLED)) == 1,
            notes = getString(getColumnIndexOrThrow(COL_NOTES))
        )
    }

    private fun Cursor.toLog(): TaskProgressLog = TaskProgressLog(
        id = getLong(getColumnIndexOrThrow(COL_LOG_ID)),
        taskId = getLong(getColumnIndexOrThrow(COL_LOG_TASK_ID)),
        oldProgress = getInt(getColumnIndexOrThrow(COL_LOG_OLD_PROGRESS)),
        newProgress = getInt(getColumnIndexOrThrow(COL_LOG_NEW_PROGRESS)),
        note = getString(getColumnIndexOrThrow(COL_LOG_NOTE)),
        timestampMillis = getLong(getColumnIndexOrThrow(COL_LOG_TIMESTAMP))
    )
}
