package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.NutritionCalculator
import com.example.data.model.UnitSystem
import com.example.data.model.UserProfile
import com.example.data.model.WeightLogEntry
import com.example.ui.WeeklyCaloriePoint
import com.example.ui.components.WeeklyCalorieBarChart
import com.example.ui.components.WeightTrendChart
import com.example.ui.theme.SproutThemeExtras
import kotlin.math.roundToInt

@Composable
fun ProgressScreen(
    profile: UserProfile,
    weightLogs: List<WeightLogEntry>,
    weeklyCalories: List<WeeklyCaloriePoint>,
    selectedDateKey: String,
    isSaving: Boolean,
    onAddWeight: (String, Double, String?) -> Unit,
    onEditWeight: (entryId: String, dateKey: String, weightKg: Double, note: String?, isLatest: Boolean) -> Unit,
    onDeleteWeight: (WeightLogEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showWeightSheet by remember { mutableStateOf(false) }
    var editingWeight by remember { mutableStateOf<WeightLogEntry?>(null) }
    val unit = profile.unitEnum
    val bmi = NutritionCalculator.calculateBmi(profile.currentWeightKg, profile.heightCm)
    val deltaKg = profile.currentWeightKg - profile.targetWeightKg
    val activeDays = weeklyCalories.filter { it.calories > 0 || it.burnedCalories > 0 }
    val avgNet7Day = if (activeDays.isNotEmpty()) {
        activeDays.map { it.netCalories }.average().roundToInt()
    } else 0
    val totalBurn7Day = weeklyCalories.sumOf { it.burnedCalories }
    val activeWorkoutDays = weeklyCalories.count { it.burnedCalories > 0 }
    val latestWeightId = weightLogs.firstOrNull()?.id

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Progress",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Weight trend & weekly balance",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FilledTonalButton(
                    onClick = {
                        editingWeight = null
                        showWeightSheet = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("log_weight_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_log_weight))
                }
            }
        }

        // KPI Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ProgressMetricCard(
                    label = "Current",
                    value = NutritionCalculator.formatWeight(profile.currentWeightKg, unit),
                    subtitle = "Goal ${NutritionCalculator.formatWeight(profile.targetWeightKg, unit)}",
                    modifier = Modifier.weight(1f),
                )
                ProgressMetricCard(
                    label = "To goal",
                    value = NutritionCalculator.formatWeightDelta(deltaKg, unit),
                    subtitle = profile.goalEnum.label,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ProgressMetricCard(
                    label = "BMI",
                    value = String.format(java.util.Locale.US, "%.1f", bmi.value),
                    subtitle = bmi.label,
                    modifier = Modifier.weight(1f),
                )
                ProgressMetricCard(
                    label = "7-Day Net Avg",
                    value = if (avgNet7Day > 0) "$avgNet7Day kcal" else "—",
                    subtitle = "Target ${profile.calorieTarget} kcal",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            ProgressMetricCard(
                label = "7-Day Active Burn",
                value = if (totalBurn7Day > 0) "+$totalBurn7Day kcal" else "0 kcal",
                subtitle = if (activeWorkoutDays > 0) {
                    "$activeWorkoutDays workout day${if (activeWorkoutDays == 1) "" else "s"} logged"
                } else {
                    "Log workouts on Today to track active burn"
                },
                valueColor = if (totalBurn7Day > 0) SproutThemeExtras.colors.exercise else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // Weight History Chart
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Weight trend",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(10.dp))
                    if (weightLogs.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = stringResource(R.string.empty_weights_title),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.empty_weights_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        WeightTrendChart(
                            entries = weightLogs.take(14),
                            targetWeightKg = profile.targetWeightKg,
                            unit = unit,
                        )
                    }
                }
            }
        }

        // 7-day Calorie Adherence Chart
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "7-day net calories vs. target",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Dashed line marks ${profile.calorieTarget} kcal daily goal",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    WeeklyCalorieBarChart(
                        points = weeklyCalories,
                        targetCalories = profile.calorieTarget.toInt(),
                        selectedDateKey = selectedDateKey,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Green dots indicate days with logged workouts (food minus exercise).",
                        style = MaterialTheme.typography.labelSmall,
                        color = SproutThemeExtras.colors.exercise,
                    )
                }
            }
        }

        // Check-in History
        if (weightLogs.isNotEmpty()) {
            item {
                Text(
                    text = "Check-in history",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            items(weightLogs, key = { it.id }) { entry ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("weight_entry_row_${entry.id}")
                        .clickable {
                            editingWeight = entry
                            showWeightSheet = true
                        },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = NutritionCalculator.formatWeight(entry.weightKg, unit),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = NutritionCalculator.formatDisplayDate(entry.dateKey) +
                                    if (!entry.note.isNullOrBlank()) " • ${entry.note}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = {
                                editingWeight = entry
                                showWeightSheet = true
                            },
                        ) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = "Edit weight entry",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(onClick = { onDeleteWeight(entry) }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete weight entry",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showWeightSheet) {
        val currentEdit = editingWeight
        AddWeightSheet(
            unit = unit,
            defaultWeightKg = currentEdit?.weightKg ?: profile.currentWeightKg,
            defaultDateKey = currentEdit?.dateKey ?: selectedDateKey,
            editingEntry = currentEdit,
            isSaving = isSaving,
            onDismiss = {
                showWeightSheet = false
                editingWeight = null
            },
            onSave = { dateKey, weightKg, note ->
                if (currentEdit != null) {
                    onEditWeight(
                        currentEdit.id,
                        dateKey,
                        weightKg,
                        note,
                        currentEdit.id == latestWeightId,
                    )
                } else {
                    onAddWeight(dateKey, weightKg, note)
                }
                showWeightSheet = false
                editingWeight = null
            },
        )
    }
}

@Composable
private fun ProgressMetricCard(
    label: String,
    value: String,
    subtitle: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = valueColor,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddWeightSheet(
    unit: UnitSystem,
    defaultWeightKg: Double,
    defaultDateKey: String,
    editingEntry: WeightLogEntry? = null,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, Double, String?) -> Unit,
) {
    val isEditing = editingEntry != null
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var weightText by remember(editingEntry?.id, defaultWeightKg, unit) {
        mutableStateOf(NutritionCalculator.formatWeightNumber(defaultWeightKg, unit))
    }
    var noteText by remember(editingEntry?.id) {
        mutableStateOf(editingEntry?.note.orEmpty())
    }
    var errorText by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isEditing) "Edit weight check-in" else "Log weight",
                    style = MaterialTheme.typography.headlineMedium,
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }
            Text(
                text = "${if (isEditing) "Check-in date" else "Saving for"} ${NutritionCalculator.formatDisplayDate(defaultDateKey)} (${NutritionCalculator.formatShortMonthDay(defaultDateKey)})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            OutlinedTextField(
                value = weightText,
                onValueChange = { weightText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(6) },
                label = { Text("Weight (${unit.weightUnit})") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("weight_checkin_input"),
            )

            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it.take(200) },
                label = { Text("Optional note (e.g. Morning check-in)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("weight_note_input"),
            )

            if (errorText != null) {
                Text(
                    text = errorText.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Button(
                onClick = {
                    val parsed = weightText.toDoubleOrNull()
                    val weightKg = parsed?.let {
                        if (unit == UnitSystem.IMPERIAL) NutritionCalculator.lbToKg(it) else it
                    }
                    if (weightKg == null || weightKg !in 25.0..400.0) {
                        errorText = "Please enter a valid weight."
                    } else {
                        errorText = null
                        onSave(defaultDateKey, weightKg, noteText.trim().takeIf { it.isNotEmpty() })
                    }
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_weight_button"),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp),
                    )
                } else {
                    Text(if (isEditing) "Update check-in" else "Save check-in")
                }
            }
        }
    }
}
