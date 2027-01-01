package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
fun ProfileScreen(
    profile: UserProfile,
    userEmail: String?,
    isSaving: Boolean,
    onToggleUnit: (UnitSystem) -> Unit,
    onSaveProfile: (UserProfile) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var displayName by remember(profile.id, profile.displayName) { mutableStateOf(profile.displayName) }
    var unit by remember(profile.preferredUnit) { mutableStateOf(profile.unitEnum) }
    var ageText by remember(profile.age) { mutableStateOf(profile.age.toString()) }
    var sex by remember(profile.sex) { mutableStateOf(profile.sexEnum) }
    var activityLevel by remember(profile.activityLevel) { mutableStateOf(profile.activityEnum) }
    var goalType by remember(profile.goalType) { mutableStateOf(profile.goalEnum) }
    var useCustomCalories by remember(profile.useCustomTargets) { mutableStateOf(profile.useCustomTargets) }
    var customCalText by remember(profile.calorieTarget) { mutableStateOf(profile.calorieTarget.toString()) }
    var proteinPct by remember(profile.proteinPct) { mutableIntStateOf(profile.proteinPct.toInt()) }
    var carbsPct by remember(profile.carbsPct) { mutableIntStateOf(profile.carbsPct.toInt()) }
    val fatPct = (100 - proteinPct - carbsPct).coerceIn(5, 80)

    var heightCmText by remember(profile.heightCm, unit) { mutableStateOf(profile.heightCm.roundToInt().toString()) }
    var heightFtText by remember(profile.heightCm, unit) {
        mutableStateOf(NutritionCalculator.cmToFeetInches(profile.heightCm).first.toString())
    }
    var heightInText by remember(profile.heightCm, unit) {
        mutableStateOf(NutritionCalculator.cmToFeetInches(profile.heightCm).second.toString())
    }
    var weightText by remember(profile.currentWeightKg, unit) {
        mutableStateOf(NutritionCalculator.formatWeightNumber(profile.currentWeightKg, unit))
    }
    var targetWeightText by remember(profile.targetWeightKg, unit) {
        mutableStateOf(NutritionCalculator.formatWeightNumber(profile.targetWeightKg, unit))
    }
    var waterGoalText by remember(profile.dailyWaterGoalMl, unit) {
        mutableStateOf(NutritionCalculator.formatWaterNumber(profile.safeWaterGoalMl, unit))
    }
    var errorText by remember { mutableStateOf<String?>(null) }

    // Keep text fields aligned if profile updates externally (e.g., weight check-in or unit toggle)
    LaunchedEffect(profile.currentWeightKg, profile.preferredUnit, profile.dailyWaterGoalMl) {
        unit = profile.unitEnum
        weightText = NutritionCalculator.formatWeightNumber(profile.currentWeightKg, unit)
        targetWeightText = NutritionCalculator.formatWeightNumber(profile.targetWeightKg, unit)
        heightCmText = profile.heightCm.roundToInt().toString()
        val (ft, inch) = NutritionCalculator.cmToFeetInches(profile.heightCm)
        heightFtText = ft.toString()
        heightInText = inch.toString()
        waterGoalText = NutritionCalculator.formatWaterNumber(profile.safeWaterGoalMl, unit)
    }

    val safeAge = (ageText.toIntOrNull() ?: profile.age.toInt()).coerceIn(13, 120)
    val safeHeightCm = if (unit == UnitSystem.METRIC) {
        (heightCmText.toDoubleOrNull() ?: profile.heightCm).coerceIn(90.0, 260.0)
    } else {
        NutritionCalculator.feetInchesToCm(
            feet = heightFtText.toIntOrNull() ?: 5,
            inches = heightInText.toDoubleOrNull() ?: 7.0,
        ).coerceIn(90.0, 260.0)
    }
    val safeWeightKg = if (unit == UnitSystem.METRIC) {
        (weightText.toDoubleOrNull() ?: profile.currentWeightKg).coerceIn(25.0, 400.0)
    } else {
        NutritionCalculator.lbToKg(weightText.toDoubleOrNull() ?: NutritionCalculator.kgToLb(profile.currentWeightKg)).coerceIn(25.0, 400.0)
    }

    val previewTargets = remember(
        safeAge, sex, safeHeightCm, safeWeightKg, activityLevel, goalType,
        proteinPct, carbsPct, fatPct, useCustomCalories, customCalText,
    ) {
        NutritionCalculator.calculateTargets(
            age = safeAge,
            sex = sex,
            heightCm = safeHeightCm,
            weightKg = safeWeightKg,
            activityLevel = activityLevel,
            goalType = goalType,
            proteinPct = proteinPct,
            carbsPct = carbsPct,
            fatPct = fatPct,
            customCalories = if (useCustomCalories) customCalText.toIntOrNull() else null,
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(
                text = "Profile & Goals",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        // Account Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = profile.displayName.take(1).uppercase().ifEmpty { "S" },
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile.displayName.ifBlank { "Sprout Member" },
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = userEmail ?: "Google account connected",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("sign_out_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.sign_out))
                    }
                }
            }
        }

        // Unit Switch
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Measurement units", style = MaterialTheme.typography.titleMedium)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        UnitSystem.entries.forEachIndexed { idx, sys ->
                            SegmentedButton(
                                shape = SegmentedButtonDefaults.itemShape(idx, UnitSystem.entries.size),
                                selected = unit == sys,
                                onClick = {
                                    if (unit != sys) {
                                        unit = sys
                                        onToggleUnit(sys)
                                    }
                                },
                                modifier = Modifier.testTag("profile_unit_${sys.name.lowercase()}"),
                            ) {
                                Text(if (sys == UnitSystem.METRIC) "Metric (kg, cm, ml)" else "Imperial (lb, ft, oz)")
                            }
                        }
                    }
                }
            }
        }

        // Body Metrics & Activity
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Body metrics", style = MaterialTheme.typography.titleMedium)

                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it.take(80) },
                        label = { Text("Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = ageText,
                            onValueChange = { ageText = it.filter { c -> c.isDigit() }.take(3) },
                            label = { Text("Age") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                        if (unit == UnitSystem.METRIC) {
                            OutlinedTextField(
                                value = heightCmText,
                                onValueChange = { heightCmText = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                                label = { Text("Height (cm)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f),
                            )
                        } else {
                            Row(modifier = Modifier.weight(1.3f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = heightFtText,
                                    onValueChange = { heightFtText = it.filter { c -> c.isDigit() }.take(1) },
                                    label = { Text("ft") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = heightInText,
                                    onValueChange = { heightInText = it.filter { c -> c.isDigit() || c == '.' }.take(4) },
                                    label = { Text("in") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = weightText,
                            onValueChange = { weightText = it.filter { c -> c.isDigit() || c == '.' }.take(6) },
                            label = { Text("Current (${unit.weightUnit})") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = targetWeightText,
                            onValueChange = { targetWeightText = it.filter { c -> c.isDigit() || c == '.' }.take(6) },
                            label = { Text("Goal (${unit.weightUnit})") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Text("Sex (for BMR calculation)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

                    Text("Activity level", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ActivityLevel.entries.forEach { option ->
                            FilterChip(
                                selected = activityLevel == option,
                                onClick = { activityLevel = option },
                                label = { Text(option.shortLabel) },
                            )
                        }
                    }

                    Text("Goal", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GoalType.entries.forEach { option ->
                            FilterChip(
                                selected = goalType == option,
                                onClick = { goalType = option },
                                label = { Text(option.label) },
                            )
                        }
                    }
                }
            }
        }

        // Daily Targets & Macros
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("Daily targets", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text(
                                text = "BMR ${previewTargets.bmr} • TDEE ${previewTargets.tdee} kcal",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                            )
                        }
                        Text(
                            text = "${previewTargets.calorieTarget} kcal",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Manual calorie target", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Switch(
                            checked = useCustomCalories,
                            onCheckedChange = { checked ->
                                useCustomCalories = checked
                                if (checked && customCalText.isBlank()) {
                                    customCalText = previewTargets.calorieTarget.toString()
                                }
                            },
                        )
                    }

                    if (useCustomCalories) {
                        OutlinedTextField(
                            value = customCalText,
                            onValueChange = { customCalText = it.filter { c -> c.isDigit() }.take(5) },
                            label = { Text("Custom calories (kcal)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    Text("Macro split presets", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MacroPreset.entries.forEach { preset ->
                            val isSelected = proteinPct == preset.proteinPct && carbsPct == preset.carbsPct && fatPct == preset.fatPct
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    proteinPct = preset.proteinPct
                                    carbsPct = preset.carbsPct
                                },
                                label = { Text(preset.label) },
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Protein: $proteinPct% (${previewTargets.proteinGoalG}g)",
                            style = MaterialTheme.typography.labelMedium,
                            color = SproutThemeExtras.colors.protein,
                        )
                        Slider(
                            value = proteinPct.toFloat(),
                            onValueChange = { v ->
                                val next = v.roundToInt().coerceIn(10, 60)
                                proteinPct = next
                                if (proteinPct + carbsPct > 90) {
                                    carbsPct = (90 - proteinPct).coerceAtLeast(10)
                                }
                            },
                            valueRange = 10f..60f,
                        )

                        Text(
                            text = "Carbs: $carbsPct% (${previewTargets.carbsGoalG}g)",
                            style = MaterialTheme.typography.labelMedium,
                            color = SproutThemeExtras.colors.carbs,
                        )
                        Slider(
                            value = carbsPct.toFloat(),
                            onValueChange = { v ->
                                val maxCarbs = (90 - proteinPct).coerceAtLeast(10)
                                carbsPct = v.roundToInt().coerceIn(10, maxCarbs)
                            },
                            valueRange = 10f..70f,
                        )

                        Text(
                            text = "Fat: ${previewTargets.fatPct}% (${previewTargets.fatGoalG}g) — auto-balanced",
                            style = MaterialTheme.typography.labelMedium,
                            color = SproutThemeExtras.colors.fat,
                        )
                    }
                }
            }
        }

        // Daily Water Goal Card
        item {
            val waterColor = SproutThemeExtras.colors.water
            val waterContainer = SproutThemeExtras.colors.waterContainer
            val waterPresetsMl = remember(unit) {
                if (unit == UnitSystem.IMPERIAL) {
                    listOf(
                        NutritionCalculator.flOzToMl(64.0) to "64 oz",
                        NutritionCalculator.flOzToMl(84.0) to "84 oz",
                        NutritionCalculator.flOzToMl(100.0) to "100 oz",
                        NutritionCalculator.flOzToMl(120.0) to "120 oz",
                    )
                } else {
                    listOf(
                        2000 to "2.0 L",
                        2500 to "2.5 L",
                        3000 to "3.0 L",
                        3500 to "3.5 L",
                    )
                }
            }
            val parsedWaterDisplay = waterGoalText.toDoubleOrNull()
            val currentWaterMl = parsedWaterDisplay?.let {
                if (unit == UnitSystem.IMPERIAL) NutritionCalculator.flOzToMl(it) else it.roundToInt()
            } ?: profile.safeWaterGoalMl

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(waterContainer, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WaterDrop,
                                contentDescription = null,
                                tint = waterColor,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Column {
                            Text("Daily water goal", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${NutritionCalculator.formatWater(currentWaterMl.coerceIn(500, 10000), unit)} per day",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        waterPresetsMl.forEach { (ml, label) ->
                            val isSelected = kotlin.math.abs(currentWaterMl - ml) <= 30
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    waterGoalText = NutritionCalculator.formatWaterNumber(ml, unit)
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("water_goal_preset_$ml"),
                            )
                        }
                    }

                    OutlinedTextField(
                        value = waterGoalText,
                        onValueChange = { waterGoalText = it.filter { c -> c.isDigit() }.take(5) },
                        label = { Text("Custom daily goal (${unit.waterUnit})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("water_goal_input"),
                    )
                }
            }
        }

        if (errorText != null) {
            item {
                Text(
                    text = errorText.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }

        item {
            Button(
                onClick = {
                    val parsedAge = ageText.toIntOrNull()
                    val parsedW = weightText.toDoubleOrNull()
                    val parsedT = targetWeightText.toDoubleOrNull()
                    val wKg = if (unit == UnitSystem.METRIC) parsedW else parsedW?.let { NutritionCalculator.lbToKg(it) }
                    val tKg = if (unit == UnitSystem.METRIC) parsedT else parsedT?.let { NutritionCalculator.lbToKg(it) }
                    val hCm = if (unit == UnitSystem.METRIC) {
                        heightCmText.toDoubleOrNull()
                    } else {
                        val ft = heightFtText.toIntOrNull()
                        val inch = heightInText.toDoubleOrNull()
                        if (ft != null && inch != null) NutritionCalculator.feetInchesToCm(ft, inch) else null
                    }
                    val customCal = if (useCustomCalories) customCalText.toIntOrNull() else null
                    val parsedWater = waterGoalText.toDoubleOrNull()
                    val waterGoalMl = parsedWater?.let {
                        if (unit == UnitSystem.IMPERIAL) NutritionCalculator.flOzToMl(it) else it.roundToInt()
                    }

                    when {
                        parsedAge == null || parsedAge !in 13..120 -> errorText = "Age must be between 13 and 120."
                        hCm == null || hCm !in 90.0..260.0 -> errorText = "Please enter a valid height."
                        wKg == null || wKg !in 25.0..400.0 -> errorText = "Please enter a valid current weight."
                        tKg == null || tKg !in 25.0..400.0 -> errorText = "Please enter a valid target weight."
                        useCustomCalories && (customCal == null || customCal !in 800..10000) ->
                            errorText = "Custom calories must be between 800 and 10,000."
                        waterGoalMl == null || waterGoalMl !in 500..10000 ->
                            errorText = if (unit == UnitSystem.IMPERIAL) {
                                "Daily water goal must be between 17 and 338 fl oz."
                            } else {
                                "Daily water goal must be between 500 and 10,000 ml."
                            }
                        else -> {
                            errorText = null
                            val roundedW = (wKg * 10.0).roundToInt() / 10.0
                            val roundedT = (tKg * 10.0).roundToInt() / 10.0
                            val roundedH = (hCm * 10.0).roundToInt() / 10.0
                            val computed = NutritionCalculator.calculateTargets(
                                age = parsedAge,
                                sex = sex,
                                heightCm = roundedH,
                                weightKg = roundedW,
                                activityLevel = activityLevel,
                                goalType = goalType,
                                proteinPct = proteinPct,
                                carbsPct = carbsPct,
                                fatPct = fatPct,
                                customCalories = customCal,
                            )
                            onSaveProfile(
                                profile.copy(
                                    displayName = displayName.trim().ifEmpty { "Sprout Member" },
                                    age = parsedAge.toLong(),
                                    sex = sex.name,
                                    heightCm = roundedH,
                                    currentWeightKg = roundedW,
                                    targetWeightKg = roundedT,
                                    activityLevel = activityLevel.name,
                                    goalType = goalType.name,
                                    preferredUnit = unit.name,
                                    useCustomTargets = useCustomCalories,
                                    calorieTarget = computed.calorieTarget.toLong(),
                                    proteinPct = computed.proteinPct.toLong(),
                                    carbsPct = computed.carbsPct.toLong(),
                                    fatPct = computed.fatPct.toLong(),
                                    proteinGoalG = computed.proteinGoalG.toLong(),
                                    carbsGoalG = computed.carbsGoalG.toLong(),
                                    fatGoalG = computed.fatGoalG.toLong(),
                                    dailyWaterGoalMl = waterGoalMl.toLong(),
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
                    .height(54.dp)
                    .testTag("profile_save_button"),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("Saving…")
                } else {
                    Text("Save Changes", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}
