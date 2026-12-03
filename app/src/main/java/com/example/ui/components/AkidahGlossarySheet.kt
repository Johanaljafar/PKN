package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CurriculumFase
import com.example.data.QuestionLevel
import com.example.data.QuizBanks
import com.example.data.QuizSubject
import com.example.data.SchoolGrade
import com.example.ui.theme.LocalAkidahColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AkidahGlossarySheet(
    initialSubject: QuizSubject = QuizSubject.PANCASILA,
    initialGrade: SchoolGrade = SchoolGrade.KELAS_7,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedFase by remember(initialGrade) { mutableStateOf(initialGrade.fase) }
    var selectedGrade by remember(initialGrade) { mutableStateOf(initialGrade) }
    var selectedSubject by remember(initialSubject) { mutableStateOf(initialSubject) }
    var selectedLevel by remember { mutableStateOf<QuestionLevel?>(null) }

    val gradeQuestions = remember(selectedGrade, selectedSubject) {
        QuizBanks.byGradeAndSubject(selectedGrade, selectedSubject)
    }
    val filteredQuestions = remember(gradeQuestions, selectedLevel) {
        gradeQuestions.filter { q ->
            selectedLevel == null || q.level == selectedLevel
        }
    }
    val akidahColors = LocalAkidahColors.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
                .testTag("glossary_sheet"),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.glossary_title, "${selectedGrade.label} · ${selectedSubject.label}"),
                        style = MaterialTheme.typography.headlineSmall,
                        color = akidahColors.gold,
                    )
                    Text(
                        text = "${selectedFase.label} (${selectedFase.jenjang}) · ${gradeQuestions.size} soal ${selectedSubject.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("close_glossary_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.action_close),
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Fase filter row
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(CurriculumFase.entries) { fase ->
                    FilterChip(
                        selected = selectedFase == fase,
                        onClick = {
                            if (selectedFase != fase) {
                                selectedFase = fase
                                selectedGrade = fase.grades.first()
                            }
                        },
                        label = { Text("${fase.label} (${fase.gradeRangeLabel})") },
                        modifier = Modifier.testTag("glossary_fase_${fase.id}"),
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            // Kelas inside selected Fase
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(selectedFase.grades) { grade ->
                    FilterChip(
                        selected = selectedGrade == grade,
                        onClick = { selectedGrade = grade },
                        label = { Text("${grade.label} (${QuizBanks.byGrade(grade).size})") },
                        modifier = Modifier.testTag("glossary_grade_${grade.id}"),
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            // Subject filter row (Pancasila / UUD & NKRI)
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(QuizSubject.entries) { subject ->
                    FilterChip(
                        selected = selectedSubject == subject,
                        onClick = { selectedSubject = subject },
                        label = {
                            Text("${subject.label} (${QuizBanks.byGradeAndSubject(selectedGrade, subject).size})")
                        },
                        modifier = Modifier.testTag("glossary_subject_${subject.id}"),
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            // Level filter row
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    FilterChip(
                        selected = selectedLevel == null,
                        onClick = { selectedLevel = null },
                        label = { Text("Semua Level") },
                        modifier = Modifier.testTag("glossary_level_all"),
                    )
                }
                items(QuestionLevel.entries) { level ->
                    FilterChip(
                        selected = selectedLevel == level,
                        onClick = { selectedLevel = level },
                        label = { Text(level.displayLabel()) },
                        modifier = Modifier.testTag("glossary_level_${level.number}"),
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.height(370.dp),
            ) {
                items(filteredQuestions, key = { it.id }) { item ->
                    val (levelBg, levelFg) = when (item.level) {
                        QuestionLevel.LEVEL_1 -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
                        QuestionLevel.LEVEL_2 -> akidahColors.goldContainer to akidahColors.gold
                        QuestionLevel.LEVEL_3 -> MaterialTheme.colorScheme.error.copy(alpha = 0.14f) to MaterialTheme.colorScheme.error
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                        ),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = levelBg,
                                ) {
                                    Text(
                                        text = item.level.displayLabel(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = levelFg,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                                Text(
                                    text = "${item.grade.shortLabel} · ${item.category}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Text(
                                text = item.prompt,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Jawaban: ${item.correctAnswer}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = akidahColors.gold,
                            )
                        }
                    }
                }
            }
        }
    }
}
