package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CurriculumFase
import com.example.data.ExamSubjectFilter
import com.example.data.KahootParticipant
import com.example.data.KahootRoomStatus
import com.example.data.QuizQuestion
import com.example.data.SchoolGrade
import com.example.game.KahootPhase
import com.example.game.KahootUiState
import com.example.ui.components.batikBackdrop
import com.example.ui.theme.LocalAkidahColors
import kotlin.math.ceil

private data class KahootTileStyle(
    val symbol: String,
    val bgColor: Color,
)

private val KAHOOT_TILE_STYLES = listOf(
    KahootTileStyle("▲", Color(0xFFD62839)), // Crimson
    KahootTileStyle("◆", Color(0xFF1565C0)), // Royal Blue
    KahootTileStyle("●", Color(0xFFD97706)), // Golden Amber
    KahootTileStyle("■", Color(0xFF1B7F5C)), // Emerald
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KahootExamScreen(
    currentUserId: String,
    playerName: String,
    uiState: KahootUiState,
    onSelectGrade: (SchoolGrade) -> Unit,
    onSelectSubjectFilter: (ExamSubjectFilter) -> Unit,
    onSelectQuestionCount: (Int) -> Unit,
    onSelectSecondsPerQuestion: (Int) -> Unit,
    onSetHostAlsoPlays: (Boolean) -> Unit,
    onStartSoloExam: () -> Unit,
    onCreateLiveRoom: () -> Unit,
    onJoinLiveRoom: (String) -> Unit,
    onSubmitSoloAnswer: (String) -> Unit,
    onAdvanceSoloAfterReveal: () -> Unit,
    onSubmitLiveAnswer: (String) -> Unit,
    onHostAdvanceLiveRoom: () -> Unit,
    onHostFinishLiveRoom: () -> Unit,
    onResetToHub: () -> Unit,
    onOpenClassLeaderboard: (SchoolGrade) -> Unit,
    onBackToSetup: () -> Unit,
    onClearError: () -> Unit,
    onRequestGoogleSignIn: () -> Unit = {},
) {
    var showLeaveConfirm by rememberSaveable { mutableStateOf(false) }

    val isActiveSession = uiState.phase in setOf(
        KahootPhase.SOLO_COUNTDOWN,
        KahootPhase.SOLO_QUESTION,
        KahootPhase.SOLO_REVEAL,
        KahootPhase.LIVE_LOBBY,
        KahootPhase.LIVE_QUESTION,
        KahootPhase.LIVE_REVEAL,
    )

    BackHandler {
        if (isActiveSession) {
            showLeaveConfirm = true
        } else if (uiState.phase != KahootPhase.HUB) {
            onResetToHub()
        } else {
            onBackToSetup()
        }
    }

    val akidahColors = LocalAkidahColors.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .batikBackdrop(),
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        titleContentColor = akidahColors.gold,
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                if (isActiveSession) {
                                    showLeaveConfirm = true
                                } else if (uiState.phase != KahootPhase.HUB) {
                                    onResetToHub()
                                } else {
                                    onBackToSetup()
                                }
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("kahoot_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.action_back),
                                tint = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    },
                    title = {
                        Column {
                            Text(
                                text = stringResource(R.string.kahoot_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = akidahColors.gold,
                            )
                            Text(
                                text = "${uiState.selectedGrade.fase.label} · ${uiState.selectedGrade.label} · $playerName",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                    actions = {
                        if (uiState.phase != KahootPhase.HUB) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFF46178F),
                                modifier = Modifier.padding(end = 12.dp),
                            ) {
                                Text(
                                    text = "${uiState.score} pts",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFFFFD166),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                )
                            }
                        }
                    },
                )
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .testTag("kahoot_screen"),
                contentAlignment = Alignment.TopCenter,
            ) {
                when (uiState.phase) {
                    KahootPhase.HUB -> KahootHubContent(
                        uiState = uiState,
                        isOfflineMode = currentUserId.isBlank(),
                        onSelectGrade = onSelectGrade,
                        onSelectSubjectFilter = onSelectSubjectFilter,
                        onSelectQuestionCount = onSelectQuestionCount,
                        onSelectSecondsPerQuestion = onSelectSecondsPerQuestion,
                        onSetHostAlsoPlays = onSetHostAlsoPlays,
                        onStartSoloExam = onStartSoloExam,
                        onCreateLiveRoom = onCreateLiveRoom,
                        onJoinLiveRoom = onJoinLiveRoom,
                        onClearError = onClearError,
                        onRequestGoogleSignIn = onRequestGoogleSignIn,
                    )

                    KahootPhase.SOLO_COUNTDOWN -> KahootCountdownContent(
                        countdown = uiState.readyCountdown,
                        grade = uiState.selectedGrade,
                        questionCount = uiState.questions.size,
                    )

                    KahootPhase.SOLO_QUESTION, KahootPhase.SOLO_REVEAL -> {
                        val question = uiState.currentQuestion
                        if (question != null) {
                            KahootQuestionStage(
                                question = question,
                                questionIndex = uiState.currentQuestionIndex,
                                totalQuestions = uiState.questions.size,
                                options = uiState.currentOptions,
                                selectedOption = uiState.selectedOption,
                                isReveal = uiState.phase == KahootPhase.SOLO_REVEAL,
                                remainingMillis = uiState.remainingMillis,
                                totalMillis = uiState.totalMillis,
                                streak = uiState.streak,
                                lastBreakdown = uiState.lastBreakdown,
                                lastAnsweredCorrect = uiState.lastAnsweredCorrect,
                                onSelectOption = onSubmitSoloAnswer,
                                footerContent = {
                                    if (uiState.phase == KahootPhase.SOLO_REVEAL) {
                                        Button(
                                            onClick = onAdvanceSoloAfterReveal,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .minimumInteractiveComponentSize()
                                                .testTag("kahoot_next_button"),
                                        ) {
                                            Text(
                                                text = if (uiState.currentQuestionIndex + 1 < uiState.questions.size) {
                                                    "Soal Berikutnya"
                                                } else {
                                                    "Lihat Hasil Ujian"
                                                },
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            )
                                        }
                                    }
                                },
                            )
                        }
                    }

                    KahootPhase.SOLO_FINISHED -> KahootSoloSummaryContent(
                        uiState = uiState,
                        isOfflineMode = currentUserId.isBlank(),
                        onPlayAgain = onStartSoloExam,
                        onOpenLeaderboard = { onOpenClassLeaderboard(uiState.selectedGrade) },
                        onBackToHub = onResetToHub,
                    )

                    KahootPhase.LIVE_LOBBY -> LiveLobbyContent(
                        uiState = uiState,
                        currentUserId = currentUserId,
                        onHostStart = onHostAdvanceLiveRoom,
                    )

                    KahootPhase.LIVE_QUESTION, KahootPhase.LIVE_REVEAL -> {
                        val room = uiState.liveRoom
                        val question = uiState.currentQuestion
                        if (room != null && question != null) {
                            val isReveal = uiState.phase == KahootPhase.LIVE_REVEAL
                            val canAnswer = !uiState.isHost || uiState.hostAlsoPlays
                            KahootQuestionStage(
                                question = question,
                                questionIndex = uiState.currentQuestionIndex,
                                totalQuestions = uiState.questions.size,
                                options = uiState.currentOptions,
                                selectedOption = uiState.selectedOption,
                                isReveal = isReveal,
                                remainingMillis = uiState.remainingMillis,
                                totalMillis = uiState.totalMillis,
                                streak = uiState.streak,
                                lastBreakdown = uiState.lastBreakdown,
                                lastAnsweredCorrect = uiState.lastAnsweredCorrect,
                                optionsEnabled = canAnswer && !isReveal && uiState.selectedOption == null,
                                onSelectOption = onSubmitLiveAnswer,
                                footerContent = {
                                    LiveRoomControlsFooter(
                                        isHost = uiState.isHost,
                                        isReveal = isReveal,
                                        roomPin = room.pin,
                                        questionIndex = uiState.currentQuestionIndex,
                                        totalQuestions = uiState.questions.size,
                                        participants = uiState.liveParticipants,
                                        currentUserId = currentUserId,
                                        onHostAdvance = onHostAdvanceLiveRoom,
                                        onHostFinish = onHostFinishLiveRoom,
                                    )
                                },
                            )
                        }
                    }

                    KahootPhase.LIVE_FINISHED -> LiveFinishedContent(
                        uiState = uiState,
                        currentUserId = currentUserId,
                        onOpenLeaderboard = { onOpenClassLeaderboard(uiState.selectedGrade) },
                        onBackToHub = onResetToHub,
                    )
                }
            }
        }
    }

    if (showLeaveConfirm) {
        AlertDialog(
            onDismissRequest = { showLeaveConfirm = false },
            title = { Text("Keluar dari Ujian Bareng?") },
            text = { Text("Progres sesi ujian yang sedang berlangsung akan dihentikan.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLeaveConfirm = false
                        onResetToHub()
                    },
                ) {
                    Text("Keluar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveConfirm = false }) {
                    Text("Lanjut Ujian")
                }
            },
        )
    }
}

