package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.QuestionLevel
import com.example.data.QuizSubject
import com.example.data.SchoolGrade
import com.example.game.BlockPiece
import com.example.game.GameUiState
import com.example.game.QuizLevelMode
import com.example.game.ThemeMode
import com.example.ui.components.ActiveDragState
import com.example.ui.components.AkidahGlossarySheet
import com.example.ui.components.AkidahQuizDialog
import com.example.ui.components.BoardMetrics
import com.example.ui.components.DraggedPieceOverlay
import com.example.ui.components.GameBoard
import com.example.ui.components.GameOverDialog
import com.example.ui.components.PieceTray
import com.example.ui.components.batikBackdrop
import com.example.ui.theme.LocalAkidahColors

@Composable
fun GameScreen(
    playerName: String,
    uiState: GameUiState,
    canPlacePiece: (BlockPiece, Int, Int) -> Boolean,
    onPlacePiece: (slotIndex: Int, row: Int, col: Int) -> Unit,
    onTapSlot: (slotIndex: Int) -> Unit,
    onSubmitQuizAnswer: (String) -> Unit,
    onRestartGame: () -> Unit,
    onCycleThemeMode: () -> Unit,
    onToggleSoundMute: () -> Unit,
    onCycleQuizLevelMode: () -> Unit,
    onMusicActiveChanged: (Boolean) -> Unit,
    onEditPlayerName: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onSyncScore: (grade: SchoolGrade, subject: QuizSubject, score: Int, quizzesCleared: Int, missionsCompleted: Int) -> Unit,
) {
    var boardMetrics by remember { mutableStateOf(BoardMetrics()) }
    var activeDrag by remember { mutableStateOf<ActiveDragState?>(null) }
    var showGlossary by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            onMusicActiveChanged(true)
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> onMusicActiveChanged(true)
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> onMusicActiveChanged(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            onMusicActiveChanged(false)
        }
    }

    BackHandler(enabled = !showGlossary && uiState.activeQuiz == null) {
        onEditPlayerName()
    }

    LaunchedEffect(
        uiState.selectedGrade,
        uiState.quizSubject,
        uiState.score,
        uiState.quizzesCleared,
        uiState.missionsCompleted,
    ) {
        if (uiState.score > 0 || uiState.quizzesCleared > 0 || uiState.missionsCompleted > 0) {
            onSyncScore(
                uiState.selectedGrade,
                uiState.quizSubject,
                uiState.score,
                uiState.quizzesCleared,
                uiState.missionsCompleted,
            )
        }
    }

    val previewCells: Set<Int> = remember(activeDrag) {
        val drag = activeDrag
        val anchor = drag?.snappedAnchor
        if (drag != null && anchor != null) {
            drag.piece.cells.map { (anchor.first + it.row) * GameUiState.BOARD_SIZE + (anchor.second + it.col) }.toSet()
        } else {
            emptySet()
        }
    }

    val headerBadge = "${uiState.selectedFase.label} · ${uiState.selectedGrade.shortLabel} · ${uiState.quizSubject.label} · $playerName"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .batikBackdrop(questionLevel = uiState.currentQuestionLevel),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            val isWideScreen = maxWidth >= 680.dp

            if (isWideScreen) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 980.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    HeaderBar(
                        badgeText = headerBadge,
                        themeMode = uiState.themeMode,
                        isSoundMuted = uiState.isSoundMuted,
                        onEditPlayerName = onEditPlayerName,
                        onOpenLeaderboard = onOpenLeaderboard,
                        onToggleSoundMute = onToggleSoundMute,
                        onCycleThemeMode = onCycleThemeMode,
                        onOpenGlossary = { showGlossary = true },
                        onRestartGame = onRestartGame,
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            GameBoard(
                                board = uiState.board,
                                clearingCells = uiState.clearingCells,
                                previewCells = previewCells,
                                previewColorIndex = activeDrag?.piece?.colorIndex,
                                isTapPlacementEnabled = uiState.selectedSlotIndex != null && !uiState.isInputLocked,
                                onBoardMetricsChanged = { boardMetrics = it },
                                onCellTap = { r, c ->
                                    val slot = uiState.selectedSlotIndex ?: return@GameBoard
                                    onPlacePiece(slot, r, c)
                                },
                                modifier = Modifier.widthIn(max = 430.dp),
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            ScoreAndMissionSection(
                                score = uiState.score,
                                bestScore = uiState.bestScore,
                                missionProgress = uiState.missionProgress,
                                missionTarget = uiState.missionTarget,
                                quizLevelMode = uiState.quizLevelMode,
                                currentQuestionLevel = uiState.currentQuestionLevel,
                                comboBanner = uiState.comboBanner,
                                onCycleQuizLevelMode = onCycleQuizLevelMode,
                            )
                            PieceTray(
                                pieces = uiState.trayPieces,
                                selectedSlotIndex = uiState.selectedSlotIndex,
                                activeDragSlotIndex = activeDrag?.slotIndex,
                                isInputLocked = uiState.isInputLocked,
                                boardMetrics = boardMetrics,
                                canPlacePiece = canPlacePiece,
                                onDragUpdated = { activeDrag = it },
                                onDropPiece = { slot, r, c -> onPlacePiece(slot, r, c) },
                                onTapSlot = onTapSlot,
                            )
                            Text(
                                text = stringResource(R.string.drag_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 460.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        HeaderBar(
                            badgeText = headerBadge,
                            themeMode = uiState.themeMode,
                            isSoundMuted = uiState.isSoundMuted,
                            onEditPlayerName = onEditPlayerName,
                            onOpenLeaderboard = onOpenLeaderboard,
                            onToggleSoundMute = onToggleSoundMute,
                            onCycleThemeMode = onCycleThemeMode,
                            onOpenGlossary = { showGlossary = true },
                            onRestartGame = onRestartGame,
                        )

                        ScoreAndMissionSection(
                            score = uiState.score,
                            bestScore = uiState.bestScore,
                            missionProgress = uiState.missionProgress,
                            missionTarget = uiState.missionTarget,
                            quizLevelMode = uiState.quizLevelMode,
                            currentQuestionLevel = uiState.currentQuestionLevel,
                            comboBanner = uiState.comboBanner,
                            onCycleQuizLevelMode = onCycleQuizLevelMode,
                        )
                    }

                    GameBoard(
                        board = uiState.board,
                        clearingCells = uiState.clearingCells,
                        previewCells = previewCells,
                        previewColorIndex = activeDrag?.piece?.colorIndex,
                        isTapPlacementEnabled = uiState.selectedSlotIndex != null && !uiState.isInputLocked,
                        onBoardMetricsChanged = { boardMetrics = it },
                        onCellTap = { r, c ->
                            val slot = uiState.selectedSlotIndex ?: return@GameBoard
                            onPlacePiece(slot, r, c)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        PieceTray(
                            pieces = uiState.trayPieces,
                            selectedSlotIndex = uiState.selectedSlotIndex,
                            activeDragSlotIndex = activeDrag?.slotIndex,
                            isInputLocked = uiState.isInputLocked,
                            boardMetrics = boardMetrics,
                            canPlacePiece = canPlacePiece,
                            onDragUpdated = { activeDrag = it },
                            onDropPiece = { slot, r, c -> onPlacePiece(slot, r, c) },
                            onTapSlot = onTapSlot,
                        )
                        Text(
                            text = stringResource(R.string.drag_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Root-level floating dragged block overlay
        activeDrag?.let { drag ->
            DraggedPieceOverlay(
                dragState = drag,
                boardMetrics = boardMetrics,
            )
        }

        // Quiz Modal
        uiState.activeQuiz?.let { quiz ->
            AkidahQuizDialog(
                quiz = quiz,
                onSelectOption = onSubmitQuizAnswer,
            )
        }

        // Game Over Modal
        uiState.gameOverReason?.let { reason ->
            GameOverDialog(
                reason = reason,
                score = uiState.score,
                bestScore = uiState.bestScore,
                quizzesCleared = uiState.quizzesCleared,
                missionsCompleted = uiState.missionsCompleted,
                onPlayAgain = onRestartGame,
                onOpenLeaderboard = onOpenLeaderboard,
            )
        }

        // Bank Soal Study Sheet
        if (showGlossary) {
            AkidahGlossarySheet(
                initialSubject = uiState.quizSubject,
                initialGrade = uiState.selectedGrade,
                onDismiss = { showGlossary = false },
            )
        }
    }
}

@Composable
private fun HeaderBar(
    badgeText: String,
    themeMode: ThemeMode,
    isSoundMuted: Boolean,
    onEditPlayerName: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onToggleSoundMute: () -> Unit,
    onCycleThemeMode: () -> Unit,
    onOpenGlossary: () -> Unit,
    onRestartGame: () -> Unit,
) {
    val akidahColors = LocalAkidahColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineSmall,
                color = akidahColors.gold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clickable(onClick = onEditPlayerName)
                    .padding(vertical = 2.dp)
                    .testTag("edit_player_name_button"),
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = stringResource(R.string.action_edit_player_name),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp),
                )
            }
        }

        IconButton(
            onClick = onOpenLeaderboard,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("leaderboard_button"),
        ) {
            Icon(
                imageVector = Icons.Filled.Leaderboard,
                contentDescription = stringResource(R.string.action_open_leaderboard),
                tint = akidahColors.gold,
            )
        }

        IconButton(
            onClick = onOpenGlossary,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("glossary_button"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                contentDescription = stringResource(R.string.action_open_glossary),
                tint = MaterialTheme.colorScheme.primary,
            )
        }

        IconButton(
            onClick = onToggleSoundMute,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("sound_toggle_button"),
        ) {
            Icon(
                imageVector = if (isSoundMuted) {
                    Icons.AutoMirrored.Filled.VolumeOff
                } else {
                    Icons.AutoMirrored.Filled.VolumeUp
                },
                contentDescription = stringResource(
                    if (isSoundMuted) R.string.action_unmute_sound else R.string.action_mute_sound,
                ),
                tint = if (isSoundMuted) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.primary
                },
            )
        }

        IconButton(
            onClick = onCycleThemeMode,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("theme_toggle_button"),
        ) {
            Icon(
                imageVector = when (themeMode) {
                    ThemeMode.SYSTEM -> Icons.Filled.BrightnessAuto
                    ThemeMode.DARK -> Icons.Filled.DarkMode
                    ThemeMode.LIGHT -> Icons.Filled.LightMode
                },
                contentDescription = stringResource(R.string.action_toggle_theme),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        IconButton(
            onClick = onRestartGame,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("restart_button"),
        ) {
            Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = stringResource(R.string.action_restart),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ScoreAndMissionSection(
    score: Int,
    bestScore: Int,
    missionProgress: Int,
    missionTarget: Int,
    quizLevelMode: QuizLevelMode,
    currentQuestionLevel: QuestionLevel,
    comboBanner: String?,
    onCycleQuizLevelMode: () -> Unit,
) {
    val akidahColors = LocalAkidahColors.current
    val progressFraction by animateFloatAsState(
        targetValue = (missionProgress.toFloat() / missionTarget.coerceAtLeast(1)).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 300),
        label = "missionProgress",
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ScoreCard(
                label = stringResource(R.string.label_score),
                value = score,
                icon = Icons.Filled.Star,
                accentColor = MaterialTheme.colorScheme.primary,
                testTag = "score_card",
                modifier = Modifier.weight(1f),
            )
            ScoreCard(
                label = stringResource(R.string.label_best),
                value = bestScore,
                icon = Icons.Filled.EmojiEvents,
                accentColor = akidahColors.gold,
                testTag = "best_score_card",
                modifier = Modifier.weight(1f),
            )
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("mission_card"),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.label_mission_format, missionTarget, missionProgress),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    AnimatedVisibility(
                        visible = comboBanner != null,
                        enter = fadeIn() + scaleIn(),
                        exit = fadeOut() + scaleOut(),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = akidahColors.goldContainer,
                        ) {
                            Text(
                                text = comboBanner.orEmpty(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = akidahColors.gold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                    val (levelBg, levelFg) = when (currentQuestionLevel) {
                        QuestionLevel.LEVEL_1 -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
                        QuestionLevel.LEVEL_2 -> akidahColors.goldContainer to akidahColors.gold
                        QuestionLevel.LEVEL_3 -> MaterialTheme.colorScheme.error.copy(alpha = 0.14f) to MaterialTheme.colorScheme.error
                    }
                    val pillText = if (quizLevelMode == QuizLevelMode.PROGRESSIVE) {
                        "${currentQuestionLevel.displayLabel()} · Auto"
                    } else {
                        currentQuestionLevel.displayLabel()
                    }
                    Surface(
                        onClick = onCycleQuizLevelMode,
                        shape = RoundedCornerShape(50),
                        color = levelBg,
                        modifier = Modifier.testTag("game_level_pill"),
                    ) {
                        Text(
                            text = pillText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = levelFg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(50)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ScoreCard(
    label: String,
    value: Int,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: androidx.compose.ui.graphics.Color,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
        tonalElevation = 2.dp,
        modifier = modifier.testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
