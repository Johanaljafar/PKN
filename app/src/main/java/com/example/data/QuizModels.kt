package com.example.data

enum class CurriculumFase(
    val id: String,
    val label: String,
    val jenjang: String,
    val gradeRangeLabel: String,
) {
    FASE_A(
        id = "fase_a",
        label = "Fase A",
        jenjang = "SD/MI Awal",
        gradeRangeLabel = "Kelas 1 – 2",
    ),
    FASE_B(
        id = "fase_b",
        label = "Fase B",
        jenjang = "SD/MI Menengah",
        gradeRangeLabel = "Kelas 3 – 4",
    ),
    FASE_C(
        id = "fase_c",
        label = "Fase C",
        jenjang = "SD/MI Akhir",
        gradeRangeLabel = "Kelas 5 – 6",
    ),
    FASE_D(
        id = "fase_d",
        label = "Fase D",
        jenjang = "SMP/MTs",
        gradeRangeLabel = "Kelas 7 – 9",
    ),
    FASE_E(
        id = "fase_e",
        label = "Fase E",
        jenjang = "SMA/MA/SMK",
        gradeRangeLabel = "Kelas 10",
    ),
    FASE_F(
        id = "fase_f",
        label = "Fase F",
        jenjang = "SMA/MA/SMK",
        gradeRangeLabel = "Kelas 11 – 12",
    ),
    ;

    val grades: List<SchoolGrade>
        get() = SchoolGrade.entries.filter { it.fase == this }

    companion object {
        fun fromId(id: String?): CurriculumFase =
            entries.firstOrNull { it.id == id || it.name == id } ?: FASE_D
    }
}

enum class SchoolGrade(
    val number: Int,
    val id: String,
    val label: String,
    val shortLabel: String,
    val fase: CurriculumFase,
) {
    KELAS_1(1, "kelas_1", "Kelas 1", "Kls 1", CurriculumFase.FASE_A),
    KELAS_2(2, "kelas_2", "Kelas 2", "Kls 2", CurriculumFase.FASE_A),
    KELAS_3(3, "kelas_3", "Kelas 3", "Kls 3", CurriculumFase.FASE_B),
    KELAS_4(4, "kelas_4", "Kelas 4", "Kls 4", CurriculumFase.FASE_B),
    KELAS_5(5, "kelas_5", "Kelas 5", "Kls 5", CurriculumFase.FASE_C),
    KELAS_6(6, "kelas_6", "Kelas 6", "Kls 6", CurriculumFase.FASE_C),
    KELAS_7(7, "kelas_7", "Kelas 7", "Kls 7", CurriculumFase.FASE_D),
    KELAS_8(8, "kelas_8", "Kelas 8", "Kls 8", CurriculumFase.FASE_D),
    KELAS_9(9, "kelas_9", "Kelas 9", "Kls 9", CurriculumFase.FASE_D),
    KELAS_10(10, "kelas_10", "Kelas 10", "Kls 10", CurriculumFase.FASE_E),
    KELAS_11(11, "kelas_11", "Kelas 11", "Kls 11", CurriculumFase.FASE_F),
    KELAS_12(12, "kelas_12", "Kelas 12", "Kls 12", CurriculumFase.FASE_F),
    ;

    companion object {
        fun fromId(id: String?): SchoolGrade =
            entries.firstOrNull { it.id == id || it.name == id } ?: KELAS_7

        fun fromNumber(number: Int): SchoolGrade =
            entries.firstOrNull { it.number == number } ?: KELAS_7
    }
}

enum class QuizSubject(
    val id: String,
    val label: String,
    val shortDesc: String,
    val firestoreCollection: String,
) {
    PANCASILA(
        id = "pancasila",
        label = "Pancasila",
        shortDesc = "Sila Pancasila, lambang negara, sejarah & pengamalan",
        firestoreCollection = "leaderboard",
    ),
    UUD_NKRI(
        id = "uud_nkri",
        label = "UUD & NKRI",
        shortDesc = "Konstitusi 1945, lembaga negara, HAM & kedaulatan",
        firestoreCollection = "leaderboard_tajwid",
    ),
    BHINNEKA_TUNGGAL_IKA(
        id = "bhinneka_tunggal_ika",
        label = "Bhinneka Tunggal Ika",
        shortDesc = "Keberagaman suku, budaya, toleransi & persatuan bangsa",
        firestoreCollection = "leaderboard_bhinneka",
    ),
}

