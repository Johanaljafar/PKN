package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.game.BlockPiece
import com.example.game.CellOffset
import com.example.ui.theme.BlockPalette
import kotlin.math.hypot
import kotlin.math.roundToInt

data class ActiveDragState(
    val slotIndex: Int,
    val piece: BlockPiece,
    val pieceTopLeftInRoot: Offset,
    val snappedAnchor: Pair<Int, Int>?,
)

@Composable
fun PieceTray(
    pieces: List<BlockPiece?>,
    selectedSlotIndex: Int?,
    activeDragSlotIndex: Int?,
    isInputLocked: Boolean,
    boardMetrics: BoardMetrics,
    canPlacePiece: (BlockPiece, Int, Int) -> Boolean,
    onDragUpdated: (ActiveDragState?) -> Unit,
    onDropPiece: (slotIndex: Int, row: Int, col: Int) -> Unit,
    onTapSlot: (slotIndex: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(122.dp)
            .testTag("piece_tray"),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (slotIndex in 0 until 3) {
            val piece = pieces.getOrNull(slotIndex)
            TraySlot(
                slotIndex = slotIndex,
                piece = piece,
                isSelected = selectedSlotIndex == slotIndex,
                isBeingDragged = activeDragSlotIndex == slotIndex,
                isInputLocked = isInputLocked,
                boardMetrics = boardMetrics,
                canPlacePiece = canPlacePiece,
                onDragUpdated = onDragUpdated,
                onDropPiece = onDropPiece,
                onTapSlot = onTapSlot,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun TraySlot(
    slotIndex: Int,
    piece: BlockPiece?,
    isSelected: Boolean,
    isBeingDragged: Boolean,
    isInputLocked: Boolean,
    boardMetrics: BoardMetrics,
    canPlacePiece: (BlockPiece, Int, Int) -> Boolean,
    onDragUpdated: (ActiveDragState?) -> Unit,
    onDropPiece: (slotIndex: Int, row: Int, col: Int) -> Unit,
    onTapSlot: (slotIndex: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val touchSlop = LocalViewConfiguration.current.touchSlop
    var slotTopLeftInRoot by remember { mutableStateOf(Offset.Zero) }
    val fingerLiftPx = with(density) { 64.dp.toPx() }

    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.07f else 1f,
        animationSpec = spring(),
        label = "slotSelectScale",
    )

    val borderStroke = if (isSelected) {
        BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (piece != null) 0.72f else 0.35f),
        border = borderStroke,
        modifier = modifier
            .height(114.dp)
            .onGloballyPositioned { coords ->
                slotTopLeftInRoot = coords.positionInRoot()
            }
            .testTag("slot_$slotIndex")
            .semantics {
                contentDescription = if (piece != null) {
                    "Slot balok ${slotIndex + 1}"
                } else {
                    "Slot balok ${slotIndex + 1} kosong"
                }
            }
            .pointerInput(piece?.id, isInputLocked, boardMetrics) {
                if (piece == null || isInputLocked) return@pointerInput

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()

                    val startLocal = down.position
                    var isDragging = false
                    var lastSnap: Pair<Int, Int>? = null
                    var latestDragState: ActiveDragState? = null

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                            ?: event.changes.firstOrNull()
                            ?: break

                        if (!change.pressed) {
                            change.consume()
                            if (isDragging) {
                                val dropTarget = latestDragState?.snappedAnchor
                                onDragUpdated(null)
                                if (dropTarget != null) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onDropPiece(slotIndex, dropTarget.first, dropTarget.second)
                                }
                            } else {
                                onTapSlot(slotIndex)
                            }
                            break
                        }

                        val movedDist = hypot(
                            change.position.x - startLocal.x,
                            change.position.y - startLocal.y,
                        )
                        if (!isDragging && movedDist > touchSlop * 0.45f) {
                            isDragging = true
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }

                        if (isDragging) {
                            change.consume()
                            val pointerInRoot = slotTopLeftInRoot + change.position
                            val step = boardMetrics.cellStepPx.takeIf { it > 1f } ?: 40f
                            val pieceWidthPx = piece.cols * step
                            val pieceHeightPx = piece.rows * step
                            val left = pointerInRoot.x - pieceWidthPx / 2f
                            val top = pointerInRoot.y - pieceHeightPx - fingerLiftPx

                            val snapped = if (boardMetrics.cellStepPx > 1f) {
                                val col = ((left - boardMetrics.gridTopLeftInRoot.x) / boardMetrics.cellStepPx).roundToInt()
                                val row = ((top - boardMetrics.gridTopLeftInRoot.y) / boardMetrics.cellStepPx).roundToInt()
                                if (canPlacePiece(piece, row, col)) row to col else null
                            } else {
                                null
                            }

                            if (snapped != null && snapped != lastSnap) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            lastSnap = snapped

                            val dragState = ActiveDragState(
                                slotIndex = slotIndex,
                                piece = piece,
                                pieceTopLeftInRoot = Offset(left, top),
                                snappedAnchor = snapped,
                            )
                            latestDragState = dragState
                            onDragUpdated(dragState)
                        }
                    }
                }
            },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .padding(8.dp)
                .scale(scale)
                .alpha(if (isBeingDragged) 0.18f else 1f),
        ) {
            if (piece != null) {
                MiniPiecePreview(
                    piece = piece,
                    tileSize = when {
                        piece.rows >= 3 || piece.cols >= 4 -> 18.dp
                        else -> 21.dp
                    },
                    gap = 2.5.dp,
                )
            }
        }
    }
}

@Composable
private fun MiniPiecePreview(
    piece: BlockPiece,
    tileSize: Dp,
    gap: Dp,
) {
    val cellSet = remember(piece.id) { piece.cells.toSet() }
    val color = BlockPalette.getOrElse(piece.colorIndex - 1) { BlockPalette.first() }

    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        for (r in 0 until piece.rows) {
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                for (c in 0 until piece.cols) {
                    if (CellOffset(r, c) in cellSet) {
                        BlockTile(
                            color = color,
                            cornerRadius = 4.dp,
                            modifier = Modifier.size(tileSize),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(tileSize)
                                .background(Color.Transparent),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DraggedPieceOverlay(
    dragState: ActiveDragState,
    boardMetrics: BoardMetrics,
) {
    if (boardMetrics.cellStepPx <= 1f) return

    val density = LocalDensity.current
    val cellSizeDp = with(density) { boardMetrics.cellSizePx.toDp() }
    val stepDp = with(density) { boardMetrics.cellStepPx.toDp() }
    val color = BlockPalette.getOrElse(dragState.piece.colorIndex - 1) { BlockPalette.first() }

    Box(
        modifier = Modifier.offset {
            IntOffset(
                x = dragState.pieceTopLeftInRoot.x.roundToInt(),
                y = dragState.pieceTopLeftInRoot.y.roundToInt(),
            )
        },
    ) {
        dragState.piece.cells.forEach { cell ->
            BlockTile(
                color = color,
                cornerRadius = 6.dp,
                alpha = 0.92f,
                modifier = Modifier
                    .offset(x = stepDp * cell.col, y = stepDp * cell.row)
                    .size(cellSizeDp),
            )
        }
    }
}
