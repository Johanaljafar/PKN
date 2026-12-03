package com.example.data

object PancasilaQuestions {
    val level1MudahBank: List<QuizQuestion>
        get() = QuizBanks.bySubjectAndLevel(QuizSubject.PANCASILA, QuestionLevel.LEVEL_1)

    val level2SedangBank: List<QuizQuestion>
        get() = QuizBanks.bySubjectAndLevel(QuizSubject.PANCASILA, QuestionLevel.LEVEL_2)

    val level3SulitBank: List<QuizQuestion>
        get() = QuizBanks.bySubjectAndLevel(QuizSubject.PANCASILA, QuestionLevel.LEVEL_3)

    val banksByLevel: Map<QuestionLevel, List<QuizQuestion>>
        get() = QuestionLevel.entries.associateWith { byLevel(it) }

    val all: List<QuizQuestion>
        get() = QuizBanks.bySubject(QuizSubject.PANCASILA)

    fun byLevel(level: QuestionLevel): List<QuizQuestion> =
        QuizBanks.bySubjectAndLevel(QuizSubject.PANCASILA, level)
}
