package com.example.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ClassLeaderboardEntry
import com.example.data.CurriculumFase
import com.example.data.SchoolGrade
import com.example.game.ClassLeaderboardUiState
import com.example.ui.components.batikBackdrop
import com.example.ui.theme.LocalAkidahColors

private enum class LeaderboardMetricFilter(val label: String) {
    OVERALL("Skor Tertinggi"),
    PUZZLE("Puzzle PKN"),
    KAHOOT("Ujian Bareng"),
    ;

    fun scoreFor(entry: ClassLeaderboardEntry): Long = when (this) {
        OVERALL -> entry.bestScore
        PUZZLE -> maxOf(entry.pancasilaBestScore, entry.uudNkriBestScore, entry.bhinnekaBestScore)
        KAHOOT -> entry.kahootBestScore
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeaderboardScreen(
    currentUserId: String,
    selectedGrade: SchoolGrade,
    classLeaderboardState: ClassLeaderboardUiState,
    onSelectGrade: (SchoolGrade) -> Unit,
    onBack: () -> Unit,
    localPlayerName: String = "",
    localPuzzleBest: Int = 0,
    localKahootBest: Int = 0,
    onRequestGoogleSignIn: () -> Unit = {},
) {
    BackHandler(onBack = onBack)

    var metricFilter by rememberSaveable { mutableStateOf(LeaderboardMetricFilter.OVERALL) }
    val selectedFase = selectedGrade.fase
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
                            onClick = onBack,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("leaderboard_back_button"),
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
                                text = stringResource(R.string.leaderboard_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = akidahColors.gold,
                            )
                            Text(
                                text = "${selectedFase.label} · ${selectedGrade.label} (${selectedFase.jenjang})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                    actions = {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.padding(end = 12.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Public,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = selectedGrade.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    },
                )
            },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .testTag("leaderboard_screen"),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Fase Selector
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp),
                ) {
                    items(CurriculumFase.entries) { fase ->
                        val isSelected = selectedFase == fase
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                if (selectedFase != fase) {
                                    onSelectGrade(fase.grades.first())
                                }
                            },
                            label = { Text("${fase.label} (${fase.gradeRangeLabel})") },
                            modifier = Modifier.testTag("leaderboard_fase_${fase.id}"),
                        )
                    }
                }

                // Class (Kelas) Selector inside chosen Fase
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        selectedFase.grades.forEach { grade ->
                            val isSelected = selectedGrade == grade
                            Surface(
                                onClick = { onSelectGrade(grade) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    Color.Transparent
                                },
                                border = if (isSelected) {
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                                } else {
                                    null
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("leaderboard_tab_${grade.id}"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.School,
                                        contentDescription = null,
                                        tint = if (isSelected) akidahColors.gold else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = grade.label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                // Mode filter (Skor Tertinggi / Puzzle / Kahoot)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp),
                ) {
                    items(LeaderboardMetricFilter.entries) { filter ->
                        FilterChip(
                            selected = metricFilter == filter,
                            onClick = { metricFilter = filter },
                            leadingIcon = if (filter == LeaderboardMetricFilter.KAHOOT) {
                                {
                                    Icon(
                                        imageVector = Icons.Filled.Bolt,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            } else {
                                null
                            },
                            label = { Text(filter.label) },
                            modifier = Modifier.testTag("leaderboard_metric_${filter.name.lowercase()}"),
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    if (currentUserId.isBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                                border = BorderStroke(1.5.dp, akidahColors.gold.copy(alpha = 0.6f)),
                                modifier = Modifier.widthIn(max = 460.dp),
                            ) {
                                Column(
                                    modifier = Modifier.padding(22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.EmojiEvents,
                                        contentDescription = null,
                                        tint = akidahColors.gold,
                                        modifier = Modifier.size(46.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.leaderboard_offline_title),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Text(
                                                text = "${localPlayerName.ifBlank { "Siswa" }} · ${selectedGrade.label}",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            )
                                            Text(
                                                text = "Skor Puzzle Terbaik: $localPuzzleBest · Ujian Mandiri Terbaik: $localKahootBest",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            )
                                        }
                                    }
                                    Text(
                                        text = stringResource(R.string.leaderboard_offline_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Button(
                                        onClick = onRequestGoogleSignIn,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .testTag("leaderboard_offline_signin_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Login,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(stringResource(R.string.auth_google_button))
                                    }
                                }
                            }
                        }
                    } else {
                        when (classLeaderboardState) {
                        ClassLeaderboardUiState.Loading -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    CircularProgressIndicator()
                                    Text(
                                        text = stringResource(R.string.leaderboard_loading),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        is ClassLeaderboardUiState.Error -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                                    modifier = Modifier.widthIn(max = 460.dp),
                                ) {
                                    Text(
                                        text = classLeaderboardState.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.error,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(20.dp),
                                    )
                                }
                            }
                        }

                        is ClassLeaderboardUiState.Success -> {
                            val sortedEntries = classLeaderboardState.entries
                                .filter { metricFilter == LeaderboardMetricFilter.OVERALL || metricFilter.scoreFor(it) > 0L || it.userId == currentUserId }
                                .sortedWith(
                                    compareByDescending<ClassLeaderboardEntry> { metricFilter.scoreFor(it) }
                                        .thenByDescending { it.quizzesCleared },
                                )

                            if (sortedEntries.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                        border = BorderStroke(1.dp, akidahColors.gold.copy(alpha = 0.45f)),
                                        modifier = Modifier.widthIn(max = 420.dp),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(24.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.EmojiEvents,
                                                contentDescription = null,
                                                tint = akidahColors.gold,
                                                modifier = Modifier.size(44.dp),
                                            )
                                            Text(
                                                text = stringResource(R.string.leaderboard_empty, selectedGrade.label),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center,
                                            )
                                        }
                                    }
                                }
                            } else {
                                val myIndex = sortedEntries.indexOfFirst { it.userId == currentUserId }
                                val topThree = sortedEntries.take(3)

                                LazyColumn(
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .widthIn(max = 600.dp)
                                        .testTag("leaderboard_list"),
                                ) {
                                    if (topThree.isNotEmpty()) {
                                        item(key = "${selectedGrade.id}_${metricFilter.name}_podium") {
                                            PodiumShowcase(
                                                topEntries = topThree,
                                                currentUserId = currentUserId,
                                                scoreSelector = { metricFilter.scoreFor(it) },
                                            )
                                        }
                                    }

                                    if (myIndex >= 0) {
                                        item(key = "${selectedGrade.id}_${metricFilter.name}_my_rank") {
                                            val mine = sortedEntries[myIndex]
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.WorkspacePremium,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.size(20.dp),
                                                    )
                                                    Spacer(Modifier.width(8.dp))
                                                    Text(
                                                        text = stringResource(
                                                            R.string.leaderboard_your_rank,
                                                            selectedGrade.label,
                                                            myIndex + 1,
                                                            sortedEntries.size,
                                                        ),
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                    Text(
                                                        text = metricFilter.scoreFor(mine).toString(),
                                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    itemsIndexed(
                                        items = sortedEntries,
                                        key = { _, item -> "${selectedGrade.id}_${metricFilter.name}_${item.userId}" },
                                    ) { index, entry ->
                                        ClassLeaderboardEntryRow(
                                            rank = index + 1,
                                            entry = entry,
                                            displayedScore = metricFilter.scoreFor(entry),
                                            metricLabel = metricFilter.label,
                                            isCurrentUser = entry.userId == currentUserId,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    }
                }
            }
        }
    }
}

@Composable
private fun PodiumShowcase(
    topEntries: List<ClassLeaderboardEntry>,
    currentUserId: String,
    scoreSelector: (ClassLeaderboardEntry) -> Long,
) {
    val akidahColors = LocalAkidahColors.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.93f),
        border = BorderStroke(1.5.dp, akidahColors.gold.copy(alpha = 0.65f)),
        tonalElevation = 3.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            val orderedSlots = buildList {
                if (topEntries.size >= 2) add(2 to topEntries[1])
                add(1 to topEntries[0])
                if (topEntries.size >= 3) add(3 to topEntries[2])
            }
            orderedSlots.forEach { (rank, entry) ->
                PodiumCard(
                    rank = rank,
                    entry = entry,
                    displayedScore = scoreSelector(entry),
                    isCurrentUser = entry.userId == currentUserId,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun PodiumCard(
    rank: Int,
    entry: ClassLeaderboardEntry,
    displayedScore: Long,
    isCurrentUser: Boolean,
    modifier: Modifier = Modifier,
) {
    val medalColor = when (rank) {
        1 -> Color(0xFFE0B64A)
        2 -> Color(0xFFA5B2BE)
        else -> Color(0xFFCD7F4B)
    }
    val badgeSize = if (rank == 1) 46.dp else 38.dp

    Column(
        modifier = modifier.padding(top = if (rank == 1) 0.dp else 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = medalColor,
            modifier = Modifier.size(badgeSize),
            shadowElevation = if (rank == 1) 4.dp else 1.dp,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "#$rank",
                    style = if (rank == 1) {
                        MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    } else {
                        MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    },
                    color = Color(0xFF17201C),
                )
            }
        }
        Text(
            text = entry.playerName.ifBlank { "Siswa" },
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = if (isCurrentUser) FontWeight.Bold else FontWeight.SemiBold,
            ),
            color = if (isCurrentUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Surface(
            shape = RoundedCornerShape(50),
            color = medalColor.copy(alpha = 0.2f),
        ) {
            Text(
                text = displayedScore.toString(),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = LocalAkidahColors.current.gold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
            )
        }
    }
}

@Composable
private fun ClassLeaderboardEntryRow(
    rank: Int,
    entry: ClassLeaderboardEntry,
    displayedScore: Long,
    metricLabel: String,
    isCurrentUser: Boolean,
) {
    val akidahColors = LocalAkidahColors.current
    val rankBg = when (rank) {
        1 -> Color(0xFFE0B64A)
        2 -> Color(0xFFA5B2BE)
        3 -> Color(0xFFCD7F4B)
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val rankFg = if (rank <= 3) Color(0xFF17201C) else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isCurrentUser) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.62f)
        } else {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
        },
        border = BorderStroke(
            width = if (isCurrentUser) 1.5.dp else 1.dp,
            color = if (isCurrentUser) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
            },
        ),
        tonalElevation = if (isCurrentUser) 3.dp else 1.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = rankBg,
                modifier = Modifier.size(36.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = rank.toString(),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = rankFg,
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = entry.playerName.ifBlank { "Siswa" },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (isCurrentUser) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primary,
                        ) {
                            Text(
                                text = stringResource(R.string.leaderboard_you_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Text(
                    text = stringResource(
                        R.string.leaderboard_entry_stats,
                        entry.kahootBestScore,
                        entry.quizzesCleared,
                        entry.examsCompleted,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = displayedScore.toString(),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = akidahColors.gold,
                )
                Text(
                    text = metricLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
