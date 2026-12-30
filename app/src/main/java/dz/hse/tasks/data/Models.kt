package dz.hse.tasks.data

import java.util.Calendar

enum class HseCategory(
    val code: String,
    val labelAr: String,
    val labelFr: String,
    val colorHex: Long
) {
    INCENDIE("INC", "الوقاية من الحريق", "Incendie / RIA", 0xFFDC2626),
    EPI("EPI", "معدات الوقاية الفردية", "EPI", 0xFF2563EB),
    INSPECTION("INS", "التفتيش والمراقبة", "Inspection / Audit", 0xFF059669),
    SIGNALISATION("SIG", "إشارات السلامة", "Signalisation", 0xFFD97706),
    INCIDENTS("ACC", "الحوادث والمخاطر", "Incidents / Risques", 0xFFB91C1C),
    PERMIS("PDT", "رخص العمل", "Permis de travail", 0xFF7C3AED),
    FORMATION("FOR", "التوعية والتكوين", "Sensibilisation HSE", 0xFF0891B2),
    ENVIRONNEMENT("ENV", "النظافة والبيئة", "Hygiène & Env.", 0xFF16A34A),
    AUTRE("AUT", "أشغال أخرى", "Autres travaux", 0xFF475569);

    val fullLabel: String get() = "$labelAr ($labelFr)"

    companion object {
        fun fromCode(code: String): HseCategory =
            entries.firstOrNull { it.code == code || it.name == code } ?: AUTRE
    }
}

enum class TaskPriority(
    val level: Int,
    val labelAr: String,
    val labelFr: String,
    val colorHex: Long
) {
    URGENT(4, "عاجلة", "Urgent", 0xFFDC2626),
    HIGH(3, "مرتفعة", "Élevée", 0xFFEA580C),
    MEDIUM(2, "متوسطة", "Moyenne", 0xFFD97706),
    LOW(1, "عادية", "Normale", 0xFF64748B);

    val fullLabel: String get() = "$labelAr · $labelFr"

    companion object {
        fun fromName(name: String): TaskPriority =
            entries.firstOrNull { it.name == name } ?: MEDIUM
    }
}

enum class TaskStatus(val labelAr: String, val labelFr: String, val colorHex: Long) {
    NOT_STARTED("لم تبدأ", "En attente", 0xFF64748B),
    IN_PROGRESS("قيد الإنجاز", "En cours", 0xFFD97706),
    COMPLETED("مكتملة", "Terminée", 0xFF059669);

    companion object {
        fun fromProgress(progress: Int): TaskStatus = when {
            progress >= 100 -> COMPLETED
            progress <= 0 -> NOT_STARTED
            else -> IN_PROGRESS
        }
    }
}

data class HseTask(
    val id: Long = 0,
    val title: String,
    val description: String = "",
    val category: HseCategory = HseCategory.INSPECTION,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val zone: String = "",
    val assignee: String = "",
    val progress: Int = 0,
    val dueDateMillis: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val completedAtMillis: Long? = null,
    val reminderEnabled: Boolean = true,
    val notes: String = ""
) {
    val status: TaskStatus get() = TaskStatus.fromProgress(progress)
    val isCompleted: Boolean get() = progress >= 100
    val isOverdue: Boolean
        get() = !isCompleted && dueDateMillis != null && dueDateMillis < startOfTodayMillis()
}

data class TaskProgressLog(
    val id: Long = 0,
    val taskId: Long,
    val oldProgress: Int,
    val newProgress: Int,
    val note: String = "",
    val timestampMillis: Long = System.currentTimeMillis()
)

