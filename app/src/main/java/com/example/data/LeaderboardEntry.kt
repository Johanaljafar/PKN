package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val playerName: String = "",
    val bestScore: Long = 0L,
    val quizzesCleared: Long = 0L,
    val missionsCompleted: Long = 0L,
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ClassLeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val gradeNumber: Int = 7,
    val faseId: String = "fase_d",
    val playerName: String = "",
    val bestScore: Long = 0L,
    val pancasilaBestScore: Long = 0L,
    val uudNkriBestScore: Long = 0L,
    val bhinnekaBestScore: Long = 0L,
    val kahootBestScore: Long = 0L,
    val quizzesCleared: Long = 0L,
    val missionsCompleted: Long = 0L,
    val examsCompleted: Long = 0L,
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val grade: SchoolGrade
        get() = SchoolGrade.fromNumber(gradeNumber)

    val fase: CurriculumFase
        get() = CurriculumFase.fromId(faseId)
}
