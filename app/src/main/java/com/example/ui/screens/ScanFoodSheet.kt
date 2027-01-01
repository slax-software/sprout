package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ImageUtils
import com.example.data.NutritionCalculator
import com.example.data.firebase.FoodScanResult
import com.example.data.model.FoodLogEntry
import com.example.data.model.MealType
import com.example.ui.FoodScanUiState
import com.example.ui.theme.SproutThemeExtras
import kotlinx.coroutines.launch

private data class PortionOption(val multiplier: Double, val label: String)

private val PORTION_OPTIONS = listOf(
    PortionOption(0.5, "½ portion"),
    PortionOption(1.0, "Standard"),
    PortionOption(1.5, "Larger"),
    PortionOption(2.0, "Double"),
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ScanFoodSheet(
    dateKey: String,
    initialMealType: MealType,
    scanState: FoodScanUiState,
    isSaving: Boolean,
    onAnalyzeBitmap: (Bitmap) -> Unit,
    onDecodeError: (String) -> Unit,
    onResetScan: () -> Unit,
    onDismiss: () -> Unit,
    onAddFood: (FoodLogEntry) -> Unit,
    onCustomizeInEditor: (FoodLogEntry) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var selectedMealType by remember(initialMealType) { mutableStateOf(initialMealType) }
    var portionMultiplier by remember { mutableDoubleStateOf(1.0) }

    val handleSelectedUri: (Uri) -> Unit = { uri ->
        scope.launch {
            val bitmap = try {
                ImageUtils.loadScaledBitmap(context, uri)
            } catch (_: Exception) {
                null
            }
            if (bitmap == null) {
                onDecodeError("We couldn't open that photo. Please try taking a new picture.")
            } else {
                previewBitmap = bitmap
                portionMultiplier = 1.0
                onAnalyzeBitmap(bitmap)
            }
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val capturedUri = pendingCameraUri
        if (success && capturedUri != null) {
            handleSelectedUri(capturedUri)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            handleSelectedUri(uri)
        }
    }

    val launchCamera: () -> Unit = {
        try {
            val uri = ImageUtils.createCameraPhotoUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "No camera app found — try Choose from Photos.", Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            onDecodeError("Could not open the camera right now. You can also choose a photo from your gallery.")
        }
    }

    val launchGallery: () -> Unit = {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
        )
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
                .heightIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = "Scan your meal",
                        style = MaterialTheme.typography.headlineMedium,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close scanner")
                }
            }

            when (scanState) {
                is FoodScanUiState.Idle -> {
                    ScanPickerStep(
                        onTakePhoto = launchCamera,
                        onChoosePhoto = launchGallery,
                    )
                }

                is FoodScanUiState.Analyzing -> {
                    ScanAnalyzingStep(bitmap = previewBitmap)
                }

                is FoodScanUiState.Error -> {
                    ScanErrorStep(
                        bitmap = previewBitmap,
                        message = scanState.message,
                        onTakePhoto = launchCamera,
                        onChoosePhoto = launchGallery,
                    )
                }

                is FoodScanUiState.Success -> {
                    val rawResult = scanState.result
                    if (!rawResult.isFood) {
                        ScanNotFoodStep(
                            bitmap = previewBitmap,
                            friendlyNote = rawResult.friendlyNote,
                            onTakePhoto = launchCamera,
                            onChoosePhoto = launchGallery,
                        )
                    } else {
                        val scaled = remember(rawResult, portionMultiplier) {
                            rawResult.scaled(portionMultiplier)
                        }
                        ScanResultStep(
                            bitmap = previewBitmap,
                            result = scaled,
                            selectedMealType = selectedMealType,
                            portionMultiplier = portionMultiplier,
                            isSaving = isSaving,
                            onSelectMealType = { selectedMealType = it },
                            onSelectPortion = { portionMultiplier = it },
                            onAddMeal = {
                                onAddFood(scaled.toFoodLogEntry(dateKey, selectedMealType, portionMultiplier))
                            },
                            onEditDetails = {
                                onCustomizeInEditor(scaled.toFoodLogEntry(dateKey, selectedMealType, portionMultiplier))
                            },
                            onScanAgain = {
                                previewBitmap = null
                                portionMultiplier = 1.0
                                onResetScan()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScanPickerStep(
    onTakePhoto: () -> Unit,
    onChoosePhoto: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = SproutThemeExtras.colors.softMintSurface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PhotoCamera,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.scan_banner_title),
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.scan_tip),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Button(
            onClick = onTakePhoto,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag("scan_take_photo_button"),
        ) {
            Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
            Text(stringResource(R.string.scan_take_photo), style = MaterialTheme.typography.titleMedium)
        }

        FilledTonalButton(
            onClick = onChoosePhoto,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("scan_choose_photo_button"),
        ) {
            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
            Text(stringResource(R.string.scan_choose_photo), style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun ScanAnalyzingStep(bitmap: Bitmap?) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Your meal photo being analyzed",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(22.dp)),
            )
        }
        CircularProgressIndicator(
            color = MaterialTheme.colorScheme.primary,
            strokeWidth = 3.dp,
            modifier = Modifier.size(40.dp),
        )
        Text(
            text = stringResource(R.string.scan_analyzing),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.scan_analyzing_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ScanNotFoodStep(
    bitmap: Bitmap?,
    friendlyNote: String,
    onTakePhoto: () -> Unit,
    onChoosePhoto: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Captured photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(20.dp)),
            )
        }
        Icon(
            imageVector = Icons.Outlined.RestaurantMenu,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(34.dp),
        )
        Text(
            text = stringResource(R.string.scan_not_food_title),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Text(
            text = friendlyNote.ifBlank { "Please try taking a clear photo showing your plate or drink." },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Button(
            onClick = onTakePhoto,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
        ) {
            Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.scan_take_photo))
        }
        OutlinedButton(
            onClick = onChoosePhoto,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Text(stringResource(R.string.scan_choose_photo))
        }
    }
}

@Composable
private fun ScanErrorStep(
    bitmap: Bitmap?,
    message: String,
    onTakePhoto: () -> Unit,
    onChoosePhoto: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Captured photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(20.dp)),
            )
        }
        Icon(
            imageVector = Icons.Rounded.ErrorOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(34.dp),
        )
        Text(
            text = "Couldn't read that photo",
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Button(
            onClick = onTakePhoto,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("scan_retry_camera_button"),
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("Try taking another photo")
        }
        OutlinedButton(
            onClick = onChoosePhoto,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Text(stringResource(R.string.scan_choose_photo))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScanResultStep(
    bitmap: Bitmap?,
    result: FoodScanResult,
    selectedMealType: MealType,
    portionMultiplier: Double,
    isSaving: Boolean,
    onSelectMealType: (MealType) -> Unit,
    onSelectPortion: (Double) -> Unit,
    onAddMeal: () -> Unit,
    onEditDetails: () -> Unit,
    onScanAgain: () -> Unit,
) {
    val macroColors = SproutThemeExtras.colors

    // Photo + Meal Header Card
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = result.mealName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(86.dp)
                            .clip(RoundedCornerShape(16.dp)),
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = result.mealName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text = "${result.totalCalories} kcal",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                    ) {
                        Text(
                            text = result.confidence.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MacroSummaryPill("Protein", NutritionCalculator.formatMacroGrams(result.proteinG), macroColors.protein, Modifier.weight(1f))
                MacroSummaryPill("Carbs", NutritionCalculator.formatMacroGrams(result.carbsG), macroColors.carbs, Modifier.weight(1f))
                MacroSummaryPill("Fat", NutritionCalculator.formatMacroGrams(result.fatG), macroColors.fat, Modifier.weight(1f))
            }
        }
    }

    if (result.friendlyNote.isNotBlank()) {
        Text(
            text = result.friendlyNote,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    // Portion Adjuster (big easy chips)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Adjust portion size", style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PORTION_OPTIONS.forEach { option ->
                FilterChip(
                    selected = portionMultiplier == option.multiplier,
                    onClick = { onSelectPortion(option.multiplier) },
                    label = { Text(option.label) },
                    modifier = Modifier.testTag("scan_portion_${option.multiplier}"),
                )
            }
        }
    }

    // Meal Type Selector
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Save to meal", style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MealType.entries.forEach { meal ->
                FilterChip(
                    selected = selectedMealType == meal,
                    onClick = { onSelectMealType(meal) },
                    label = { Text(meal.label) },
                )
            }
        }
    }

    // Item-by-item breakdown
    if (result.items.isNotEmpty()) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("What we spotted", style = MaterialTheme.typography.titleSmall)
                result.items.forEachIndexed { idx, item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                            Text(
                                text = item.estimatedPortion,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${item.calories} kcal",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (idx < result.items.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }

    Text(
        text = stringResource(R.string.scan_disclaimer),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Button(
        onClick = onAddMeal,
        enabled = !isSaving,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("scan_add_meal_button"),
    ) {
        if (isSaving) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.dp,
                modifier = Modifier.size(20.dp),
            )
        } else {
            Text("Add to ${selectedMealType.label}", style = MaterialTheme.typography.titleMedium)
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedButton(
            onClick = onEditDetails,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("scan_edit_details_button"),
        ) {
            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Edit numbers")
        }
        TextButton(
            onClick = onScanAgain,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("scan_another_button"),
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Scan again")
        }
    }
}

@Composable
private fun MacroSummaryPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = accent,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun FoodScanResult.toFoodLogEntry(
    dateKey: String,
    mealType: MealType,
    portionMultiplier: Double,
): FoodLogEntry {
    val label = if (portionMultiplier == 1.0) {
        servingLabel
    } else {
        "${PORTION_OPTIONS.firstOrNull { it.multiplier == portionMultiplier }?.label ?: "${portionMultiplier}×"} of $servingLabel"
    }
    return FoodLogEntry(
        dateKey = dateKey,
        mealType = mealType.name,
        name = mealName,
        servingLabel = label.take(60),
        servings = 1.0,
        calories = totalCalories.toLong(),
        proteinG = proteinG,
        carbsG = carbsG,
        fatG = fatG,
    )
}