@Composable
private fun KahootHubContent(
    uiState: KahootUiState,
    isOfflineMode: Boolean,
    onSelectGrade: (SchoolGrade) -> Unit,
    onSelectSubjectFilter: (ExamSubjectFilter) -> Unit,
    onSelectQuestionCount: (Int) -> Unit,
    onSelectSecondsPerQuestion: (Int) -> Unit,
    onSetHostAlsoPlays: (Boolean) -> Unit,
    onStartSoloExam: () -> Unit,
    onCreateLiveRoom: () -> Unit,
    onJoinLiveRoom: (String) -> Unit,
    onClearError: () -> Unit,
    onRequestGoogleSignIn: () -> Unit,
) {
    val akidahColors = LocalAkidahColors.current
    var pinInput by rememberSaveable { mutableStateOf("") }
    val selectedFase = uiState.selectedGrade.fase

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (uiState.errorMessage != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = uiState.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onClearError) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Tutup",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }

        // Configuration Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            border = BorderStroke(1.5.dp, akidahColors.gold.copy(alpha = 0.65f)),
            tonalElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = null,
                        tint = Color(0xFF46178F),
                        modifier = Modifier.size(24.dp),
                    )
                    Text(
                        text = "Pengaturan Soal Ujian",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                // Fase chips
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CurriculumFase.entries) { fase ->
                        FilterChip(
                            selected = selectedFase == fase,
                            onClick = {
                                if (selectedFase != fase) {
                                    onSelectGrade(fase.grades.first())
                                }
                            },
                            label = { Text("${fase.label} (${fase.gradeRangeLabel})") },
                            modifier = Modifier.testTag("kahoot_fase_${fase.id}"),
                        )
                    }
                }

                // Grade chips
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(selectedFase.grades) { grade ->
                        FilterChip(
                            selected = uiState.selectedGrade == grade,
                            onClick = { onSelectGrade(grade) },
                            label = { Text(grade.label) },
                            modifier = Modifier.testTag("kahoot_grade_${grade.id}"),
                        )
                    }
                }

                // Subject chips
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ExamSubjectFilter.entries) { filter ->
                        FilterChip(
                            selected = uiState.subjectFilter == filter,
                            onClick = { onSelectSubjectFilter(filter) },
                            label = { Text(filter.label) },
                            modifier = Modifier.testTag("kahoot_subject_${filter.id}"),
                        )
                    }
                }

                // Question count & seconds
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Jumlah Soal",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(5, 10, 15).forEach { count ->
                                FilterChip(
                                    selected = uiState.questionCount == count,
                                    onClick = { onSelectQuestionCount(count) },
                                    label = { Text("$count") },
                                )
                            }
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Timer / Soal",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(15, 20, 30).forEach { sec ->
                                FilterChip(
                                    selected = uiState.secondsPerQuestion == sec,
                                    onClick = { onSelectSecondsPerQuestion(sec) },
                                    label = { Text("${sec}d") },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Card 1: Solo Kahoot Exam
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF46178F),
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Ujian Mandiri (Solo Timed)",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
                Text(
                    text = "${uiState.questionCount} soal ${uiState.selectedGrade.label} · ${uiState.secondsPerQuestion} detik/soal · Bonus kecepatan & streak langsung masuk ke Peringkat ${uiState.selectedGrade.label}!",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.88f),
                )
                Button(
                    onClick = onStartSoloExam,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFFD166),
                        contentColor = Color(0xFF1F1638),
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("kahoot_start_solo_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Mulai Ujian Mandiri",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }

        // Card 2: Live PIN Room (Host or Join)
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
            tonalElevation = 3.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Groups,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "Ruang PIN Live (Bareng Teman / Kelas)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                if (isOfflineMode) {
                    Text(
                        text = stringResource(R.string.kahoot_live_offline_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = onRequestGoogleSignIn,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("kahoot_offline_signin_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Login,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.auth_google_button))
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Host juga ikut menjawab soal",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = uiState.hostAlsoPlays,
                            onCheckedChange = onSetHostAlsoPlays,
                        )
                    }

                    Button(
                        onClick = onCreateLiveRoom,
                        enabled = !uiState.isLoading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("kahoot_create_room_button"),
                    ) {
                        if (uiState.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.AddCircleOutline,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Buat Ruang PIN (${uiState.selectedGrade.label})")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = { next ->
                                pinInput = next.filter { it.isDigit() }.take(6)
                                onClearError()
                            },
                            label = { Text("Masukkan 6 digit PIN") },
                            placeholder = { Text("Contoh: 482910") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("kahoot_pin_input"),
                        )
                        OutlinedButton(
                            onClick = { onJoinLiveRoom(pinInput) },
                            enabled = !uiState.isLoading && pinInput.length == 6,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("kahoot_join_room_button"),
                        ) {
                            Text("Gabung")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KahootCountdownContent(
    countdown: Int,
    grade: SchoolGrade,
    questionCount: Int,
) {
    val akidahColors = LocalAkidahColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFF46178F),
            border = BorderStroke(2.dp, akidahColors.gold),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
        ) {
            Column(
                modifier = Modifier.padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = "Siap Ujian ${grade.label}!",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFFFFD166),
                )
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.16f),
                    modifier = Modifier.size(110.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = countdown.toString(),
                            fontSize = 52.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                        )
                    }
                }
                Text(
                    text = "$questionCount soal siap dimulai · Jawab cepat untuk poin maksimal!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun KahootQuestionStage(
    question: QuizQuestion,
    questionIndex: Int,
    totalQuestions: Int,
    options: List<String>,
    selectedOption: String?,
    isReveal: Boolean,
    remainingMillis: Long,
    totalMillis: Long,
    streak: Int,
    lastBreakdown: com.example.data.KahootPointsBreakdown?,
    lastAnsweredCorrect: Boolean?,
    optionsEnabled: Boolean = !isReveal && selectedOption == null,
    onSelectOption: (String) -> Unit,
    footerContent: @Composable () -> Unit,
) {
    val akidahColors = LocalAkidahColors.current
    val remainingSec = ceil(remainingMillis.coerceAtLeast(0L) / 1000.0).toInt()
    val progress by animateFloatAsState(
        targetValue = (remainingMillis.toFloat() / totalMillis.coerceAtLeast(1L)).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 80),
        label = "kahootTimer",
    )
    val timerColor by animateColorAsState(
        targetValue = when {
            remainingSec <= 5 -> Color(0xFFD62839)
            remainingSec <= 10 -> Color(0xFFD97706)
            else -> Color(0xFF1B7F5C)
        },
        label = "kahootTimerColor",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 620.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Question Meta & Timer Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Text(
                    text = "Soal ${questionIndex + 1}/$totalQuestions",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                )
            }
            if (streak >= 2) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFD97706),
                ) {
                    Text(
                        text = "${streak}x Streak!",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Surface(
                shape = RoundedCornerShape(50),
                color = timerColor.copy(alpha = 0.16f),
                border = BorderStroke(1.5.dp, timerColor),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Timer,
                        contentDescription = null,
                        tint = timerColor,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "${remainingSec}d",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = timerColor,
                    )
                }
            }
        }

        LinearProgressIndicator(
            progress = { if (isReveal) 0f else progress },
            color = timerColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .height(9.dp)
                .clip(RoundedCornerShape(50)),
        )

        // Question Prompt Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            border = BorderStroke(1.5.dp, akidahColors.gold.copy(alpha = 0.7f)),
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = "${question.grade.label} · ${question.subject.label}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Text(
                            text = question.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                Text(
                    text = question.prompt,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        // Reveal / Feedback Banner
        if (isReveal || selectedOption != null) {
            val isCorrect = lastAnsweredCorrect == true
            val bannerColor = when {
                selectedOption == null && isReveal -> MaterialTheme.colorScheme.surfaceVariant
                isCorrect -> Color(0xFF1B7F5C)
                else -> Color(0xFFD62839)
            }
            val bannerTextColor = if (selectedOption == null && isReveal) {
                MaterialTheme.colorScheme.onSurface
            } else {
                Color.White
            }
            val title = when {
                selectedOption == null && isReveal -> "Waktu Habis! Jawaban: ${question.correctAnswer}"
                isCorrect -> "Benar! +${lastBreakdown?.totalPoints ?: 0} poin"
                selectedOption == "" -> "Waktu Habis! Jawaban: ${question.correctAnswer}"
                else -> "Kurang Tepat! Jawaban: ${question.correctAnswer}"
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = bannerColor,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = bannerTextColor,
                    )
                    if (isCorrect && lastBreakdown != null) {
                        Text(
                            text = "Dasar +${lastBreakdown.basePoints} · Kecepatan +${lastBreakdown.speedBonus}" +
                                if (lastBreakdown.streakBonus > 0) " · Streak +${lastBreakdown.streakBonus}" else "",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.9f),
                        )
                    }
                }
            }
        }

        // 2x2 Classic Kahoot Colored Tiles
        val rows = options.chunked(2)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            rows.forEachIndexed { rowIdx, pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    pair.forEachIndexed { colIdx, option ->
                        val tileIdx = rowIdx * 2 + colIdx
                        val style = KAHOOT_TILE_STYLES[tileIdx % KAHOOT_TILE_STYLES.size]
                        val isChosen = selectedOption == option
                        val isCorrectOption = option == question.correctAnswer
                        val showOutcome = isReveal || selectedOption != null

                        val cardColor = when {
                            !showOutcome -> style.bgColor
                            isCorrectOption -> Color(0xFF1B7F5C)
                            isChosen -> Color(0xFF9E1B24)
                            else -> style.bgColor.copy(alpha = 0.35f)
                        }
                        val border = when {
                            showOutcome && isCorrectOption -> BorderStroke(3.dp, Color(0xFFFFD166))
                            showOutcome && isChosen -> BorderStroke(2.dp, Color.White)
                            else -> null
                        }

                        Surface(
                            onClick = { if (optionsEnabled) onSelectOption(option) },
                            enabled = optionsEnabled,
                            shape = RoundedCornerShape(16.dp),
                            color = cardColor,
                            border = border,
                            shadowElevation = if (showOutcome && !isCorrectOption && !isChosen) 0.dp else 4.dp,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 104.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("kahoot_tile_$tileIdx"),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = style.symbol,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White.copy(alpha = 0.92f),
                                    )
                                    if (showOutcome && (isCorrectOption || isChosen)) {
                                        Icon(
                                            imageVector = if (isCorrectOption) {
                                                Icons.Filled.CheckCircle
                                            } else {
                                                Icons.Filled.Close
                                            },
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = option,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                )
                            }
                        }
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        footerContent()
    }
}

