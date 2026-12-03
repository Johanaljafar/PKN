package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.QuestionLevel
import com.example.game.ActiveQuizState
import com.example.game.GameOverReason
import com.example.ui.theme.LocalAkidahColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AkidahQuizDialog(
    quiz: ActiveQuizState,
    onSelectOption: (String) -> Unit,
) {
    val akidahColors = LocalAkidahColors.current
    val answered = quiz.selectedOption != null

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("quiz_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(2.dp, akidahColors.gold),
            tonalElevation = 8.dp,
            shadowElevation = 12.dp,
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = if (quiz.missionCompleted) {
                            Icons.Filled.EmojiEvents
                        } else {
                            Icons.Filled.AutoAwesome
                        },
                        contentDescription = null,
                        tint = akidahColors.gold,
                        modifier = Modifier.size(24.dp),
                    )
                    Text(
                        text = stringResource(
                            if (quiz.missionCompleted) R.string.quiz_title_mission else R.string.quiz_title_clear,
                        ),
                        style = MaterialTheme.typography.headlineSmall,
                        color = akidahColors.gold,
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val (levelBg, levelFg) = when (quiz.question.level) {
                        QuestionLevel.LEVEL_1 -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
                        QuestionLevel.LEVEL_2 -> akidahColors.goldContainer to akidahColors.gold
                        QuestionLevel.LEVEL_3 -> MaterialTheme.colorScheme.error.copy(alpha = 0.14f) to MaterialTheme.colorScheme.error
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = "${quiz.question.fase.label} · ${quiz.question.grade.label}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = levelBg,
                        modifier = Modifier.testTag("quiz_level_badge"),
                    ) {
                        Text(
                            text = "${quiz.question.subject.label} · ${quiz.question.level.displayLabel()} · +${quiz.question.level.bonusPoints}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = levelFg,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Text(
                            text = quiz.question.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.quiz_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(Modifier.height(14.dp))
                Text(
                    text = quiz.question.prompt,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Spacer(Modifier.height(12.dp))

                quiz.options.forEachIndexed { index, option ->
                    val isSelected = quiz.selectedOption == option
                    val isCorrectOption = option == quiz.question.correctAnswer

                    val containerColor = when {
                        !answered -> Color.Transparent
                        isCorrectOption -> akidahColors.success
                        isSelected -> MaterialTheme.colorScheme.error
                        else -> Color.Transparent
                    }
                    val contentColor = when {
                        !answered -> MaterialTheme.colorScheme.onSurface
                        isCorrectOption || isSelected -> Color.White
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    val borderColor = when {
                        !answered -> MaterialTheme.colorScheme.outline
                        isCorrectOption -> akidahColors.success
                        isSelected -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    }

                    OutlinedButton(
                        onClick = { if (!answered) onSelectOption(option) },
                        enabled = !answered || isCorrectOption || isSelected,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(2.dp, borderColor),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = containerColor,
                            contentColor = contentColor,
                            disabledContainerColor = containerColor,
                            disabledContentColor = contentColor,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("quiz_option_$index"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = option,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                modifier = Modifier.weight(1f),
                            )
                            if (answered && (isCorrectOption || isSelected)) {
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    imageVector = if (isCorrectOption) {
                                        Icons.Filled.CheckCircle
                                    } else {
                                        Icons.Filled.Close
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }

                if (answered) {
                    Spacer(Modifier.height(10.dp))
                    val feedbackText = if (quiz.isCorrect == true) {
                        stringResource(R.string.quiz_correct_feedback, quiz.question.level.bonusPoints)
                    } else {
                        stringResource(R.string.quiz_wrong_feedback, quiz.question.correctAnswer)
                    }
                    val feedbackColor = if (quiz.isCorrect == true) {
                        akidahColors.success
                    } else {
                        MaterialTheme.colorScheme.error
                    }
                    Text(
                        text = feedbackText,
                        style = MaterialTheme.typography.labelLarge,
                        color = feedbackColor,
                    )
                }
            }
        }
    }
}

@Composable
fun GameOverDialog(
    reason: GameOverReason,
    score: Int,
    bestScore: Int,
    quizzesCleared: Int,
    missionsCompleted: Int,
    onPlayAgain: () -> Unit,
    onOpenLeaderboard: () -> Unit,
) {
    val akidahColors = LocalAkidahColors.current
    val reasonText = when (reason) {
        GameOverReason.NoSpaceLeft -> stringResource(R.string.game_over_no_space)
        is GameOverReason.WrongQuizAnswer -> stringResource(
            R.string.game_over_wrong_answer,
            reason.correctAnswer,
        )
    }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .testTag("game_over_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(2.dp, akidahColors.gold),
            tonalElevation = 8.dp,
            shadowElevation = 12.dp,
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
            ) {
                Text(
                    text = stringResource(R.string.game_over_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = akidahColors.gold,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = reasonText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(14.dp),
                        )
                        .padding(14.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.game_over_summary, score, bestScore),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(
                                R.string.game_over_quiz_stats,
                                quizzesCleared,
                                missionsCompleted,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onOpenLeaderboard,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("game_over_leaderboard_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Leaderboard,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Peringkat",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }

                    Button(
                        onClick = onPlayAgain,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("play_again_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Replay,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_play_again),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}
