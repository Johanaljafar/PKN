package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.game.GameUiState
import com.example.ui.theme.BlockPalette
import com.example.ui.theme.LocalAkidahColors

data class BoardMetrics(
    val gridTopLeftInRoot: Offset = Offset.Zero,
    val cellStepPx: Float = 0f,
    val cellSizePx: Float = 0f,
)

@Composable
fun GameBoard(
    board: List<List<Int>>,
    clearingCells: Set<Int>,
    previewCells: Set<Int>,
    previewColorIndex: Int?,
    isTapPlacementEnabled: Boolean,
    onBoardMetricsChanged: (BoardMetrics) -> Unit,
    onCellTap: (row: Int, col: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val akidahColors = LocalAkidahColors.current
    val density = LocalDensity.current
    val gapDp = 3.5.dp
    val innerPadDp = 6.dp

    Surface(
        modifier = modifier
            .aspectRatio(1f)
            .testTag("game_board"),
        shape = RoundedCornerShape(16.dp),
        color = akidahColors.boardFrame,
        tonalElevation = 4.dp,
        shadowElevation = 6.dp,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadDp)
                .onGloballyPositioned { coords ->
                    val topLeft = coords.positionInRoot()
                    val widthPx = coords.size.width.toFloat()
                    val gapPx = with(density) { gapDp.toPx() }
                    val n = GameUiState.BOARD_SIZE
                    val cellSizePx = (widthPx - gapPx * (n - 1)) / n
                    val cellStepPx = cellSizePx + gapPx
                    onBoardMetricsChanged(
                        BoardMetrics(
                            gridTopLeftInRoot = topLeft,
                            cellStepPx = cellStepPx,
                            cellSizePx = cellSizePx,
                        ),
                    )
                },
        ) {
            val totalWidth = maxWidth
            val n = GameUiState.BOARD_SIZE
            val cellSize = (totalWidth - gapDp * (n - 1)) / n

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(gapDp),
            ) {
                for (r in 0 until n) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(gapDp),
                    ) {
                        for (c in 0 until n) {
                            val cellIndex = r * n + c
                            val value = board[r][c]
                            val isClearing = cellIndex in clearingCells
                            val isPreview = cellIndex in previewCells

                            BoardCellView(
                                colorIndex = value,
                                isClearing = isClearing,
                                isPreview = isPreview,
                                previewColorIndex = previewColorIndex,
                                emptyColor = akidahColors.emptyCell,
                                previewBorderColor = MaterialTheme.colorScheme.primary,
                                isTapEnabled = isTapPlacementEnabled,
                                cellDescription = "Kotak baris ${r + 1} kolom ${c + 1}",
                                onClick = { onCellTap(r, c) },
                                modifier = Modifier.size(cellSize),
                            )
                        }
                    }
                }
            }

            LineClearParticleOverlay(
                board = board,
                clearingCells = clearingCells,
                gapDp = gapDp,
                goldColor = akidahColors.gold,
                primaryColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("line_clear_particles"),
            )
        }
    }
}

@Composable
private fun BoardCellView(
    colorIndex: Int,
    isClearing: Boolean,
    isPreview: Boolean,
    previewColorIndex: Int?,
    emptyColor: Color,
    previewBorderColor: Color,
    isTapEnabled: Boolean,
    cellDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clearScale by animateFloatAsState(
        targetValue = if (isClearing) 0.1f else 1f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "clearScale",
    )
    val clearAlpha by animateFloatAsState(
        targetValue = if (isClearing) 0f else 1f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "clearAlpha",
    )

    val shape = RoundedCornerShape(6.dp)
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .clip(shape)
            .background(emptyColor)
            .then(
                if (isTapEnabled) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            )
            .semantics { contentDescription = cellDescription },
    ) {
        if (colorIndex > 0) {
            val blockColor = BlockPalette.getOrElse(colorIndex - 1) { BlockPalette.first() }
            BlockTile(
                color = blockColor,
                cornerRadius = 6.dp,
                modifier = Modifier
                    .fillMaxSize()
                    .scale(clearScale)
                    .alpha(clearAlpha),
            )
        } else if (isPreview) {
            val previewTint = previewColorIndex
                ?.let { BlockPalette.getOrElse(it - 1) { previewBorderColor } }
                ?: previewBorderColor
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .background(previewTint.copy(alpha = 0.36f))
                    .border(width = 2.5.dp, color = previewBorderColor, shape = shape),
            )
        }
    }
}
