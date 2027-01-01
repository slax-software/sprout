package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.ExerciseLogEntry
import com.example.data.model.FoodLogEntry
import com.example.data.model.UnitSystem
import com.example.data.model.UserProfile
import com.example.data.model.WaterLogEntry
import com.example.data.model.WeightLogEntry
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SproutRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUid: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to sync your data.")
        require(uid.isNotBlank()) { "Authenticated user ID is blank." }
        if (expectedUid != null) {
            check(uid == expectedUid) { "Account changed; refusing cross-user operation." }
        }
        return uid
    }

    private fun userDocRef(uid: String) = db.collection("users").document(uid)
    private fun foodLogsCol(uid: String) = userDocRef(uid).collection("foodLogs")
    private fun weightLogsCol(uid: String) = userDocRef(uid).collection("weightLogs")
    private fun waterLogsCol(uid: String) = userDocRef(uid).collection("waterLogs")
    private fun exerciseLogsCol(uid: String) = userDocRef(uid).collection("exerciseLogs")

    // --- Real-time Streams ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid"
        emitAll(
            userDocRef(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleStreamError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeFoodLogs(userId: String): Flow<List<FoodLogEntry>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/foodLogs"
        emitAll(
            foodLogsCol(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FoodLogEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeWeightLogs(userId: String): Flow<List<WeightLogEntry>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/weightLogs"
        emitAll(
            weightLogsCol(uid)
                .orderBy("dateKey", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WeightLogEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeWaterLogs(userId: String): Flow<List<WaterLogEntry>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/waterLogs"
        emitAll(
            waterLogsCol(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WaterLogEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeExerciseLogs(userId: String): Flow<List<ExerciseLogEntry>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/exerciseLogs"
        emitAll(
            exerciseLogsCol(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ExerciseLogEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    private fun handleStreamError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        uid: String,
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }

    // --- Profile Mutations ---

    suspend fun saveUserProfile(
        userId: String,
        profile: UserProfile,
        isExisting: Boolean,
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val safeName = profile.displayName.trim().take(80).ifEmpty { "Sprout Member" }
            require(profile.age in 13L..120L) { "Age must be between 13 and 120." }
            require(profile.heightCm in 90.0..260.0) { "Height must be within 90–260 cm." }
            require(profile.currentWeightKg in 25.0..400.0) { "Weight must be within 25–400 kg." }
            require(profile.targetWeightKg in 25.0..400.0) { "Target weight must be within 25–400 kg." }
            require(profile.calorieTarget in 800L..10000L) { "Calorie target must be 800–10,000 kcal." }
            require(profile.proteinPct + profile.carbsPct + profile.fatPct == 100L) {
                "Macro percentages must add up to 100%."
            }
            val safeWaterGoal = profile.dailyWaterGoalMl.coerceIn(500L, 10000L)

            val baseFields = mutableMapOf<String, Any>(
                "displayName" to safeName,
                "age" to profile.age,
                "sex" to profile.sexEnum.name,
                "heightCm" to profile.heightCm,
                "currentWeightKg" to profile.currentWeightKg,
                "targetWeightKg" to profile.targetWeightKg,
                "activityLevel" to profile.activityEnum.name,
                "goalType" to profile.goalEnum.name,
                "preferredUnit" to profile.unitEnum.name,
                "useCustomTargets" to profile.useCustomTargets,
                "calorieTarget" to profile.calorieTarget,
                "proteinPct" to profile.proteinPct,
                "carbsPct" to profile.carbsPct,
                "fatPct" to profile.fatPct,
                "proteinGoalG" to profile.proteinGoalG.coerceIn(10L, 600L),
                "carbsGoalG" to profile.carbsGoalG.coerceIn(10L, 1200L),
                "fatGoalG" to profile.fatGoalG.coerceIn(10L, 400L),
                "dailyWaterGoalMl" to safeWaterGoal,
                "onboardingCompleted" to true,
                "updatedAt" to FieldValue.serverTimestamp(),
            )

            val docRef = userDocRef(uid)
            if (isExisting) {
                docRef.update(baseFields).await()
            } else {
                baseFields["userId"] = uid
                baseFields["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(baseFields).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isExisting) OperationType.UPDATE else OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateUnitPreference(userId: String, unit: UnitSystem): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            userDocRef(uid).update(
                mapOf(
                    "preferredUnit" to unit.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- Food Log Mutations ---

    suspend fun addFoodLog(userId: String, entry: FoodLogEntry): Result<Unit> {
        var docPath = "users/$userId/foodLogs"
        return try {
            val uid = requireUserId(userId)
            val docRef = foodLogsCol(uid).document()
            docPath = docRef.path
            docRef.set(buildFoodCreatePayload(uid, entry)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun copyFoodLogsToDate(
        userId: String,
        entries: List<FoodLogEntry>,
        targetDateKey: String,
    ): Result<Int> {
        val path = "users/$userId/foodLogs"
        return try {
            val uid = requireUserId(userId)
            require(targetDateKey.matches(DATE_KEY_REGEX)) { "Invalid target date." }
            if (entries.isEmpty()) return Result.success(0)

            val batch = db.batch()
            entries.take(50).forEach { entry ->
                val ref = foodLogsCol(uid).document()
                batch.set(ref, buildFoodCreatePayload(uid, entry.copy(dateKey = targetDateKey)))
            }
            batch.commit().await()
            Result.success(entries.size.coerceAtMost(50))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun buildFoodCreatePayload(uid: String, entry: FoodLogEntry): Map<String, Any> {
        val cleanName = entry.name.trim().take(120)
        val cleanServing = entry.servingLabel.trim().take(60).ifEmpty { "1 serving" }
        require(cleanName.isNotEmpty()) { "Please enter a food name." }
        require(entry.dateKey.matches(DATE_KEY_REGEX)) { "Invalid date." }
        require(entry.servings in 0.05..50.0) { "Servings must be between 0.05 and 50." }
        require(entry.calories in 0L..10000L) { "Calories must be between 0 and 10,000." }

        return mapOf(
            "userId" to uid,
            "dateKey" to entry.dateKey,
            "mealType" to entry.mealEnum.name,
            "name" to cleanName,
            "servingLabel" to cleanServing,
            "servings" to entry.servings,
            "calories" to entry.calories,
            "proteinG" to entry.proteinG.coerceIn(0.0, 500.0),
            "carbsG" to entry.carbsG.coerceIn(0.0, 1000.0),
            "fatG" to entry.fatG.coerceIn(0.0, 500.0),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
    }

    suspend fun updateFoodLog(userId: String, entry: FoodLogEntry): Result<Unit> {
        val docPath = "users/$userId/foodLogs/${entry.id}"
        return try {
            val uid = requireUserId(userId)
            require(entry.id.isNotBlank()) { "Food entry ID is missing." }
            val cleanName = entry.name.trim().take(120)
            val cleanServing = entry.servingLabel.trim().take(60).ifEmpty { "1 serving" }
            require(cleanName.isNotEmpty()) { "Please enter a food name." }
            require(entry.servings in 0.05..50.0) { "Servings must be between 0.05 and 50." }
            require(entry.calories in 0L..10000L) { "Calories must be between 0 and 10,000." }

            val updates = mapOf(
                "dateKey" to entry.dateKey,
                "mealType" to entry.mealEnum.name,
                "name" to cleanName,
                "servingLabel" to cleanServing,
                "servings" to entry.servings,
                "calories" to entry.calories,
                "proteinG" to entry.proteinG.coerceIn(0.0, 500.0),
                "carbsG" to entry.carbsG.coerceIn(0.0, 1000.0),
                "fatG" to entry.fatG.coerceIn(0.0, 500.0),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            foodLogsCol(uid).document(entry.id).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteFoodLog(userId: String, entryId: String): Result<Unit> {
        val docPath = "users/$userId/foodLogs/$entryId"
        return try {
            val uid = requireUserId(userId)
            require(entryId.isNotBlank()) { "Food entry ID is missing." }
            foodLogsCol(uid).document(entryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Weight Log Mutations ---

    suspend fun addWeightLog(
        userId: String,
        dateKey: String,
        weightKg: Double,
        note: String?,
        syncProfileTargets: Map<String, Any>? = null,
    ): Result<Unit> {
        var docPath = "users/$userId/weightLogs"
        return try {
            val uid = requireUserId(userId)
            require(dateKey.matches(DATE_KEY_REGEX)) { "Invalid date." }
            require(weightKg in 25.0..400.0) { "Weight must be within 25–400 kg." }
            val cleanNote = note?.trim()?.take(200)?.takeIf { it.isNotEmpty() }

            val docRef = weightLogsCol(uid).document()
            docPath = docRef.path

            val weightPayload = mutableMapOf<String, Any>(
                "userId" to uid,
                "dateKey" to dateKey,
                "weightKg" to weightKg,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (cleanNote != null) {
                weightPayload["note"] = cleanNote
            }

            val batch = db.batch()
            batch.set(docRef, weightPayload)

            if (syncProfileTargets != null) {
                val profileUpdate = syncProfileTargets.toMutableMap().apply {
                    put("currentWeightKg", weightKg)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.update(userDocRef(uid), profileUpdate)
            } else {
                batch.update(
                    userDocRef(uid),
                    mapOf(
                        "currentWeightKg" to weightKg,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateWeightLog(
        userId: String,
        entryId: String,
        dateKey: String,
        weightKg: Double,
        note: String?,
        syncProfileTargets: Map<String, Any>? = null,
    ): Result<Unit> {
        val docPath = "users/$userId/weightLogs/$entryId"
        return try {
            val uid = requireUserId(userId)
            require(entryId.isNotBlank()) { "Weight entry ID is missing." }
            require(dateKey.matches(DATE_KEY_REGEX)) { "Invalid date." }
            require(weightKg in 25.0..400.0) { "Weight must be within 25–400 kg." }
            val cleanNote = note?.trim()?.take(200)?.takeIf { it.isNotEmpty() }

            val updates = mutableMapOf<String, Any>(
                "dateKey" to dateKey,
                "weightKg" to weightKg,
                "note" to (cleanNote ?: FieldValue.delete()),
                "updatedAt" to FieldValue.serverTimestamp(),
            )

            val batch = db.batch()
            batch.update(weightLogsCol(uid).document(entryId), updates)
            if (syncProfileTargets != null) {
                val profileUpdate = syncProfileTargets.toMutableMap().apply {
                    put("currentWeightKg", weightKg)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.update(userDocRef(uid), profileUpdate)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteWeightLog(userId: String, entryId: String): Result<Unit> {
        val docPath = "users/$userId/weightLogs/$entryId"
        return try {
            val uid = requireUserId(userId)
            require(entryId.isNotBlank()) { "Weight entry ID is missing." }
            weightLogsCol(uid).document(entryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Water Log Mutations ---

    suspend fun addWaterLog(userId: String, dateKey: String, amountMl: Int): Result<Unit> {
        var docPath = "users/$userId/waterLogs"
        return try {
            val uid = requireUserId(userId)
            require(dateKey.matches(DATE_KEY_REGEX)) { "Invalid date." }
            require(amountMl in 1..5000) { "Water amount must be 1–5000 ml." }

            val docRef = waterLogsCol(uid).document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "dateKey" to dateKey,
                    "amountMl" to amountMl.toLong(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteWaterLog(userId: String, entryId: String): Result<Unit> {
        val docPath = "users/$userId/waterLogs/$entryId"
        return try {
            val uid = requireUserId(userId)
            require(entryId.isNotBlank()) { "Water entry ID is missing." }
            waterLogsCol(uid).document(entryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Exercise Log Mutations ---

    suspend fun addExerciseLog(userId: String, entry: ExerciseLogEntry): Result<Unit> {
        var docPath = "users/$userId/exerciseLogs"
        return try {
            val uid = requireUserId(userId)
            val cleanName = entry.name.trim().take(120)
            require(cleanName.isNotEmpty()) { "Please enter an activity name." }
            require(entry.dateKey.matches(DATE_KEY_REGEX)) { "Invalid date." }
            require(entry.durationMinutes in 1L..600L) { "Duration must be 1–600 minutes." }
            require(entry.caloriesBurned in 1L..5000L) { "Calories burned must be 1–5000." }

            val docRef = exerciseLogsCol(uid).document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "dateKey" to entry.dateKey,
                    "name" to cleanName,
                    "category" to entry.categoryEnum.name,
                    "durationMinutes" to entry.durationMinutes,
                    "caloriesBurned" to entry.caloriesBurned,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateExerciseLog(userId: String, entry: ExerciseLogEntry): Result<Unit> {
        val docPath = "users/$userId/exerciseLogs/${entry.id}"
        return try {
            val uid = requireUserId(userId)
            require(entry.id.isNotBlank()) { "Workout entry ID is missing." }
            val cleanName = entry.name.trim().take(120)
            require(cleanName.isNotEmpty()) { "Please enter an activity name." }
            require(entry.durationMinutes in 1L..600L) { "Duration must be 1–600 minutes." }
            require(entry.caloriesBurned in 1L..5000L) { "Calories burned must be 1–5000." }

            exerciseLogsCol(uid).document(entry.id).update(
                mapOf(
                    "dateKey" to entry.dateKey,
                    "name" to cleanName,
                    "category" to entry.categoryEnum.name,
                    "durationMinutes" to entry.durationMinutes,
                    "caloriesBurned" to entry.caloriesBurned,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteExerciseLog(userId: String, entryId: String): Result<Unit> {
        val docPath = "users/$userId/exerciseLogs/$entryId"
        return try {
            val uid = requireUserId(userId)
            require(entryId.isNotBlank()) { "Workout entry ID is missing." }
            exerciseLogsCol(uid).document(entryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private companion object {
        val DATE_KEY_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")
    }
}
