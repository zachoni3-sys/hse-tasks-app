package dz.hse.tasks.ui.screens

import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Factory
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dz.hse.tasks.data.AlgerianLocale
import dz.hse.tasks.data.WorkScheduleSettings
import dz.hse.tasks.notifications.NotificationHelper
import dz.hse.tasks.notifications.ReminderScheduler
import dz.hse.tasks.ui.HseUiState
import dz.hse.tasks.ui.theme.HseColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: HseUiState,
    onSaveSettings: (WorkScheduleSettings) -> Unit,
    onSendTestNotification: () -> Unit,
    onRequestNotificationPermission: () -> Unit
) {
    val context = LocalContext.current
    val initial = state.settings

    var notificationsEnabled by remember(initial) { mutableStateOf(initial.notificationsEnabled) }
    var persistentOngoing by remember(initial) { mutableStateOf(initial.persistentOngoingEnabled) }
    var startHour by remember(initial) { mutableIntStateOf(initial.startHour) }
    var startMinute by remember(initial) { mutableIntStateOf(initial.startMinute) }
    var endHour by remember(initial) { mutableIntStateOf(initial.endHour) }
    var endMinute by remember(initial) { mutableIntStateOf(initial.endMinute) }
    var intervalHours by remember(initial) { mutableIntStateOf(initial.intervalHours) }
    var workDays by remember(initial) { mutableStateOf(initial.workDays) }
    var factoryName by remember(initial) { mutableStateOf(initial.factoryName) }
    var supervisorName by remember(initial) { mutableStateOf(initial.supervisorName) }

    val previewSettings = WorkScheduleSettings(
        notificationsEnabled = notificationsEnabled,
        persistentOngoingEnabled = persistentOngoing,
        startHour = startHour,
        startMinute = startMinute,
        endHour = endHour,
        endMinute = endMinute,
        intervalHours = intervalHours,
        workDays = workDays,
        factoryName = factoryName,
        supervisorName = supervisorName
    )

    val notifGranted = NotificationHelper.hasNotificationPermission(context)
    val exactGranted = ReminderScheduler.canScheduleExactAlarms(context)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(HseColors.Background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Department / PDF Header info
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, HseColors.Border)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Factory, contentDescription = null, tint = HseColors.Navy)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "بيانات المصنع والتقرير الشهري (PDF)",
                            style = MaterialTheme.typography.titleMedium,
                            color = HseColors.Navy
                        )
                    }
                    OutlinedTextField(
                        value = factoryName,
                        onValueChange = { factoryName = it },
                        label = { Text("اسم المصنع / المصلحة") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = supervisorName,
                        onValueChange = { supervisorName = it },
                        label = { Text("اسم مسؤول الوقاية والأمن (Responsable HSE)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }
        }

        // Reminder Schedule Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, HseColors.Border)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = HseColors.Emerald)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "إعدادات التذكير الدوري وساعات العمل",
                            style = MaterialTheme.typography.titleMedium,
                            color = HseColors.Navy
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("تفعيل التذكيرات التلقائية", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                            Text("إشعار صوتي بكل مهمة غير مكتملة", fontSize = 11.5.sp, color = HseColors.TextSecondary)
                        }
                        Switch(
                            checked = notificationsEnabled,
                            onCheckedChange = { notificationsEnabled = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = HseColors.Emerald)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("إشعار متابعة دائم في الشريط العلوي", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                            Text("يبقى ظاهراً خلال ساعات العمل فقط حتى إكمال المهام", fontSize = 11.5.sp, color = HseColors.TextSecondary)
                        }
                        Switch(
                            checked = persistentOngoing,
                            onCheckedChange = { persistentOngoing = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = HseColors.Emerald)
                        )
                    }

                    // Work hours pickers
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TimeBox(
                            label = "بداية العمل",
                            time = "%02d:%02d".format(startHour, startMinute),
                            onClick = {
                                TimePickerDialog(
                                    context,
                                    { _, h, m -> startHour = h; startMinute = m },
                                    startHour,
                                    startMinute,
                                    true
                                ).show()
                            },
                            modifier = Modifier.weight(1f)
                        )
                        TimeBox(
                            label = "نهاية العمل",
                            time = "%02d:%02d".format(endHour, endMinute),
                            onClick = {
                                TimePickerDialog(
                                    context,
                                    { _, h, m -> endHour = h; endMinute = m },
                                    endHour,
                                    endMinute,
                                    true
                                ).show()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Interval selector
                    Text(
                        text = "التذكير كل:",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = HseColors.Navy
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(1, 2, 3, 4).forEach { hrs ->
                            val selected = intervalHours == hrs
                            val label = when (hrs) {
                                1 -> "ساعة"
                                2 -> "ساعتين"
                                else -> "$hrs ساعات"
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { intervalHours = hrs },
                                color = if (selected) HseColors.Navy else HseColors.SurfaceMuted,
                                border = BorderStroke(1.dp, if (selected) HseColors.Navy else HseColors.Border),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = 9.dp)
                                ) {
                                    Text(
                                        text = label,
                                        color = if (selected) Color.White else HseColors.TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }

                    // Preview slots
                    Surface(
                        color = HseColors.NavyTint,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "أوقات الإشعارات اليومية:",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = HseColors.Navy
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = previewSettings.formattedSlots().joinToString("  •  "),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = HseColors.NavyDark
                            )
                        }
                    }

                    // Work days chips
                    Text(
                        text = "أيام العمل الأسبوعية:",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = HseColors.Navy
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AlgerianLocale.orderedDays.forEach { dayConst ->
                            val selected = dayConst in workDays
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    workDays = if (selected && workDays.size > 1) {
                                        workDays - dayConst
                                    } else {
                                        workDays + dayConst
                                    }
                                },
                                label = {
                                    Text(
                                        text = AlgerianLocale.dayNamesAr[dayConst] ?: "",
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = HseColors.Emerald,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (previewSettings.endTotalMinutes < previewSettings.startTotalMinutes) {
                                Toast.makeText(
                                    context,
                                    "وقت نهاية العمل يجب أن يكون بعد وقت البداية",
                                    Toast.LENGTH_SHORT
                                ).show()
                                return@Button
                            }
                            onSaveSettings(previewSettings)
                            Toast.makeText(
                                context,
                                "تم حفظ الإعدادات وتحديث جدول التذكيرات ✅",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = HseColors.Navy)
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("حفظ وتطبيق الجدول", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Permission Health & Test
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, HseColors.Border)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "حالة الصلاحيات واختبار التذكير",
                        style = MaterialTheme.typography.titleMedium,
                        color = HseColors.Navy
                    )

                    PermissionRow(
                        title = "إذن الإشعارات (Notifications)",
                        granted = notifGranted,
                        onFix = onRequestNotificationPermission
                    )
                    PermissionRow(
                        title = "المنبهات الدقيقة (Exact Alarms)",
                        granted = exactGranted,
                        onFix = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                                context.startActivity(intent)
                            }
                        }
                    )

                    Text(
                        text = "التذكير القادم المجدول: ${ReminderScheduler.formatNextReminder(state.nextReminderMillis)}",
                        fontSize = 12.sp,
                        color = HseColors.TextSecondary
                    )

                    OutlinedButton(
                        onClick = onSendTestNotification,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, HseColors.Emerald)
                    ) {
                        Icon(Icons.Rounded.Alarm, contentDescription = null, tint = HseColors.Emerald)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("إرسال إشعار تجريبي الآن", fontWeight = FontWeight.Bold, color = HseColors.Emerald)
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeBox(
    label: String,
    time: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() },
        color = HseColors.SurfaceMuted,
        border = BorderStroke(1.dp, HseColors.Border),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp)
        ) {
            Text(text = label, fontSize = 11.sp, color = HseColors.TextSecondary)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = time, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = HseColors.Navy)
        }
    }
}

@Composable
private fun PermissionRow(title: String, granted: Boolean, onFix: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (granted) HseColors.EmeraldSoft.copy(alpha = 0.45f) else HseColors.AmberSoft.copy(alpha = 0.6f),
                RoundedCornerShape(10.dp)
            )
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
                imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                contentDescription = null,
                tint = if (granted) HseColors.Emerald else HseColors.Amber,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = HseColors.TextPrimary
            )
        }
        if (!granted) {
            Text(
                text = "تفعيل",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = HseColors.Navy,
                modifier = Modifier.clickable { onFix() }
            )
        } else {
            Text(
                text = "مفعّل",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = HseColors.Emerald
            )
        }
    }
}
