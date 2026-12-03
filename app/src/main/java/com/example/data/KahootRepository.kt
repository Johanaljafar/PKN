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
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class KahootRepository(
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

    suspend fun createRoom(
        rawHostName: String,
        grade: SchoolGrade,
        subjectFilter: ExamSubjectFilter,
        questionIds: List<Int>,
        secondsPerQuestion: Int,
        hostAlsoPlays: Boolean,
    ): Result<KahootRoom> {
        val hostName = rawHostName.trim()
        if (hostName.length !in LeaderboardRepository.MIN_NAME_LENGTH..LeaderboardRepository.MAX_NAME_LENGTH) {
            return Result.failure(IllegalArgumentException("Nama minimal 2–24 karakter."))
        }
        val clampedIds = questionIds.take(20).map { it.toLong() }
        if (clampedIds.size < 5) {
            return Result.failure(IllegalArgumentException("Minimal 5 soal untuk membuat ruang ujian."))
        }
        val clampedSeconds = secondsPerQuestion.coerceIn(10, 60)

        var docPath = KAHOOT_ROOMS_COLLECTION
        return try {
            val uid = requireUserId()
            var selectedPin: String? = null
            repeat(5) {
                val candidate = Random.nextInt(100_000, 1_000_000).toString()
                val snap = db.collection(KAHOOT_ROOMS_COLLECTION).document(candidate).get().await()
                if (!snap.exists()) {
                    selectedPin = candidate
                    return@repeat
                }
            }
            val pin = selectedPin ?: Random.nextInt(100_000, 1_000_000).toString()
            val roomRef = db.collection(KAHOOT_ROOMS_COLLECTION).document(pin)
            docPath = roomRef.path

            val payload = mapOf(
                "pin" to pin,
                "hostUserId" to uid,
                "hostName" to hostName,
                "gradeId" to grade.id,
                "subjectId" to subjectFilter.id,
                "questionIds" to clampedIds,
                "secondsPerQuestion" to clampedSeconds,
                "status" to KahootRoomStatus.LOBBY.value,
                "currentQuestionIndex" to 0,
                "visibility" to LeaderboardRepository.VISIBILITY_PUBLIC,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            roomRef.set(payload).await()

            if (hostAlsoPlays) {
                joinParticipantDoc(pin, uid, hostName)
            }

            val createdSnap = roomRef.get().await()
            val room = createdSnap.toObject(
                KahootRoom::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            ) ?: KahootRoom(
                id = pin,
                pin = pin,
                hostUserId = uid,
                hostName = hostName,
                gradeId = grade.id,
                subjectId = subjectFilter.id,
                questionIds = clampedIds,
                secondsPerQuestion = clampedSeconds,
                status = KahootRoomStatus.LOBBY.value,
                currentQuestionIndex = 0,
            )
            Result.success(room)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun joinRoom(rawPin: String, rawPlayerName: String): Result<KahootRoom> {
        val pin = rawPin.trim()
        if (!pin.matches(PIN_REGEX)) {
            return Result.failure(IllegalArgumentException("PIN ruang harus 6 digit angka."))
        }
        val playerName = rawPlayerName.trim()
        if (playerName.length !in LeaderboardRepository.MIN_NAME_LENGTH..LeaderboardRepository.MAX_NAME_LENGTH) {
            return Result.failure(IllegalArgumentException("Nama peserta harus 2–24 karakter."))
        }
        val roomRef = db.collection(KAHOOT_ROOMS_COLLECTION).document(pin)
        return try {
            val uid = requireUserId()
            val roomSnap = roomRef.get().await()
            if (!roomSnap.exists()) {
                return Result.failure(IllegalStateException("Ruang dengan PIN $pin tidak ditemukan."))
            }
            val room = roomSnap.toObject(
                KahootRoom::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            ) ?: return Result.failure(IllegalStateException("Data ruang tidak valid."))

            if (room.roomStatus == KahootRoomStatus.FINISHED) {
                return Result.failure(IllegalStateException("Ujian di ruang $pin sudah selesai."))
            }

            joinParticipantDoc(pin, uid, playerName)
            Result.success(room)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, roomRef.path)
            Result.failure(e)
        }
    }

    private suspend fun joinParticipantDoc(pin: String, uid: String, playerName: String) {
        val partRef = db.collection(KAHOOT_ROOMS_COLLECTION)
            .document(pin)
            .collection(PARTICIPANTS_SUBCOLLECTION)
            .document(uid)
        val snap = partRef.get().await()
        if (!snap.exists()) {
            partRef.set(
                mapOf(
                    "userId" to uid,
                    "roomPin" to pin,
                    "playerName" to playerName,
                    "score" to 0L,
                    "correctCount" to 0,
                    "streak" to 0,
                    "lastAnsweredIndex" to -1,
                    "lastAnswerCorrect" to false,
                    "lastPointsEarned" to 0,
                    "joinedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
        } else {
            partRef.update(
                mapOf(
                    "playerName" to playerName,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
        }
    }

    fun observeRoom(pin: String): Flow<KahootRoom?> = flow {
        val uid = requireUserId()
        val docRef = db.collection(KAHOOT_ROOMS_COLLECTION).document(pin)
        emitAll(
            docRef.snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            KahootRoom::class.java,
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

    fun observeParticipants(pin: String): Flow<List<KahootParticipant>> = flow {
        val uid = requireUserId()
        val colRef = db.collection(KAHOOT_ROOMS_COLLECTION)
            .document(pin)
            .collection(PARTICIPANTS_SUBCOLLECTION)
        emitAll(
            colRef.whereEqualTo("roomPin", pin)
                .limit(200)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        KahootParticipant::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedWith(
                        compareByDescending<KahootParticipant> { it.score }
                            .thenByDescending { it.correctCount }
                            .thenBy { it.joinedAt ?: Timestamp(0, 0) },
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, colRef.path)
                    }
                    throw error
                },
        )
    }

    suspend fun advanceRoom(
        pin: String,
        nextStatus: KahootRoomStatus,
        nextQuestionIndex: Int,
    ): Result<Unit> {
        val docRef = db.collection(KAHOOT_ROOMS_COLLECTION).document(pin)
        return try {
            requireUserId()
            docRef.update(
                mapOf(
                    "status" to nextStatus.value,
                    "currentQuestionIndex" to nextQuestionIndex,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun submitAnswerScore(
        pin: String,
        playerName: String,
        questionIndex: Int,
        isCorrect: Boolean,
        pointsEarned: Int,
        newStreak: Int,
    ): Result<Unit> {
        val partPath = "$KAHOOT_ROOMS_COLLECTION/$pin/$PARTICIPANTS_SUBCOLLECTION"
        return try {
            val uid = requireUserId()
            val partRef = db.collection(KAHOOT_ROOMS_COLLECTION)
                .document(pin)
                .collection(PARTICIPANTS_SUBCOLLECTION)
                .document(uid)
            val snap = partRef.get().await()
            if (!snap.exists()) {
                joinParticipantDoc(pin, uid, playerName)
            }
            val currentSnap = partRef.get().await()
            val prevIndex = (currentSnap.getLong("lastAnsweredIndex") ?: -1L).toInt()
            if (questionIndex <= prevIndex) {
                return Result.success(Unit)
            }
            val prevScore = currentSnap.getLong("score") ?: 0L
            val prevCorrect = (currentSnap.getLong("correctCount") ?: 0L).toInt()

            val nextScore = prevScore + pointsEarned.coerceIn(0, 2000).toLong()
            val nextCorrect = if (isCorrect) prevCorrect + 1 else prevCorrect

            partRef.update(
                mapOf(
                    "playerName" to playerName.trim().take(LeaderboardRepository.MAX_NAME_LENGTH),
                    "score" to nextScore,
                    "correctCount" to nextCorrect,
                    "streak" to newStreak.coerceIn(0, 20),
                    "lastAnsweredIndex" to questionIndex,
                    "lastAnswerCorrect" to isCorrect,
                    "lastPointsEarned" to pointsEarned.coerceIn(0, 2000),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, partPath)
            Result.failure(e)
        }
    }

    companion object {
        const val KAHOOT_ROOMS_COLLECTION = "kahoot_rooms"
        const val PARTICIPANTS_SUBCOLLECTION = "participants"
        private val PIN_REGEX = Regex("^[0-9]{6}$")
    }
}