data class WorkScheduleSettings(
    val notificationsEnabled: Boolean = true,
    val persistentOngoingEnabled: Boolean = true,
    val startHour: Int = 8,
    val startMinute: Int = 0,
    val endHour: Int = 16,
    val endMinute: Int = 0,
    val intervalHours: Int = 2,
    val workDays: Set<Int> = DEFAULT_WORK_DAYS,
    val factoryName: String = "مصلحة الوقاية والأمن الصناعي (Service HSE)",
    val supervisorName: String = ""
) {
    companion object {
        // Sunday to Thursday (standard Algerian industrial work week)
        val DEFAULT_WORK_DAYS: Set<Int> = setOf(
            Calendar.SUNDAY,
            Calendar.MONDAY,
            Calendar.TUESDAY,
            Calendar.WEDNESDAY,
            Calendar.THURSDAY
        )
    }

    val startTotalMinutes: Int get() = startHour * 60 + startMinute
    val endTotalMinutes: Int get() = endHour * 60 + endMinute

    fun slotMinutesForDay(): List<Int> {
        val step = (intervalHours.coerceAtLeast(1)) * 60
        val start = startTotalMinutes
        val end = endTotalMinutes
        if (end < start) return listOf(start)
        val result = mutableListOf<Int>()
        var current = start
        while (current <= end) {
            result.add(current)
            current += step
        }
        return result
    }

    fun formattedSlots(): List<String> = slotMinutesForDay().map { mins ->
        "%02d:%02d".format(mins / 60, mins % 60)
    }

    fun formattedRange(): String =
        "%02d:%02d - %02d:%02d".format(startHour, startMinute, endHour, endMinute)
}

data class CategoryStat(
    val category: HseCategory,
    val total: Int,
    val completed: Int,
    val inProgress: Int,
    val notStarted: Int,
    val averageProgress: Float
)

data class PriorityStat(
    val priority: TaskPriority,
    val total: Int,
    val completed: Int,
    val averageProgress: Float
)

data class MonthlyReportData(
    val year: Int,
    val month: Int, // 1..12
    val totalTasks: Int,
    val completedTasks: Int,
    val inProgressTasks: Int,
    val notStartedTasks: Int,
    val overdueTasks: Int,
    val completionRate: Float,
    val averageProgress: Float,
    val categoryStats: List<CategoryStat>,
    val priorityStats: List<PriorityStat>,
    val tasks: List<HseTask>,
    val logsByTask: Map<Long, List<TaskProgressLog>>,
    val totalLogEntries: Int
)

fun startOfTodayMillis(): Long {
    val cal = Calendar.getInstance()
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

object AlgerianLocale {
    val monthNamesAr = arrayOf(
        "جانفي", "فيفري", "مارس", "أفريل", "ماي", "جوان",
        "جويلية", "أوت", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    val monthNamesFr = arrayOf(
        "Janvier", "Février", "Mars", "Avril", "Mai", "Juin",
        "Juillet", "Août", "Septembre", "Octobre", "Novembre", "Décembre"
    )

    val dayNamesAr = mapOf(
        Calendar.SUNDAY to "الأحد",
        Calendar.MONDAY to "الاثنين",
        Calendar.TUESDAY to "الثلاثاء",
        Calendar.WEDNESDAY to "الأربعاء",
        Calendar.THURSDAY to "الخميس",
        Calendar.FRIDAY to "الجمعة",
        Calendar.SATURDAY to "السبت"
    )

    val orderedDays = listOf(
        Calendar.SUNDAY,
        Calendar.MONDAY,
        Calendar.TUESDAY,
        Calendar.WEDNESDAY,
        Calendar.THURSDAY,
        Calendar.FRIDAY,
        Calendar.SATURDAY
    )

    val suggestedZones = listOf(
        "الورشة 1 (Atelier 1)",
        "الورشة 2 (Atelier 2)",
        "المستودع الرئيسي (Magasin)",
        "منطقة الإنتاج (Production)",
        "المحطة الكهربائية (Poste élec.)",
        "غرفة الغلايات (Chaufferie)",
        "المحيط الخارجي (Extérieur)",
        "الإدارة (Administration)"
    )

    fun monthLabel(year: Int, month1Based: Int): String {
        val idx = (month1Based - 1).coerceIn(0, 11)
        return "${monthNamesAr[idx]} $year"
    }

    fun monthLabelFull(year: Int, month1Based: Int): String {
        val idx = (month1Based - 1).coerceIn(0, 11)
        return "${monthNamesAr[idx]} / ${monthNamesFr[idx]} $year"
    }
}
