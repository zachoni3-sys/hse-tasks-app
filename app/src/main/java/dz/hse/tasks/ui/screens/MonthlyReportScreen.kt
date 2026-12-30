package dz.hse.tasks.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import dz.hse.tasks.data.HseTask
import dz.hse.tasks.pdf.MonthlyReportPdfGenerator
import dz.hse.tasks.ui.HseUiState
import dz.hse.tasks.ui.components.CategoryBadge
import dz.hse.tasks.ui.components.PriorityBadge
import dz.hse.tasks.ui.components.ProgressRing
import dz.hse.tasks.ui.components.formatDateTime
import dz.hse.tasks.ui.components.formatShortDate
import dz.hse.tasks.ui.components.progressColor
import dz.hse.tasks.ui.theme.HseColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun MonthlyReportScreen(
    state: HseUiState,
    onChangeMonth: (Int) -> Unit,
    onOpenTask: (HseTask) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val report = state.monthlyReport
    var isExporting by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(HseColors.Background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Month Switcher
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, HseColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onChangeMonth(-1) }) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "الشهر السابق", tint = HseColors.Navy)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = AlgerianLocale.monthLabel(state.reportYear, state.reportMonth),
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = HseColors.Navy
                        )
                        Text(
                            text = AlgerianLocale.monthNamesFr[(state.reportMonth - 1).coerceIn(0, 11)] + " ${state.reportYear}",
                            fontSize = 11.5.sp,
                            color = HseColors.TextSecondary
                        )
                    }
                    IconButton(onClick = { onChangeMonth(1) }) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "الشهر التالي", tint = HseColors.Navy)
                    }
                }
            }
        }

        if (report == null) return@LazyColumn

        // Export action buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        if (isExporting) return@Button
                        isExporting = true
                        scope.launch {
                            try {
                                val file = withContext(Dispatchers.IO) {
                                    MonthlyReportPdfGenerator.generateMonthlyPdf(
                                        context, report, state.settings
                                    )
                                }
                                MonthlyReportPdfGenerator.sharePdf(context, file, report)
                            } catch (e: Exception) {
                                Toast.makeText(
                                    context,
                                    "تعذر إنشاء PDF: ${e.localizedMessage}",
                                    Toast.LENGTH_LONG
                                ).show()
                            } finally {
                                isExporting = false
                            }
                        }
                    },
                    modifier = Modifier.weight(1.4f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = HseColors.Crimson)
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تصدير PDF", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        MonthlyReportPdfGenerator.shareTextSummary(context, report, state.settings)
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, HseColors.Navy)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(17.dp), tint = HseColors.Navy)
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("مشاركة نص", fontWeight = FontWeight.Bold, color = HseColors.Navy)
                }
            }
        }

        // Main Summary Card with Ring
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = HseColors.Navy),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ملخص الحصيلة الشهرية",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            SummaryStatLine("إجمالي المهام والأشغال", "${report.totalTasks}")
                            SummaryStatLine("معدل الإكمال الكلي", "${"%.1f".format(Locale.US, report.completionRate)}%")
                            SummaryStatLine("التحديثات المسجلة", "${report.totalLogEntries}")
                            SummaryStatLine("المهام المتأخرة", "${report.overdueTasks}")
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        ProgressRing(
                            progressPercent = report.averageProgress,
                            size = 86.dp,
                            strokeWidth = 9.dp,
                            activeColor = if (report.averageProgress >= 75f) Color(0xFF34D399) else Color(0xFFFBBF24),
                            subtitle = "متوسط التقدم"
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MiniStatusChip("مكتملة", "${report.completedTasks}", HseColors.Emerald, Modifier.weight(1f))
                        MiniStatusChip("قيد الإنجاز", "${report.inProgressTasks}", HseColors.Blue, Modifier.weight(1f))
                        MiniStatusChip("لم تبدأ", "${report.notStartedTasks}", HseColors.Amber, Modifier.weight(1f))
                    }
                }
            }
        }

        // Category breakdown
        if (report.categoryStats.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, HseColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "التقدم حسب المجال (Par Catégorie HSE)",
                            style = MaterialTheme.typography.titleMedium,
                            color = HseColors.Navy
                        )
                        report.categoryStats.forEach { stat ->
                            val color = Color(stat.category.colorHex)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${stat.category.labelAr} (${stat.category.code})",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = HseColors.TextPrimary
                                    )
                                    Text(
                                        text = "${stat.completed}/${stat.total} مكتملة • ${stat.averageProgress.toInt()}%",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = color
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { (stat.averageProgress / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(6.dp)),
                                    color = color,
                                    trackColor = color.copy(alpha = 0.12f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Detailed task rows
        item {
            Text(
                text = "تفاصيل كل مهمة وسجل التقدم (${report.tasks.size})",
                style = MaterialTheme.typography.titleMedium,
                color = HseColors.Navy,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (report.tasks.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, HseColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "لا توجد مهام مسجلة لهذا الشهر.",
                        color = HseColors.TextSecondary,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(report.tasks, key = { it.id }) { task ->
                val logs = report.logsByTask[task.id].orEmpty()
                var expanded by remember(task.id) { mutableStateOf(false) }
                val pColor = progressColor(task.progress)

                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, HseColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expanded = !expanded },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    CategoryBadge(task.category)
                                    PriorityBadge(task.priority)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = task.title,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = HseColors.TextPrimary
                                )
                                Text(
                                    text = buildString {
                                        if (task.zone.isNotBlank()) append(task.zone)
                                        if (task.assignee.isNotBlank()) {
                                            if (isNotEmpty()) append(" • ")
                                            append(task.assignee)
                                        }
                                        append(" • أُنشئت: ${formatShortDate(task.createdAtMillis)}")
                                    },
                                    fontSize = 11.sp,
                                    color = HseColors.TextSecondary
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${task.progress}%",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = pColor
                                )
                                Icon(
                                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    tint = HseColors.TextMuted
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { task.progress / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(6.dp)),
                            color = pColor,
                            trackColor = pColor.copy(alpha = 0.14f)
                        )

                        AnimatedVisibility(visible = expanded) {
                            Column(
                                modifier = Modifier.padding(top = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                HorizontalDivider(color = HseColors.Border)
                                if (task.notes.isNotBlank()) {
                                    Text(
                                        text = "ملاحظة: ${task.notes}",
                                        fontSize = 12.sp,
                                        color = HseColors.TextPrimary
                                    )
                                }
                                if (task.completedAtMillis != null) {
                                    Text(
                                        text = "تاريخ الإكمال: ${formatDateTime(task.completedAtMillis)}",
                                        fontSize = 11.5.sp,
                                        color = HseColors.Emerald,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                if (logs.isNotEmpty()) {
                                    Text(
                                        text = "سجل التحديثات (${logs.size}):",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = HseColors.Navy
                                    )
                                    logs.forEach { log ->
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(progressColor(log.newProgress))
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "${formatDateTime(log.timestampMillis)}: ${log.oldProgress}% ← ${log.newProgress}% (${log.note})",
                                                fontSize = 11.sp,
                                                color = HseColors.TextSecondary
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "اضغط هنا لفتح المهمة وتعديلها",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = HseColors.Blue,
                                    modifier = Modifier
                                        .clickable { onOpenTask(task) }
                                        .padding(top = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStatLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = Color.White.copy(alpha = 0.78f), fontSize = 12.sp)
        Text(text = value, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
    }
}

@Composable
private fun MiniStatusChip(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = Color.White.copy(alpha = 0.12f),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 8.dp)
        ) {
            Text(text = value, color = color.copy(alpha = 1f), fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text(text = label, color = Color.White.copy(alpha = 0.85f), fontSize = 10.5.sp)
        }
    }
}
