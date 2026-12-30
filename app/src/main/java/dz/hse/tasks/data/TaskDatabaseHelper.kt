package dz.hse.tasks.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.util.Calendar

class TaskDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_TASKS (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_TITLE TEXT NOT NULL,
                $COL_DESCRIPTION TEXT NOT NULL DEFAULT '',
                $COL_CATEGORY TEXT NOT NULL DEFAULT 'INS',
                $COL_PRIORITY TEXT NOT NULL DEFAULT 'MEDIUM',
                $COL_ZONE TEXT NOT NULL DEFAULT '',
                $COL_ASSIGNEE TEXT NOT NULL DEFAULT '',
                $COL_PROGRESS INTEGER NOT NULL DEFAULT 0,
                $COL_DUE_DATE INTEGER,
                $COL_CREATED_AT INTEGER NOT NULL,
                $COL_UPDATED_AT INTEGER NOT NULL,
                $COL_COMPLETED_AT INTEGER,
                $COL_REMINDER_ENABLED INTEGER NOT NULL DEFAULT 1,
                $COL_NOTES TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_LOGS (
                $COL_LOG_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_LOG_TASK_ID INTEGER NOT NULL,
                $COL_LOG_OLD_PROGRESS INTEGER NOT NULL,
                $COL_LOG_NEW_PROGRESS INTEGER NOT NULL,
                $COL_LOG_NOTE TEXT NOT NULL DEFAULT '',
                $COL_LOG_TIMESTAMP INTEGER NOT NULL,
                FOREIGN KEY($COL_LOG_TASK_ID) REFERENCES $TABLE_TASKS($COL_ID) ON DELETE CASCADE
            )
            """.trimIndent()
        )

        db.execSQL("CREATE INDEX idx_tasks_created ON $TABLE_TASKS($COL_CREATED_AT)")
        db.execSQL("CREATE INDEX idx_logs_task ON $TABLE_LOGS($COL_LOG_TASK_ID)")

        seedInitialTasks(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Future schema migrations go here
    }

    private fun seedInitialTasks(db: SQLiteDatabase) {
        val now = System.currentTimeMillis()
        val dayMs = 24L * 60L * 60L * 1000L

        val todayEnd = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 16)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        data class Seed(
            val title: String,
            val desc: String,
            val cat: HseCategory,
            val prio: TaskPriority,
            val zone: String,
            val assignee: String,
            val progress: Int,
            val dueOffsetDays: Int,
            val createdOffsetDays: Int,
            val notes: String,
            val logNote: String
        )

        val seeds = listOf(
            Seed(
                title = "تفقد وصيانة مطفآت الحريق (Extincteurs)",
                desc = "مراقبة الضغط وتواريخ الصلاحية وأختام الأمان لجميع مطفآت CO2 و ABC.",
                cat = HseCategory.INCENDIE,
                prio = TaskPriority.URGENT,
                zone = "المستودع الرئيسي (Magasin)",
                assignee = "فريق الوقاية",
                progress = 65,
                dueOffsetDays = 1,
                createdOffsetDays = -2,
                notes = "تم فحص 13 من أصل 20 مطفأة، بقي الجناح الخلفي.",
                logNote = "إنهاء فحص الجناح الأمامي والوسط، بقي 7 مطفآت"
            ),
            Seed(
                title = "مراقبة ارتداء معدات الوقاية الفردية (EPI)",
                desc = "التأكد من ارتداء الخوذ، الأحذية الواقية، والنظارات في خطوط الإنتاج.",
                cat = HseCategory.EPI,
                prio = TaskPriority.HIGH,
                zone = "الورشة 2 (Atelier 2)",
                assignee = "مراقب HSE",
                progress = 40,
                dueOffsetDays = 0,
                createdOffsetDays = -1,
                notes = "تم تسجيل نقص في 3 أزواج من القفازات المضادة للقطع.",
                logNote = "تحديث: تم توزيع القفازات الجديدة على فريق الصيانة"
            ),
            Seed(
                title = "استبدال لافتات مخارج الطوارئ (Signalisation)",
                desc = "تركيب لوحات مضيئة جديدة لتوجيه الإخلاء نحو نقطة التجمع.",
                cat = HseCategory.SIGNALISATION,
                prio = TaskPriority.MEDIUM,
                zone = "منطقة الإنتاج (Production)",
                assignee = "فريق الصيانة",
                progress = 100,
                dueOffsetDays = -1,
                createdOffsetDays = -4,
                notes = "تم تركيب جميع اللافتات بنجاح والتأكد من وضوحها ليلاً.",
                logNote = "اكتمال تركيب 6 لافتات وإغلاق المهمة"
            ),
            Seed(
                title = "إعداد رخصة عمل على ارتفاع (Permis de travail)",
                desc = "فحص الحواجز، حزام الأمان (Harnais)، وحالة السقالة قبل السماح بالأشغال.",
                cat = HseCategory.PERMIS,
                prio = TaskPriority.HIGH,
                zone = "الورشة 1 (Atelier 1)",
                assignee = "مسؤول HSE",
                progress = 0,
                dueOffsetDays = 2,
                createdOffsetDays = 0,
                notes = "بانتظار تقديم قائمة العمال وشهادات التأهيل.",
                logNote = ""
            ),
            Seed(
                title = "تقرير التفتيش الدوري لخزانة الإسعافات الأولية",
                desc = "مراقبة محتويات الخزانة وتجديد الأدوية والمستلزمات منتهية الصلاحية.",
                cat = HseCategory.INSPECTION,
                prio = TaskPriority.LOW,
                zone = "الإدارة (Administration)",
                assignee = "المكلف بالإسعاف",
                progress = 100,
                dueOffsetDays = -2,
                createdOffsetDays = -5,
                notes = "الخزانة مكتملة وجاهزة، التحديث القادم بداية الشهر.",
                logNote = "تأكيد اكتمال كافة المستلزمات الطبية"
            )
        )

        for (s in seeds) {
            val createdAt = now + s.createdOffsetDays * dayMs
            val completedAt = if (s.progress >= 100) createdAt + dayMs else null
            val values = ContentValues().apply {
                put(COL_TITLE, s.title)
                put(COL_DESCRIPTION, s.desc)
                put(COL_CATEGORY, s.cat.code)
                put(COL_PRIORITY, s.prio.name)
                put(COL_ZONE, s.zone)
                put(COL_ASSIGNEE, s.assignee)
                put(COL_PROGRESS, s.progress)
                put(COL_DUE_DATE, todayEnd + s.dueOffsetDays * dayMs)
                put(COL_CREATED_AT, createdAt)
                put(COL_UPDATED_AT, completedAt ?: now)
                if (completedAt != null) put(COL_COMPLETED_AT, completedAt)
                put(COL_REMINDER_ENABLED, 1)
                put(COL_NOTES, s.notes)
            }
            val taskId = db.insert(TABLE_TASKS, null, values)
            if (taskId > 0) {
                val initLog = ContentValues().apply {
                    put(COL_LOG_TASK_ID, taskId)
                    put(COL_LOG_OLD_PROGRESS, 0)
                    put(COL_LOG_NEW_PROGRESS, s.progress)
                    put(COL_LOG_NOTE, s.logNote.ifBlank { "إنشاء المهمة (مثال توضيحي قابل للتعديل أو الحذف)" })
                    put(COL_LOG_TIMESTAMP, completedAt ?: now)
                }
                db.insert(TABLE_LOGS, null, initLog)
            }
        }
    }

    companion object {
        const val DB_NAME = "hse_tasks.db"
        const val DB_VERSION = 1

        const val TABLE_TASKS = "tasks"
        const val COL_ID = "id"
        const val COL_TITLE = "title"
        const val COL_DESCRIPTION = "description"
        const val COL_CATEGORY = "category"
        const val COL_PRIORITY = "priority"
        const val COL_ZONE = "zone"
        const val COL_ASSIGNEE = "assignee"
        const val COL_PROGRESS = "progress"
        const val COL_DUE_DATE = "due_date"
        const val COL_CREATED_AT = "created_at"
        const val COL_UPDATED_AT = "updated_at"
        const val COL_COMPLETED_AT = "completed_at"
        const val COL_REMINDER_ENABLED = "reminder_enabled"
        const val COL_NOTES = "notes"

        const val TABLE_LOGS = "task_logs"
        const val COL_LOG_ID = "id"
        const val COL_LOG_TASK_ID = "task_id"
        const val COL_LOG_OLD_PROGRESS = "old_progress"
        const val COL_LOG_NEW_PROGRESS = "new_progress"
        const val COL_LOG_NOTE = "note"
        const val COL_LOG_TIMESTAMP = "timestamp"
    }
}
