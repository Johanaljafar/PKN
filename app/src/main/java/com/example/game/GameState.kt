package com.example.game

import com.example.data.CurriculumFase
import com.example.data.QuestionLevel
import com.example.data.QuizQuestion
import com.example.data.QuizSubject
import com.example.data.SchoolGrade

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

enum class QuizLevelMode(
    val shortLabel: String,
    val fullLabel: String,
    val fixedLevel: QuestionLevel?,
) {
    PROGRESSIVE(
        shortLabel = "Bertahap",
        fullLabel = "Bertahap (1→3)",
        fixedLevel = null,
    ),
    LEVEL_1(
        shortLabel = "Level 1",
        fullLabel = "Level 1 · Mudah",
        fixedLevel = QuestionLevel.LEVEL_1,
    ),
    LEVEL_2(
        shortLabel = "Level 2",
        fullLabel = "Level 2 · Sedang",
        fixedLevel = QuestionLevel.LEVEL_2,
    ),
    LEVEL_3(
        shortLabel = "Level 3",
        fullLabel = "Level 3 · Sulit",
        fixedLevel = QuestionLevel.LEVEL_3,
    ),
    ;

    fun resolveQuestionLevel(quizzesCleared: Int): QuestionLevel {
        return fixedLevel ?: when {
            quizzesCleared < 3 -> QuestionLevel.LEVEL_1
            quizzesCleared < 6 -> QuestionLevel.LEVEL_2
            else -> QuestionLevel.LEVEL_3
        }
    }
}

data class ActiveQuizState(
    val question: QuizQuestion,
    val options: List<String>,
    val missionCompleted: Boolean,
    val selectedOption: String? = null,
    val isCorrect: Boolean? = null,
)

data class GameUiState(
    val board: List<List<Int>> = List(BOARD_SIZE) { List(BOARD_SIZE) { 0 } },
    val clearingCells: Set<Int> = emptySet(),
    val trayPieces: List<BlockPiece?> = emptyList(),
    val selectedSlotIndex: Int? = null,
    val score: Int = 0,
    val bestScore: Int = 0,
    val bestScoresBySubject: Map<QuizSubject, Int> = emptyMap(),
    val bestScoresByGrade: Map<SchoolGrade, Int> = emptyMap(),
    val kahootBestByGrade: Map<SchoolGrade, Int> = emptyMap(),
    val playerName: String = "",
    val selectedGrade: SchoolGrade = SchoolGrade.KELAS_7,
    val missionTarget: Int = INITIAL_MISSION_TARGET,
    val missionProgress: Int = 0,
    val quizzesCleared: Int = 0,
    val missionsCompleted: Int = 0,
    val quizSubject: QuizSubject = QuizSubject.PANCASILA,
    val quizLevelMode: QuizLevelMode = QuizLevelMode.PROGRESSIVE,
    val currentQuestionLevel: QuestionLevel = QuestionLevel.LEVEL_1,
    val isInputLocked: Boolean = false,
    val activeQuiz: ActiveQuizState? = null,
    val gameOverReason: GameOverReason? = null,
    val comboBanner: String? = null,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val isSoundMuted: Boolean = false,
) {
    val selectedFase: CurriculumFase
        get() = selectedGrade.fase

    companion object {
        const val BOARD_SIZE = 8
        const val INITIAL_MISSION_TARGET = 3
        const val MAX_MISSION_TARGET = 8
    }
}

sealed interface GameOverReason {
    data object NoSpaceLeft : GameOverReason
    data class WrongQuizAnswer(val correctAnswer: String) : GameOverReason
}
