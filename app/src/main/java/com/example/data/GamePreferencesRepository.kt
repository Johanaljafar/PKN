package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.QuizLevelMode
import com.example.game.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.gameDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "block_blast_pkn_prefs",
)

data class StoredGamePrefs(
    val bestScorePancasila: Int = 0,
    val bestScoreUudNkri: Int = 0,
    val bestScoreBhinneka: Int = 0,
    val selectedGrade: SchoolGrade = SchoolGrade.KELAS_7,
    val bestScoresByGrade: Map<SchoolGrade, Int> = emptyMap(),
    val kahootBestByGrade: Map<SchoolGrade, Int> = emptyMap(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val isSoundMuted: Boolean = false,
    val quizLevelMode: QuizLevelMode = QuizLevelMode.PROGRESSIVE,
    val quizSubject: QuizSubject = QuizSubject.PANCASILA,
    val playerName: String = "",
) {
    fun bestScoreFor(subject: QuizSubject): Int = when (subject) {
        QuizSubject.PANCASILA -> bestScorePancasila
        QuizSubject.UUD_NKRI -> bestScoreUudNkri
        QuizSubject.BHINNEKA_TUNGGAL_IKA -> bestScoreBhinneka
    }

    fun bestScoreForGrade(grade: SchoolGrade): Int = bestScoresByGrade[grade] ?: 0
    fun kahootBestForGrade(grade: SchoolGrade): Int = kahootBestByGrade[grade] ?: 0
}

class GamePreferencesRepository(private val context: Context) {
    private object Keys {
        val BEST_SCORE_PANCASILA = intPreferencesKey("best_score_pancasila")
        val BEST_SCORE_UUD_NKRI = intPreferencesKey("best_score_uud_nkri")
        val BEST_SCORE_BHINNEKA = intPreferencesKey("best_score_bhinneka")
        val SELECTED_GRADE = stringPreferencesKey("selected_grade_id")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SOUND_MUTED = booleanPreferencesKey("sound_muted")
        val QUIZ_LEVEL_MODE = stringPreferencesKey("quiz_level_mode")
        val QUIZ_SUBJECT = stringPreferencesKey("quiz_subject")
        val PLAYER_NAME = stringPreferencesKey("player_name")

        fun gradeBestKey(grade: SchoolGrade) = intPreferencesKey("best_score_${grade.id}")
        fun gradeKahootBestKey(grade: SchoolGrade) = intPreferencesKey("kahoot_best_${grade.id}")
    }

    val preferences: Flow<StoredGamePrefs> = context.gameDataStore.data.map { prefs ->
        val bestPancasila = prefs[Keys.BEST_SCORE_PANCASILA] ?: 0
        val bestUudNkri = prefs[Keys.BEST_SCORE_UUD_NKRI] ?: 0
        val bestBhinneka = prefs[Keys.BEST_SCORE_BHINNEKA] ?: 0
        val gradeId = prefs[Keys.SELECTED_GRADE]
        val selectedGrade = SchoolGrade.fromId(gradeId)

        val gradeBestMap = SchoolGrade.entries.associateWith { grade ->
            prefs[Keys.gradeBestKey(grade)] ?: 0
        }
        val kahootBestMap = SchoolGrade.entries.associateWith { grade ->
            prefs[Keys.gradeKahootBestKey(grade)] ?: 0
        }

        val modeName = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        val mode = ThemeMode.entries.firstOrNull { it.name == modeName } ?: ThemeMode.SYSTEM
        val muted = prefs[Keys.SOUND_MUTED] ?: false
        val levelModeName = prefs[Keys.QUIZ_LEVEL_MODE] ?: QuizLevelMode.PROGRESSIVE.name
        val levelMode = QuizLevelMode.entries.firstOrNull { it.name == levelModeName }
            ?: QuizLevelMode.PROGRESSIVE
        val subjectName = prefs[Keys.QUIZ_SUBJECT] ?: QuizSubject.PANCASILA.name
        val subject = QuizSubject.entries.firstOrNull { it.name == subjectName }
            ?: QuizSubject.PANCASILA

        StoredGamePrefs(
            bestScorePancasila = bestPancasila,
            bestScoreUudNkri = bestUudNkri,
            bestScoreBhinneka = bestBhinneka,
            selectedGrade = selectedGrade,
            bestScoresByGrade = gradeBestMap,
            kahootBestByGrade = kahootBestMap,
            themeMode = mode,
            isSoundMuted = muted,
            quizLevelMode = levelMode,
            quizSubject = subject,
            playerName = prefs[Keys.PLAYER_NAME].orEmpty(),
        )
    }

    suspend fun saveBestScore(subject: QuizSubject, score: Int) {
        val key = when (subject) {
            QuizSubject.PANCASILA -> Keys.BEST_SCORE_PANCASILA
            QuizSubject.UUD_NKRI -> Keys.BEST_SCORE_UUD_NKRI
            QuizSubject.BHINNEKA_TUNGGAL_IKA -> Keys.BEST_SCORE_BHINNEKA
        }
        context.gameDataStore.edit { prefs ->
            val current = prefs[key] ?: 0
            if (score > current) {
                prefs[key] = score
            }
        }
    }

    suspend fun saveBestScoreForGrade(grade: SchoolGrade, score: Int) {
        val key = Keys.gradeBestKey(grade)
        context.gameDataStore.edit { prefs ->
            val current = prefs[key] ?: 0
            if (score > current) {
                prefs[key] = score
            }
        }
    }

    suspend fun saveKahootBestForGrade(grade: SchoolGrade, score: Int) {
        val key = Keys.gradeKahootBestKey(grade)
        context.gameDataStore.edit { prefs ->
            val current = prefs[key] ?: 0
            if (score > current) {
                prefs[key] = score
            }
        }
    }

    suspend fun saveSelectedGrade(grade: SchoolGrade) {
        context.gameDataStore.edit { prefs ->
            prefs[Keys.SELECTED_GRADE] = grade.id
        }
    }

    suspend fun saveThemeMode(mode: ThemeMode) {
        context.gameDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun saveSoundMuted(muted: Boolean) {
        context.gameDataStore.edit { prefs ->
            prefs[Keys.SOUND_MUTED] = muted
        }
    }

    suspend fun saveQuizLevelMode(mode: QuizLevelMode) {
        context.gameDataStore.edit { prefs ->
            prefs[Keys.QUIZ_LEVEL_MODE] = mode.name
        }
    }

    suspend fun saveQuizSubject(subject: QuizSubject) {
        context.gameDataStore.edit { prefs ->
            prefs[Keys.QUIZ_SUBJECT] = subject.name
        }
    }

    suspend fun savePlayerName(name: String) {
        val trimmed = name.trim().take(24)
        context.gameDataStore.edit { prefs ->
            prefs[Keys.PLAYER_NAME] = trimmed
        }
    }
}
