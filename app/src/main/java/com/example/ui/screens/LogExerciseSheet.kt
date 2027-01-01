package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.NutritionCalculator
import com.example.data.model.ExerciseCatalog
import com.example.data.model.ExerciseCategory
import com.example.data.model.ExerciseLogEntry
import com.example.ui.theme.SproutThemeExtras

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LogExerciseSheet(
    dateKey: String,
    userWeightKg: Double,
    editingEntry: ExerciseLogEntry? = null,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (ExerciseLogEntry, Boolean) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEditing = editingEntry != null

    var activeTab by remember { mutableIntStateOf(if (isEditing) 1 else 0) }
    var searchQuery by remember { mutableStateOf("") }

    var name by remember { mutableStateOf(editingEntry?.name.orEmpty()) }
    var category by remember { mutableStateOf(editingEntry?.categoryEnum ?: ExerciseCategory.CARDIO) }
    var durationMinutes by remember { mutableIntStateOf(editingEntry?.durationMinutes?.toInt() ?: 30) }
    var selectedMet by remember { mutableDoubleStateOf(4.5) }
    var manualCalories by remember { mutableStateOf(isEditing) }
    var caloriesText by remember {
        mutableStateOf(editingEntry?.caloriesBurned?.toString() ?: "")
    }
    var errorText by remember { mutableStateOf<String?>(null) }

    val filteredPresets = remember(searchQuery) {
        ExerciseCatalog.items.filter { preset ->
            searchQuery.isBlank() ||
                preset.name.contains(searchQuery.trim(), ignoreCase = true) ||
                preset.category.label.contains(searchQuery.trim(), ignoreCase = true)
        }
    }

    val estimatedCalories = remember(selectedMet, userWeightKg, durationMinutes) {
        NutritionCalculator.estimateExerciseCalories(selectedMet, userWeightKg, durationMinutes)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = if (isEditing) "Edit workout" else "Log workout",
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Text(
                        text = "${NutritionCalculator.formatDisplayDate(dateKey)} • Estimates use your current weight",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close sheet")
                }
            }

            if (!isEditing) {
                Spacer(Modifier.height(8.dp))
                PrimaryTabRow(selectedTabIndex = activeTab) {
                    Tab(
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 },
                        text = { Text("Presets") },
                        modifier = Modifier.testTag("exercise_tab_presets"),
                    )
                    Tab(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        text = { Text("Custom") },
                        modifier = Modifier.testTag("exercise_tab_custom"),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            if (activeTab == 0 && !isEditing) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search walk, run, yoga, strength…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items(filteredPresets, key = { it.id }) { preset ->
                        val est = NutritionCalculator.estimateExerciseCalories(
                            preset.metValue,
                            userWeightKg,
                            preset.defaultDurationMinutes,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    name = preset.name
                                    category = preset.category
                                    durationMinutes = preset.defaultDurationMinutes
                                    selectedMet = preset.metValue
                                    manualCalories = false
                                    caloriesText = est.toString()
                                    errorText = null
                                    activeTab = 1
                                }
                                .padding(vertical = 12.dp, horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(preset.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${preset.category.label} • ${preset.defaultDurationMinutes} min",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "~$est kcal",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = SproutThemeExtras.colors.exercise,
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(120) },
                        label = { Text("Workout or activity") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("exercise_name_input"),
                    )

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExerciseCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat.label) },
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Duration", style = MaterialTheme.typography.titleSmall)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { durationMinutes = (durationMinutes - 5).coerceAtLeast(5) },
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Decrease duration", modifier = Modifier.size(18.dp))
                                }
                                Text(
                                    text = "$durationMinutes min",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                )
                                IconButton(
                                    onClick = { durationMinutes = (durationMinutes + 5).coerceAtMost(600) },
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Increase duration", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Enter exact calories manually", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = manualCalories,
                            onCheckedChange = { checked ->
                                manualCalories = checked
                                if (checked && caloriesText.isBlank()) {
                                    caloriesText = estimatedCalories.toString()
                                }
                            },
                        )
                    }

                    if (manualCalories) {
                        OutlinedTextField(
                            value = caloriesText,
                            onValueChange = { caloriesText = it.filter { c -> c.isDigit() }.take(4) },
                            label = { Text("Calories burned (kcal)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("exercise_calories_input"),
                        )
                    } else {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = SproutThemeExtras.colors.exerciseContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(
                                        text = "Estimated burn",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = "Adds back to your daily kcal left",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = "+$estimatedCalories kcal",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = SproutThemeExtras.colors.exercise,
                                )
                            }
                        }
                    }

                    if (errorText != null) {
                        Text(
                            text = errorText.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }

                    Button(
                        onClick = {
                            val cleanName = name.trim()
                            val burned = if (manualCalories) {
                                caloriesText.toIntOrNull()
                            } else {
                                estimatedCalories
                            }
                            when {
                                cleanName.isEmpty() -> errorText = "Please enter an activity name."
                                burned == null || burned !in 1..5000 ->
                                    errorText = "Calories burned must be between 1 and 5,000."
                                else -> {
                                    errorText = null
                                    onSave(
                                        ExerciseLogEntry(
                                            id = editingEntry?.id.orEmpty(),
                                            dateKey = dateKey,
                                            name = cleanName,
                                            category = category.name,
                                            durationMinutes = durationMinutes.toLong(),
                                            caloriesBurned = burned.toLong(),
                                        ),
                                        isEditing,
                                    )
                                }
                            }
                        },
                        enabled = !isSaving,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SproutThemeExtras.colors.exercise,
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("save_exercise_button"),
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp),
                            )
                        } else {
                            Text(if (isEditing) "Update workout" else "Log workout")
                        }
                    }
                }
            }
        }
    }
}
