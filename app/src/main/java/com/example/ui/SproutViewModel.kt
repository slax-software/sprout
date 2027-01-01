package com.example.ui

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.NutritionCalculator
import com.example.data.firebase.FoodPhotoAnalyzer
import com.example.data.firebase.FoodScanResult
import com.example.data.firebase.SproutRepository
import com.example.data.firebase.userFriendlyFirestoreMessage
import com.example.data.model.ExerciseLogEntry
import com.example.data.model.FoodLogEntry
import com.example.data.model.MealType
import com.example.data.model.UnitSystem
import com.example.data.model.UserProfile
import com.example.data.model.WaterLogEntry
import com.example.data.model.WeightLogEntry
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface FoodScanUiState {
    data object Idle : FoodScanUiState
    data object Analyzing : FoodScanUiState
    data class Success(val result: FoodScanResult) : FoodScanUiState
    data class Error(val message: String) : FoodScanUiState
}

data class SnackbarEvent(
    val message: String,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null,
)

data class DailyNutritionSummary(
    val dateKey: String,
    val totalCalories: Int,
    val totalBurnedCalories: Int,
    val totalActiveMinutes: Int,
    val totalProteinG: Double,
    val totalCarbsG: Double,
    val totalFatG: Double,
    val waterTotalMl: Int,
    val waterEntries: List<WaterLogEntry>,
    val exercises: List<ExerciseLogEntry>,
    val mealsByType: Map<MealType, List<FoodLogEntry>>,
    val caloriesByMeal: Map<MealType, Int>,
    val yesterdayMeals: List<FoodLogEntry>,
)

data class WeeklyCaloriePoint(
    val dateKey: String,
    val shortDay: String,
    val calories: Int,
    val burnedCalories: Int,
    val netCalories: Int,
)

