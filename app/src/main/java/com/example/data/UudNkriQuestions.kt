package com.example.data

object UudNkriQuestions {
    val level1MudahBank: List<QuizQuestion>
        get() = QuizBanks.bySubjectAndLevel(QuizSubject.UUD_NKRI, QuestionLevel.LEVEL_1)

    val level2SedangBank: List<QuizQuestion>
        get() = QuizBanks.bySubjectAndLevel(QuizSubject.UUD_NKRI, QuestionLevel.LEVEL_2)

    val level3SulitBank: List<QuizQuestion>
        get() = QuizBanks.bySubjectAndLevel(QuizSubject.UUD_NKRI, QuestionLevel.LEVEL_3)

    val banksByLevel: Map<QuestionLevel, List<QuizQuestion>>
        get() = QuestionLevel.entries.associateWith { byLevel(it) }

    val all: List<QuizQuestion>
        get() = QuizBanks.bySubject(QuizSubject.UUD_NKRI)

    fun byLevel(level: QuestionLevel): List<QuizQuestion> =
        QuizBanks.bySubjectAndLevel(QuizSubject.UUD_NKRI, level)
}
