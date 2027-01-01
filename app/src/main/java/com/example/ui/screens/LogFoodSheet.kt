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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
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
import com.example.data.model.CatalogFood
import com.example.data.model.FoodCatalog
import com.example.data.model.FoodLogEntry
import com.example.data.model.MealType
import com.example.ui.theme.SproutThemeExtras
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LogFoodSheet(
    dateKey: String,
    initialMealType: MealType,
    editingEntry: FoodLogEntry? = null,
    prefillFromScan: Boolean = false,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onScanPhoto: ((MealType) -> Unit)? = null,
    onSave: (FoodLogEntry, Boolean) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEditing = editingEntry != null && !prefillFromScan

    var activeTab by remember { mutableIntStateOf(if (editingEntry != null) 1 else 0) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }

    // Selected catalog item for serving scaling or custom fields
    var mealType by remember { mutableStateOf(editingEntry?.mealEnum ?: initialMealType) }
    var name by remember { mutableStateOf(editingEntry?.name.orEmpty()) }
    var servingLabel by remember { mutableStateOf(editingEntry?.servingLabel ?: "1 serving") }
    var servings by remember { mutableDoubleStateOf(editingEntry?.servings ?: 1.0) }
    var caloriesText by remember {
        mutableStateOf(
            if (editingEntry != null) {
                val perServing = (editingEntry.calories / editingEntry.servings.coerceAtLeast(0.05)).roundToInt()
                perServing.toString()
            } else ""
        )
    }
    var proteinText by remember {
        mutableStateOf(
            if (editingEntry != null) {
                formatOneDecimal(editingEntry.proteinG / editingEntry.servings.coerceAtLeast(0.05))
            } else ""
        )
    }
    var carbsText by remember {
        mutableStateOf(
            if (editingEntry != null) {
                formatOneDecimal(editingEntry.carbsG / editingEntry.servings.coerceAtLeast(0.05))
            } else ""
        )
    }
    var fatText by remember {
        mutableStateOf(
            if (editingEntry != null) {
                formatOneDecimal(editingEntry.fatG / editingEntry.servings.coerceAtLeast(0.05))
            } else ""
        )
    }
    var errorText by remember { mutableStateOf<String?>(null) }

    val filteredCatalog = remember(searchQuery, selectedCategory) {
        FoodCatalog.items.filter { food ->
            val catMatch = selectedCategory == "All" || food.category == selectedCategory
            val qMatch = searchQuery.isBlank() ||
                food.name.contains(searchQuery.trim(), ignoreCase = true) ||
                food.category.contains(searchQuery.trim(), ignoreCase = true)
            catMatch && qMatch
        }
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
                        text = if (isEditing) "Edit meal" else "Log food",
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Text(
                        text = "${NutritionCalculator.formatDisplayDate(dateKey)} • ${mealType.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close sheet")
                }
            }

            if (!isEditing && !prefillFromScan && onScanPhoto != null) {
                Spacer(Modifier.height(10.dp))
                FilledTonalButton(
                    onClick = { onScanPhoto(mealType) },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("log_sheet_scan_photo_button"),
                ) {
                    Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Snap a photo to estimate calories")
                }
            }

            if (!isEditing) {
                Spacer(Modifier.height(8.dp))
                PrimaryTabRow(selectedTabIndex = activeTab) {
                    Tab(
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 },
                        text = { Text("Quick Catalog") },
                        modifier = Modifier.testTag("log_tab_catalog"),
                    )
                    Tab(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        text = { Text("Custom Entry") },
                        modifier = Modifier.testTag("log_tab_custom"),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            if (activeTab == 0 && !isEditing) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search oats, salmon, avocado…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("catalog_search_input"),
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(FoodCatalog.categories) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(filteredCatalog, key = { it.id }) { food ->
                        CatalogFoodRow(
                            food = food,
                            onSelect = {
                                name = food.name
                                servingLabel = food.servingLabel
                                servings = 1.0
                                caloriesText = food.calories.toString()
                                proteinText = formatOneDecimal(food.proteinG)
                                carbsText = formatOneDecimal(food.carbsG)
                                fatText = formatOneDecimal(food.fatG)
                                errorText = null
                                activeTab = 1
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    if (filteredCatalog.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = "No matches in quick catalog",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Switch to Custom Entry to log any meal.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            } else {
                val baseCal = caloriesText.toDoubleOrNull() ?: 0.0
                val baseP = proteinText.toDoubleOrNull() ?: 0.0
                val baseC = carbsText.toDoubleOrNull() ?: 0.0
                val baseF = fatText.toDoubleOrNull() ?: 0.0

                val totalCal = (baseCal * servings).roundToInt().coerceIn(0, 10000)
                val totalP = ((baseP * servings) * 10.0).roundToInt() / 10.0
                val totalC = ((baseC * servings) * 10.0).roundToInt() / 10.0
                val totalF = ((baseF * servings) * 10.0).roundToInt() / 10.0

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Meal type selector
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MealType.entries.forEach { type ->
                            FilterChip(
                                selected = mealType == type,
                                onClick = { mealType = type },
                                label = { Text(type.label) },
                            )
                        }
                    }

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(120) },
                        label = { Text("Food or meal name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("food_name_input"),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = servingLabel,
                            onValueChange = { servingLabel = it.take(60) },
                            label = { Text("Serving size") },
                            singleLine = true,
                            modifier = Modifier.weight(1.2f),
                        )

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(
                                    onClick = { servings = (servings - 0.5).coerceAtLeast(0.5) },
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Decrease servings", modifier = Modifier.size(18.dp))
                                }
                                Text(
                                    text = "${formatOneDecimal(servings)}x",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                )
                                IconButton(
                                    onClick = { servings = (servings + 0.5).coerceAtMost(20.0) },
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Increase servings", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = caloriesText,
                        onValueChange = { caloriesText = it.filter { ch -> ch.isDigit() }.take(5) },
                        label = { Text("Calories per serving (kcal)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("food_calories_input"),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = proteinText,
                            onValueChange = { proteinText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                            label = { Text("Protein (g)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = carbsText,
                            onValueChange = { carbsText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                            label = { Text("Carbs (g)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = fatText,
                            onValueChange = { fatText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                            label = { Text("Fat (g)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // Scaled total summary banner
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Total: $totalCal kcal",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                text = "P ${NutritionCalculator.formatMacroGrams(totalP)}  •  C ${NutritionCalculator.formatMacroGrams(totalC)}  •  F ${NutritionCalculator.formatMacroGrams(totalF)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                            )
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
                            val calVal = caloriesText.toIntOrNull()
                            when {
                                cleanName.isEmpty() -> errorText = "Please enter a food name."
                                calVal == null || calVal < 0 -> errorText = "Please enter calories (0 or more)."
                                else -> {
                                    errorText = null
                                    val entry = FoodLogEntry(
                                        id = editingEntry?.id.orEmpty(),
                                        dateKey = dateKey,
                                        mealType = mealType.name,
                                        name = cleanName,
                                        servingLabel = servingLabel.trim().ifEmpty { "1 serving" },
                                        servings = servings,
                                        calories = totalCal.toLong(),
                                        proteinG = totalP.coerceIn(0.0, 500.0),
                                        carbsG = totalC.coerceIn(0.0, 1000.0),
                                        fatG = totalF.coerceIn(0.0, 500.0),
                                    )
                                    onSave(entry, isEditing)
                                }
                            }
                        },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("save_food_button"),
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp),
                            )
                        } else {
                            Text(if (isEditing) "Update meal" else "Add to ${mealType.label}")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CatalogFoodRow(
    food: CatalogFood,
    onSelect: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = food.name,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${food.servingLabel}  •  P ${NutritionCalculator.formatMacroGrams(food.proteinG)}  C ${NutritionCalculator.formatMacroGrams(food.carbsG)}  F ${NutritionCalculator.formatMacroGrams(food.fatG)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = "${food.calories}",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = " kcal",
            style = MaterialTheme.typography.labelSmall,
            color = SproutThemeExtras.colors.carbs,
        )
    }
}

private fun formatOneDecimal(value: Double): String {
    val rounded = (value * 10.0).roundToInt() / 10.0
    return if (rounded == kotlin.math.floor(rounded)) rounded.toInt().toString()
    else String.format(java.util.Locale.US, "%.1f", rounded)
}
