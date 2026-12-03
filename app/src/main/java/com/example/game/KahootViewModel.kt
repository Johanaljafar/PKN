package com.example.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEffectsPlayer
import com.example.data.ExamSubjectFilter
import com.example.data.KahootParticipant
import com.example.data.KahootPointsBreakdown
import com.example.data.KahootRepository
import com.example.data.KahootRoom
import com.example.data.KahootRoomStatus
import com.example.data.KahootScoring
import com.example.data.LeaderboardRepository
import com.example.data.QuizBanks
import com.example.data.QuizQuestion
import com.example.data.SchoolGrade
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class KahootPhase {
    HUB,
    SOLO_COUNTDOWN,
    SOLO_QUESTION,
    SOLO_REVEAL,
    SOLO_FINISHED,
    LIVE_LOBBY,
    LIVE_QUESTION,
    LIVE_REVEAL,
    LIVE_FINISHED,
}

data class SoloAnswerSummary(
    val question: QuizQuestion,
    val chosenAnswer: String?,
    val isCorrect: Boolean,
    val pointsEarned: Int,
)

data class KahootUiState(
    val phase: KahootPhase = KahootPhase.HUB,
    val selectedGrade: SchoolGrade = SchoolGrade.KELAS_7,
    val subjectFilter: ExamSubjectFilter = ExamSubjectFilter.ALL,
    val questionCount: Int = 10,
    val secondsPerQuestion: Int = 20,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    // Countdown & timer
    val readyCountdown: Int = 3,
    val remainingMillis: Long = 20_000L,
    val totalMillis: Long = 20_000L,
    // Active Question state
    val questions: List<QuizQuestion> = emptyList(),
    val currentQuestionIndex: Int = 0,
    val currentOptions: List<String> = emptyList(),
    val selectedOption: String? = null,
    val lastBreakdown: KahootPointsBreakdown? = null,
    val lastAnsweredCorrect: Boolean? = null,
    // Running scores
    val score: Int = 0,
    val correctCount: Int = 0,
    val streak: Int = 0,
    val maxStreak: Int = 0,
    val soloHistory: List<SoloAnswerSummary> = emptyList(),
    // Live Room state
    val liveRoom: KahootRoom? = null,
    val liveParticipants: List<KahootParticipant> = emptyList(),
    val isHost: Boolean = false,
    val hostAlsoPlays: Boolean = true,
    val syncedResultToClass: Boolean = false,
) {
    val currentQuestion: QuizQuestion?
        get() = questions.getOrNull(currentQuestionIndex)

    val isTimerUrgent: Boolean
        get() = remainingMillis <= 5_000L && remainingMillis > 0L
}

