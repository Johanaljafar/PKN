package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.KahootRepository
import com.example.data.LeaderboardRepository
import com.example.game.ClassLeaderboardUiState
import com.example.game.GameUiState
import com.example.game.GameViewModel
import com.example.game.KahootViewModel
import com.example.game.LeaderboardViewModel
import com.example.game.ThemeMode
import com.example.ui.AuthScreen
import com.example.ui.GameScreen
import com.example.ui.KahootExamScreen
import com.example.ui.LeaderboardScreen
import com.example.ui.PlayerSetupScreen
import com.example.ui.theme.BlockBlastAkidahTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class AppDestination {
    SETUP,
    GAME,
    KAHOOT,
    LEADERBOARD,
}

class MainActivity : ComponentActivity() {
    private val gameViewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val uiState by gameViewModel.uiState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val isDarkTheme = when (uiState.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
            }

            LaunchedEffect(isDarkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDarkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDarkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                )
            }

            BlockBlastAkidahTheme(darkTheme = isDarkTheme) {
                AppContent(
                    gameUiState = uiState,
                    gameViewModel = gameViewModel,
                )
            }
        }
    }
}

@Composable
private fun AppContent(
    gameUiState: GameUiState,
    gameViewModel: GameViewModel,
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isOfflineMode by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(currentUser) {
        if (currentUser != null) {
            isOfflineMode = false
        }
    }

    val user = currentUser
    when {
        user == null && !isOfflineMode -> {
            AuthScreen(
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                    isOfflineMode = false
                },
                onPlayOffline = { isOfflineMode = true },
            )
        }

        user == null -> {
            OfflineAppContent(
                gameUiState = gameUiState,
                gameViewModel = gameViewModel,
                onRequestGoogleSignIn = { isOfflineMode = false },
            )
        }

        else -> {
            val uid = user.uid
            key(uid) {
                val leaderboardViewModel: LeaderboardViewModel = viewModel(
                    key = "lb_$uid",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY]) {
                                "APPLICATION_KEY missing from CreationExtras"
                            }
                            val databaseId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(databaseId)
                            LeaderboardViewModel(
                                repository = LeaderboardRepository(db),
                                currentUserId = uid,
                                initialGrade = gameUiState.selectedGrade,
                            )
                        }
                    },
                )

                val kahootViewModel: KahootViewModel = viewModel(
                    key = "kahoot_$uid",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY]) {
                                "APPLICATION_KEY missing from CreationExtras"
                            }
                            val databaseId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(databaseId)
                            KahootViewModel(
                                application = app,
                                kahootRepository = KahootRepository(db),
                                leaderboardRepository = LeaderboardRepository(db),
                                currentUserId = uid,
                                onSoloScoreSaved = { grade, score ->
                                    gameViewModel.saveLocalKahootBest(grade, score)
                                },
                            )
                        }
                    },
                )

                val classLeaderboardState by leaderboardViewModel.classLeaderboardState.collectAsStateWithLifecycle()
                val classPlayerEntry by leaderboardViewModel.classPlayerEntry.collectAsStateWithLifecycle()
                val leaderboardGrade by leaderboardViewModel.selectedGrade.collectAsStateWithLifecycle()
                val isSavingName by leaderboardViewModel.isSavingName.collectAsStateWithLifecycle()
                val nameError by leaderboardViewModel.nameError.collectAsStateWithLifecycle()
                val kahootUiState by kahootViewModel.uiState.collectAsStateWithLifecycle()

                var currentDestination by rememberSaveable(uid) { mutableStateOf(AppDestination.SETUP) }
                var previousDestination by rememberSaveable(uid) { mutableStateOf(AppDestination.SETUP) }
                var activePlayerName by rememberSaveable(uid) { mutableStateOf("") }

                LaunchedEffect(gameUiState.selectedGrade, currentDestination) {
                    if (currentDestination != AppDestination.LEADERBOARD) {
                        leaderboardViewModel.selectGrade(gameUiState.selectedGrade)
                    }
                }

                LaunchedEffect(gameUiState.isSoundMuted) {
                    kahootViewModel.setSoundMuted(gameUiState.isSoundMuted)
                }

                LaunchedEffect(classPlayerEntry?.bestScore, classPlayerEntry?.gradeNumber) {
                    val entry = classPlayerEntry
                    if (entry != null && entry.bestScore > 0L) {
                        gameViewModel.syncCloudClassBestScore(entry.grade, entry.bestScore.toInt())
                    }
                }

                val resolvedPlayerName = activePlayerName.ifBlank {
                    classPlayerEntry?.playerName
                        ?: gameUiState.playerName.takeIf { it.isNotBlank() }
                        ?: user.displayName?.trim().orEmpty().ifBlank { "Siswa" }
                }

                when (currentDestination) {
                    AppDestination.SETUP -> {
                        PlayerSetupScreen(
                            currentUserId = uid,
                            defaultDisplayName = user.displayName ?: "",
                            selectedGrade = gameUiState.selectedGrade,
                            selectedSubject = gameUiState.quizSubject,
                            classPlayerEntry = classPlayerEntry,
                            classLeaderboardState = classLeaderboardState,
                            isSavingName = isSavingName,
                            nameError = nameError,
                            themeMode = gameUiState.themeMode,
                            quizLevelMode = gameUiState.quizLevelMode,
                            localSavedName = gameUiState.playerName,
                            onClearNameError = { leaderboardViewModel.clearNameError() },
                            onCycleThemeMode = { gameViewModel.cycleThemeMode() },
                            onSelectFase = { fase ->
                                gameViewModel.setFase(fase)
                                leaderboardViewModel.selectGrade(fase.grades.first())
                            },
                            onSelectGrade = { grade ->
                                gameViewModel.setSchoolGrade(grade)
                                leaderboardViewModel.selectGrade(grade)
                            },
                            onSelectSubject = { gameViewModel.setQuizSubject(it) },
                            onSelectQuizLevelMode = { gameViewModel.setQuizLevelMode(it) },
                            onSaveAndStartPuzzle = { chosenName ->
                                gameViewModel.saveLocalPlayerName(chosenName)
                                leaderboardViewModel.savePlayerName(
                                    name = chosenName,
                                    grade = gameUiState.selectedGrade,
                                    subject = gameUiState.quizSubject,
                                ) { savedName ->
                                    activePlayerName = savedName
                                    currentDestination = AppDestination.GAME
                                }
                            },
                            onSaveAndStartKahoot = { chosenName ->
                                gameViewModel.saveLocalPlayerName(chosenName)
                                leaderboardViewModel.savePlayerName(
                                    name = chosenName,
                                    grade = gameUiState.selectedGrade,
                                    subject = gameUiState.quizSubject,
                                ) { savedName ->
                                    activePlayerName = savedName
                                    kahootViewModel.initializeGrade(gameUiState.selectedGrade)
                                    kahootViewModel.resetToHub()
                                    currentDestination = AppDestination.KAHOOT
                                }
                            },
                            onOpenLeaderboard = { grade ->
                                leaderboardViewModel.selectGrade(grade)
                                previousDestination = AppDestination.SETUP
                                currentDestination = AppDestination.LEADERBOARD
                            },
                            onSignedOut = {
                                currentDestination = AppDestination.SETUP
                                previousDestination = AppDestination.SETUP
                                activePlayerName = ""
                            },
                        )
                    }

                    AppDestination.GAME -> {
                        GameScreen(
                            playerName = resolvedPlayerName,
                            uiState = gameUiState,
                            canPlacePiece = { piece, r, c -> gameViewModel.canPlacePiece(piece, r, c) },
                            onPlacePiece = { slot, r, c -> gameViewModel.placePiece(slot, r, c) },
                            onTapSlot = { slot -> gameViewModel.selectTraySlot(slot) },
                            onSubmitQuizAnswer = { option -> gameViewModel.submitQuizAnswer(option) },
                            onRestartGame = { gameViewModel.startNewGame() },
                            onCycleThemeMode = { gameViewModel.cycleThemeMode() },
                            onToggleSoundMute = { gameViewModel.toggleSoundMute() },
                            onCycleQuizLevelMode = { gameViewModel.cycleQuizLevelMode() },
                            onMusicActiveChanged = { active -> gameViewModel.setMusicActive(active) },
                            onEditPlayerName = { currentDestination = AppDestination.SETUP },
                            onOpenLeaderboard = {
                                leaderboardViewModel.selectGrade(gameUiState.selectedGrade)
                                previousDestination = AppDestination.GAME
                                currentDestination = AppDestination.LEADERBOARD
                            },
                            onSyncScore = { grade, subject, score, quizzes, missions ->
                                leaderboardViewModel.syncPuzzleProgress(
                                    grade = grade,
                                    subject = subject,
                                    playerName = resolvedPlayerName,
                                    score = score,
                                    quizzesCleared = quizzes,
                                    missionsCompleted = missions,
                                )
                            },
                        )
                    }

                    AppDestination.KAHOOT -> {
                        KahootExamScreen(
                            currentUserId = uid,
                            playerName = resolvedPlayerName,
                            uiState = kahootUiState,
                            onSelectGrade = { grade ->
                                kahootViewModel.setGrade(grade)
                                gameViewModel.setSchoolGrade(grade)
                            },
                            onSelectSubjectFilter = { kahootViewModel.setSubjectFilter(it) },
                            onSelectQuestionCount = { kahootViewModel.setQuestionCount(it) },
                            onSelectSecondsPerQuestion = { kahootViewModel.setSecondsPerQuestion(it) },
                            onSetHostAlsoPlays = { kahootViewModel.setHostAlsoPlays(it) },
                            onStartSoloExam = { kahootViewModel.startSoloExam(resolvedPlayerName) },
                            onCreateLiveRoom = { kahootViewModel.createLiveRoom(resolvedPlayerName) },
                            onJoinLiveRoom = { pin -> kahootViewModel.joinLiveRoom(pin, resolvedPlayerName) },
                            onSubmitSoloAnswer = { option -> kahootViewModel.submitSoloAnswer(option) },
                            onAdvanceSoloAfterReveal = { kahootViewModel.advanceSoloAfterReveal() },
                            onSubmitLiveAnswer = { option -> kahootViewModel.submitLiveAnswer(option) },
                            onHostAdvanceLiveRoom = { kahootViewModel.hostStartOrNextQuestion() },
                            onHostFinishLiveRoom = { kahootViewModel.hostFinishEarly() },
                            onResetToHub = { kahootViewModel.resetToHub() },
                            onOpenClassLeaderboard = { grade ->
                                leaderboardViewModel.selectGrade(grade)
                                previousDestination = AppDestination.KAHOOT
                                currentDestination = AppDestination.LEADERBOARD
                            },
                            onBackToSetup = { currentDestination = AppDestination.SETUP },
                            onClearError = { kahootViewModel.clearError() },
                        )
                    }

                    AppDestination.LEADERBOARD -> {
                        LeaderboardScreen(
                            currentUserId = uid,
                            selectedGrade = leaderboardGrade,
                            classLeaderboardState = classLeaderboardState,
                            onSelectGrade = { grade -> leaderboardViewModel.selectGrade(grade) },
                            onBack = { currentDestination = previousDestination },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OfflineAppContent(
    gameUiState: GameUiState,
    gameViewModel: GameViewModel,
    onRequestGoogleSignIn: () -> Unit,
) {
    val kahootViewModel: KahootViewModel = viewModel(
        key = "kahoot_offline",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                KahootViewModel(
                    application = app,
                    kahootRepository = null,
                    leaderboardRepository = null,
                    currentUserId = null,
                    onSoloScoreSaved = { grade, score ->
                        gameViewModel.saveLocalKahootBest(grade, score)
                    },
                )
            }
        },
    )

    val kahootUiState by kahootViewModel.uiState.collectAsStateWithLifecycle()
    var currentDestination by rememberSaveable { mutableStateOf(AppDestination.SETUP) }
    var previousDestination by rememberSaveable { mutableStateOf(AppDestination.SETUP) }
    var leaderboardGrade by rememberSaveable { mutableStateOf(gameUiState.selectedGrade) }

    LaunchedEffect(gameUiState.isSoundMuted) {
        kahootViewModel.setSoundMuted(gameUiState.isSoundMuted)
    }

    val resolvedPlayerName = gameUiState.playerName.ifBlank { "Siswa" }

    when (currentDestination) {
        AppDestination.SETUP -> {
            PlayerSetupScreen(
                currentUserId = "",
                defaultDisplayName = "Siswa",
                selectedGrade = gameUiState.selectedGrade,
                selectedSubject = gameUiState.quizSubject,
                classPlayerEntry = null,
                classLeaderboardState = ClassLeaderboardUiState.Success(gameUiState.selectedGrade, emptyList()),
                isSavingName = false,
                nameError = null,
                themeMode = gameUiState.themeMode,
                quizLevelMode = gameUiState.quizLevelMode,
                onClearNameError = {},
                onCycleThemeMode = { gameViewModel.cycleThemeMode() },
                onSelectFase = { fase -> gameViewModel.setFase(fase) },
                onSelectGrade = { grade -> gameViewModel.setSchoolGrade(grade) },
                onSelectSubject = { gameViewModel.setQuizSubject(it) },
                onSelectQuizLevelMode = { gameViewModel.setQuizLevelMode(it) },
                onSaveAndStartPuzzle = { chosenName ->
                    gameViewModel.saveLocalPlayerName(chosenName)
                    currentDestination = AppDestination.GAME
                },
                onSaveAndStartKahoot = { chosenName ->
                    gameViewModel.saveLocalPlayerName(chosenName)
                    kahootViewModel.initializeGrade(gameUiState.selectedGrade)
                    kahootViewModel.resetToHub()
                    currentDestination = AppDestination.KAHOOT
                },
                onOpenLeaderboard = { grade ->
                    leaderboardGrade = grade
                    previousDestination = AppDestination.SETUP
                    currentDestination = AppDestination.LEADERBOARD
                },
                onSignedOut = onRequestGoogleSignIn,
                isOfflineMode = true,
                localSavedName = gameUiState.playerName,
                localPuzzleBestScore = gameUiState.bestScoresByGrade[gameUiState.selectedGrade] ?: 0,
                localKahootBestScore = gameUiState.kahootBestByGrade[gameUiState.selectedGrade] ?: 0,
                onRequestGoogleSignIn = onRequestGoogleSignIn,
            )
        }

        AppDestination.GAME -> {
            GameScreen(
                playerName = resolvedPlayerName,
                uiState = gameUiState,
                canPlacePiece = { piece, r, c -> gameViewModel.canPlacePiece(piece, r, c) },
                onPlacePiece = { slot, r, c -> gameViewModel.placePiece(slot, r, c) },
                onTapSlot = { slot -> gameViewModel.selectTraySlot(slot) },
                onSubmitQuizAnswer = { option -> gameViewModel.submitQuizAnswer(option) },
                onRestartGame = { gameViewModel.startNewGame() },
                onCycleThemeMode = { gameViewModel.cycleThemeMode() },
                onToggleSoundMute = { gameViewModel.toggleSoundMute() },
                onCycleQuizLevelMode = { gameViewModel.cycleQuizLevelMode() },
                onMusicActiveChanged = { active -> gameViewModel.setMusicActive(active) },
                onEditPlayerName = { currentDestination = AppDestination.SETUP },
                onOpenLeaderboard = {
                    leaderboardGrade = gameUiState.selectedGrade
                    previousDestination = AppDestination.GAME
                    currentDestination = AppDestination.LEADERBOARD
                },
                onSyncScore = { _, _, _, _, _ -> },
            )
        }

        AppDestination.KAHOOT -> {
            KahootExamScreen(
                currentUserId = "",
                playerName = resolvedPlayerName,
                uiState = kahootUiState,
                onSelectGrade = { grade ->
                    kahootViewModel.setGrade(grade)
                    gameViewModel.setSchoolGrade(grade)
                },
                onSelectSubjectFilter = { kahootViewModel.setSubjectFilter(it) },
                onSelectQuestionCount = { kahootViewModel.setQuestionCount(it) },
                onSelectSecondsPerQuestion = { kahootViewModel.setSecondsPerQuestion(it) },
                onSetHostAlsoPlays = { kahootViewModel.setHostAlsoPlays(it) },
                onStartSoloExam = { kahootViewModel.startSoloExam(resolvedPlayerName) },
                onCreateLiveRoom = { kahootViewModel.createLiveRoom(resolvedPlayerName) },
                onJoinLiveRoom = { pin -> kahootViewModel.joinLiveRoom(pin, resolvedPlayerName) },
                onSubmitSoloAnswer = { option -> kahootViewModel.submitSoloAnswer(option) },
                onAdvanceSoloAfterReveal = { kahootViewModel.advanceSoloAfterReveal() },
                onSubmitLiveAnswer = { option -> kahootViewModel.submitLiveAnswer(option) },
                onHostAdvanceLiveRoom = { kahootViewModel.hostStartOrNextQuestion() },
                onHostFinishLiveRoom = { kahootViewModel.hostFinishEarly() },
                onResetToHub = { kahootViewModel.resetToHub() },
                onOpenClassLeaderboard = { grade ->
                    leaderboardGrade = grade
                    previousDestination = AppDestination.KAHOOT
                    currentDestination = AppDestination.LEADERBOARD
                },
                onBackToSetup = { currentDestination = AppDestination.SETUP },
                onClearError = { kahootViewModel.clearError() },
                onRequestGoogleSignIn = onRequestGoogleSignIn,
            )
        }

        AppDestination.LEADERBOARD -> {
            LeaderboardScreen(
                currentUserId = "",
                selectedGrade = leaderboardGrade,
                classLeaderboardState = ClassLeaderboardUiState.Success(leaderboardGrade, emptyList()),
                onSelectGrade = { grade -> leaderboardGrade = grade },
                onBack = { currentDestination = previousDestination },
                localPlayerName = resolvedPlayerName,
                localPuzzleBest = gameUiState.bestScoresByGrade[leaderboardGrade] ?: 0,
                localKahootBest = gameUiState.kahootBestByGrade[leaderboardGrade] ?: 0,
                onRequestGoogleSignIn = onRequestGoogleSignIn,
            )
        }
    }
}
