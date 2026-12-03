package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlin.math.min
import kotlin.math.roundToInt

enum class KahootRoomStatus(val value: String) {
    LOBBY("LOBBY"),
    QUESTION("QUESTION"),
    REVEAL("REVEAL"),
    FINISHED("FINISHED"),
    ;

    companion object {
        fun fromValue(value: String?): KahootRoomStatus =
            entries.firstOrNull { it.value == value } ?: LOBBY
    }
}

enum class ExamSubjectFilter(
    val id: String,
    val label: String,
    val subject: QuizSubject?,
) {
    ALL("all", "Campuran (Semua Bidang)", null),
    PANCASILA("pancasila", "Pancasila", QuizSubject.PANCASILA),
    UUD_NKRI("uud_nkri", "UUD & NKRI", QuizSubject.UUD_NKRI),
    BHINNEKA_TUNGGAL_IKA("bhinneka_tunggal_ika", "Bhinneka Tunggal Ika", QuizSubject.BHINNEKA_TUNGGAL_IKA),
    ;

    companion object {
        fun fromId(id: String?): ExamSubjectFilter =
            entries.firstOrNull { it.id == id } ?: ALL
    }
}

@Keep
@IgnoreExtraProperties
data class KahootRoom(
    @DocumentId val id: String = "",
    val pin: String = "",
    val hostUserId: String = "",
    val hostName: String = "",
    val gradeId: String = SchoolGrade.KELAS_7.id,
    val subjectId: String = ExamSubjectFilter.ALL.id,
    val questionIds: List<Long> = emptyList(),
    val secondsPerQuestion: Int = 20,
    val status: String = KahootRoomStatus.LOBBY.value,
    val currentQuestionIndex: Int = 0,
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val grade: SchoolGrade
        get() = SchoolGrade.fromId(gradeId)

    val subjectFilter: ExamSubjectFilter
        get() = ExamSubjectFilter.fromId(subjectId)

    val roomStatus: KahootRoomStatus
        get() = KahootRoomStatus.fromValue(status)
}

@Keep
@IgnoreExtraProperties
data class KahootParticipant(
    @DocumentId val id: String = "",
    val userId: String = "",
    val roomPin: String = "",
    val playerName: String = "",
    val score: Long = 0L,
    val correctCount: Int = 0,
    val streak: Int = 0,
    val lastAnsweredIndex: Int = -1,
    val lastAnswerCorrect: Boolean = false,
    val lastPointsEarned: Int = 0,
    @ServerTimestamp val joinedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class KahootPointsBreakdown(
    val basePoints: Int,
    val speedBonus: Int,
    val streakBonus: Int,
    val totalPoints: Int,
)

object KahootScoring {
    const val BASE_POINTS = 600
    const val MAX_SPEED_BONUS = 400
    const val STREAK_STEP_BONUS = 50
    const val MAX_STREAK_BONUS = 250

    fun calculate(
        isCorrect: Boolean,
        remainingMillis: Long,
        totalMillis: Long,
        newStreak: Int,
    ): KahootPointsBreakdown {
        if (!isCorrect) {
            return KahootPointsBreakdown(0, 0, 0, 0)
        }
        val safeTotal = totalMillis.coerceAtLeast(1L)
        val fraction = (remainingMillis.coerceIn(0L, safeTotal).toDouble() / safeTotal.toDouble())
        val speedBonus = (fraction * MAX_SPEED_BONUS).roundToInt().coerceIn(0, MAX_SPEED_BONUS)
        val streakSteps = (newStreak - 1).coerceAtLeast(0)
        val streakBonus = min(streakSteps * STREAK_STEP_BONUS, MAX_STREAK_BONUS)
        val total = BASE_POINTS + speedBonus + streakBonus
        return KahootPointsBreakdown(
            basePoints = BASE_POINTS,
            speedBonus = speedBonus,
            streakBonus = streakBonus,
            totalPoints = total,
        )
    }
}
