package dz.hse.tasks.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsPaused
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dz.hse.tasks.data.AlgerianLocale
import dz.hse.tasks.data.HseTask
import dz.hse.tasks.data.TaskPriority
import dz.hse.tasks.notifications.ReminderScheduler
import dz.hse.tasks.ui.HseUiState
import dz.hse.tasks.ui.components.ProgressRing
import dz.hse.tasks.ui.components.TaskCard
import dz.hse.tasks.ui.theme.HseColors
import java.util.Calendar

@Composable
fun DashboardScreen(
    state: HseUiState,
    onOpenTask: (HseTask) -> Unit,
    onQuickProgress: (Long, Int) -> Unit,
    onAddTaskClick: () -> Unit,
    onGoToTasks: () -> Unit,
    onGoToReport: () -> Unit,
    onSendTestNotification: () -> Unit
) {
    val total = state.tasks.size
    val completed = state.tasks.count { it.isCompleted }
    val inProgress = state.tasks.count { it.progress in 1..99 }
    val notStarted = state.tasks.count { it.progress <= 0 }
    val urgentOpen = state.tasks.count { !it.isCompleted && it.priority == TaskPriority.URGENT }
    val avgProgress = if (total > 0) state.tasks.map { it.progress }.average().toFloat() else 0f
    val incompleteCount = total - completed
    val activeNow = ReminderScheduler.isCurrentlyWorkingTime(state.settings)
    val nowCal = Calendar.getInstance()
    val currentMonthTitle = AlgerianLocale.monthLabel(
        nowCal.get(Calendar.YEAR),
        nowCal.get(Calendar.MONTH) + 1
    )

    val priorityTasks = state.tasks.filter { !it.isCompleted }.take(5)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(HseColors.Background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero summary card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(HseColors.Navy, HseColors.NavySoft)
                        ),
                        shape = RoundedCornerShape(20.dp)
                    )
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Surface(
                            color = Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = currentMonthTitle,
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "متابعة أشغال الوقاية والأمن",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (incompleteCount > 0)
                                "لديك $incompleteCount مهام غير مكتملة ($completed من $total مكتملة)"
                            else if (total == 0)
                                "ابدأ بإضافة أول مهمة خاصة بالمصنع"
                            else
                                "أحسنت! جميع المهام مكتملة 100%",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 12.5.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onAddTaskClick,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = HseColors.Emerald,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("مهمة جديدة", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Surface(
                                color = Color.White.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.clickable { onGoToReport() }
                            ) {
                                Text(
                                    text = "الحصيلة الشهرية",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    ProgressRing(
                        progressPercent = avgProgress,
                        size = 86.dp,
                        strokeWidth = 9.dp,
                        activeColor = if (avgProgress >= 80f) Color(0xFF34D399) else Color(0xFFFBBF24),
                        subtitle = "متوسط التقدم"
                    )
                }
            }
        }

        // Reminder live status card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (state.settings.notificationsEnabled)
                        Color.White else HseColors.SurfaceMuted
                ),
                border = BorderStroke(
                    1.dp,
                    if (state.settings.notificationsEnabled && activeNow)
                        HseColors.Emerald.copy(alpha = 0.45f) else HseColors.Border
                )
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Surface(
                                color = if (state.settings.notificationsEnabled)
                                    HseColors.EmeraldSoft else HseColors.Border,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (state.settings.notificationsEnabled)
                                            Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsPaused,
                                        contentDescription = null,
                                        tint = if (state.settings.notificationsEnabled)
                                            HseColors.Emerald else HseColors.TextMuted,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = when {
                                        !state.settings.notificationsEnabled -> "التذكيرات موقوفة"
                                        activeNow -> "التذكير الدائم نشط الآن (ساعات العمل)"
                                        else -> "خارج ساعات العمل — التذكير متوقف مؤقتاً"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = HseColors.TextPrimary
                                )
                                Text(
                                    text = if (state.settings.notificationsEnabled)
                                        "القادم: ${ReminderScheduler.formatNextReminder(state.nextReminderMillis)}"
                                    else "فعّل التذكيرات من الإعدادات",
                                    fontSize = 11.5.sp,
                                    color = HseColors.TextSecondary
                                )
                            }
                        }
                        TextButton(onClick = onSendTestNotification) {
                            Text("تجربة", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = HseColors.Navy)
                        }
                    }

                    if (state.settings.notificationsEnabled) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = HseColors.NavySoft,
                                modifier = Modifier.size(14.dp)
                            )
                            state.settings.formattedSlots().forEach { slot ->
                                Surface(
                                    color = HseColors.NavyTint,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = slot,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = HseColors.Navy,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // KPI grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = "قيد الإنجاز",
                        subtitle = "En cours",
                        value = "$inProgress",
                        color = HseColors.Blue,
                        icon = Icons.Rounded.HourglassTop,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "مكتملة",
                        subtitle = "Terminées",
                        value = "$completed",
                        color = HseColors.Emerald,
                        icon = Icons.Rounded.CheckCircle,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = "لم تبدأ بعد",
                        subtitle = "En attente",
                        value = "$notStarted",
                        color = HseColors.Amber,
                        icon = Icons.Rounded.PendingActions,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "عاجلة غير مكتملة",
                        subtitle = "Urgentes",
                        value = "$urgentOpen",
                        color = HseColors.Crimson,
                        icon = Icons.Rounded.PriorityHigh,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Priority active tasks section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "المهام ذات الأولوية غير المكتملة",
                    style = MaterialTheme.typography.titleMedium,
                    color = HseColors.Navy
                )
                TextButton(onClick = onGoToTasks) {
                    Text("عرض الكل", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.width(3.dp))
                    Icon(Icons.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }

        if (priorityTasks.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = HseColors.EmeraldSoft.copy(alpha = 0.5f)),
                    border = BorderStroke(1.dp, HseColors.Emerald.copy(alpha = 0.3f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = HseColors.Emerald,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (total == 0) "لا توجد مهام مسجلة حالياً" else "جميع المهام مكتملة بنسبة 100%!",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF065F46)
                        )
                        Text(
                            text = "أضف مهامك اليومية بالمصنع لبدء المتابعة والتذكير",
                            fontSize = 12.sp,
                            color = HseColors.TextSecondary
                        )
                    }
                }
            }
        } else {
            items(priorityTasks, key = { it.id }) { task ->
                TaskCard(
                    task = task,
                    onClick = { onOpenTask(task) },
                    onQuickProgress = { p -> onQuickProgress(task.id, p) }
                )
            }
        }
    }
}

@Composable
private fun KpiCard(
    title: String,
    subtitle: String,
    value: String,
    color: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, HseColors.Border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = value,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
                Text(
                    text = title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = HseColors.TextPrimary
                )
                Text(
                    text = subtitle,
                    fontSize = 10.sp,
                    color = HseColors.TextMuted
                )
            }
            Surface(
                color = color.copy(alpha = 0.12f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(21.dp))
                }
            }
        }
    }
}