class KahootViewModel(
    application: Application,
    private val kahootRepository: KahootRepository? = null,
    private val leaderboardRepository: LeaderboardRepository? = null,
    private val currentUserId: String? = null,
    private val onSoloScoreSaved: ((SchoolGrade, Int) -> Unit)? = null,
) : AndroidViewModel(application) {

    private val soundEffectsPlayer = SoundEffectsPlayer(application.applicationContext)

    private val _uiState = MutableStateFlow(KahootUiState())
    val uiState: StateFlow<KahootUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var roomObserverJob: Job? = null
    private var participantsObserverJob: Job? = null
    private var lastObservedLiveStatus: KahootRoomStatus? = null
    private var lastObservedLiveIndex: Int = -1
    private var activePlayerName: String = "Pemain"

    fun setSoundMuted(muted: Boolean) {
        soundEffectsPlayer.setMuted(muted)
    }

    fun initializeGrade(grade: SchoolGrade) {
        _uiState.update { state ->
            if (state.phase == KahootPhase.HUB) {
                state.copy(selectedGrade = grade)
            } else {
                state
            }
        }
    }

    fun setGrade(grade: SchoolGrade) {
        _uiState.update { it.copy(selectedGrade = grade, errorMessage = null) }
    }

    fun setSubjectFilter(filter: ExamSubjectFilter) {
        _uiState.update { it.copy(subjectFilter = filter, errorMessage = null) }
    }

    fun setQuestionCount(count: Int) {
        _uiState.update { it.copy(questionCount = count.coerceIn(5, 20)) }
    }

    fun setSecondsPerQuestion(seconds: Int) {
        _uiState.update { it.copy(secondsPerQuestion = seconds.coerceIn(10, 45)) }
    }

    fun setHostAlsoPlays(alsoPlays: Boolean) {
        _uiState.update { it.copy(hostAlsoPlays = alsoPlays) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun resetToHub() {
        cancelTimersAndObservers()
        val preservedGrade = _uiState.value.selectedGrade
        val preservedFilter = _uiState.value.subjectFilter
        val preservedCount = _uiState.value.questionCount
        val preservedSeconds = _uiState.value.secondsPerQuestion
        _uiState.value = KahootUiState(
            phase = KahootPhase.HUB,
            selectedGrade = preservedGrade,
            subjectFilter = preservedFilter,
            questionCount = preservedCount,
            secondsPerQuestion = preservedSeconds,
        )
    }

    // ============================================================
    // SOLO KAHOOT EXAM
    // ============================================================
    fun startSoloExam(playerName: String) {
        cancelTimersAndObservers()
        activePlayerName = playerName.trim().ifBlank { "Pemain" }
        val state = _uiState.value
        val questions = QuizBanks.forExam(
            grade = state.selectedGrade,
            subjectFilter = state.subjectFilter.subject,
            questionCount = state.questionCount,
        )
        if (questions.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Belum ada soal tersedia untuk kelas ini.") }
            return
        }
        val totalMs = state.secondsPerQuestion * 1000L
        _uiState.update {
            it.copy(
                phase = KahootPhase.SOLO_COUNTDOWN,
                readyCountdown = 3,
                questions = questions,
                currentQuestionIndex = 0,
                currentOptions = questions.first().shuffledOptions(),
                selectedOption = null,
                lastBreakdown = null,
                lastAnsweredCorrect = null,
                score = 0,
                correctCount = 0,
                streak = 0,
                maxStreak = 0,
                soloHistory = emptyList(),
                remainingMillis = totalMs,
                totalMillis = totalMs,
                errorMessage = null,
                syncedResultToClass = false,
            )
        }
        timerJob = viewModelScope.launch {
            for (sec in 3 downTo 1) {
                _uiState.update { it.copy(readyCountdown = sec) }
                soundEffectsPlayer.playPlace()
                delay(750L)
            }
            beginSoloQuestion(0)
        }
    }

    private fun beginSoloQuestion(index: Int) {
        timerJob?.cancel()
        val state = _uiState.value
        val q = state.questions.getOrNull(index) ?: return
        val totalMs = state.secondsPerQuestion * 1000L
        _uiState.update {
            it.copy(
                phase = KahootPhase.SOLO_QUESTION,
                currentQuestionIndex = index,
                currentOptions = if (index == 0 && it.currentOptions.isNotEmpty() && it.soloHistory.isEmpty()) {
                    it.currentOptions
                } else {
                    q.shuffledOptions()
                },
                selectedOption = null,
                lastBreakdown = null,
                lastAnsweredCorrect = null,
                remainingMillis = totalMs,
                totalMillis = totalMs,
            )
        }

        timerJob = viewModelScope.launch {
            val startTime = System.currentTimeMillis()
            while (true) {
                val elapsed = System.currentTimeMillis() - startTime
                val rem = (totalMs - elapsed).coerceAtLeast(0L)
                _uiState.update { it.copy(remainingMillis = rem) }
                if (rem <= 0L) {
                    handleSoloTimeout()
                    break
                }
                delay(50L)
            }
        }
    }

    fun submitSoloAnswer(option: String) {
        val state = _uiState.value
        if (state.phase != KahootPhase.SOLO_QUESTION || state.selectedOption != null) return
        val question = state.currentQuestion ?: return
        timerJob?.cancel()

        val isCorrect = option == question.correctAnswer
        val newStreak = if (isCorrect) state.streak + 1 else 0
        val breakdown = KahootScoring.calculate(
            isCorrect = isCorrect,
            remainingMillis = state.remainingMillis,
            totalMillis = state.totalMillis,
            newStreak = newStreak,
        )
        if (isCorrect) {
            soundEffectsPlayer.playQuizCorrect()
        } else {
            soundEffectsPlayer.playGameOver()
        }

        val updatedHistory = state.soloHistory + SoloAnswerSummary(
            question = question,
            chosenAnswer = option,
            isCorrect = isCorrect,
            pointsEarned = breakdown.totalPoints,
        )

        _uiState.update {
            it.copy(
                phase = KahootPhase.SOLO_REVEAL,
                selectedOption = option,
                lastAnsweredCorrect = isCorrect,
                lastBreakdown = breakdown,
                score = it.score + breakdown.totalPoints,
                correctCount = if (isCorrect) it.correctCount + 1 else it.correctCount,
                streak = newStreak,
                maxStreak = maxOf(it.maxStreak, newStreak),
                soloHistory = updatedHistory,
            )
        }
    }

    private fun handleSoloTimeout() {
        val state = _uiState.value
        if (state.phase != KahootPhase.SOLO_QUESTION || state.selectedOption != null) return
        val question = state.currentQuestion ?: return
        soundEffectsPlayer.playGameOver()

        val breakdown = KahootPointsBreakdown(0, 0, 0, 0)
        val updatedHistory = state.soloHistory + SoloAnswerSummary(
            question = question,
            chosenAnswer = null,
            isCorrect = false,
            pointsEarned = 0,
        )

        _uiState.update {
            it.copy(
                phase = KahootPhase.SOLO_REVEAL,
                selectedOption = "",
                lastAnsweredCorrect = false,
                lastBreakdown = breakdown,
                streak = 0,
                soloHistory = updatedHistory,
            )
        }
    }

    fun advanceSoloAfterReveal() {
        val state = _uiState.value
        if (state.phase != KahootPhase.SOLO_REVEAL) return
        val nextIndex = state.currentQuestionIndex + 1
        if (nextIndex < state.questions.size) {
            beginSoloQuestion(nextIndex)
        } else {
            finishSoloExam()
        }
    }

    private fun finishSoloExam() {
        timerJob?.cancel()
        soundEffectsPlayer.playLineClear(2)
        val state = _uiState.value
        _uiState.update { it.copy(phase = KahootPhase.SOLO_FINISHED) }
        onSoloScoreSaved?.invoke(state.selectedGrade, state.score)

        val repo = leaderboardRepository
        if (repo != null && !state.syncedResultToClass) {
            viewModelScope.launch {
                val result = repo.syncClassKahootResult(
                    grade = state.selectedGrade,
                    rawName = activePlayerName,
                    kahootScore = state.score,
                    correctAnswers = state.correctCount,
                )
                if (result.isSuccess) {
                    _uiState.update { it.copy(syncedResultToClass = true) }
                }
            }
        }
    }

    // ============================================================
    // LIVE PIN ROOM KAHOOT
    // ============================================================
    fun createLiveRoom(hostName: String) {
        val repo = kahootRepository
        if (repo == null || currentUserId.isNullOrBlank()) {
            _uiState.update {
                it.copy(errorMessage = "Masuk dengan Google terlebih dahulu untuk membuat Ruang PIN Live.")
            }
            return
        }
        cancelTimersAndObservers()
        activePlayerName = hostName.trim().ifBlank { "Host" }
        val state = _uiState.value
        val questions = QuizBanks.forExam(
            grade = state.selectedGrade,
            subjectFilter = state.subjectFilter.subject,
            questionCount = state.questionCount,
        )
        if (questions.size < 5) {
            _uiState.update { it.copy(errorMessage = "Minimal 5 soal untuk membuat ruang live.") }
            return
        }

        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            val result = repo.createRoom(
                rawHostName = activePlayerName,
                grade = state.selectedGrade,
                subjectFilter = state.subjectFilter,
                questionIds = questions.map { it.id },
                secondsPerQuestion = state.secondsPerQuestion,
                hostAlsoPlays = state.hostAlsoPlays,
            )
            result.onSuccess { room ->
                startObservingLiveRoom(room = room, isHost = true)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = err.localizedMessage ?: "Gagal membuat ruang PIN.",
                    )
                }
            }
        }
    }

    fun joinLiveRoom(pin: String, playerName: String) {
        val repo = kahootRepository
        if (repo == null || currentUserId.isNullOrBlank()) {
            _uiState.update {
                it.copy(errorMessage = "Masuk dengan Google terlebih dahulu untuk bergabung ke Ruang PIN Live.")
            }
            return
        }
        cancelTimersAndObservers()
        activePlayerName = playerName.trim().ifBlank { "Pemain" }
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            val result = repo.joinRoom(pin, activePlayerName)
            result.onSuccess { room ->
                startObservingLiveRoom(
                    room = room,
                    isHost = room.hostUserId == currentUserId,
                )
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = err.localizedMessage ?: "Gagal bergabung ke ruang PIN.",
                    )
                }
            }
        }
    }

    private fun startObservingLiveRoom(room: KahootRoom, isHost: Boolean) {
        val repo = kahootRepository ?: return
        val loadedQuestions = room.questionIds.mapNotNull { id -> QuizBanks.byId(id.toInt()) }
        lastObservedLiveStatus = null
        lastObservedLiveIndex = -1

        _uiState.update {
            it.copy(
                isLoading = false,
                errorMessage = null,
                isHost = isHost,
                selectedGrade = room.grade,
                subjectFilter = room.subjectFilter,
                secondsPerQuestion = room.secondsPerQuestion,
                questions = loadedQuestions,
                liveRoom = room,
                score = 0,
                correctCount = 0,
                streak = 0,
                maxStreak = 0,
                selectedOption = null,
                lastBreakdown = null,
                lastAnsweredCorrect = null,
                syncedResultToClass = false,
                phase = when (room.roomStatus) {
                    KahootRoomStatus.LOBBY -> KahootPhase.LIVE_LOBBY
                    KahootRoomStatus.QUESTION -> KahootPhase.LIVE_QUESTION
                    KahootRoomStatus.REVEAL -> KahootPhase.LIVE_REVEAL
                    KahootRoomStatus.FINISHED -> KahootPhase.LIVE_FINISHED
                },
            )
        }

        roomObserverJob = viewModelScope.launch {
            repo.observeRoom(room.pin).collect { latestRoom ->
                if (latestRoom == null) {
                    _uiState.update {
                        it.copy(
                            phase = KahootPhase.HUB,
                            liveRoom = null,
                            errorMessage = "Ruang PIN telah ditutup oleh host.",
                        )
                    }
                    return@collect
                }
                applyLiveRoomUpdate(latestRoom)
            }
        }

        participantsObserverJob = viewModelScope.launch {
            repo.observeParticipants(room.pin).collect { participants ->
                val me = participants.firstOrNull { it.userId == currentUserId }
                _uiState.update { state ->
                    state.copy(
                        liveParticipants = participants,
                        score = me?.score?.toInt() ?: state.score,
                        correctCount = me?.correctCount ?: state.correctCount,
                        streak = me?.streak ?: state.streak,
                    )
                }
            }
        }
    }

    private fun applyLiveRoomUpdate(room: KahootRoom) {
        val status = room.roomStatus
        val qIdx = room.currentQuestionIndex
        val statusOrIndexChanged = status != lastObservedLiveStatus || qIdx != lastObservedLiveIndex
        lastObservedLiveStatus = status
        lastObservedLiveIndex = qIdx

        val currentQuestions = _uiState.value.questions.ifEmpty {
            room.questionIds.mapNotNull { QuizBanks.byId(it.toInt()) }
        }
        val activeQ = currentQuestions.getOrNull(qIdx)
        val totalMs = room.secondsPerQuestion * 1000L

        when (status) {
            KahootRoomStatus.LOBBY -> {
                timerJob?.cancel()
                _uiState.update {
                    it.copy(
                        phase = KahootPhase.LIVE_LOBBY,
                        liveRoom = room,
                        questions = currentQuestions,
                        currentQuestionIndex = 0,
                    )
                }
            }

            KahootRoomStatus.QUESTION -> {
                if (statusOrIndexChanged && activeQ != null) {
                    timerJob?.cancel()
                    val deterministicOptions = activeQ.shuffledOptionsDeterministic(
                        seed = room.pin.hashCode().toLong() * 31L + activeQ.id,
                    )
                    _uiState.update {
                        it.copy(
                            phase = KahootPhase.LIVE_QUESTION,
                            liveRoom = room,
                            questions = currentQuestions,
                            currentQuestionIndex = qIdx,
                            currentOptions = deterministicOptions,
                            selectedOption = null,
                            lastBreakdown = null,
                            lastAnsweredCorrect = null,
                            remainingMillis = totalMs,
                            totalMillis = totalMs,
                        )
                    }
                    timerJob = viewModelScope.launch {
                        val startTime = System.currentTimeMillis()
                        while (true) {
                            val elapsed = System.currentTimeMillis() - startTime
                            val rem = (totalMs - elapsed).coerceAtLeast(0L)
                            _uiState.update { it.copy(remainingMillis = rem) }
                            if (rem <= 0L) {
                                break
                            }
                            delay(50L)
                        }
                    }
                } else {
                    _uiState.update { it.copy(liveRoom = room) }
                }
            }

            KahootRoomStatus.REVEAL -> {
                timerJob?.cancel()
                _uiState.update {
                    it.copy(
                        phase = KahootPhase.LIVE_REVEAL,
                        liveRoom = room,
                        questions = currentQuestions,
                        currentQuestionIndex = qIdx,
                    )
                }
            }

            KahootRoomStatus.FINISHED -> {
                timerJob?.cancel()
                soundEffectsPlayer.playLineClear(2)
                val state = _uiState.value
                _uiState.update {
                    it.copy(
                        phase = KahootPhase.LIVE_FINISHED,
                        liveRoom = room,
                        questions = currentQuestions,
                    )
                }
                val isParticipant = state.liveParticipants.any { it.userId == currentUserId }
                val lbRepo = leaderboardRepository
                if (lbRepo != null && !state.syncedResultToClass && isParticipant && state.score > 0) {
                    viewModelScope.launch {
                        val res = lbRepo.syncClassKahootResult(
                            grade = room.grade,
                            rawName = activePlayerName,
                            kahootScore = state.score,
                            correctAnswers = state.correctCount,
                        )
                        if (res.isSuccess) {
                            _uiState.update { it.copy(syncedResultToClass = true) }
                        }
                    }
                }
            }
        }
    }

    fun submitLiveAnswer(option: String) {
        val state = _uiState.value
        val room = state.liveRoom ?: return
        val repo = kahootRepository ?: return
        if (state.phase != KahootPhase.LIVE_QUESTION || state.selectedOption != null) return
        val question = state.currentQuestion ?: return

        val isCorrect = option == question.correctAnswer
        val newStreak = if (isCorrect) state.streak + 1 else 0
        val breakdown = KahootScoring.calculate(
            isCorrect = isCorrect,
            remainingMillis = state.remainingMillis,
            totalMillis = state.totalMillis,
            newStreak = newStreak,
        )
        if (isCorrect) {
            soundEffectsPlayer.playQuizCorrect()
        } else {
            soundEffectsPlayer.playGameOver()
        }

        _uiState.update {
            it.copy(
                selectedOption = option,
                lastAnsweredCorrect = isCorrect,
                lastBreakdown = breakdown,
                streak = newStreak,
                maxStreak = maxOf(it.maxStreak, newStreak),
            )
        }

        viewModelScope.launch {
            repo.submitAnswerScore(
                pin = room.pin,
                playerName = activePlayerName,
                questionIndex = state.currentQuestionIndex,
                isCorrect = isCorrect,
                pointsEarned = breakdown.totalPoints,
                newStreak = newStreak,
            )
        }
    }

    fun hostStartOrNextQuestion() {
        val state = _uiState.value
        val room = state.liveRoom ?: return
        val repo = kahootRepository ?: return
        if (!state.isHost) return

        viewModelScope.launch {
            when (room.roomStatus) {
                KahootRoomStatus.LOBBY -> {
                    repo.advanceRoom(room.pin, KahootRoomStatus.QUESTION, 0)
                }

                KahootRoomStatus.QUESTION -> {
                    repo.advanceRoom(room.pin, KahootRoomStatus.REVEAL, room.currentQuestionIndex)
                }

                KahootRoomStatus.REVEAL -> {
                    val nextIdx = room.currentQuestionIndex + 1
                    if (nextIdx < room.questionIds.size) {
                        repo.advanceRoom(room.pin, KahootRoomStatus.QUESTION, nextIdx)
                    } else {
                        repo.advanceRoom(room.pin, KahootRoomStatus.FINISHED, room.currentQuestionIndex)
                    }
                }

                KahootRoomStatus.FINISHED -> Unit
            }
        }
    }

    fun hostFinishEarly() {
        val state = _uiState.value
        val room = state.liveRoom ?: return
        val repo = kahootRepository ?: return
        if (!state.isHost) return
        viewModelScope.launch {
            repo.advanceRoom(
                pin = room.pin,
                nextStatus = KahootRoomStatus.FINISHED,
                nextQuestionIndex = room.currentQuestionIndex,
            )
        }
    }

    private fun QuizQuestion.shuffledOptionsDeterministic(seed: Long): List<String> =
        (listOf(correctAnswer) + distractors).shuffled(Random(seed))

    private fun cancelTimersAndObservers() {
        timerJob?.cancel()
        roomObserverJob?.cancel()
        participantsObserverJob?.cancel()
        timerJob = null
        roomObserverJob = null
        participantsObserverJob = null
    }

    override fun onCleared() {
        cancelTimersAndObservers()
        soundEffectsPlayer.release()
        super.onCleared()
    }
}
