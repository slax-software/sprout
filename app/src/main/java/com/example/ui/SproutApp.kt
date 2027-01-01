package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.ExerciseLogEntry
import com.example.data.model.FoodLogEntry
import com.example.data.model.MealType
import com.example.data.model.UnitSystem
import com.example.data.model.UserProfile
import com.example.data.model.WeightLogEntry
import com.example.ui.onboarding.OnboardingScreen
import com.example.ui.screens.LogExerciseSheet
import com.example.ui.screens.LogFoodSheet
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.ScanFoodSheet
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.SproutThemeExtras
import java.util.Calendar

enum class SproutTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    TODAY(R.string.nav_today, Icons.Rounded.RestaurantMenu, Icons.Outlined.RestaurantMenu),
    PROGRESS(R.string.nav_progress, Icons.Rounded.BarChart, Icons.Outlined.BarChart),
    PROFILE(R.string.nav_profile, Icons.Rounded.Person, Icons.Outlined.PersonOutline),
}

@Composable
fun SproutApp(
    viewModel: SproutViewModel,
    userEmail: String?,
    onSignOut: () -> Unit,
) {
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val dailySummary by viewModel.dailySummary.collectAsStateWithLifecycle()
    val weightState by viewModel.weightLogsState.collectAsStateWithLifecycle()
    val weeklyCalories by viewModel.weeklyCalories.collectAsStateWithLifecycle()
    val selectedDateKey by viewModel.selectedDateKey.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val isCloudSynced by viewModel.isCloudSynced.collectAsStateWithLifecycle()
    val foodScanState by viewModel.foodScanState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { event ->
            val result = snackbarHostState.showSnackbar(
                message = event.message,
                actionLabel = event.actionLabel,
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                event.onAction?.invoke()
            }
        }
    }

    var currentTab by remember { mutableStateOf(SproutTab.TODAY) }
    var fabExpanded by remember { mutableStateOf(false) }

    var showFoodSheet by remember { mutableStateOf(false) }
    var sheetMealType by remember { mutableStateOf(suggestedMealForCurrentHour()) }
    var editingFood by remember { mutableStateOf<FoodLogEntry?>(null) }
    var prefillFromScan by remember { mutableStateOf(false) }

    var showScanSheet by remember { mutableStateOf(false) }
    var scanMealType by remember { mutableStateOf(suggestedMealForCurrentHour()) }

    var showExerciseSheet by remember { mutableStateOf(false) }
    var editingExercise by remember { mutableStateOf<ExerciseLogEntry?>(null) }

    when (val state = profileState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Syncing your Sprout plan…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(28.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Could not connect to cloud sync",
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Button(onClick = onSignOut) {
                        Text(stringResource(R.string.sign_out))
                    }
                }
            }
        }

        is UiState.Success -> {
            val profile = state.data
            if (profile == null || !profile.onboardingCompleted) {
                OnboardingScreen(
                    initialDisplayName = viewModel.initialDisplayName,
                    isSaving = isSaving,
                    onSaveProfile = { newProfile ->
                        viewModel.saveProfile(
                            profile = newProfile,
                            isExisting = profile != null,
                            successMessage = "Welcome to Sprout!",
                        )
                    },
                )
            } else {
                val weightLogs = (weightState as? UiState.Success)?.data.orEmpty()
                val quickGlassMl = if (profile.unitEnum == UnitSystem.IMPERIAL) 237 else 250
                val quickGlassLabel = if (profile.unitEnum == UnitSystem.IMPERIAL) "+8 oz Water" else "+250 ml Water"

                val openAddFood: (MealType) -> Unit = { mealType ->
                    fabExpanded = false
                    editingFood = null
                    prefillFromScan = false
                    sheetMealType = mealType
                    showFoodSheet = true
                }
                val openEditFood: (FoodLogEntry) -> Unit = { entry ->
                    fabExpanded = false
                    editingFood = entry
                    prefillFromScan = false
                    sheetMealType = entry.mealEnum
                    showFoodSheet = true
                }
                val openScanMeal: (MealType) -> Unit = { mealType ->
                    fabExpanded = false
                    showFoodSheet = false
                    scanMealType = mealType
                    viewModel.resetFoodScan()
                    showScanSheet = true
                }
                val openAddExercise: () -> Unit = {
                    fabExpanded = false
                    editingExercise = null
                    showExerciseSheet = true
                }
                val openEditExercise: (ExerciseLogEntry) -> Unit = { entry ->
                    fabExpanded = false
                    editingExercise = entry
                    showExerciseSheet = true
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useNavRail = maxWidth >= 600.dp

                    if (useNavRail) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .windowInsetsPadding(WindowInsets.safeDrawing),
                        ) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxHeight(),
                            ) {
                                Spacer(Modifier.height(12.dp))
                                SproutTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = {
                                            fabExpanded = false
                                            currentTab = tab
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes),
                                            )
                                        },
                                        label = { Text(stringResource(tab.labelRes)) },
                                        modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                                    )
                                }
                            }

                            Scaffold(
                                containerColor = MaterialTheme.colorScheme.background,
                                snackbarHost = { SnackbarHost(snackbarHostState) },
                                floatingActionButton = {
                                    if (currentTab == SproutTab.TODAY) {
                                        QuickAddFabMenu(
                                            expanded = fabExpanded,
                                            waterLabel = quickGlassLabel,
                                            onToggle = { fabExpanded = !fabExpanded },
                                            onScanMeal = { openScanMeal(suggestedMealForCurrentHour()) },
                                            onLogFood = { openAddFood(suggestedMealForCurrentHour()) },
                                            onLogWorkout = openAddExercise,
                                            onAddWater = {
                                                fabExpanded = false
                                                viewModel.addWater(quickGlassMl)
                                            },
                                        )
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            ) { innerPadding ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(innerPadding),
                                    contentAlignment = Alignment.TopCenter,
                                ) {
                                    TabContent(
                                        currentTab = currentTab,
                                        profile = profile,
                                        userEmail = userEmail,
                                        dailySummary = dailySummary,
                                        isCloudSynced = isCloudSynced,
                                        weightLogs = weightLogs,
                                        weeklyCalories = weeklyCalories,
                                        selectedDateKey = selectedDateKey,
                                        isSaving = isSaving,
                                        viewModel = viewModel,
                                        onOpenAddFood = openAddFood,
                                        onOpenEditFood = openEditFood,
                                        onOpenScanMeal = { openScanMeal(suggestedMealForCurrentHour()) },
                                        onOpenAddExercise = openAddExercise,
                                        onOpenEditExercise = openEditExercise,
                                        onSignOut = onSignOut,
                                        modifier = Modifier.widthIn(max = 640.dp),
                                    )
                                }
                            }
                        }
                    } else {
                        Scaffold(
                            containerColor = MaterialTheme.colorScheme.background,
                            contentWindowInsets = WindowInsets.safeDrawing,
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            bottomBar = {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    windowInsets = WindowInsets.navigationBars,
                                ) {
                                    SproutTab.entries.forEach { tab ->
                                        val selected = currentTab == tab
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = {
                                                fabExpanded = false
                                                currentTab = tab
                                            },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = stringResource(tab.labelRes),
                                                )
                                            },
                                            label = { Text(stringResource(tab.labelRes)) },
                                            modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                                        )
                                    }
                                }
                            },
                            floatingActionButton = {
                                if (currentTab == SproutTab.TODAY) {
                                    QuickAddFabMenu(
                                        expanded = fabExpanded,
                                        waterLabel = quickGlassLabel,
                                        onToggle = { fabExpanded = !fabExpanded },
                                        onScanMeal = { openScanMeal(suggestedMealForCurrentHour()) },
                                        onLogFood = { openAddFood(suggestedMealForCurrentHour()) },
                                        onLogWorkout = openAddExercise,
                                        onAddWater = {
                                            fabExpanded = false
                                            viewModel.addWater(quickGlassMl)
                                        },
                                    )
                                }
                            },
                        ) { innerPadding ->
                            TabContent(
                                currentTab = currentTab,
                                profile = profile,
                                userEmail = userEmail,
                                dailySummary = dailySummary,
                                isCloudSynced = isCloudSynced,
                                weightLogs = weightLogs,
                                weeklyCalories = weeklyCalories,
                                selectedDateKey = selectedDateKey,
                                isSaving = isSaving,
                                viewModel = viewModel,
                                onOpenAddFood = openAddFood,
                                onOpenEditFood = openEditFood,
                                onOpenScanMeal = { openScanMeal(suggestedMealForCurrentHour()) },
                                onOpenAddExercise = openAddExercise,
                                onOpenEditExercise = openEditExercise,
                                onSignOut = onSignOut,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding),
                            )
                        }
                    }
                }

                if (showFoodSheet) {
                    LogFoodSheet(
                        dateKey = selectedDateKey,
                        initialMealType = sheetMealType,
                        editingEntry = editingFood,
                        prefillFromScan = prefillFromScan,
                        isSaving = isSaving,
                        onDismiss = {
                            showFoodSheet = false
                            editingFood = null
                            prefillFromScan = false
                        },
                        onScanPhoto = { chosenMeal ->
                            openScanMeal(chosenMeal)
                        },
                        onSave = { entry, isEditing ->
                            viewModel.saveFoodLog(entry, isEditing) { success ->
                                if (success) {
                                    showFoodSheet = false
                                    editingFood = null
                                    prefillFromScan = false
                                }
                            }
                        },
                    )
                }

                if (showScanSheet) {
                    ScanFoodSheet(
                        dateKey = selectedDateKey,
                        initialMealType = scanMealType,
                        scanState = foodScanState,
                        isSaving = isSaving,
                        onAnalyzeBitmap = viewModel::analyzeFoodPhoto,
                        onDecodeError = viewModel::reportFoodScanError,
                        onResetScan = viewModel::resetFoodScan,
                        onDismiss = {
                            showScanSheet = false
                            viewModel.resetFoodScan()
                        },
                        onAddFood = { scannedEntry ->
                            viewModel.saveFoodLog(scannedEntry, isEditing = false) { success ->
                                if (success) {
                                    showScanSheet = false
                                    viewModel.resetFoodScan()
                                }
                            }
                        },
                        onCustomizeInEditor = { scannedEntry ->
                            showScanSheet = false
                            viewModel.resetFoodScan()
                            editingFood = scannedEntry
                            prefillFromScan = true
                            sheetMealType = scannedEntry.mealEnum
                            showFoodSheet = true
                        },
                    )
                }

                if (showExerciseSheet) {
                    LogExerciseSheet(
                        dateKey = selectedDateKey,
                        userWeightKg = profile.currentWeightKg,
                        editingEntry = editingExercise,
                        isSaving = isSaving,
                        onDismiss = {
                            showExerciseSheet = false
                            editingExercise = null
                        },
                        onSave = { entry, isEditing ->
                            viewModel.saveExerciseLog(entry, isEditing) { success ->
                                if (success) {
                                    showExerciseSheet = false
                                    editingExercise = null
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickAddFabMenu(
    expanded: Boolean,
    waterLabel: String,
    onToggle: () -> Unit,
    onScanMeal: () -> Unit,
    onLogFood: () -> Unit,
    onLogWorkout: () -> Unit,
    onAddWater: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + scaleIn(initialScale = 0.85f),
            exit = fadeOut() + scaleOut(targetScale = 0.85f),
        ) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                QuickAddOption(
                    label = waterLabel,
                    icon = Icons.Outlined.WaterDrop,
                    containerColor = SproutThemeExtras.colors.waterContainer,
                    contentColor = SproutThemeExtras.colors.water,
                    testTag = "fab_quick_water",
                    onClick = onAddWater,
                )
                QuickAddOption(
                    label = "Log Workout",
                    icon = Icons.AutoMirrored.Outlined.DirectionsRun,
                    containerColor = SproutThemeExtras.colors.exerciseContainer,
                    contentColor = SproutThemeExtras.colors.exercise,
                    testTag = "fab_quick_workout",
                    onClick = onLogWorkout,
                )
                QuickAddOption(
                    label = stringResource(R.string.action_log_food),
                    icon = Icons.Outlined.RestaurantMenu,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary,
                    testTag = "fab_log_food",
                    onClick = onLogFood,
                )
                QuickAddOption(
                    label = stringResource(R.string.action_scan_meal),
                    icon = Icons.Outlined.PhotoCamera,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    testTag = "fab_quick_scan_meal",
                    onClick = onScanMeal,
                )
            }
        }

        FloatingActionButton(
            onClick = onToggle,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.testTag("fab_quick_add_toggle"),
        ) {
            Icon(
                imageVector = if (expanded) Icons.Rounded.Close else Icons.Rounded.Add,
                contentDescription = if (expanded) "Close quick add menu" else "Quick add",
            )
        }
    }
}

@Composable
private fun QuickAddOption(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            shadowElevation = 2.dp,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
        SmallFloatingActionButton(
            onClick = onClick,
            containerColor = containerColor,
            contentColor = contentColor,
            modifier = Modifier
                .size(48.dp)
                .testTag(testTag),
        ) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun TabContent(
    currentTab: SproutTab,
    profile: UserProfile,
    userEmail: String?,
    dailySummary: DailyNutritionSummary,
    isCloudSynced: Boolean,
    weightLogs: List<WeightLogEntry>,
    weeklyCalories: List<WeeklyCaloriePoint>,
    selectedDateKey: String,
    isSaving: Boolean,
    viewModel: SproutViewModel,
    onOpenAddFood: (MealType) -> Unit,
    onOpenEditFood: (FoodLogEntry) -> Unit,
    onOpenScanMeal: () -> Unit,
    onOpenAddExercise: () -> Unit,
    onOpenEditExercise: (ExerciseLogEntry) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (currentTab) {
        SproutTab.TODAY -> TodayScreen(
            profile = profile,
            summary = dailySummary,
            isCloudSynced = isCloudSynced,
            onShiftDate = viewModel::shiftDate,
            onJumpToToday = viewModel::jumpToToday,
            onAddFood = onOpenAddFood,
            onEditFood = onOpenEditFood,
            onDeleteFood = viewModel::deleteFoodLog,
            onScanMeal = onOpenScanMeal,
            onCopyYesterday = viewModel::copyYesterdayMeals,
            onAddWater = viewModel::addWater,
            onRemoveLastWater = viewModel::removeLastWaterEntry,
            onAddExercise = onOpenAddExercise,
            onEditExercise = onOpenEditExercise,
            onDeleteExercise = viewModel::deleteExerciseLog,
            modifier = modifier,
        )

        SproutTab.PROGRESS -> ProgressScreen(
            profile = profile,
            weightLogs = weightLogs,
            weeklyCalories = weeklyCalories,
            selectedDateKey = selectedDateKey,
            isSaving = isSaving,
            onAddWeight = { dateKey, weightKg, note ->
                viewModel.addWeightLog(dateKey, weightKg, note, profile)
            },
            onEditWeight = { entryId, dateKey, weightKg, note, isLatest ->
                viewModel.editWeightLog(entryId, dateKey, weightKg, note, isLatest, profile)
            },
            onDeleteWeight = { entry ->
                viewModel.deleteWeightLog(entry, profile)
            },
            modifier = modifier,
        )

        SproutTab.PROFILE -> ProfileScreen(
            profile = profile,
            userEmail = userEmail,
            isSaving = isSaving,
            onToggleUnit = viewModel::toggleUnit,
            onSaveProfile = { updated ->
                viewModel.saveProfile(
                    profile = updated,
                    isExisting = true,
                    successMessage = "Goals & profile updated",
                )
            },
            onSignOut = onSignOut,
            modifier = modifier,
        )
    }
}

private fun suggestedMealForCurrentHour(): MealType {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when (hour) {
        in 4..10 -> MealType.BREAKFAST
        in 11..15 -> MealType.LUNCH
        in 16..20 -> MealType.DINNER
        else -> MealType.SNACK
    }
}