class SproutViewModel(
    private val repository: SproutRepository,
    val currentUserId: String,
    val initialDisplayName: String = "",
    private val foodPhotoAnalyzer: FoodPhotoAnalyzer = FoodPhotoAnalyzer(),
) : ViewModel() {

    private val _selectedDateKey = MutableStateFlow(NutritionCalculator.todayKey())
    val selectedDateKey: StateFlow<String> = _selectedDateKey.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _foodScanState = MutableStateFlow<FoodScanUiState>(FoodScanUiState.Idle)
    val foodScanState: StateFlow<FoodScanUiState> = _foodScanState.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<SnackbarEvent>(extraBufferCapacity = 6)
    val snackbarEvents: SharedFlow<SnackbarEvent> = _snackbarEvents.asSharedFlow()

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing profile", root)
            emit(UiState.Error(userFriendlyFirestoreMessage(root, "Could not load your profile.")))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val foodLogsState: StateFlow<UiState<List<FoodLogEntry>>> = repository.observeFoodLogs(currentUserId)
        .map<List<FoodLogEntry>, UiState<List<FoodLogEntry>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing food logs", root)
            emit(UiState.Error(userFriendlyFirestoreMessage(root, "Could not load meal logs.")))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val weightLogsState: StateFlow<UiState<List<WeightLogEntry>>> = repository.observeWeightLogs(currentUserId)
        .map<List<WeightLogEntry>, UiState<List<WeightLogEntry>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing weight logs", root)
            emit(UiState.Error(userFriendlyFirestoreMessage(root, "Could not load weight logs.")))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val waterLogsState: StateFlow<UiState<List<WaterLogEntry>>> = repository.observeWaterLogs(currentUserId)
        .map<List<WaterLogEntry>, UiState<List<WaterLogEntry>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing water logs", root)
            emit(UiState.Error(userFriendlyFirestoreMessage(root, "Could not load hydration logs.")))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val exerciseLogsState: StateFlow<UiState<List<ExerciseLogEntry>>> = repository.observeExerciseLogs(currentUserId)
        .map<List<ExerciseLogEntry>, UiState<List<ExerciseLogEntry>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing exercise logs", root)
            emit(UiState.Error(userFriendlyFirestoreMessage(root, "Could not load workout logs.")))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val isCloudSynced: StateFlow<Boolean> = combine(
        profileState,
        foodLogsState,
        waterLogsState,
        exerciseLogsState,
    ) { profile, food, water, exercise ->
        profile is UiState.Success && food is UiState.Success &&
            water is UiState.Success && exercise is UiState.Success
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = false,
    )

    val dailySummary: StateFlow<DailyNutritionSummary> = combine(
        selectedDateKey,
        foodLogsState,
        waterLogsState,
        exerciseLogsState,
    ) { dateKey, foodState, waterState, exerciseState ->
        val allFoods = (foodState as? UiState.Success)?.data.orEmpty()
        val logs = allFoods.filter { it.dateKey == dateKey }
        val yesterdayKey = NutritionCalculator.shiftDateKey(dateKey, -1)
        val yesterdayMeals = allFoods.filter { it.dateKey == yesterdayKey }

        val grouped = MealType.entries.associateWith { type ->
            logs.filter { it.mealEnum == type }
        }
        val mealTotals = grouped.mapValues { (_, entries) ->
            entries.sumOf { it.calories }.toInt()
        }

        val waterEntries = (waterState as? UiState.Success)?.data.orEmpty()
            .filter { it.dateKey == dateKey }
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }

        val exercises = (exerciseState as? UiState.Success)?.data.orEmpty()
            .filter { it.dateKey == dateKey }
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }

        DailyNutritionSummary(
            dateKey = dateKey,
            totalCalories = logs.sumOf { it.calories }.toInt(),
            totalBurnedCalories = exercises.sumOf { it.caloriesBurned }.toInt(),
            totalActiveMinutes = exercises.sumOf { it.durationMinutes }.toInt(),
            totalProteinG = logs.sumOf { it.proteinG },
            totalCarbsG = logs.sumOf { it.carbsG },
            totalFatG = logs.sumOf { it.fatG },
            waterTotalMl = waterEntries.sumOf { it.amountMl }.toInt(),
            waterEntries = waterEntries,
            exercises = exercises,
            mealsByType = grouped,
            caloriesByMeal = mealTotals,
            yesterdayMeals = yesterdayMeals,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = DailyNutritionSummary(
            dateKey = NutritionCalculator.todayKey(),
            totalCalories = 0,
            totalBurnedCalories = 0,
            totalActiveMinutes = 0,
            totalProteinG = 0.0,
            totalCarbsG = 0.0,
            totalFatG = 0.0,
            waterTotalMl = 0,
            waterEntries = emptyList(),
            exercises = emptyList(),
            mealsByType = emptyMap(),
            caloriesByMeal = emptyMap(),
            yesterdayMeals = emptyList(),
        ),
    )

    val weeklyCalories: StateFlow<List<WeeklyCaloriePoint>> = combine(
        selectedDateKey,
        foodLogsState,
        exerciseLogsState,
    ) { anchorDate, logsState, exerciseState ->
        val allLogs = (logsState as? UiState.Success)?.data.orEmpty()
        val allExercises = (exerciseState as? UiState.Success)?.data.orEmpty()
        NutritionCalculator.recentDateKeys(anchorDate, 7).map { key ->
            val foodSum = allLogs.filter { it.dateKey == key }.sumOf { it.calories }.toInt()
            val burnedSum = allExercises.filter { it.dateKey == key }.sumOf { it.caloriesBurned }.toInt()
            WeeklyCaloriePoint(
                dateKey = key,
                shortDay = NutritionCalculator.formatShortDay(key),
                calories = foodSum,
                burnedCalories = burnedSum,
                netCalories = NutritionCalculator.netCalories(foodSum, burnedSum),
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
    )

    private fun unwrapFirestoreError(error: Throwable): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        return firestoreError ?: error
    }

    private fun emitMessage(message: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
        _snackbarEvents.tryEmit(SnackbarEvent(message, actionLabel, onAction))
    }

    fun selectDate(dateKey: String) {
        _selectedDateKey.value = dateKey
    }

    fun shiftDate(deltaDays: Int) {
        _selectedDateKey.value = NutritionCalculator.shiftDateKey(_selectedDateKey.value, deltaDays)
    }

    fun jumpToToday() {
        _selectedDateKey.value = NutritionCalculator.todayKey()
    }

    // --- Profile ---

    fun saveProfile(
        profile: UserProfile,
        isExisting: Boolean,
        successMessage: String = "Profile saved",
        onComplete: (Boolean) -> Unit = {},
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveUserProfile(currentUserId, profile, isExisting)
            _isSaving.value = false
            result.onSuccess {
                emitMessage(successMessage)
                onComplete(true)
            }.onFailure { err ->
                emitMessage(userFriendlyFirestoreMessage(err, "Could not save profile."))
                onComplete(false)
            }
        }
    }

    fun toggleUnit(unit: UnitSystem) {
        viewModelScope.launch {
            val result = repository.updateUnitPreference(currentUserId, unit)
            result.onSuccess {
                emitMessage("Switched to ${unit.label}")
            }.onFailure { err ->
                emitMessage(userFriendlyFirestoreMessage(err, "Could not update unit."))
            }
        }
    }

    // --- AI Meal Photo Scanner ---

    fun analyzeFoodPhoto(bitmap: Bitmap) {
        viewModelScope.launch {
            _foodScanState.value = FoodScanUiState.Analyzing
            try {
                val result = foodPhotoAnalyzer.analyzeMealPhoto(bitmap)
                _foodScanState.value = FoodScanUiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Meal photo analysis timed out", e)
                _foodScanState.value = FoodScanUiState.Error(
                    "That took a little too long. Please check your connection and try again.",
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Meal photo analysis failed", e)
                _foodScanState.value = FoodScanUiState.Error(
                    e.localizedMessage ?: "We couldn't analyze that photo right now. Please try again.",
                )
            }
        }
    }

    fun reportFoodScanError(message: String) {
        _foodScanState.value = FoodScanUiState.Error(message)
    }

    fun resetFoodScan() {
        _foodScanState.value = FoodScanUiState.Idle
    }

    // --- Food ---

    fun saveFoodLog(
        entry: FoodLogEntry,
        isEditing: Boolean,
        onComplete: (Boolean) -> Unit = {},
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = if (isEditing) {
                repository.updateFoodLog(currentUserId, entry)
            } else {
                repository.addFoodLog(currentUserId, entry)
            }
            _isSaving.value = false
            result.onSuccess {
                emitMessage(if (isEditing) "Meal updated" else "Added ${entry.name}")
                onComplete(true)
            }.onFailure { err ->
                emitMessage(userFriendlyFirestoreMessage(err, "Could not save meal."))
                onComplete(false)
            }
        }
    }

    fun copyYesterdayMeals() {
        val toCopy = dailySummary.value.yesterdayMeals
        val targetDate = selectedDateKey.value
        if (toCopy.isEmpty()) {
            emitMessage("No meals logged the day before to copy.")
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.copyFoodLogsToDate(currentUserId, toCopy, targetDate)
            _isSaving.value = false
            result.onSuccess { count ->
                emitMessage("Copied $count meal${if (count == 1) "" else "s"} from previous day")
            }.onFailure { err ->
                emitMessage(userFriendlyFirestoreMessage(err, "Could not copy meals."))
            }
        }
    }

    fun deleteFoodLog(entry: FoodLogEntry) {
        viewModelScope.launch {
            val result = repository.deleteFoodLog(currentUserId, entry.id)
            result.onSuccess {
                emitMessage(
                    message = "Removed ${entry.name}",
                    actionLabel = "Undo",
                    onAction = {
                        viewModelScope.launch {
                            repository.addFoodLog(currentUserId, entry)
                        }
                    },
                )
            }.onFailure { err ->
                emitMessage(userFriendlyFirestoreMessage(err, "Could not remove meal."))
            }
        }
    }

    // --- Water ---

    fun addWater(amountMl: Int) {
        val dateKey = selectedDateKey.value
        viewModelScope.launch {
            val result = repository.addWaterLog(currentUserId, dateKey, amountMl)
            result.onFailure { err ->
                emitMessage(userFriendlyFirestoreMessage(err, "Could not save water entry."))
            }
        }
    }

    fun removeLastWaterEntry() {
        val last = dailySummary.value.waterEntries.firstOrNull() ?: return
        deleteWaterEntry(last)
    }

    fun deleteWaterEntry(entry: WaterLogEntry) {
        viewModelScope.launch {
            val result = repository.deleteWaterLog(currentUserId, entry.id)
            result.onSuccess {
                emitMessage(
                    message = "Removed water entry",
                    actionLabel = "Undo",
                    onAction = {
                        viewModelScope.launch {
                            repository.addWaterLog(currentUserId, entry.dateKey, entry.amountMl.toInt())
                        }
                    },
                )
            }.onFailure { err ->
                emitMessage(userFriendlyFirestoreMessage(err, "Could not remove water entry."))
            }
        }
    }

    // --- Exercise ---

    fun saveExerciseLog(
        entry: ExerciseLogEntry,
        isEditing: Boolean,
        onComplete: (Boolean) -> Unit = {},
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = if (isEditing) {
                repository.updateExerciseLog(currentUserId, entry)
            } else {
                repository.addExerciseLog(currentUserId, entry)
            }
            _isSaving.value = false
            result.onSuccess {
                emitMessage(if (isEditing) "Workout updated" else "Logged ${entry.name}")
                onComplete(true)
            }.onFailure { err ->
                emitMessage(userFriendlyFirestoreMessage(err, "Could not save workout."))
                onComplete(false)
            }
        }
    }

    fun deleteExerciseLog(entry: ExerciseLogEntry) {
        viewModelScope.launch {
            val result = repository.deleteExerciseLog(currentUserId, entry.id)
            result.onSuccess {
                emitMessage(
                    message = "Removed ${entry.name}",
                    actionLabel = "Undo",
                    onAction = {
                        viewModelScope.launch {
                            repository.addExerciseLog(currentUserId, entry)
                        }
                    },
                )
            }.onFailure { err ->
                emitMessage(userFriendlyFirestoreMessage(err, "Could not remove workout."))
            }
        }
    }

    // --- Weight ---

    fun addWeightLog(
        dateKey: String,
        weightKg: Double,
        note: String?,
        currentProfile: UserProfile?,
        onComplete: (Boolean) -> Unit = {},
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val roundedKg = (weightKg * 10.0).roundToInt() / 10.0
            val syncTargets = computeAutoTargetUpdate(currentProfile, roundedKg)

            val result = repository.addWeightLog(
                userId = currentUserId,
                dateKey = dateKey,
                weightKg = roundedKg,
                note = note,
                syncProfileTargets = syncTargets,
            )
            _isSaving.value = false
            result.onSuccess {
                emitMessage("Weight check-in saved")
                onComplete(true)
            }.onFailure { err ->
                emitMessage(userFriendlyFirestoreMessage(err, "Could not save weight check-in."))
                onComplete(false)
            }
        }
    }

    fun editWeightLog(
        entryId: String,
        dateKey: String,
        weightKg: Double,
        note: String?,
        isLatestEntry: Boolean,
        currentProfile: UserProfile?,
        onComplete: (Boolean) -> Unit = {},
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val roundedKg = (weightKg * 10.0).roundToInt() / 10.0
            val syncTargets = if (isLatestEntry) {
                computeAutoTargetUpdate(currentProfile, roundedKg)
                    ?: mapOf("currentWeightKg" to roundedKg)
            } else null

            val result = repository.updateWeightLog(
                userId = currentUserId,
                entryId = entryId,
                dateKey = dateKey,
                weightKg = roundedKg,
                note = note,
                syncProfileTargets = syncTargets,
            )
            _isSaving.value = false
            result.onSuccess {
                emitMessage("Weight entry updated")
                onComplete(true)
            }.onFailure { err ->
                emitMessage(userFriendlyFirestoreMessage(err, "Could not update weight entry."))
                onComplete(false)
            }
        }
    }

    fun deleteWeightLog(entry: WeightLogEntry, currentProfile: UserProfile?) {
        viewModelScope.launch {
            val result = repository.deleteWeightLog(currentUserId, entry.id)
            result.onSuccess {
                emitMessage(
                    message = "Weight entry deleted",
                    actionLabel = "Undo",
                    onAction = {
                        addWeightLog(entry.dateKey, entry.weightKg, entry.note, currentProfile)
                    },
                )
            }.onFailure { err ->
                emitMessage(userFriendlyFirestoreMessage(err, "Could not delete entry."))
            }
        }
    }

    private fun computeAutoTargetUpdate(
        currentProfile: UserProfile?,
        weightKg: Double,
    ): Map<String, Any>? {
        if (currentProfile == null || currentProfile.useCustomTargets) return null
        val recalc = NutritionCalculator.calculateTargets(
            age = currentProfile.age.toInt(),
            sex = currentProfile.sexEnum,
            heightCm = currentProfile.heightCm,
            weightKg = weightKg,
            activityLevel = currentProfile.activityEnum,
            goalType = currentProfile.goalEnum,
            proteinPct = currentProfile.proteinPct.toInt(),
            carbsPct = currentProfile.carbsPct.toInt(),
            fatPct = currentProfile.fatPct.toInt(),
            customCalories = null,
        )
        return mapOf(
            "calorieTarget" to recalc.calorieTarget.toLong(),
            "proteinGoalG" to recalc.proteinGoalG.toLong(),
            "carbsGoalG" to recalc.carbsGoalG.toLong(),
            "fatGoalG" to recalc.fatGoalG.toLong(),
        )
    }

    private companion object {
        const val TAG = "SproutVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
