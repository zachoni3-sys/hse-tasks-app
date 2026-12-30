package dz.hse.tasks.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dz.hse.tasks.data.HseCategory
import dz.hse.tasks.data.HseTask
import dz.hse.tasks.ui.HseUiState
import dz.hse.tasks.ui.TaskFilter
import dz.hse.tasks.ui.components.TaskCard
import dz.hse.tasks.ui.components.categoryIcon
import dz.hse.tasks.ui.theme.HseColors

@Composable
fun TasksScreen(
    state: HseUiState,
    filteredTasks: List<HseTask>,
    onSearchChange: (String) -> Unit,
    onFilterChange: (TaskFilter) -> Unit,
    onCategoryChange: (HseCategory?) -> Unit,
    onOpenTask: (HseTask) -> Unit,
    onQuickProgress: (Long, Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HseColors.Background)
    ) {
        // Search + filters header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("ابحث عن مهمة، ورشة، أو مكلف...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = HseColors.TextMuted) },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "مسح")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = HseColors.SurfaceMuted,
                    focusedContainerColor = HseColors.SurfaceMuted,
                    unfocusedBorderColor = HseColors.Border
                )
            )

            // Status filters
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TaskFilter.entries.forEach { filter ->
                    val selected = state.selectedFilter == filter
                    FilterChip(
                        selected = selected,
                        onClick = { onFilterChange(filter) },
                        label = {
                            Text(
                                text = filter.label,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = HseColors.Navy,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            // Category filters
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = state.selectedCategory == null,
                    onClick = { onCategoryChange(null) },
                    label = { Text("كل المجالات", fontSize = 11.5.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = HseColors.Emerald,
                        selectedLabelColor = Color.White
                    )
                )
                HseCategory.entries.forEach { cat ->
                    val selected = state.selectedCategory == cat
                    val catColor = Color(cat.colorHex)
                    FilterChip(
                        selected = selected,
                        onClick = { onCategoryChange(if (selected) null else cat) },
                        label = { Text("${cat.labelAr} (${cat.code})", fontSize = 11.5.sp) },
                        leadingIcon = {
                            Icon(
                                imageVector = categoryIcon(cat),
                                contentDescription = null,
                                tint = if (selected) Color.White else catColor,
                                modifier = Modifier.size(14.dp)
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
        }

        // Count strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "عدد النتائج: ${filteredTasks.size} مهمة",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = HseColors.TextSecondary
            )
            val incomplete = filteredTasks.count { !it.isCompleted }
            if (incomplete > 0) {
                Text(
                    text = "$incomplete قيد المتابعة",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = HseColors.Amber
                )
            }
        }

        if (filteredTasks.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    Icons.Rounded.Assignment,
                    contentDescription = null,
                    tint = HseColors.TextMuted,
                    modifier = Modifier.size(54.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "لا توجد مهام مطابقة للبحث أو التصفية",
                    fontWeight = FontWeight.Bold,
                    color = HseColors.TextSecondary
                )
                Text(
                    text = "اضغط على زر (+) لإضافة مهمة جديدة للمصنع",
                    fontSize = 12.5.sp,
                    color = HseColors.TextMuted
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredTasks, key = { it.id }) { task ->
                    TaskCard(
                        task = task,
                        onClick = { onOpenTask(task) },
                        onQuickProgress = { p -> onQuickProgress(task.id, p) }
                    )
                }
            }
        }
    }
}