@Composable
private fun KahootSoloSummaryContent(
    uiState: KahootUiState,
    isOfflineMode: Boolean,
    onPlayAgain: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onBackToHub: () -> Unit,
) {
    val akidahColors = LocalAkidahColors.current
    val total = uiState.questions.size.coerceAtLeast(1)
    val accuracy = (uiState.correctCount * 100) / total

    LazyColumn(
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp),
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF46178F),
                border = BorderStroke(2.dp, akidahColors.gold),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = Color(0xFFFFD166),
                        modifier = Modifier.size(52.dp),
                    )
                    Text(
                        text = "Ujian Selesai!",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                    Text(
                        text = "${uiState.score} Poin",
                        fontSize = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFFFD166),
                    )
                    Text(
                        text = "Benar ${uiState.correctCount}/$total ($accuracy%) · Max Streak ${uiState.maxStreak}x",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.92f),
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.18f),
                    ) {
                        Text(
                            text = when {
                                isOfflineMode -> "Skor tersimpan lokal di perangkat (${uiState.selectedGrade.label})"
                                uiState.syncedResultToClass -> "Tersimpan di Peringkat ${uiState.selectedGrade.label}"
                                else -> "Menyimpan ke Peringkat ${uiState.selectedGrade.label}…"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onOpenLeaderboard,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.Filled.Leaderboard, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Peringkat ${uiState.selectedGrade.shortLabel}")
                }
                Button(
                    onClick = onPlayAgain,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ujian Lagi")
                }
            }
        }

        item {
            TextButton(
                onClick = onBackToHub,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Kembali ke Menu Ujian Bareng")
            }
        }

        item {
            Text(
                text = "Evaluasi Jawaban",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = akidahColors.gold,
            )
        }

        itemsIndexed(uiState.soloHistory) { idx, item ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                border = BorderStroke(
                    1.dp,
                    if (item.isCorrect) Color(0xFF1B7F5C).copy(alpha = 0.6f) else Color(0xFFD62839).copy(alpha = 0.6f),
                ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Soal ${idx + 1}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (item.isCorrect) Color(0xFF1B7F5C) else Color(0xFFD62839),
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "+${item.pointsEarned} pts",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = akidahColors.gold,
                        )
                    }
                    Text(
                        text = item.question.prompt,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Kunci: ${item.question.correctAnswer}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFF1B7F5C),
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveLobbyContent(
    uiState: KahootUiState,
    currentUserId: String,
    onHostStart: () -> Unit,
) {
    val room = uiState.liveRoom ?: return
    val akidahColors = LocalAkidahColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 580.dp)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF46178F),
            border = BorderStroke(2.dp, akidahColors.gold),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "PIN RUANG LIVE",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.85f),
                )
                Text(
                    text = room.pin,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 6.sp,
                    color = Color(0xFFFFD166),
                    modifier = Modifier.testTag("kahoot_live_pin_display"),
                )
                Text(
                    text = "${room.grade.label} · ${room.subjectFilter.label} · ${room.questionIds.size} soal",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White,
                )
                Text(
                    text = "Host: ${room.hostName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.85f),
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Peserta Bergabung (${uiState.liveParticipants.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
                if (uiState.liveParticipants.isEmpty()) {
                    Text(
                        text = "Bagikan 6 digit PIN di atas kepada siswa/teman untuk bergabung.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(uiState.liveParticipants, key = { it.userId }) { p ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (p.userId == currentUserId) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                },
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = p.playerName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (p.userId == currentUserId) {
                                        Text(
                                            text = "Kamu",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (uiState.isHost) {
            Button(
                onClick = onHostStart,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("kahoot_host_start_button"),
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Mulai Ujian Sekarang")
            }
        } else {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("Menunggu host memulai ujian…")
                }
            }
        }
    }
}

@Composable
private fun LiveRoomControlsFooter(
    isHost: Boolean,
    isReveal: Boolean,
    roomPin: String,
    questionIndex: Int,
    totalQuestions: Int,
    participants: List<KahootParticipant>,
    currentUserId: String,
    onHostAdvance: () -> Unit,
    onHostFinish: () -> Unit,
) {
    val answeredCount = participants.count { it.lastAnsweredIndex >= questionIndex }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (isReveal && participants.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Klasemen Sementara · PIN $roomPin",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    participants.take(5).forEachIndexed { idx, p ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "#${idx + 1}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.width(32.dp),
                            )
                            Text(
                                text = p.playerName + if (p.userId == currentUserId) " (Kamu)" else "",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${p.score} pts",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = LocalAkidahColors.current.gold,
                            )
                        }
                    }
                }
            }
        }

        if (isHost) {
            Text(
                text = "Peserta menjawab soal ini: $answeredCount / ${participants.size}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onHostFinish,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Text("Akhiri")
                }
                Button(
                    onClick = onHostAdvance,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("kahoot_host_next_button"),
                ) {
                    Text(
                        when {
                            !isReveal -> "Tampilkan Jawaban"
                            questionIndex + 1 < totalQuestions -> "Soal Berikutnya"
                            else -> "Selesai & Lihat Podium"
                        },
                    )
                }
            }
        } else if (!isReveal) {
            Text(
                text = "PIN $roomPin · Menunggu host menampilkan pembahasan…",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun LiveFinishedContent(
    uiState: KahootUiState,
    currentUserId: String,
    onOpenLeaderboard: () -> Unit,
    onBackToHub: () -> Unit,
) {
    val akidahColors = LocalAkidahColors.current
    val participants = uiState.liveParticipants

    LazyColumn(
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp),
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF46178F),
                border = BorderStroke(2.dp, akidahColors.gold),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = Color(0xFFFFD166),
                        modifier = Modifier.size(50.dp),
                    )
                    Text(
                        text = "Podium Ruang ${uiState.liveRoom?.pin.orEmpty()}",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                    Text(
                        text = "${uiState.selectedGrade.label} · ${participants.size} Peserta",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFFFD166),
                    )
                }
            }
        }

        itemsIndexed(participants, key = { _, p -> p.userId }) { idx, p ->
            val isMe = p.userId == currentUserId
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isMe) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                } else {
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                },
                border = BorderStroke(
                    width = if (isMe) 1.5.dp else 1.dp,
                    color = if (isMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "#${idx + 1}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (idx == 0) akidahColors.gold else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.width(38.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = p.playerName + if (isMe) " (Kamu)" else "",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = "${p.correctCount} benar · Streak ${p.streak}x",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = "${p.score} pts",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = akidahColors.gold,
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onOpenLeaderboard,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize(),
                ) {
                    Text("Peringkat ${uiState.selectedGrade.shortLabel}")
                }
                Button(
                    onClick = onBackToHub,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize(),
                ) {
                    Text("Selesai")
                }
            }
        }
    }
}
