package com.example

import com.example.data.BhinnekaQuestions
import com.example.data.CurriculumFase
import com.example.data.KahootScoring
import com.example.data.PancasilaQuestions
import com.example.data.QuestionLevel
import com.example.data.QuizBanks
import com.example.data.QuizSubject
import com.example.data.SchoolGrade
import com.example.data.UudNkriQuestions
import com.example.game.BlockShapes
import com.example.game.QuizLevelMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ExampleUnitTest {
    @Test
    fun faseAndGrades_matchKurikulumMerdekaStructure() {
        assertEquals(6, CurriculumFase.entries.size)
        assertEquals(12, SchoolGrade.entries.size)
        assertEquals(listOf(SchoolGrade.KELAS_1, SchoolGrade.KELAS_2), CurriculumFase.FASE_A.grades)
        assertEquals(listOf(SchoolGrade.KELAS_3, SchoolGrade.KELAS_4), CurriculumFase.FASE_B.grades)
        assertEquals(listOf(SchoolGrade.KELAS_5, SchoolGrade.KELAS_6), CurriculumFase.FASE_C.grades)
        assertEquals(listOf(SchoolGrade.KELAS_7, SchoolGrade.KELAS_8, SchoolGrade.KELAS_9), CurriculumFase.FASE_D.grades)
        assertEquals(listOf(SchoolGrade.KELAS_10), CurriculumFase.FASE_E.grades)
        assertEquals(listOf(SchoolGrade.KELAS_11, SchoolGrade.KELAS_12), CurriculumFase.FASE_F.grades)
    }

    @Test
    fun allFasesAndClasses_have540ValidUniqueQuestionsBalancedAcrossThreeSubjectsAndLevels() {
        assertEquals(180, PancasilaQuestions.all.size)
        assertEquals(180, UudNkriQuestions.all.size)
        assertEquals(180, BhinnekaQuestions.questions.size)
        assertEquals(540, QuizBanks.all.size)
        assertEquals(540, QuizBanks.all.map { it.id }.distinct().size)

        SchoolGrade.entries.forEach { grade ->
            val gradeQuestions = QuizBanks.byGrade(grade)
            assertEquals("Expected 45 questions for $grade", 45, gradeQuestions.size)

            QuizSubject.entries.forEach { subject ->
                val bySubject = QuizBanks.byGradeAndSubject(grade, subject)
                assertEquals("Expected 15 $subject questions for $grade", 15, bySubject.size)

                QuestionLevel.entries.forEach { level ->
                    val byLevel = QuizBanks.byGradeSubjectAndLevel(grade, subject, level)
                    assertEquals("Expected 5 questions for $grade $subject $level", 5, byLevel.size)
                    byLevel.forEach { q ->
                        assertEquals(grade, q.grade)
                        assertEquals(grade.fase, q.fase)
                        assertEquals(subject, q.subject)
                        assertEquals(level, q.level)
                        assertTrue(q.category.isNotBlank())
                        assertTrue(q.prompt.isNotBlank())
                        assertTrue(q.correctAnswer.isNotBlank())
                        assertEquals(3, q.distractors.size)
                        val options = q.shuffledOptions()
                        assertEquals(4, options.size)
                        assertEquals(4, options.distinct().size)
                        assertTrue(options.contains(q.correctAnswer))
                    }
                }
            }
        }
    }

    @Test
    fun quizBanksForExam_drawsExpectedCountAndKahootScoringWorks() {
        val mixedExam = QuizBanks.forExam(SchoolGrade.KELAS_7, subjectFilter = null, questionCount = 15)
        assertEquals(15, mixedExam.size)
        assertTrue(mixedExam.all { it.grade == SchoolGrade.KELAS_7 })

        val subjectExam = QuizBanks.forExam(SchoolGrade.KELAS_12, subjectFilter = QuizSubject.PANCASILA, questionCount = 10)
        assertEquals(10, subjectExam.size)
        assertTrue(subjectExam.all { it.grade == SchoolGrade.KELAS_12 && it.subject == QuizSubject.PANCASILA })

        val bhinnekaExam = QuizBanks.forExam(SchoolGrade.KELAS_8, subjectFilter = QuizSubject.BHINNEKA_TUNGGAL_IKA, questionCount = 10)
        assertEquals(10, bhinnekaExam.size)
        assertTrue(bhinnekaExam.all { it.grade == SchoolGrade.KELAS_8 && it.subject == QuizSubject.BHINNEKA_TUNGGAL_IKA })

        val fastCorrect = KahootScoring.calculate(isCorrect = true, remainingMillis = 15_000L, totalMillis = 20_000L, newStreak = 3)
        assertEquals(600, fastCorrect.basePoints)
        assertEquals(300, fastCorrect.speedBonus)
        assertEquals(100, fastCorrect.streakBonus)
        assertEquals(1000, fastCorrect.totalPoints)

        val wrong = KahootScoring.calculate(isCorrect = false, remainingMillis = 15_000L, totalMillis = 20_000L, newStreak = 0)
        assertEquals(0, wrong.totalPoints)
    }

    @Test
    fun quizSubjects_haveSeparateFirestoreCollections() {
        val collections = QuizSubject.entries.map { it.firestoreCollection }
        assertEquals(collections.size, collections.distinct().size)
    }

    @Test
    fun quizLevelMode_resolvesExpectedDifficultyLevels() {
        assertEquals(QuestionLevel.LEVEL_1, QuizLevelMode.PROGRESSIVE.resolveQuestionLevel(0))
        assertEquals(QuestionLevel.LEVEL_1, QuizLevelMode.PROGRESSIVE.resolveQuestionLevel(2))
        assertEquals(QuestionLevel.LEVEL_2, QuizLevelMode.PROGRESSIVE.resolveQuestionLevel(3))
        assertEquals(QuestionLevel.LEVEL_2, QuizLevelMode.PROGRESSIVE.resolveQuestionLevel(5))
        assertEquals(QuestionLevel.LEVEL_3, QuizLevelMode.PROGRESSIVE.resolveQuestionLevel(6))

        assertEquals(QuestionLevel.LEVEL_1, QuizLevelMode.LEVEL_1.resolveQuestionLevel(10))
        assertEquals(QuestionLevel.LEVEL_2, QuizLevelMode.LEVEL_2.resolveQuestionLevel(0))
        assertEquals(QuestionLevel.LEVEL_3, QuizLevelMode.LEVEL_3.resolveQuestionLevel(0))
    }

    @Test
    fun blockShapes_generatesValidNonEmptyPieces() {
        val rng = Random(42)
        repeat(50) {
            val piece = BlockShapes.randomPiece(rng)
            assertTrue(piece.cells.isNotEmpty())
            assertTrue(piece.colorIndex in 1..6)
            assertTrue(piece.rows in 1..4)
            assertTrue(piece.cols in 1..4)
        }
    }
}
