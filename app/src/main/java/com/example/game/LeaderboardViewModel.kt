package com.example.game

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ClassLeaderboardEntry
import com.example.data.LeaderboardRepository
import com.example.data.QuizSubject
import com.example.data.SchoolGrade
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

sealed interface ClassLeaderboardUiState {
    data object Loading : ClassLeaderboardUiState
    data class Success(val grade: SchoolGrade, val entries: List<ClassLeaderboardEntry>) : ClassLeaderboardUiState
    data class Error(val message: String) : ClassLeaderboardUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class LeaderboardViewModel(
    private val repository: LeaderboardRepository,
    val currentUserId: String,
    initialGrade: SchoolGrade = SchoolGrade.KELAS_7,
) : ViewModel() {

    private val _selectedGrade = MutableStateFlow(initialGrade)
    val selectedGrade: StateFlow<SchoolGrade> = _selectedGrade.asStateFlow()

    val classLeaderboardState: StateFlow<ClassLeaderboardUiState> =
        _selectedGrade
            .flatMapLatest { grade ->
                repository.observeClassLeaderboard(grade)
                    .map<List<ClassLeaderboardEntry>, ClassLeaderboardUiState> { entries ->
                        ClassLeaderboardUiState.Success(grade = grade, entries = entries)
                    }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing ${grade.id} leaderboard", rootError)
                        emit(ClassLeaderboardUiState.Error(rootError.localizedMessage ?: "Gagal memuat papan skor kelas"))
                    }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = ClassLeaderboardUiState.Loading,
            )

    val classPlayerEntry: StateFlow<ClassLeaderboardEntry?> =
        _selectedGrade
            .flatMapLatest { grade ->
                repository.observeClassPlayerEntry(currentUserId, grade)
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        Log.w(TAG, "Error observing ${grade.id} player entry", firestoreError ?: error)
                        emit(null)
                    }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = null,
            )

    private val _isSavingName = MutableStateFlow(false)
    val isSavingName: StateFlow<Boolean> = _isSavingName.asStateFlow()

    private val _nameError = MutableStateFlow<String?>(null)
    val nameError: StateFlow<String?> = _nameError.asStateFlow()

    fun selectGrade(grade: SchoolGrade) {
        _selectedGrade.value = grade
    }

    fun savePlayerName(
        name: String,
        grade: SchoolGrade,
        subject: QuizSubject,
        onSaved: (String) -> Unit,
    ) {
        val trimmed = name.trim()
        if (trimmed.length !in LeaderboardRepository.MIN_NAME_LENGTH..LeaderboardRepository.MAX_NAME_LENGTH) {
            _nameError.value =
                "Nama pemain harus ${LeaderboardRepository.MIN_NAME_LENGTH}–${LeaderboardRepository.MAX_NAME_LENGTH} karakter."
            return
        }
        _nameError.value = null
        _isSavingName.value = true
        viewModelScope.launch {
            val classResult = withTimeoutOrNull(4_500L) {
                val result = repository.saveClassPlayerName(trimmed, grade)
                if (subject != QuizSubject.BHINNEKA_TUNGGAL_IKA) {
                    repository.savePlayerName(trimmed, subject)
                }
                result
            }
            _isSavingName.value = false
            if (classResult == null) {
                onSaved(trimmed)
                return@launch
            }
            classResult.onSuccess {
                onSaved(trimmed)
            }.onFailure { err ->
                val firestoreCode = generateSequence<Throwable>(err) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                    ?.code
                if (firestoreCode == FirebaseFirestoreException.Code.UNAVAILABLE ||
                    firestoreCode == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED
                ) {
                    onSaved(trimmed)
                } else {
                    _nameError.value = err.localizedMessage ?: "Gagal menyimpan nama pemain."
                }
            }
        }
    }

    fun clearNameError() {
        _nameError.value = null
    }

    fun syncPuzzleProgress(
        grade: SchoolGrade,
        subject: QuizSubject,
        playerName: String,
        score: Int,
        quizzesCleared: Int,
        missionsCompleted: Int,
    ) {
        if (playerName.isBlank()) return
        viewModelScope.launch {
            repository.syncClassPuzzleProgress(
                grade = grade,
                subject = subject,
                rawName = playerName,
                score = score,
                quizzesCleared = quizzesCleared,
                missionsCompleted = missionsCompleted,
            )
            if (subject != QuizSubject.BHINNEKA_TUNGGAL_IKA) {
                repository.syncProgress(
                    subject = subject,
                    rawName = playerName,
                    score = score,
                    quizzesCleared = quizzesCleared,
                    missionsCompleted = missionsCompleted,
                )
            }
        }
    }

    fun syncKahootResult(
        grade: SchoolGrade,
        playerName: String,
        kahootScore: Int,
        correctAnswers: Int,
    ) {
        if (playerName.isBlank()) return
        viewModelScope.launch {
            repository.syncClassKahootResult(
                grade = grade,
                rawName = playerName,
                kahootScore = kahootScore,
                correctAnswers = correctAnswers,
            )
        }
    }

    private companion object {
        const val TAG = "LeaderboardVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
