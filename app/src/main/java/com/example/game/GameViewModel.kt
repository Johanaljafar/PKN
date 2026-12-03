package com.example.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.NationalMusicPlayer
import com.example.audio.SoundEffectsPlayer
import com.example.data.CurriculumFase
import com.example.data.GamePreferencesRepository
import com.example.data.QuestionLevel
import com.example.data.QuizBanks
import com.example.data.QuizQuestion
import com.example.data.QuizSubject
import com.example.data.SchoolGrade
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.min

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val preferencesRepository = GamePreferencesRepository(application.applicationContext)
    private val soundEffectsPlayer = SoundEffectsPlayer(application.applicationContext)
    private val nationalMusicPlayer = NationalMusicPlayer(application.applicationContext)

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private val questionDecks =
        mutableMapOf<Triple<SchoolGrade, QuizSubject, QuestionLevel>, MutableList<QuizQuestion>>()
    private var hasInitializedSubjectFromPrefs = false
    private var hasInitializedGradeFromPrefs = false

    init {
        viewModelScope.launch {
            preferencesRepository.preferences.collect { prefs ->
                soundEffectsPlayer.setMuted(prefs.isSoundMuted)
                nationalMusicPlayer.setMuted(prefs.isSoundMuted)
                _uiState.update { state ->
                    val subjectToUse = if (!hasInitializedSubjectFromPrefs) {
                        hasInitializedSubjectFromPrefs = true
                        prefs.quizSubject
                    } else {
                        state.quizSubject
                    }
                    val gradeToUse = if (!hasInitializedGradeFromPrefs) {
                        hasInitializedGradeFromPrefs = true
                        prefs.selectedGrade
                    } else {
                        state.selectedGrade
                    }
                    val mergedPancasila = maxOf(
                        state.bestScoresBySubject[QuizSubject.PANCASILA] ?: 0,
                        prefs.bestScorePancasila,
                    )
                    val mergedUudNkri = maxOf(
                        state.bestScoresBySubject[QuizSubject.UUD_NKRI] ?: 0,
                        prefs.bestScoreUudNkri,
                    )
                    val mergedBhinneka = maxOf(
                        state.bestScoresBySubject[QuizSubject.BHINNEKA_TUNGGAL_IKA] ?: 0,
                        prefs.bestScoreBhinneka,
                    )
                    val mergedSubjectMap = mapOf(
                        QuizSubject.PANCASILA to mergedPancasila,
                        QuizSubject.UUD_NKRI to mergedUudNkri,
                        QuizSubject.BHINNEKA_TUNGGAL_IKA to mergedBhinneka,
                    )
                    val mergedGradeMap = SchoolGrade.entries.associateWith { grade ->
                        maxOf(
                            state.bestScoresByGrade[grade] ?: 0,
                            prefs.bestScoreForGrade(grade),
                        )
                    }
                    val mergedKahootMap = SchoolGrade.entries.associateWith { grade ->
                        maxOf(
                            state.kahootBestByGrade[grade] ?: 0,
                            prefs.kahootBestForGrade(grade),
                        )
                    }
                    val currentGradeBest = mergedGradeMap[gradeToUse] ?: 0
                    state.copy(
                        quizSubject = subjectToUse,
                        selectedGrade = gradeToUse,
                        bestScoresBySubject = mergedSubjectMap,
                        bestScoresByGrade = mergedGradeMap,
                        kahootBestByGrade = mergedKahootMap,
                        playerName = prefs.playerName.ifBlank { state.playerName },
                        bestScore = currentGradeBest,
                        themeMode = prefs.themeMode,
                        isSoundMuted = prefs.isSoundMuted,
                        quizLevelMode = prefs.quizLevelMode,
                        currentQuestionLevel = prefs.quizLevelMode.resolveQuestionLevel(state.quizzesCleared),
                    )
                }
            }
        }
        startNewGame()
    }

    fun startNewGame() {
        nationalMusicPlayer.setDucked(false)
        _uiState.update { current ->
            val gradeBest = current.bestScoresByGrade[current.selectedGrade] ?: 0
            current.copy(
                board = List(GameUiState.BOARD_SIZE) { List(GameUiState.BOARD_SIZE) { 0 } },
                clearingCells = emptySet(),
                trayPieces = listOf(
                    BlockShapes.randomPiece(),
                    BlockShapes.randomPiece(),
                    BlockShapes.randomPiece(),
                ),
                selectedSlotIndex = null,
                score = 0,
                bestScore = gradeBest,
                missionTarget = GameUiState.INITIAL_MISSION_TARGET,
                missionProgress = 0,
                quizzesCleared = 0,
                missionsCompleted = 0,
                currentQuestionLevel = current.quizLevelMode.resolveQuestionLevel(0),
                isInputLocked = false,
                activeQuiz = null,
                gameOverReason = null,
                comboBanner = null,
            )
        }
    }

    fun setFase(fase: CurriculumFase) {
        val currentGrade = _uiState.value.selectedGrade
        if (currentGrade.fase != fase) {
            setSchoolGrade(fase.grades.first())
        }
    }

    fun setSchoolGrade(grade: SchoolGrade) {
        hasInitializedGradeFromPrefs = true
        val previous = _uiState.value.selectedGrade
        if (previous != grade) {
            _uiState.update { current ->
                val nextBest = current.bestScoresByGrade[grade] ?: 0
                current.copy(
                    selectedGrade = grade,
                    bestScore = nextBest,
                )
            }
            startNewGame()
        }
        viewModelScope.launch {
            preferencesRepository.saveSelectedGrade(grade)
        }
    }

    fun setQuizSubject(subject: QuizSubject) {
        hasInitializedSubjectFromPrefs = true
        val previous = _uiState.value.quizSubject
        if (previous != subject) {
            _uiState.update { current ->
                current.copy(quizSubject = subject)
            }
            startNewGame()
        }
        viewModelScope.launch {
            preferencesRepository.saveQuizSubject(subject)
        }
    }

    fun setMusicActive(active: Boolean) {
        nationalMusicPlayer.setActive(active)
    }

    fun cycleThemeMode() {
        val next = when (_uiState.value.themeMode) {
            ThemeMode.SYSTEM -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.SYSTEM
        }
        _uiState.update { it.copy(themeMode = next) }
        viewModelScope.launch {
            preferencesRepository.saveThemeMode(next)
        }
    }

    fun toggleSoundMute() {
        val nextMuted = !_uiState.value.isSoundMuted
        soundEffectsPlayer.setMuted(nextMuted)
        nationalMusicPlayer.setMuted(nextMuted)
        _uiState.update { it.copy(isSoundMuted = nextMuted) }
        viewModelScope.launch {
            preferencesRepository.saveSoundMuted(nextMuted)
        }
    }

    fun setQuizLevelMode(mode: QuizLevelMode) {
        _uiState.update { current ->
            current.copy(
                quizLevelMode = mode,
                currentQuestionLevel = mode.resolveQuestionLevel(current.quizzesCleared),
            )
        }
        viewModelScope.launch {
            preferencesRepository.saveQuizLevelMode(mode)
        }
    }

    fun cycleQuizLevelMode() {
        val entries = QuizLevelMode.entries
        val current = _uiState.value.quizLevelMode
        val next = entries[(entries.indexOf(current) + 1) % entries.size]
        setQuizLevelMode(next)
    }

    fun syncCloudClassBestScore(grade: SchoolGrade, cloudBest: Int) {
        val currentBest = _uiState.value.bestScoresByGrade[grade] ?: 0
        if (cloudBest > currentBest) {
            _uiState.update { state ->
                val updatedMap = state.bestScoresByGrade + (grade to maxOf(currentBest, cloudBest))
                state.copy(
                    bestScoresByGrade = updatedMap,
                    bestScore = if (state.selectedGrade == grade) {
                        updatedMap[grade] ?: 0
                    } else {
                        state.bestScore
                    },
                )
            }
            viewModelScope.launch {
                preferencesRepository.saveBestScoreForGrade(grade, cloudBest)
            }
        }
    }

    fun saveLocalPlayerName(rawName: String): String {
        val sanitized = rawName.trim().replace(Regex("\\s+"), " ").take(24)
        if (sanitized.isNotEmpty()) {
            _uiState.update { it.copy(playerName = sanitized) }
            viewModelScope.launch {
                preferencesRepository.savePlayerName(sanitized)
            }
        }
        return sanitized.ifBlank { "Siswa" }
    }

    fun saveLocalKahootBest(grade: SchoolGrade, score: Int) {
        val currentBest = _uiState.value.kahootBestByGrade[grade] ?: 0
        if (score > currentBest) {
            _uiState.update { state ->
                state.copy(kahootBestByGrade = state.kahootBestByGrade + (grade to score))
            }
            viewModelScope.launch {
                preferencesRepository.saveKahootBestForGrade(grade, score)
            }
        }
    }

    fun selectTraySlot(slotIndex: Int?) {
        val state = _uiState.value
        if (state.isInputLocked || state.activeQuiz != null || state.gameOverReason != null) return
        if (slotIndex != null && state.trayPieces.getOrNull(slotIndex) == null) return
        _uiState.update {
            it.copy(
                selectedSlotIndex = if (it.selectedSlotIndex == slotIndex) null else slotIndex,
            )
        }
    }

    fun canPlacePiece(piece: BlockPiece, row: Int, col: Int, board: List<List<Int>> = _uiState.value.board): Boolean {
        return piece.cells.all { offset ->
            val targetRow = row + offset.row
            val targetCol = col + offset.col
            targetRow in 0 until GameUiState.BOARD_SIZE &&
                targetCol in 0 until GameUiState.BOARD_SIZE &&
                board[targetRow][targetCol] == 0
        }
    }

    fun placePiece(slotIndex: Int, anchorRow: Int, anchorCol: Int): Boolean {
        val current = _uiState.value
        if (current.isInputLocked || current.activeQuiz != null || current.gameOverReason != null) {
            return false
        }
        val piece = current.trayPieces.getOrNull(slotIndex) ?: return false
        if (!canPlacePiece(piece, anchorRow, anchorCol, current.board)) {
            return false
        }

        val mutableBoard = current.board.map { it.toMutableList() }
        piece.cells.forEach { offset ->
            mutableBoard[anchorRow + offset.row][anchorCol + offset.col] = piece.colorIndex
        }

        val updatedTray = current.trayPieces.toMutableList().apply {
            this[slotIndex] = null
        }

        val fullRows = (0 until GameUiState.BOARD_SIZE).filter { r ->
            mutableBoard[r].all { it != 0 }
        }
        val fullCols = (0 until GameUiState.BOARD_SIZE).filter { c ->
            (0 until GameUiState.BOARD_SIZE).all { r -> mutableBoard[r][c] != 0 }
        }

        val clearingSet = mutableSetOf<Int>()
        fullRows.forEach { r ->
            for (c in 0 until GameUiState.BOARD_SIZE) {
                clearingSet.add(r * GameUiState.BOARD_SIZE + c)
            }
        }
        fullCols.forEach { c ->
            for (r in 0 until GameUiState.BOARD_SIZE) {
                clearingSet.add(r * GameUiState.BOARD_SIZE + c)
            }
        }

        val placementScore = current.score + piece.cells.size
        val linesCount = fullRows.size + fullCols.size

        if (clearingSet.isEmpty()) {
            soundEffectsPlayer.playPlace()
            val nextScore = placementScore
            persistBestIfNeeded(current.selectedGrade, current.quizSubject, nextScore)
            _uiState.update { state ->
                val gradeBest = maxOf(state.bestScoresByGrade[state.selectedGrade] ?: 0, nextScore)
                val subjectBest = maxOf(state.bestScoresBySubject[state.quizSubject] ?: 0, nextScore)
                state.copy(
                    board = mutableBoard.map { row -> row.toList() },
                    trayPieces = updatedTray,
                    selectedSlotIndex = null,
                    score = nextScore,
                    bestScore = gradeBest,
                    bestScoresByGrade = state.bestScoresByGrade + (state.selectedGrade to gradeBest),
                    bestScoresBySubject = state.bestScoresBySubject + (state.quizSubject to subjectBest),
                    comboBanner = null,
                )
            }
            refillTrayOrCheckGameOver()
            return true
        }

        soundEffectsPlayer.playPlace()
        val lineClearBonus = linesCount * 10 * linesCount
        val totalScoreBeforeQuiz = placementScore + lineClearBonus
        val banner = when {
            linesCount >= 3 -> "Luar Biasa! $linesCount baris!"
            linesCount == 2 -> "Kombo! 2 baris!"
            else -> "+$lineClearBonus poin!"
        }

        _uiState.update { state ->
            val gradeBest = maxOf(state.bestScoresByGrade[state.selectedGrade] ?: 0, totalScoreBeforeQuiz)
            val subjectBest = maxOf(state.bestScoresBySubject[state.quizSubject] ?: 0, totalScoreBeforeQuiz)
            state.copy(
                board = mutableBoard.map { row -> row.toList() },
                clearingCells = clearingSet,
                trayPieces = updatedTray,
                selectedSlotIndex = null,
                score = totalScoreBeforeQuiz,
                bestScore = gradeBest,
                bestScoresByGrade = state.bestScoresByGrade + (state.selectedGrade to gradeBest),
                bestScoresBySubject = state.bestScoresBySubject + (state.quizSubject to subjectBest),
                isInputLocked = true,
                comboBanner = banner,
            )
        }
        persistBestIfNeeded(current.selectedGrade, current.quizSubject, totalScoreBeforeQuiz)

        viewModelScope.launch {
            delay(65L)
            soundEffectsPlayer.playLineClear(linesCount)
            delay(365L)
            val clearedBoard = mutableBoard.map { it.toMutableList() }
            clearingSet.forEach { index ->
                val r = index / GameUiState.BOARD_SIZE
                val c = index % GameUiState.BOARD_SIZE
                clearedBoard[r][c] = 0
            }

            val latest = _uiState.value
            val totalProgress = latest.missionProgress + linesCount
            val missionDone = totalProgress >= latest.missionTarget
            val nextScore = if (missionDone) latest.score + 50 else latest.score
            val nextMissionTarget = if (missionDone) {
                min(latest.missionTarget + 1, GameUiState.MAX_MISSION_TARGET)
            } else {
                latest.missionTarget
            }
            val nextMissionProgress = if (missionDone) 0 else totalProgress
            val nextMissionsCompleted = if (missionDone) latest.missionsCompleted + 1 else latest.missionsCompleted

            persistBestIfNeeded(latest.selectedGrade, latest.quizSubject, nextScore)
            val activeLevel = latest.quizLevelMode.resolveQuestionLevel(latest.quizzesCleared)
            val quizQuestion = drawNextQuestion(latest.selectedGrade, latest.quizSubject, activeLevel)

            nationalMusicPlayer.setDucked(true)
            _uiState.update { state ->
                val gradeBest = maxOf(state.bestScoresByGrade[state.selectedGrade] ?: 0, nextScore)
                val subjectBest = maxOf(state.bestScoresBySubject[state.quizSubject] ?: 0, nextScore)
                state.copy(
                    board = clearedBoard.map { row -> row.toList() },
                    clearingCells = emptySet(),
                    score = nextScore,
                    bestScore = gradeBest,
                    bestScoresByGrade = state.bestScoresByGrade + (state.selectedGrade to gradeBest),
                    bestScoresBySubject = state.bestScoresBySubject + (state.quizSubject to subjectBest),
                    missionTarget = nextMissionTarget,
                    missionProgress = nextMissionProgress,
                    missionsCompleted = nextMissionsCompleted,
                    currentQuestionLevel = activeLevel,
                    comboBanner = null,
                    activeQuiz = ActiveQuizState(
                        question = quizQuestion,
                        options = quizQuestion.shuffledOptions(),
                        missionCompleted = missionDone,
                    ),
                )
            }
        }
        return true
    }

    fun submitQuizAnswer(option: String) {
        val quiz = _uiState.value.activeQuiz ?: return
        if (quiz.selectedOption != null) return

        val isCorrect = option == quiz.question.correctAnswer
        _uiState.update {
            it.copy(
                activeQuiz = quiz.copy(
                    selectedOption = option,
                    isCorrect = isCorrect,
                ),
            )
        }

        viewModelScope.launch {
            delay(1300L)
            if (isCorrect) {
                soundEffectsPlayer.playQuizCorrect()
                val activeGrade = _uiState.value.selectedGrade
                val activeSubject = _uiState.value.quizSubject
                val updatedScore = _uiState.value.score + quiz.question.level.bonusPoints
                persistBestIfNeeded(activeGrade, activeSubject, updatedScore)
                _uiState.update { state ->
                    val nextQuizzes = state.quizzesCleared + 1
                    val gradeBest = maxOf(state.bestScoresByGrade[state.selectedGrade] ?: 0, updatedScore)
                    val subjectBest = maxOf(state.bestScoresBySubject[state.quizSubject] ?: 0, updatedScore)
                    state.copy(
                        score = updatedScore,
                        bestScore = gradeBest,
                        bestScoresByGrade = state.bestScoresByGrade + (state.selectedGrade to gradeBest),
                        bestScoresBySubject = state.bestScoresBySubject + (state.quizSubject to subjectBest),
                        quizzesCleared = nextQuizzes,
                        currentQuestionLevel = state.quizLevelMode.resolveQuestionLevel(nextQuizzes),
                        activeQuiz = null,
                    )
                }
                refillTrayOrCheckGameOver()
            } else {
                soundEffectsPlayer.playGameOver()
                _uiState.update {
                    it.copy(
                        activeQuiz = null,
                        isInputLocked = true,
                        gameOverReason = GameOverReason.WrongQuizAnswer(quiz.question.correctAnswer),
                    )
                }
            }
        }
    }

    private fun refillTrayOrCheckGameOver() {
        val current = _uiState.value
        val pieces = if (current.trayPieces.all { it == null }) {
            listOf(
                BlockShapes.randomPiece(),
                BlockShapes.randomPiece(),
                BlockShapes.randomPiece(),
            )
        } else {
            current.trayPieces
        }

        val canMove = anyPieceFits(pieces, current.board)
        if (!canMove) {
            soundEffectsPlayer.playGameOver()
        }
        nationalMusicPlayer.setDucked(!canMove)
        _uiState.update {
            it.copy(
                trayPieces = pieces,
                isInputLocked = !canMove,
                gameOverReason = if (canMove) null else GameOverReason.NoSpaceLeft,
            )
        }
    }

    private fun anyPieceFits(pieces: List<BlockPiece?>, board: List<List<Int>>): Boolean {
        return pieces.filterNotNull().any { piece ->
            for (r in 0 until GameUiState.BOARD_SIZE) {
                for (c in 0 until GameUiState.BOARD_SIZE) {
                    if (canPlacePiece(piece, r, c, board)) return@any true
                }
            }
            false
        }
    }

    private fun drawNextQuestion(
        grade: SchoolGrade,
        subject: QuizSubject,
        level: QuestionLevel,
    ): QuizQuestion {
        val key = Triple(grade, subject, level)
        val deck = questionDecks.getOrPut(key) { mutableListOf() }
        if (deck.isEmpty()) {
            deck.addAll(QuizBanks.byGradeSubjectAndLevel(grade, subject, level).shuffled())
        }
        return deck.removeAt(deck.lastIndex)
    }

    private fun persistBestIfNeeded(grade: SchoolGrade, subject: QuizSubject, score: Int) {
        val currentGradeBest = _uiState.value.bestScoresByGrade[grade] ?: 0
        val currentSubjectBest = _uiState.value.bestScoresBySubject[subject] ?: 0
        viewModelScope.launch {
            if (score > currentGradeBest) {
                preferencesRepository.saveBestScoreForGrade(grade, score)
            }
            if (score > currentSubjectBest) {
                preferencesRepository.saveBestScore(subject, score)
            }
        }
    }

    override fun onCleared() {
        soundEffectsPlayer.release()
        nationalMusicPlayer.release()
        super.onCleared()
    }
}
