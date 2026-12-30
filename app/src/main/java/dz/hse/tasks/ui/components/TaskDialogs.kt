package dz.hse.tasks.ui.components

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dz.hse.tasks.data.AlgerianLocale
import dz.hse.tasks.data.HseCategory
import dz.hse.tasks.data.HseTask
import dz.hse.tasks.data.TaskPriority
import dz.hse.tasks.data.TaskProgressLog
import dz.hse.tasks.ui.theme.HseColors
import java.util.Calendar
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskEditorDialog(
    initialTask: HseTask? = null,
    onDismiss: () -> Unit,
    onSave: (task: HseTask, note: String) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(initialTask?.title ?: "") }
    var description by remember { mutableStateOf(initialTask?.description ?: "") }
    var category by remember { mutableStateOf(initialTask?.category ?: HseCategory.INSPECTION) }
    var priority by remember { mutableStateOf(initialTask?.priority ?: TaskPriority.MEDIUM) }
    var zone by remember { mutableStateOf(initialTask?.zone ?: "") }
    var assignee by remember { mutableStateOf(initialTask?.assignee ?: "") }
    var progressFloat by remember { mutableFloatStateOf((initialTask?.progress ?: 0).toFloat()) }
    var dueDateMillis by remember { mutableStateOf(initialTask?.dueDateMillis) }
    var reminderEnabled by remember { mutableStateOf(initialTask?.reminderEnabled ?: true) }
    var notes by remember { mutableStateOf(initialTask?.notes ?: "") }
    var progressNote by remember { mutableStateOf("") }
    var titleError by remember { mutableStateOf(false) }

    val progressInt = progressFloat.roundToInt().coerceIn(0, 100)
    val pColor = progressColor(progressInt)

    fun openDatePicker() {
        val cal = Calendar.getInstance().apply {
            if (dueDateMillis != null) timeInMillis = dueDateMillis!!
        }
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val chosen = Calendar.getInstance().apply {
                    set(year, month, dayOfMonth, 16, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                dueDateMillis = chosen.timeInMillis
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f),
            shape = RoundedCornerShape(22.dp),
            color = HseColors.Surface
        ) {
            Column {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(HseColors.Navy)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (initialTask == null) "مهمة / أشغال جديدة" else "تعديل المهمة",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                        Text(
                            text = "مصلحة الوقاية والأمن (Service HSE)",
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 11.5.sp
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "إغلاق", tint = Color.White)
                    }
                }

                // Body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = {
                            title = it
                            if (titleError && it.isNotBlank()) titleError = false
                        },
                        label = { Text("عنوان المهمة أو الأشغال *") },
                        placeholder = { Text("مثال: فحص مطفآت الحريق في الورشة 1") },
                        isError = titleError,
                        supportingText = if (titleError) {
                            { Text("يرجى إدخال عنوان المهمة") }
                        } else null,
                        singleLine = false,
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("تفاصيل الأشغال / الوصف") },
                        placeholder = { Text("تفاصيل الإجراء أو معايير السلامة المطلوبة...") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Category selector
                    Text(
                        text = "المجال / الصنف (Catégorie HSE)",
                        style = MaterialTheme.typography.titleSmall,
                        color = HseColors.Navy
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HseCategory.entries.forEach { cat ->
                            val selected = category == cat
                            val catColor = Color(cat.colorHex)
                            FilterChip(
                                selected = selected,
                                onClick = { category = cat },
                                label = {
                                    Text(
                                        text = "${cat.labelAr} (${cat.code})",
                                        fontSize = 11.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = categoryIcon(cat),
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp),
                                        tint = if (selected) Color.White else catColor
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = catColor,
                                    selectedLabelColor = Color.White,
                                    selectedLeadingIconColor = Color.White
                                )
                            )
                        }
                    }

                    // Priority selector
                    Text(
                        text = "الأولوية (Priorité)",
                        style = MaterialTheme.typography.titleSmall,
                        color = HseColors.Navy
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TaskPriority.entries.forEach { prio ->
                            val selected = priority == prio
                            val color = Color(prio.colorHex)
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { priority = prio },
                                color = if (selected) color else color.copy(alpha = 0.08f),
                                border = BorderStroke(
                                    width = if (selected) 0.dp else 1.dp,
                                    color = color.copy(alpha = 0.3f)
                                ),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = 9.dp)
                                ) {
                                    Text(
                                        text = prio.labelAr,
                                        color = if (selected) Color.White else color,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // Zone with quick suggestions
                    OutlinedTextField(
                        value = zone,
                        onValueChange = { zone = it },
                        label = { Text("المكان / الورشة (Zone / Atelier)") },
                        leadingIcon = {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = HseColors.NavySoft)
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AlgerianLocale.suggestedZones.forEach { suggested ->
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { zone = suggested },
                                color = HseColors.NavyTint,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = suggested,
                                    fontSize = 11.sp,
                                    color = HseColors.Navy,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    // Assignee
                    OutlinedTextField(
                        value = assignee,
                        onValueChange = { assignee = it },
                        label = { Text("المكلف بالإنجاز (Responsable)") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = HseColors.NavySoft)
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Due date picker
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { openDatePicker() },
                        color = HseColors.SurfaceMuted,
                        border = BorderStroke(1.dp, HseColors.Border),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    tint = HseColors.NavySoft
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "تاريخ الاستحقاق (Échéance)",
                                        fontSize = 11.5.sp,
                                        color = HseColors.TextSecondary
                                    )
                                    Text(
                                        text = if (dueDateMillis != null) formatShortDate(dueDateMillis) else "اضغط لاختيار تاريخ",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp,
                                        color = HseColors.TextPrimary
                                    )
                                }
                            }
                            if (dueDateMillis != null) {
                                TextButton(onClick = { dueDateMillis = null }) {
                                    Text("مسح", color = HseColors.Crimson, fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    // Progress Card
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = HseColors.SurfaceMuted,
                        border = BorderStroke(1.dp, HseColors.Border),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "نسبة تقدم الأشغال (Avancement)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = HseColors.Navy
                                )
                                Text(
                                    text = "$progressInt%",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = pColor
                                )
                            }
                            Slider(
                                value = progressFloat,
                                onValueChange = { progressFloat = (it / 5f).roundToInt() * 5f },
                                valueRange = 0f..100f,
                                colors = SliderDefaults.colors(
                                    thumbColor = pColor,
                                    activeTrackColor = pColor
                                )
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(0, 25, 50, 75, 100).forEach { step ->
                                    val selected = progressInt == step
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { progressFloat = step.toFloat() },
                                        color = if (selected) pColor else Color.White,
                                        border = BorderStroke(1.dp, if (selected) pColor else HseColors.Border),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = "$step%",
                                                color = if (selected) Color.White else HseColors.TextPrimary,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.5.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Reminder toggle
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = if (reminderEnabled) HseColors.EmeraldSoft.copy(alpha = 0.45f) else HseColors.SurfaceMuted,
                        border = BorderStroke(1.dp, if (reminderEnabled) HseColors.Emerald.copy(alpha = 0.4f) else HseColors.Border),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = if (reminderEnabled) HseColors.Emerald else HseColors.TextMuted
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "تذكير دوري كل ساعتين",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        color = HseColors.TextPrimary
                                    )
                                    Text(
                                        text = "ضمن ساعات العمل حتى تصل النسبة إلى 100%",
                                        fontSize = 11.sp,
                                        color = HseColors.TextSecondary
                                    )
                                }
                            }
                            Switch(
                                checked = reminderEnabled,
                                onCheckedChange = { reminderEnabled = it },
                                colors = SwitchDefaults.colors(checkedTrackColor = HseColors.Emerald)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("ملاحظات (تظهر في الحصيلة الشهرية)") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    if (initialTask != null && initialTask.progress != progressInt) {
                        OutlinedTextField(
                            value = progressNote,
                            onValueChange = { progressNote = it },
                            label = { Text("سبب / تفاصيل تحديث النسبة للسجل") },
                            placeholder = { Text("مثال: تم إكمال فحص الجناح الغربي") },
                            singleLine = false,
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }

                // Bottom action bar
                HorizontalDivider(color = HseColors.Border)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("إلغاء")
                    }
                    Button(
                        onClick = {
                            if (title.trim().isEmpty()) {
                                titleError = true
                                return@Button
                            }
                            val saved = (initialTask ?: HseTask(title = "")).copy(
                                title = title.trim(),
                                description = description.trim(),
                                category = category,
                                priority = priority,
                                zone = zone.trim(),
                                assignee = assignee.trim(),
                                progress = progressInt,
                                dueDateMillis = dueDateMillis,
                                reminderEnabled = reminderEnabled,
                                notes = notes.trim()
                            )
                            onSave(saved, progressNote.trim())
                        },
                        modifier = Modifier.weight(1.6f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = HseColors.Navy)
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (initialTask == null) "إضافة المهمة" else "حفظ التعديلات", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun TaskDetailDialog(
    task: HseTask,
    logs: List<TaskProgressLog>,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onUpdateProgress: (newProgress: Int, note: String) -> Unit
) {
    var progressFloat by remember(task.id, task.progress) { mutableFloatStateOf(task.progress.toFloat()) }
    var noteText by remember { mutableStateOf("") }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val newProgress = progressFloat.roundToInt().coerceIn(0, 100)
    val pColor = progressColor(newProgress)

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("حذف المهمة", fontWeight = FontWeight.Bold) },
            text = { Text("هل أنت متأكد من حذف «${task.title}» مع كامل سجل التقدم الخاص بها؟") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HseColors.Crimson)
                ) {
                    Text("نعم، حذف")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.88f),
            shape = RoundedCornerShape(22.dp),
            color = HseColors.Surface
        ) {
            Column {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(HseColors.Navy)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "إغلاق", tint = Color.White)
                        }
                        Text(
                            text = "تفاصيل ومتابعة المهمة",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                    Row {
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Rounded.Edit, contentDescription = "تعديل", tint = Color.White)
                        }
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "حذف", tint = Color(0xFFFCA5A5))
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CategoryBadge(task.category)
                        PriorityBadge(task.priority)
                    }

                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = HseColors.TextPrimary
                    )

                    if (task.description.isNotBlank()) {
                        Text(
                            text = task.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = HseColors.TextSecondary
                        )
                    }

                    // Metadata card
                    Surface(
                        color = HseColors.SurfaceMuted,
                        border = BorderStroke(1.dp, HseColors.Border),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DetailRow("الورشة / المنطقة:", task.zone.ifBlank { "غير محددة" })
                            DetailRow("المكلف:", task.assignee.ifBlank { "غير محدد" })
                            DetailRow("تاريخ الإنشاء:", formatDateTime(task.createdAtMillis))
                            if (task.dueDateMillis != null) {
                                DetailRow("تاريخ الاستحقاق:", formatShortDate(task.dueDateMillis))
                            }
                            if (task.completedAtMillis != null) {
                                DetailRow("تاريخ الإكمال:", formatDateTime(task.completedAtMillis))
                            }
                            DetailRow("التذكير كل ساعتين:", if (task.reminderEnabled) "مفعّل ✅" else "موقوف")
                            if (task.notes.isNotBlank()) {
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = HseColors.Border)
                                Text(
                                    text = "ملاحظة: ${task.notes}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = HseColors.TextPrimary
                                )
                            }
                        }
                    }

                    // Interactive progress updater
                    Surface(
                        color = Color.White,
                        border = BorderStroke(1.dp, pColor.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "تحديث نسبة الإنجاز",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = HseColors.Navy
                                )
                                Text(
                                    text = "$newProgress%",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp,
                                    color = pColor
                                )
                            }
                            LinearProgressIndicator(
                                progress = { newProgress / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                color = pColor,
                                trackColor = pColor.copy(alpha = 0.14f)
                            )
                            Slider(
                                value = progressFloat,
                                onValueChange = { progressFloat = (it / 5f).roundToInt() * 5f },
                                valueRange = 0f..100f,
                                colors = SliderDefaults.colors(thumbColor = pColor, activeTrackColor = pColor)
                            )
                            OutlinedTextField(
                                value = noteText,
                                onValueChange = { noteText = it },
                                label = { Text("ملاحظة التحديث (اختياري — تُحفظ في التقرير الشهري)") },
                                singleLine = false,
                                maxLines = 2,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = {
                                        onUpdateProgress(newProgress, noteText.trim())
                                        noteText = ""
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = HseColors.Navy)
                                ) {
                                    Text("حفظ النسبة", fontWeight = FontWeight.Bold)
                                }
                                if (task.progress < 100) {
                                    Button(
                                        onClick = {
                                            onUpdateProgress(100, noteText.trim().ifBlank { "اكتمال المهمة 100%" })
                                            noteText = ""
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = HseColors.Emerald)
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text("إنجاز كامل", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // History timeline
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.History, contentDescription = null, tint = HseColors.Navy, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "سجل التحديثات ونسب التقدم (${logs.size})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = HseColors.Navy
                        )
                    }

                    if (logs.isEmpty()) {
                        Text(
                            text = "لا توجد تحديثات مسجلة بعد.",
                            style = MaterialTheme.typography.bodySmall,
                            color = HseColors.TextMuted
                        )
                    } else {
                        logs.forEach { log ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(HseColors.SurfaceMuted, RoundedCornerShape(10.dp))
                                    .padding(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 5.dp)
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(progressColor(log.newProgress))
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${log.oldProgress}% ← ${log.newProgress}%",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp,
                                            color = progressColor(log.newProgress)
                                        )
                                        Text(
                                            text = formatDateTime(log.timestampMillis),
                                            fontSize = 11.sp,
                                            color = HseColors.TextMuted
                                        )
                                    }
                                    if (log.note.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = log.note,
                                            fontSize = 12.sp,
                                            color = HseColors.TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 12.sp, color = HseColors.TextSecondary)
        Text(text = value, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = HseColors.TextPrimary)
    }
}
