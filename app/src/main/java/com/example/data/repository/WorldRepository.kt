package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.ActivityAttempt
import com.example.data.model.ConceptEdge
import com.example.data.model.ConceptNode
import com.example.data.model.ExerciseItem
import com.example.data.model.FlashcardItem
import com.example.data.model.ReviewScheduleItem
import com.example.data.model.StudySection
import com.example.data.model.StudyWorld
import com.example.data.model.UserProfile
import com.example.data.model.WorldArchetype
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import java.util.UUID

class WorldRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        createConfiguredFirestore(context.applicationContext)
    )

    companion object {
        private const val TAG = "WorldRepository"

        private fun createConfiguredFirestore(appContext: Context): FirebaseFirestore {
            val databaseId = appContext.getString(R.string.firestore_database_id)
            val firestore = FirebaseFirestore.getInstance(databaseId)
            try {
                val settings = firestoreSettings {
                    setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                }
                firestore.firestoreSettings = settings
            } catch (e: IllegalStateException) {
                // Settings already applied on existing instance; safe to ignore.
                Log.d(TAG, "Firestore settings already configured.")
            }
            return firestore
        }
    }

    private fun requireSignedInUid(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Accesso con Google richiesto per salvare i progressi.")
        check(uid == expectedUserId) { "Utente cambiato durante l'operazione." }
        return uid
    }

    fun observeProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                logStreamErrorIfAuthenticated(error, OperationType.GET, "users/$userId", userId)
                throw error
            }

    suspend fun ensureProfileExists(userId: String, explorerName: String = "Riccardo"): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireSignedInUid(userId)
            val ref = db.collection("users").document(uid)
            val existing = ref.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "explorerName" to explorerName.take(40).ifBlank { "Riccardo" },
                    "xp" to 0,
                    "level" to 1,
                    "streakDays" to 1,
                    "totalStudyMinutes" to 0,
                    "unlockedBadges" to emptyList<String>(),
                    "checkUpIntervalMinutes" to 10,
                    "highQuality3d" to true,
                    "voiceEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileProgress(
        userId: String,
        newXp: Int,
        newLevel: Int,
        streakDays: Int,
        totalStudyMinutes: Int,
        unlockedBadges: List<String>,
        activeWorldId: String?
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireSignedInUid(userId)
            val updateMap = mutableMapOf<String, Any>(
                "xp" to newXp.coerceIn(0, 10_000_000),
                "level" to newLevel.coerceIn(1, 100),
                "streakDays" to streakDays.coerceIn(0, 3650),
                "totalStudyMinutes" to totalStudyMinutes.coerceIn(0, 1_000_000),
                "unlockedBadges" to unlockedBadges.distinct().take(50),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!activeWorldId.isNullOrBlank()) {
                updateMap["activeWorldId"] = activeWorldId.take(128)
            }
            db.collection("users").document(uid).update(updateMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateParentPreferences(
        userId: String,
        explorerName: String,
        checkUpIntervalMinutes: Int,
        highQuality3d: Boolean,
        voiceEnabled: Boolean,
        activeWorldId: String? = null
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireSignedInUid(userId)
            val updateMap = mutableMapOf<String, Any>(
                "explorerName" to explorerName.trim().take(40).ifBlank { "Riccardo" },
                "checkUpIntervalMinutes" to checkUpIntervalMinutes.coerceIn(0, 120),
                "highQuality3d" to highQuality3d,
                "voiceEnabled" to voiceEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!activeWorldId.isNullOrBlank()) {
                updateMap["activeWorldId"] = activeWorldId.take(128)
            }
            db.collection("users").document(uid).update(updateMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeWorlds(userId: String): Flow<List<StudyWorld>> =
        db.collection("users").document(userId).collection("worlds")
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc -> parseStudyWorld(doc) }
                    .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                logStreamErrorIfAuthenticated(error, OperationType.LIST, "users/$userId/worlds", userId)
                throw error
            }

    private fun sanitizeHex(raw: String, fallback: String): String {
        val trimmed = raw.trim().take(12)
        return if (trimmed.length in 4..12 && trimmed.startsWith("#")) trimmed else fallback
    }

    suspend fun createStudyWorld(userId: String, world: StudyWorld): Result<String> {
        val worldId = "w_" + UUID.randomUUID().toString().replace("-", "").take(16)
        val path = "users/$userId/worlds/$worldId"
        return try {
            val uid = requireSignedInUid(userId)
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "title" to world.title.trim().take(140).ifBlank { "Nuovo Percorso" },
                "subject" to world.subject.trim().take(80).ifBlank { "Studio" },
                "worldArchetype" to world.worldArchetype.name,
                "primaryHex" to sanitizeHex(world.primaryHex, "#2D7DFF"),
                "accentHex" to sanitizeHex(world.accentHex, "#38E8FF"),
                "summary" to world.summary.trim().take(2000).ifBlank { "Percorso di studio interattivo." },
                "sourceType" to if (world.sourceType == "DEMO_SAMPLE") "DEMO_SAMPLE" else "UPLOADED",
                "sourcePageCount" to world.sourcePageCount.coerceIn(0, 100),
                "sections" to world.sections.take(25).map { it.toMap() },
                "conceptNodes" to world.conceptNodes.take(40).map { it.toMap() },
                "conceptEdges" to world.conceptEdges.take(60).map { it.toMap() },
                "exercises" to world.exercises.take(35).map { it.toMap() },
                "flashcards" to world.flashcards.take(40).map { it.toMap() },
                "exploredZones" to world.exploredZones.take(15),
                "studiedSectionIds" to world.studiedSectionIds.take(30),
                "masteryPercent" to world.masteryPercent.coerceIn(0, 100),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!world.illegibleNotes.isNullOrBlank()) {
                payload["illegibleNotes"] = world.illegibleNotes.take(1000)
            }
            Log.d(TAG, "Saving new StudyWorld to Firestore: $path")
            withTimeout(25_000L) {
                db.collection("users").document(uid)
                    .collection("worlds").document(worldId)
                    .set(payload).await()
            }
            Log.d(TAG, "Saved StudyWorld successfully: $path")
            Result.success(worldId)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Firestore write timed out for $path", e)
            Result.failure(IllegalStateException("Salvataggio su Firestore scaduto (25s). Verifica connessione internet e Firebase App Check."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateWorldProgress(
        userId: String,
        worldId: String,
        flashcards: List<FlashcardItem>,
        exploredZones: List<String>,
        studiedSectionIds: List<String>,
        masteryPercent: Int
    ): Result<Unit> {
        val path = "users/$userId/worlds/$worldId"
        return try {
            val uid = requireSignedInUid(userId)
            require(worldId.isNotBlank()) { "World ID vuoto." }
            db.collection("users").document(uid)
                .collection("worlds").document(worldId)
                .update(
                    mapOf(
                        "flashcards" to flashcards.take(40).map { it.toMap() },
                        "exploredZones" to exploredZones.distinct().take(15),
                        "studiedSectionIds" to studiedSectionIds.distinct().take(30),
                        "masteryPercent" to masteryPercent.coerceIn(0, 100),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun enrichStudyWorld(
        userId: String,
        worldId: String,
        mergedWorld: StudyWorld
    ): Result<Unit> {
        val path = "users/$userId/worlds/$worldId"
        return try {
            val uid = requireSignedInUid(userId)
            val updates = mutableMapOf<String, Any>(
                "summary" to mergedWorld.summary.trim().take(2000).ifBlank { "Percorso aggiornato" },
                "sourcePageCount" to mergedWorld.sourcePageCount.coerceIn(0, 100),
                "sections" to mergedWorld.sections.take(25).map { it.toMap() },
                "conceptNodes" to mergedWorld.conceptNodes.take(40).map { it.toMap() },
                "conceptEdges" to mergedWorld.conceptEdges.take(60).map { it.toMap() },
                "exercises" to mergedWorld.exercises.take(35).map { it.toMap() },
                "flashcards" to mergedWorld.flashcards.take(40).map { it.toMap() },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!mergedWorld.illegibleNotes.isNullOrBlank()) {
                updates["illegibleNotes"] = mergedWorld.illegibleNotes.take(1000)
            }
            Log.d(TAG, "Enriching StudyWorld in Firestore: $path")
            withTimeout(25_000L) {
                db.collection("users").document(uid)
                    .collection("worlds").document(worldId)
                    .update(updates).await()
            }
            Result.success(Unit)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Firestore update timed out for $path", e)
            Result.failure(IllegalStateException("Aggiornamento su Firestore scaduto (25s). Verifica connessione internet e Firebase App Check."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStudyWorld(userId: String, worldId: String): Result<Unit> {
        val path = "users/$userId/worlds/$worldId"
        return try {
            val uid = requireSignedInUid(userId)
            db.collection("users").document(uid)
                .collection("worlds").document(worldId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeAttempts(userId: String): Flow<List<ActivityAttempt>> =
        db.collection("users").document(userId).collection("attempts")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ActivityAttempt::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                logStreamErrorIfAuthenticated(error, OperationType.LIST, "users/$userId/attempts", userId)
                throw error
            }

    suspend fun recordAttempt(userId: String, attempt: ActivityAttempt): Result<String> {
        val attemptId = "a_" + UUID.randomUUID().toString().replace("-", "").take(16)
        val path = "users/$userId/attempts/$attemptId"
        return try {
            val uid = requireSignedInUid(userId)
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "worldId" to attempt.worldId.take(128).ifBlank { "general" },
                "worldTitle" to attempt.worldTitle.take(140).ifBlank { "Percorso" },
                "activityType" to attempt.activityType.take(40),
                "questionText" to attempt.questionText.take(1000).ifBlank { "Domanda" },
                "studentAnswer" to attempt.studentAnswer.take(2000),
                "outcome" to attempt.outcome.take(20),
                "gradeTen" to attempt.gradeTen.coerceIn(1, 10),
                "comprehensionScore" to attempt.comprehensionScore.coerceIn(0, 5),
                "correctnessScore" to attempt.correctnessScore.coerceIn(0, 5),
                "completenessScore" to attempt.completenessScore.coerceIn(0, 5),
                "precisionScore" to attempt.precisionScore.coerceIn(0, 5),
                "expressionScore" to attempt.expressionScore.coerceIn(0, 5),
                "feedback" to attempt.feedback.take(2000),
                "modelAnswer" to attempt.modelAnswer.take(2000),
                "xpEarned" to attempt.xpEarned.coerceIn(0, 500),
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (!attempt.weakTopic.isNullOrBlank()) {
                payload["weakTopic"] = attempt.weakTopic.take(200)
            }
            db.collection("users").document(uid)
                .collection("attempts").document(attemptId)
                .set(payload).await()
            Result.success(attemptId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeReviews(userId: String): Flow<List<ReviewScheduleItem>> =
        db.collection("users").document(userId).collection("reviews")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ReviewScheduleItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareBy<ReviewScheduleItem> { it.completed }.thenBy { it.dueDateEpochMs })
            }
            .catch { error ->
                logStreamErrorIfAuthenticated(error, OperationType.LIST, "users/$userId/reviews", userId)
                throw error
            }

    suspend fun createReviewTask(userId: String, review: ReviewScheduleItem): Result<String> {
        val reviewId = "r_" + UUID.randomUUID().toString().replace("-", "").take(16)
        val path = "users/$userId/reviews/$reviewId"
        return try {
            val uid = requireSignedInUid(userId)
            val payload = mapOf(
                "userId" to uid,
                "worldId" to review.worldId.take(128).ifBlank { "general" },
                "worldTitle" to review.worldTitle.take(140).ifBlank { "Percorso" },
                "topicTitle" to review.topicTitle.take(200).ifBlank { "Ripasso" },
                "recommendedActivity" to review.recommendedActivity.take(20),
                "intervalLabel" to review.intervalLabel.take(60).ifBlank { "Oggi" },
                "dueDateEpochMs" to review.dueDateEpochMs.coerceIn(0L, 9_000_000_000_000L),
                "difficultyWeight" to review.difficultyWeight.coerceIn(1, 5),
                "completed" to review.completed,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("reviews").document(reviewId)
                .set(payload).await()
            Result.success(reviewId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleReviewCompleted(userId: String, reviewId: String, completed: Boolean): Result<Unit> {
        val path = "users/$userId/reviews/$reviewId"
        return try {
            val uid = requireSignedInUid(userId)
            db.collection("users").document(uid)
                .collection("reviews").document(reviewId)
                .update(
                    mapOf(
                        "completed" to completed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearAllUserMemory(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireSignedInUid(userId)
            val userDoc = db.collection("users").document(uid)
            for (sub in listOf("worlds", "attempts", "reviews")) {
                val snap = userDoc.collection(sub).get().await()
                for (doc in snap.documents) {
                    doc.reference.delete().await()
                }
            }
            userDoc.update(
                mapOf(
                    "xp" to 0,
                    "level" to 1,
                    "streakDays" to 1,
                    "totalStudyMinutes" to 0,
                    "unlockedBadges" to emptyList<String>(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun parseStudyWorld(doc: DocumentSnapshot): StudyWorld? {
        val data = doc.data ?: return null
        val sectionsRaw = (data["sections"] as? List<*>)?.mapNotNull { it as? Map<String, Any?> } ?: emptyList()
        val nodesRaw = (data["conceptNodes"] as? List<*>)?.mapNotNull { it as? Map<String, Any?> } ?: emptyList()
        val edgesRaw = (data["conceptEdges"] as? List<*>)?.mapNotNull { it as? Map<String, Any?> } ?: emptyList()
        val exercisesRaw = (data["exercises"] as? List<*>)?.mapNotNull { it as? Map<String, Any?> } ?: emptyList()
        val flashcardsRaw = (data["flashcards"] as? List<*>)?.mapNotNull { it as? Map<String, Any?> } ?: emptyList()

        return StudyWorld(
            id = doc.id,
            userId = data["userId"] as? String ?: "",
            title = data["title"] as? String ?: "Mondo di Studio",
            subject = data["subject"] as? String ?: "Studio",
            worldArchetype = WorldArchetype.fromRaw(data["worldArchetype"] as? String),
            primaryHex = data["primaryHex"] as? String ?: "#2D7DFF",
            accentHex = data["accentHex"] as? String ?: "#38E8FF",
            summary = data["summary"] as? String ?: "",
            sourceType = data["sourceType"] as? String ?: "UPLOADED",
            sourcePageCount = (data["sourcePageCount"] as? Number)?.toInt() ?: 1,
            illegibleNotes = data["illegibleNotes"] as? String,
            sections = sectionsRaw.map { StudySection.fromMap(it) },
            conceptNodes = nodesRaw.map { ConceptNode.fromMap(it) },
            conceptEdges = edgesRaw.map { ConceptEdge.fromMap(it) },
            exercises = exercisesRaw.map { ExerciseItem.fromMap(it) },
            flashcards = flashcardsRaw.map { FlashcardItem.fromMap(it) },
            exploredZones = (data["exploredZones"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
            studiedSectionIds = (data["studiedSectionIds"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
            masteryPercent = (data["masteryPercent"] as? Number)?.toInt() ?: 0,
            createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }

    private fun logStreamErrorIfAuthenticated(
        error: Throwable,
        op: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }
}