enum class QuestionLevel(
    val number: Int,
    val title: String,
    val difficulty: String,
    val bonusPoints: Int,
) {
    LEVEL_1(number = 1, title = "Level 1", difficulty = "Mudah", bonusPoints = 20),
    LEVEL_2(number = 2, title = "Level 2", difficulty = "Sedang", bonusPoints = 35),
    LEVEL_3(number = 3, title = "Level 3", difficulty = "Sulit", bonusPoints = 50),
    ;

    fun displayLabel(): String = "$title · $difficulty"
}

data class QuizQuestion(
    val id: Int,
    val grade: SchoolGrade,
    val subject: QuizSubject,
    val level: QuestionLevel,
    val category: String,
    val prompt: String,
    val correctAnswer: String,
    val distractors: List<String>,
) {
    val fase: CurriculumFase
        get() = grade.fase

    fun shuffledOptions(): List<String> = (listOf(correctAnswer) + distractors).shuffled()
}

object QuizBanks {
    val all: List<QuizQuestion> by lazy {
        FaseAQuestions.questions +
            FaseBQuestions.questions +
            FaseCQuestions.questions +
            FaseDQuestions.questions +
            FaseEQuestions.questions +
            FaseFQuestions.questions +
            BhinnekaQuestions.questions
    }

    private val byIdMap: Map<Int, QuizQuestion> by lazy {
        all.associateBy { it.id }
    }

    fun byId(id: Int): QuizQuestion? = byIdMap[id]

    fun bySubject(subject: QuizSubject): List<QuizQuestion> =
        all.filter { it.subject == subject }

    fun byFase(fase: CurriculumFase): List<QuizQuestion> =
        all.filter { it.fase == fase }

    fun byGrade(grade: SchoolGrade): List<QuizQuestion> =
        all.filter { it.grade == grade }

    fun byGradeAndSubject(grade: SchoolGrade, subject: QuizSubject): List<QuizQuestion> =
        all.filter { it.grade == grade && it.subject == subject }

    fun bySubjectAndLevel(subject: QuizSubject, level: QuestionLevel): List<QuizQuestion> =
        all.filter { it.subject == subject && it.level == level }

    fun byGradeSubjectAndLevel(
        grade: SchoolGrade,
        subject: QuizSubject,
        level: QuestionLevel,
    ): List<QuizQuestion> {
        val exact = all.filter { it.grade == grade && it.subject == subject && it.level == level }
        if (exact.isNotEmpty()) return exact
        val sameGrade = all.filter { it.grade == grade && it.subject == subject }
        if (sameGrade.isNotEmpty()) return sameGrade
        return bySubjectAndLevel(subject, level)
    }

    fun forExam(
        grade: SchoolGrade,
        subjectFilter: QuizSubject?,
        questionCount: Int,
    ): List<QuizQuestion> {
        val gradePool = if (subjectFilter == null) {
            byGrade(grade)
        } else {
            byGradeAndSubject(grade, subjectFilter)
        }
        if (gradePool.size >= questionCount) {
            return gradePool.shuffled().take(questionCount)
        }
        val fasePool = (if (subjectFilter == null) byFase(grade.fase) else byFase(grade.fase).filter { it.subject == subjectFilter })
            .filter { it !in gradePool }
            .shuffled()
        val combined = (gradePool.shuffled() + fasePool)
        if (combined.size >= questionCount) {
            return combined.take(questionCount)
        }
        val subjectPool = (if (subjectFilter == null) all else bySubject(subjectFilter))
            .filter { it !in combined }
            .shuffled()
        return (combined + subjectPool).take(questionCount)
    }
}
