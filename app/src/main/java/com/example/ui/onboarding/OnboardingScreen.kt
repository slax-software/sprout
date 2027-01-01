package com.example.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.data.model.ActivityLevel
import com.example.data.model.BiologicalSex
import com.example.data.model.GoalType
import com.example.data.model.MacroPreset
import com.example.data.model.UnitSystem
import com.example.data.model.UserProfile
import com.example.ui.theme.SproutThemeExtras
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    initialDisplayName: String,
    isSaving: Boolean,
    onSaveProfile: (UserProfile) -> Unit,
) {
    var displayName by remember { mutableStateOf(initialDisplayName.ifBlank { "" }) }
    var unit by remember { mutableStateOf(UnitSystem.METRIC) }
    var ageText by remember { mutableStateOf("28") }
    var sex by remember { mutableStateOf(BiologicalSex.OTHER) }
    var heightCmText by remember { mutableStateOf("170") }
    var heightFtText by remember { mutableStateOf("5") }
    var heightInText by remember { mutableStateOf("7") }
    var weightText by remember { mutableStateOf("70.0") }
    var targetWeightText by remember { mutableStateOf("67.0") }
    var activityLevel by remember { mutableStateOf(ActivityLevel.MODERATE) }
    var goalType by remember { mutableStateOf(GoalType.LOSE) }
    var macroPreset by remember { mutableStateOf(MacroPreset.BALANCED) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val age = ageText.toIntOrNull() ?: 28
    val heightCm = if (unit == UnitSystem.METRIC) {
        heightCmText.toDoubleOrNull() ?: 170.0
    } else {
        NutritionCalculator.feetInchesToCm(
            feet = heightFtText.toIntOrNull() ?: 5,
            inches = heightInText.toDoubleOrNull() ?: 7.0,
        )
    }
    val currentWeightKg = if (unit == UnitSystem.METRIC) {
        weightText.toDoubleOrNull() ?: 70.0
    } else {
        NutritionCalculator.lbToKg(weightText.toDoubleOrNull() ?: 154.0)
    }
    val targetWeightKg = if (unit == UnitSystem.METRIC) {
        targetWeightText.toDoubleOrNull() ?: 67.0
    } else {
        NutritionCalculator.lbToKg(targetWeightText.toDoubleOrNull() ?: 148.0)
    }

    val preview = remember(age, sex, heightCm, currentWeightKg, activityLevel, goalType, macroPreset) {
        NutritionCalculator.calculateTargets(
            age = age.coerceIn(13, 120),
            sex = sex,
            heightCm = heightCm.coerceIn(90.0, 260.0),
            weightKg = currentWeightKg.coerceIn(25.0, 400.0),
            activityLevel = activityLevel,
            goalType = goalType,
            proteinPct = macroPreset.proteinPct,
            carbsPct = macroPreset.carbsPct,
            fatPct = macroPreset.fatPct,
            customCalories = null,
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column {
                Text(
                    text = stringResource(R.string.onboarding_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.onboarding_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Live Plan Preview Card
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "YOUR ESTIMATED DAILY PLAN",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "${preview.calorieTarget}",
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = "kcal / day",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                    }
                    Text(
                        text = "BMR ${preview.bmr} • Maintenance ${preview.tdee} kcal",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MacroPreviewChip("Protein", "${preview.proteinGoalG}g", SproutThemeExtras.colors.protein, Modifier.weight(1f))
                        MacroPreviewChip("Carbs", "${preview.carbsGoalG}g", SproutThemeExtras.colors.carbs, Modifier.weight(1f))
                        MacroPreviewChip("Fat", "${preview.fatGoalG}g", SproutThemeExtras.colors.fat, Modifier.weight(1f))
                    }
                }
            }

            // Unit Switch
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Preferred units", style = MaterialTheme.typography.titleSmall)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    UnitSystem.entries.forEachIndexed { idx, sys ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(idx, UnitSystem.entries.size),
                            selected = unit == sys,
                            onClick = {
                                if (unit != sys) {
                                    // Convert existing displayed numbers cleanly
                                    val wKg = currentWeightKg.coerceIn(25.0, 400.0)
                                    val tKg = targetWeightKg.coerceIn(25.0, 400.0)
                                    val hCm = heightCm.coerceIn(90.0, 260.0)
                                    unit = sys
                                    weightText = NutritionCalculator.formatWeightNumber(wKg, sys)
                                    targetWeightText = NutritionCalculator.formatWeightNumber(tKg, sys)
                                    if (sys == UnitSystem.METRIC) {
                                        heightCmText = "${hCm.roundToInt()}"
                                    } else {
                                        val (ft, inch) = NutritionCalculator.cmToFeetInches(hCm)
                                        heightFtText = "$ft"
                                        heightInText = "$inch"
                                    }
                                }
                            },
                            modifier = Modifier.testTag("onboarding_unit_${sys.name.lowercase()}"),
                        ) {
                            Text(if (sys == UnitSystem.METRIC) "Metric (kg, cm)" else "Imperial (lb, ft)")
                        }
                    }
                }
            }

            // Basics Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("About you", style = MaterialTheme.typography.titleMedium)

                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it.take(80) },
                        label = { Text("First name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_name_input"),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedTextField(
                            value = ageText,
                            onValueChange = { ageText = it.filter { ch -> ch.isDigit() }.take(3) },
                            label = { Text("Age (yrs)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("onboarding_age_input"),
                        )

                        if (unit == UnitSystem.METRIC) {
                            OutlinedTextField(
                                value = heightCmText,
                                onValueChange = { heightCmText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                                label = { Text("Height (cm)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("onboarding_height_cm_input"),
                            )
                        } else {
                            Row(
                                modifier = Modifier.weight(1.3f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedTextField(
                                    value = heightFtText,
                                    onValueChange = { heightFtText = it.filter { ch -> ch.isDigit() }.take(1) },
                                    label = { Text("ft") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = heightInText,
                                    onValueChange = { heightInText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(4) },
                                    label = { Text("in") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedTextField(
                            value = weightText,
                            onValueChange = { weightText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(6) },
                            label = { Text("Current (${unit.weightUnit})") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("onboarding_weight_input"),
                        )
                        OutlinedTextField(
                            value = targetWeightText,
                            onValueChange = { targetWeightText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(6) },
                            label = { Text("Goal (${unit.weightUnit})") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("onboarding_target_weight_input"),
                        )
                    }

                    Text("Sex (used for BMR formula)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        BiologicalSex.entries.forEach { option ->
                            FilterChip(
                                selected = sex == option,
                                onClick = { sex = option },
                                label = { Text(option.label) },
                                leadingIcon = if (sex == option) {
                                    { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                            )
                        }
                    }
                }
            }

            // Activity & Goal Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("Activity & goal", style = MaterialTheme.typography.titleMedium)

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ActivityLevel.entries.forEach { option ->
                            FilterChip(
                                selected = activityLevel == option,
                                onClick = { activityLevel = option },
                                label = { Text(option.shortLabel) },
                            )
                        }
                    }
                    Text(
                        text = activityLevel.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Spacer(Modifier.height(2.dp))
                    Text("Goal", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        GoalType.entries.forEach { option ->
                            FilterChip(
                                selected = goalType == option,
                                onClick = { goalType = option },
                                label = { Text(option.label) },
                            )
                        }
                    }

                    Spacer(Modifier.height(2.dp))
                    Text("Macro split", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        MacroPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = macroPreset == preset,
                                onClick = { macroPreset = preset },
                                label = { Text("${preset.label} (${preset.proteinPct}/${preset.carbsPct}/${preset.fatPct})") },
                            )
                        }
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
                    val parsedAge = ageText.toIntOrNull()
                    val parsedWeight = weightText.toDoubleOrNull()
                    val parsedTarget = targetWeightText.toDoubleOrNull()
                    val wKg = if (unit == UnitSystem.METRIC) parsedWeight else parsedWeight?.let { NutritionCalculator.lbToKg(it) }
                    val tKg = if (unit == UnitSystem.METRIC) parsedTarget else parsedTarget?.let { NutritionCalculator.lbToKg(it) }
                    val hCm = if (unit == UnitSystem.METRIC) {
                        heightCmText.toDoubleOrNull()
                    } else {
                        val ft = heightFtText.toIntOrNull()
                        val inch = heightInText.toDoubleOrNull()
                        if (ft != null && inch != null) NutritionCalculator.feetInchesToCm(ft, inch) else null
                    }

                    when {
                        parsedAge == null || parsedAge !in 13..120 -> errorText = "Please enter an age between 13 and 120."
                        hCm == null || hCm !in 90.0..260.0 -> errorText = "Please enter a valid height."
                        wKg == null || wKg !in 25.0..400.0 -> errorText = "Please enter a valid current weight."
                        tKg == null || tKg !in 25.0..400.0 -> errorText = "Please enter a valid target weight."
                        else -> {
                            errorText = null
                            val roundedW = (wKg * 10.0).roundToInt() / 10.0
                            val roundedT = (tKg * 10.0).roundToInt() / 10.0
                            val roundedH = (hCm * 10.0).roundToInt() / 10.0
                            val targets = NutritionCalculator.calculateTargets(
                                age = parsedAge,
                                sex = sex,
                                heightCm = roundedH,
                                weightKg = roundedW,
                                activityLevel = activityLevel,
                                goalType = goalType,
                                proteinPct = macroPreset.proteinPct,
                                carbsPct = macroPreset.carbsPct,
                                fatPct = macroPreset.fatPct,
                                customCalories = null,
                            )
                            onSaveProfile(
                                UserProfile(
                                    displayName = displayName.trim().ifEmpty { "Friend" },
                                    age = parsedAge.toLong(),
                                    sex = sex.name,
                                    heightCm = roundedH,
                                    currentWeightKg = roundedW,
                                    targetWeightKg = roundedT,
                                    activityLevel = activityLevel.name,
                                    goalType = goalType.name,
                                    preferredUnit = unit.name,
                                    useCustomTargets = false,
                                    calorieTarget = targets.calorieTarget.toLong(),
                                    proteinPct = targets.proteinPct.toLong(),
                                    carbsPct = targets.carbsPct.toLong(),
                                    fatPct = targets.fatPct.toLong(),
                                    proteinGoalG = targets.proteinGoalG.toLong(),
                                    carbsGoalG = targets.carbsGoalG.toLong(),
                                    fatGoalG = targets.fatGoalG.toLong(),
                                    onboardingCompleted = true,
                                )
                            )
                        }
                    }
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("onboarding_save_button"),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("Saving plan…")
                } else {
                    Text("Save & Start Tracking", style = MaterialTheme.typography.titleMedium)
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun MacroPreviewChip(
    label: String,
    value: String,
    dotColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = dotColor,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
