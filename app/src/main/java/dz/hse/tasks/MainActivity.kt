package dz.hse.tasks

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dz.hse.tasks.data.HseTask
import dz.hse.tasks.notifications.NotificationHelper
import dz.hse.tasks.ui.HseViewModel
import dz.hse.tasks.ui.components.TaskDetailDialog
import dz.hse.tasks.ui.components.TaskEditorDialog
import dz.hse.tasks.ui.screens.DashboardScreen
import dz.hse.tasks.ui.screens.MonthlyReportScreen
import dz.hse.tasks.ui.screens.SettingsScreen
import dz.hse.tasks.ui.screens.TasksScreen
import dz.hse.tasks.ui.theme.HseColors
import dz.hse.tasks.ui.theme.HseTasksTheme

class MainActivity : ComponentActivity() {
    private val viewModel: HseViewModel by viewModels()

    private val requestNotifPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                viewModel.refreshReminderScheduleAndStatus()
                Toast.makeText(this, "تم تفعيل إذن الإشعارات بنجاح ✅", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "يرجى تفعيل الإشعارات لاستقبال التذكيرات كل ساعتين", Toast.LENGTH_LONG).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Ask for POST_NOTIFICATIONS on Android 13+ on first launch
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationHelper.hasNotificationPermission(this)
        ) {
            requestNotifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        val initialTab = if (intent?.getStringExtra("open_tab") == "tasks") 1 else 0

        setContent {
            HseTasksTheme {
                HseMainApp(
                    viewModel = viewModel,
                    initialTab = initialTab,
                    onRequestNotificationPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            requestNotifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshAll()
        viewModel.refreshReminderScheduleAndStatus()
    }
}

private data class NavItem(val label: String, val icon: ImageVector)

@Composable
private fun HseMainApp(
    viewModel: HseViewModel,
    initialTab: Int,
    onRequestNotificationPermission: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    var selectedTab by remember { mutableIntStateOf(initialTab) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<HseTask?>(null) }
    var viewingTaskId by remember { mutableStateOf<Long?>(null) }

    val navItems = listOf(
        NavItem("الرئيسية", Icons.Rounded.Dashboard),
        NavItem("المهام", Icons.Rounded.Assignment),
        NavItem("الحصيلة", Icons.Rounded.Assessment),
        NavItem("الإعدادات", Icons.Rounded.Settings)
    )

    val topSubtitle = when (selectedTab) {
        0 -> "مصلحة الوقاية والأمن الصناعي (Service HSE)"
        1 -> "إدارة المهام اليومية ونسب التقدم"
        2 -> "الحصيلة الشهرية وتصدير PDF"
        else -> "أوقات العمل ونظام التذكير كل ساعتين"
    }

    Scaffold(
        topBar = {
            Surface(color = HseColors.Navy, shadowElevation = 4.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = HseColors.Emerald,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.HealthAndSafety,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "الوقاية والأمن HSE",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                        Text(
                            text = topSubtitle,
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 11.5.sp
                        )
                    }
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = Color.White, tonalElevation = 4.dp) {
                navItems.forEachIndexed { idx, item ->
                    NavigationBarItem(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = {
                            Text(
                                text = item.label,
                                fontSize = 11.5.sp,
                                fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = HseColors.Navy,
                            selectedTextColor = HseColors.Navy,
                            indicatorColor = HseColors.NavyTint,
                            unselectedIconColor = HseColors.TextMuted,
                            unselectedTextColor = HseColors.TextSecondary
                        )
                    )
                }
            }
        },
        floatingActionButton = {
            if (selectedTab == 0 || selectedTab == 1) {
                FloatingActionButton(
                    onClick = { showCreateDialog = true },
                    containerColor = HseColors.Emerald,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "مهمة جديدة")
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(HseColors.Background)
                .padding(padding)
        ) {
            when (selectedTab) {
                0 -> DashboardScreen(
                    state = state,
                    onOpenTask = { task ->
                        viewModel.loadLogsForTask(task.id)
                        viewingTaskId = task.id
                    },
                    onQuickProgress = { id, p -> viewModel.updateProgress(id, p) },
                    onAddTaskClick = { showCreateDialog = true },
                    onGoToTasks = { selectedTab = 1 },
                    onGoToReport = { selectedTab = 2 },
                    onSendTestNotification = { viewModel.sendTestNotification() }
                )

                1 -> TasksScreen(
                    state = state,
                    filteredTasks = viewModel.filteredTasks(state),
                    onSearchChange = viewModel::setSearchQuery,
                    onFilterChange = viewModel::setFilter,
                    onCategoryChange = viewModel::setCategoryFilter,
                    onOpenTask = { task ->
                        viewModel.loadLogsForTask(task.id)
                        viewingTaskId = task.id
                    },
                    onQuickProgress = { id, p -> viewModel.updateProgress(id, p) }
                )

                2 -> MonthlyReportScreen(
                    state = state,
                    onChangeMonth = viewModel::changeReportMonth,
                    onOpenTask = { task ->
                        viewModel.loadLogsForTask(task.id)
                        viewingTaskId = task.id
                    }
                )

                3 -> SettingsScreen(
                    state = state,
                    onSaveSettings = viewModel::saveSettings,
                    onSendTestNotification = { viewModel.sendTestNotification() },
                    onRequestNotificationPermission = onRequestNotificationPermission
                )
            }
        }
    }

    if (showCreateDialog) {
        TaskEditorDialog(
            initialTask = null,
            onDismiss = { showCreateDialog = false },
            onSave = { task, note ->
                viewModel.addTask(task, note)
                showCreateDialog = false
            }
        )
    }

    editingTask?.let { task ->
        TaskEditorDialog(
            initialTask = task,
            onDismiss = { editingTask = null },
            onSave = { updated, note ->
                viewModel.updateTask(updated, note)
                editingTask = null
                viewModel.loadLogsForTask(updated.id)
            }
        )
    }

    viewingTaskId?.let { id ->
        val task = state.tasks.firstOrNull { it.id == id }
        if (task != null) {
            TaskDetailDialog(
                task = task,
                logs = state.selectedTaskLogs,
                onDismiss = { viewingTaskId = null },
                onEdit = {
                    editingTask = task
                },
                onDelete = {
                    viewModel.deleteTask(task.id)
                    viewingTaskId = null
                },
                onUpdateProgress = { newProgress, note ->
                    viewModel.updateProgress(task.id, newProgress, note)
                }
            )
        } else {
            viewingTaskId = null
        }
    }
}
