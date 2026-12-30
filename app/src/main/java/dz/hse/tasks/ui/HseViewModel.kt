package dz.hse.tasks.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import dz.hse.tasks.data.HseCategory
import dz.hse.tasks.data.HseTask
import dz.hse.tasks.data.MonthlyReportData
import dz.hse.tasks.data.SettingsStore
import dz.hse.tasks.data.TaskProgressLog
import dz.hse.tasks.data.TaskRepository
import dz.hse.tasks.data.WorkScheduleSettings
import dz.hse.tasks.notifications.NotificationHelper
import dz.hse.tasks.notifications.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Calendar

enum class TaskFilter(val label: String) {
    ALL("الكل"),
    INCOMPLETE("غير مكتملة"),
    IN_PROGRESS("قيد الإنجاز"),
    NOT_STARTED("لم تبدأ"),
    COMPLETED("مكتملة"),
    URGENT("عاجلة")
}

data class HseUiState(
    val tasks: List<HseTask> = emptyList(),
    val settings: WorkScheduleSettings = WorkScheduleSettings(),
    val nextReminderMillis: Long = 0L,
    val lastReminderMillis: Long = 0L,
    val searchQuery: String = "",
    val selectedFilter: TaskFilter = TaskFilter.ALL,
    val selectedCategory: HseCategory? = null,
    val reportYear: Int = Calendar.getInstance().get(Calendar.YEAR),
    val reportMonth: Int = Calendar.getInstance().get(Calendar.MONTH) + 1,
    val monthlyReport: MonthlyReportData? = null,
    val selectedTaskLogs: List<TaskProgressLog> = emptyList()
)

class HseViewModel(application: Application) : AndroidViewModel(application) {
    private val appCtx = application.applicationContext
    private val repo = TaskRepository(appCtx)
    private val settingsStore = SettingsStore(appCtx)

    private val _uiState = MutableStateFlow(HseUiState())
    val uiState: StateFlow<HseUiState> = _uiState.asStateFlow()

    init {
        refreshAll()
    }

    fun refreshAll() {
        val tasks = repo.getAllTasks()
        val settings = settingsStore.loadSettings()
        val current = _uiState.value
        val report = repo.buildMonthlyReport(current.reportYear, current.reportMonth)
        _uiState.update {
            it.copy(
                tasks = tasks,
                settings = settings,
                nextReminderMillis = settingsStore.getNextReminderMillis(),
                lastReminderMillis = settingsStore.getLastReminderMillis(),
                monthlyReport = report
            )
        }
    }

    fun refreshReminderScheduleAndStatus() {
        ReminderScheduler.scheduleNext(appCtx)
        NotificationHelper.refreshPersistentNotification(appCtx)
        _uiState.update {
            it.copy(
                nextReminderMillis = settingsStore.getNextReminderMillis(),
                lastReminderMillis = settingsStore.getLastReminderMillis()
            )
        }
    }

    fun addTask(task: HseTask, initialNote: String = "") {
        repo.insertTask(task, initialNote)
        refreshAll()
        refreshReminderScheduleAndStatus()
    }

    fun updateTask(task: HseTask, progressNote: String = "") {
        repo.updateTask(task, progressNote)
        refreshAll()
        refreshReminderScheduleAndStatus()
    }

    fun updateProgress(taskId: Long, newProgress: Int, note: String = "") {
        repo.updateTaskProgress(taskId, newProgress, note)
        refreshAll()
        refreshReminderScheduleAndStatus()
        loadLogsForTask(taskId)
    }

    fun deleteTask(taskId: Long) {
        repo.deleteTask(taskId)
        refreshAll()
        refreshReminderScheduleAndStatus()
    }

    fun loadLogsForTask(taskId: Long) {
        val logs = repo.getLogsForTask(taskId)
        _uiState.update { it.copy(selectedTaskLogs = logs) }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setFilter(filter: TaskFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun setCategoryFilter(category: HseCategory?) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun changeReportMonth(delta: Int) {
        val cal = Calendar.getInstance().apply {
            clear()
            set(_uiState.value.reportYear, _uiState.value.reportMonth - 1, 1)
            add(Calendar.MONTH, delta)
        }
        val newYear = cal.get(Calendar.YEAR)
        val newMonth = cal.get(Calendar.MONTH) + 1
        val report = repo.buildMonthlyReport(newYear, newMonth)
        _uiState.update {
            it.copy(
                reportYear = newYear,
                reportMonth = newMonth,
                monthlyReport = report
            )
        }
    }

    fun saveSettings(newSettings: WorkScheduleSettings) {
        settingsStore.saveSettings(newSettings)
        _uiState.update { it.copy(settings = newSettings) }
        refreshReminderScheduleAndStatus()
    }

    fun sendTestNotification() {
        NotificationHelper.showReminderNotification(appCtx, isTest = true)
    }

    fun filteredTasks(state: HseUiState): List<HseTask> {
        val q = state.searchQuery.trim().lowercase()
        return state.tasks.filter { task ->
            val matchesFilter = when (state.selectedFilter) {
                TaskFilter.ALL -> true
                TaskFilter.INCOMPLETE -> !task.isCompleted
                TaskFilter.IN_PROGRESS -> task.progress in 1..99
                TaskFilter.NOT_STARTED -> task.progress <= 0
                TaskFilter.COMPLETED -> task.isCompleted
                TaskFilter.URGENT -> task.priority == dz.hse.tasks.data.TaskPriority.URGENT && !task.isCompleted
            }
            val matchesCategory = state.selectedCategory == null || task.category == state.selectedCategory
            val matchesQuery = q.isEmpty() ||
                task.title.lowercase().contains(q) ||
                task.description.lowercase().contains(q) ||
                task.zone.lowercase().contains(q) ||
                task.assignee.lowercase().contains(q) ||
                task.category.labelAr.lowercase().contains(q) ||
                task.category.labelFr.lowercase().contains(q) ||
                task.notes.lowercase().contains(q)

            matchesFilter && matchesCategory && matchesQuery
        }
    }
}
