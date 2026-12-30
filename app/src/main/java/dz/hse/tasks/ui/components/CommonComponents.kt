package dz.hse.tasks.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dz.hse.tasks.data.HseCategory
import dz.hse.tasks.data.HseTask
import dz.hse.tasks.data.TaskPriority
import dz.hse.tasks.ui.theme.HseColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun categoryIcon(category: HseCategory): ImageVector = when (category) {
    HseCategory.INCENDIE -> Icons.Rounded.LocalFireDepartment
    HseCategory.EPI -> Icons.Rounded.HealthAndSafety
    HseCategory.INSPECTION -> Icons.Rounded.FactCheck
    HseCategory.SIGNALISATION -> Icons.Rounded.Warning
    HseCategory.INCIDENTS -> Icons.Rounded.Warning
    HseCategory.PERMIS -> Icons.Rounded.Assignment
    HseCategory.FORMATION -> Icons.Rounded.School
    HseCategory.ENVIRONNEMENT -> Icons.Rounded.Eco
    HseCategory.AUTRE -> Icons.Rounded.Build
}

fun progressColor(progress: Int): Color = when {
    progress >= 100 -> HseColors.Emerald
    progress >= 50 -> HseColors.Blue
    progress > 0 -> HseColors.Amber
    else -> HseColors.TextMuted
}

fun formatShortDate(millis: Long?): String {
    if (millis == null || millis <= 0L) return "غير محدد"
    return SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date(millis))
}

fun formatDateTime(millis: Long?): String {
    if (millis == null || millis <= 0L) return "—"
    return SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).format(Date(millis))
}

@Composable
fun ProgressRing(
    progressPercent: Float,
    size: Dp = 84.dp,
    strokeWidth: Dp = 9.dp,
    activeColor: Color = HseColors.Emerald,
    trackColor: Color = Color.White.copy(alpha = 0.22f),
    textColor: Color = Color.White,
    subtitle: String = "إنجاز"
) {
    val clamped = progressPercent.coerceIn(0f, 100f)
    val animated by animateFloatAsState(
        targetValue = clamped / 100f,
        animationSpec = tween(durationMillis = 550),
        label = "ring"
    )
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(size)) {
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = strokeWidth.toPx()
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = activeColor,
                startAngle = -90f,
                sweepAngle = 360f * animated,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${clamped.toInt()}%",
                color = textColor,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    color = textColor.copy(alpha = 0.8f),
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
fun PriorityBadge(priority: TaskPriority) {
    val color = Color(priority.colorHex)
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = priority.labelAr,
            color = color,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun CategoryBadge(category: HseCategory) {
    val color = Color(category.colorHex)
    Surface(
        color = color.copy(alpha = 0.10f),
        shape = RoundedCornerShape(6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        ) {
            Icon(
                imageVector = categoryIcon(category),
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "${category.labelAr} (${category.code})",
                color = color,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun TaskCard(
    task: HseTask,
    onClick: () -> Unit,
    onQuickProgress: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val pColor = progressColor(task.progress)
    val catColor = Color(task.category.colorHex)
    val borderColor = when {
        task.isOverdue -> HseColors.Crimson.copy(alpha = 0.45f)
        task.isCompleted -> HseColors.Emerald.copy(alpha = 0.35f)
        else -> HseColors.Border
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = HseColors.Surface),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    CategoryBadge(task.category)
                    Spacer(modifier = Modifier.width(6.dp))
                    PriorityBadge(task.priority)
                }
                if (!task.isCompleted) {
                    Icon(
                        imageVector = if (task.reminderEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                        contentDescription = null,
                        tint = if (task.reminderEnabled) HseColors.NavySoft else HseColors.TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = HseColors.Emerald,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(9.dp))

            Text(
                text = task.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (task.isCompleted) HseColors.TextSecondary else HseColors.TextPrimary,
                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (task.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = task.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = HseColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(9.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (task.zone.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f, fill = false)) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = HseColors.TextMuted,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = task.zone,
                            style = MaterialTheme.typography.bodySmall,
                            color = HseColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (task.assignee.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = HseColors.TextMuted,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = task.assignee,
                            style = MaterialTheme.typography.bodySmall,
                            color = HseColors.TextSecondary,
                            maxLines = 1
                        )
                    }
                }
                if (task.dueDateMillis != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = if (task.isOverdue) HseColors.Crimson else HseColors.TextMuted,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = formatShortDate(task.dueDateMillis),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (task.isOverdue) HseColors.Crimson else HseColors.TextSecondary,
                            fontWeight = if (task.isOverdue) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(11.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(pColor)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${task.status.labelAr} (${task.status.labelFr})",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = pColor
                    )
                }
                Text(
                    text = "${task.progress}%",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = pColor
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            LinearProgressIndicator(
                progress = { (task.progress / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(8.dp)),
                color = pColor,
                trackColor = catColor.copy(alpha = 0.09f)
            )

            if (!task.isCompleted) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickStepChip(
                        label = "+10%",
                        containerColor = HseColors.NavyTint,
                        contentColor = HseColors.Navy,
                        onClick = { onQuickProgress((task.progress + 10).coerceAtMost(100)) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickStepChip(
                        label = "+25%",
                        containerColor = HseColors.BlueSoft,
                        contentColor = HseColors.Blue,
                        onClick = { onQuickProgress((task.progress + 25).coerceAtMost(100)) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickStepChip(
                        label = "إنجاز 100%",
                        containerColor = HseColors.EmeraldSoft,
                        contentColor = HseColors.Emerald,
                        onClick = { onQuickProgress(100) },
                        modifier = Modifier.weight(1.3f)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickStepChip(
    label: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .clickable { onClick() },
        color = containerColor,
        shape = RoundedCornerShape(9.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(vertical = 6.dp)
        ) {
            Text(
                text = label,
                color = contentColor,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
