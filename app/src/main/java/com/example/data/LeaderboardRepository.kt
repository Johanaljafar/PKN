package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class LeaderboardRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")
    }

    // ============================================================
    // Per-Class Leaderboards (/class_leaderboards/{gradeId}/entries/{userId})
    // ============================================================
    fun observeClassLeaderboard(grade: SchoolGrade): Flow<List<ClassLeaderboardEntry>> = flow {
        val uid = requireUserId()
        val collectionPath = "$CLASS_LEADERBOARDS_COLLECTION/${grade.id}/$ENTRIES_SUBCOLLECTION"
        emitAll(
            db.collection(CLASS_LEADERBOARDS_COLLECTION)
                .document(grade.id)
                .collection(ENTRIES_SUBCOLLECTION)
                .whereEqualTo("visibility", VISIBILITY_PUBLIC)
                .limit(200)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ClassLeaderboardEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedWith(
                        compareByDescending<ClassLeaderboardEntry> { it.bestScore }
                            .thenByDescending { it.kahootBestScore }
                            .thenByDescending { it.quizzesCleared }
                            .thenByDescending { it.updatedAt ?: Timestamp(0, 0) },
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, collectionPath)
                    }
                    throw error
                },
        )
    }

    fun observeClassPlayerEntry(userId: String, grade: SchoolGrade): Flow<ClassLeaderboardEntry?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Sesi pengguna berubah." }
        val docRef = db.collection(CLASS_LEADERBOARDS_COLLECTION)
            .document(grade.id)
            .collection(ENTRIES_SUBCOLLECTION)
            .document(uid)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            ClassLeaderboardEntry::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    throw error
                },
        )
    }

    suspend fun saveClassPlayerName(rawName: String, grade: SchoolGrade): Result<Unit> {
        val trimmed = rawName.trim()
        if (trimmed.length !in MIN_NAME_LENGTH..MAX_NAME_LENGTH) {
            return Result.failure(
                IllegalArgumentException("Nama pemain harus $MIN_NAME_LENGTH–$MAX_NAME_LENGTH karakter."),
            )
        }
        var docPath = "$CLASS_LEADERBOARDS_COLLECTION/${grade.id}/$ENTRIES_SUBCOLLECTION"
        return try {
            val uid = requireUserId()
            val docRef = db.collection(CLASS_LEADERBOARDS_COLLECTION)
                .document(grade.id)
                .collection(ENTRIES_SUBCOLLECTION)
                .document(uid)
            docPath = docRef.path
            val snapshot = try {
                docRef.get().await()
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.UNAVAILABLE ||
                    e.code == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED
                ) {
                    runCatching { docRef.get(Source.CACHE).await() }.getOrNull()
                } else {
                    throw e
                }
            }
            if (snapshot == null || !snapshot.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "gradeNumber" to grade.number,
                    "faseId" to grade.fase.id,
                    "playerName" to trimmed,
                    "bestScore" to 0L,
                    "pancasilaBestScore" to 0L,
                    "uudNkriBestScore" to 0L,
                    "bhinnekaBestScore" to 0L,
                    "kahootBestScore" to 0L,
                    "quizzesCleared" to 0L,
                    "missionsCompleted" to 0L,
                    "examsCompleted" to 0L,
                    "visibility" to VISIBILITY_PUBLIC,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "playerName" to trimmed,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncClassPuzzleProgress(
        grade: SchoolGrade,
        subject: QuizSubject,
        rawName: String,
        score: Int,
        quizzesCleared: Int,
        missionsCompleted: Int,
    ): Result<Unit> {
        val trimmed = rawName.trim()
        if (trimmed.length !in MIN_NAME_LENGTH..MAX_NAME_LENGTH) {
            return Result.failure(
                IllegalArgumentException("Nama pemain harus $MIN_NAME_LENGTH–$MAX_NAME_LENGTH karakter."),
            )
        }
        val clampedScore = score.coerceIn(0, 10_000_000).toLong()
        val clampedQuizzes = quizzesCleared.coerceIn(0, 100_000).toLong()
        val clampedMissions = missionsCompleted.coerceIn(0, 100_000).toLong()

        var docPath = "$CLASS_LEADERBOARDS_COLLECTION/${grade.id}/$ENTRIES_SUBCOLLECTION"
        return try {
            val uid = requireUserId()
            val docRef = db.collection(CLASS_LEADERBOARDS_COLLECTION)
                .document(grade.id)
                .collection(ENTRIES_SUBCOLLECTION)
                .document(uid)
            docPath = docRef.path
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "gradeNumber" to grade.number,
                    "faseId" to grade.fase.id,
                    "playerName" to trimmed,
                    "bestScore" to clampedScore,
                    "pancasilaBestScore" to if (subject == QuizSubject.PANCASILA) clampedScore else 0L,
                    "uudNkriBestScore" to if (subject == QuizSubject.UUD_NKRI) clampedScore else 0L,
                    "bhinnekaBestScore" to if (subject == QuizSubject.BHINNEKA_TUNGGAL_IKA) clampedScore else 0L,
                    "kahootBestScore" to 0L,
                    "quizzesCleared" to clampedQuizzes,
                    "missionsCompleted" to clampedMissions,
                    "examsCompleted" to 0L,
                    "visibility" to VISIBILITY_PUBLIC,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            } else {
                val existingBest = snapshot.getLong("bestScore") ?: 0L
                val existingPancasila = snapshot.getLong("pancasilaBestScore") ?: 0L
                val existingUud = snapshot.getLong("uudNkriBestScore") ?: 0L
                val existingBhinneka = snapshot.getLong("bhinnekaBestScore") ?: 0L
                val existingQuizzes = snapshot.getLong("quizzesCleared") ?: 0L
                val existingMissions = snapshot.getLong("missionsCompleted") ?: 0L
                val existingName = snapshot.getString("playerName") ?: ""

                val nextPancasila = if (subject == QuizSubject.PANCASILA) {
                    maxOf(existingPancasila, clampedScore)
                } else {
                    existingPancasila
                }
                val nextUud = if (subject == QuizSubject.UUD_NKRI) {
                    maxOf(existingUud, clampedScore)
                } else {
                    existingUud
                }
                val nextBhinneka = if (subject == QuizSubject.BHINNEKA_TUNGGAL_IKA) {
                    maxOf(existingBhinneka, clampedScore)
                } else {
                    existingBhinneka
                }
                val nextBest = maxOf(existingBest, clampedScore)
                val nextQuizzes = maxOf(existingQuizzes, clampedQuizzes)
                val nextMissions = maxOf(existingMissions, clampedMissions)

                if (nextBest > existingBest ||
                    nextPancasila > existingPancasila ||
                    nextUud > existingUud ||
                    nextBhinneka > existingBhinneka ||
                    nextQuizzes > existingQuizzes ||
                    nextMissions > existingMissions ||
                    trimmed != existingName
                ) {
                    docRef.update(
                        mapOf(
                            "playerName" to trimmed,
                            "bestScore" to nextBest,
                            "pancasilaBestScore" to nextPancasila,
                            "uudNkriBestScore" to nextUud,
                            "bhinnekaBestScore" to nextBhinneka,
                            "quizzesCleared" to nextQuizzes,
                            "missionsCompleted" to nextMissions,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncClassKahootResult(
        grade: SchoolGrade,
        rawName: String,
        kahootScore: Int,
        correctAnswers: Int,
    ): Result<Unit> {
        val trimmed = rawName.trim()
        if (trimmed.length !in MIN_NAME_LENGTH..MAX_NAME_LENGTH) {
            return Result.failure(
                IllegalArgumentException("Nama pemain harus $MIN_NAME_LENGTH–$MAX_NAME_LENGTH karakter."),
            )
        }
        val clampedKahoot = kahootScore.coerceIn(0, 10_000_000).toLong()
        val clampedCorrect = correctAnswers.coerceIn(0, 100).toLong()

        var docPath = "$CLASS_LEADERBOARDS_COLLECTION/${grade.id}/$ENTRIES_SUBCOLLECTION"
        return try {
            val uid = requireUserId()
            val docRef = db.collection(CLASS_LEADERBOARDS_COLLECTION)
                .document(grade.id)
                .collection(ENTRIES_SUBCOLLECTION)
                .document(uid)
            docPath = docRef.path
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "gradeNumber" to grade.number,
                    "faseId" to grade.fase.id,
                    "playerName" to trimmed,
                    "bestScore" to clampedKahoot,
                    "pancasilaBestScore" to 0L,
                    "uudNkriBestScore" to 0L,
                    "bhinnekaBestScore" to 0L,
                    "kahootBestScore" to clampedKahoot,
                    "quizzesCleared" to clampedCorrect,
                    "missionsCompleted" to 0L,
                    "examsCompleted" to 1L,
                    "visibility" to VISIBILITY_PUBLIC,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            } else {
                val existingBest = snapshot.getLong("bestScore") ?: 0L
                val existingKahoot = snapshot.getLong("kahootBestScore") ?: 0L
                val existingQuizzes = snapshot.getLong("quizzesCleared") ?: 0L
                val existingExams = snapshot.getLong("examsCompleted") ?: 0L

                val nextBest = maxOf(existingBest, clampedKahoot)
                val nextKahoot = maxOf(existingKahoot, clampedKahoot)
                val nextQuizzes = (existingQuizzes + clampedCorrect).coerceAtMost(100_000L)
                val nextExams = (existingExams + 1L).coerceAtMost(100_000L)

                docRef.update(
                    mapOf(
                        "playerName" to trimmed,
                        "bestScore" to nextBest,
                        "kahootBestScore" to nextKahoot,
                        "quizzesCleared" to nextQuizzes,
                        "examsCompleted" to nextExams,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // ============================================================
    // Legacy Subject-level Leaderboards (/leaderboard, /leaderboard_tajwid)
    // ============================================================
    fun observeLeaderboard(subject: QuizSubject): Flow<List<LeaderboardEntry>> = flow {
        val uid = requireUserId()
        val collectionName = subject.firestoreCollection
        emitAll(
            db.collection(collectionName)
                .whereEqualTo("visibility", VISIBILITY_PUBLIC)
                .limit(200)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LeaderboardEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedWith(
                        compareByDescending<LeaderboardEntry> { it.bestScore }
                            .thenByDescending { it.quizzesCleared }
                            .thenByDescending { it.updatedAt ?: Timestamp(0, 0) },
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, collectionName)
                    }
                    throw error
                },
        )
    }

    fun observePlayerEntry(userId: String, subject: QuizSubject): Flow<LeaderboardEntry?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Sesi pengguna berubah." }
        val docRef = db.collection(subject.firestoreCollection).document(uid)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            LeaderboardEntry::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    throw error
                },
        )
    }

    suspend fun savePlayerName(rawName: String, subject: QuizSubject): Result<Unit> {
        val trimmed = rawName.trim()
        if (trimmed.length !in MIN_NAME_LENGTH..MAX_NAME_LENGTH) {
            return Result.failure(
                IllegalArgumentException("Nama pemain harus $MIN_NAME_LENGTH–$MAX_NAME_LENGTH karakter."),
            )
        }
        val collectionName = subject.firestoreCollection
        var docPath = collectionName
        return try {
            val uid = requireUserId()
            val docRef = db.collection(collectionName).document(uid)
            docPath = docRef.path
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "playerName" to trimmed,
                    "bestScore" to 0L,
                    "quizzesCleared" to 0L,
                    "missionsCompleted" to 0L,
                    "visibility" to VISIBILITY_PUBLIC,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "playerName" to trimmed,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncProgress(
        subject: QuizSubject,
        rawName: String,
        score: Int,
        quizzesCleared: Int,
        missionsCompleted: Int,
    ): Result<Unit> {
        val trimmed = rawName.trim()
        if (trimmed.length !in MIN_NAME_LENGTH..MAX_NAME_LENGTH) {
            return Result.failure(
                IllegalArgumentException("Nama pemain harus $MIN_NAME_LENGTH–$MAX_NAME_LENGTH karakter."),
            )
        }
        val clampedScore = score.coerceIn(0, 10_000_000).toLong()
        val clampedQuizzes = quizzesCleared.coerceIn(0, 100_000).toLong()
        val clampedMissions = missionsCompleted.coerceIn(0, 100_000).toLong()

        val collectionName = subject.firestoreCollection
        var docPath = collectionName
        return try {
            val uid = requireUserId()
            val docRef = db.collection(collectionName).document(uid)
            docPath = docRef.path
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "playerName" to trimmed,
                    "bestScore" to clampedScore,
                    "quizzesCleared" to clampedQuizzes,
                    "missionsCompleted" to clampedMissions,
                    "visibility" to VISIBILITY_PUBLIC,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            } else {
                val existingBest = snapshot.getLong("bestScore") ?: 0L
                val existingQuizzes = snapshot.getLong("quizzesCleared") ?: 0L
                val existingMissions = snapshot.getLong("missionsCompleted") ?: 0L
                val existingName = snapshot.getString("playerName") ?: ""

                val nextBest = maxOf(existingBest, clampedScore)
                val nextQuizzes = maxOf(existingQuizzes, clampedQuizzes)
                val nextMissions = maxOf(existingMissions, clampedMissions)

                if (nextBest > existingBest ||
                    nextQuizzes > existingQuizzes ||
                    nextMissions > existingMissions ||
                    trimmed != existingName
                ) {
                    docRef.update(
                        mapOf(
                            "playerName" to trimmed,
                            "bestScore" to nextBest,
                            "quizzesCleared" to nextQuizzes,
                            "missionsCompleted" to nextMissions,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    companion object {
        const val CLASS_LEADERBOARDS_COLLECTION = "class_leaderboards"
        const val ENTRIES_SUBCOLLECTION = "entries"
        const val VISIBILITY_PUBLIC = "public"
        const val MIN_NAME_LENGTH = 2
        const val MAX_NAME_LENGTH = 24
    }
}
