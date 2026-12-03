package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import com.example.game.GameUiState
import com.example.ui.theme.BlockPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

private enum class ParticleShape {
    DROPLET,
    CONFETTI,
    SPARK_DIAMOND,
}

private data class ClearParticle(
    val row: Int,
    val col: Int,
    val color: Color,
    val vxCells: Float,
    val vyCells: Float,
    val gravityCells: Float,
    val sizeRatio: Float,
    val startRotation: Float,
    val spinDegrees: Float,
    val shape: ParticleShape,
)

private data class ClearedCellBurst(
    val row: Int,
    val col: Int,
    val color: Color,
)

private data class LineBurstSnapshot(
    val cells: List<ClearedCellBurst>,
    val fullRows: List<Int>,
    val fullCols: List<Int>,
    val particles: List<ClearParticle>,
)

@Composable
fun LineClearParticleOverlay(
    board: List<List<Int>>,
    clearingCells: Set<Int>,
    gapDp: Dp,
    goldColor: Color,
    primaryColor: Color,
    modifier: Modifier = Modifier,
) {
    val progress = remember { Animatable(0f) }
    var activeBurst by remember { mutableStateOf<LineBurstSnapshot?>(null) }

    LaunchedEffect(clearingCells) {
        if (clearingCells.isEmpty()) {
            activeBurst = null
            progress.snapTo(0f)
            return@LaunchedEffect
        }

        val n = GameUiState.BOARD_SIZE
        val cells = clearingCells.sorted().map { index ->
            val r = index / n
            val c = index % n
            val colorIndex = board.getOrNull(r)?.getOrNull(c) ?: 1
            val baseColor = if (colorIndex > 0) {
                BlockPalette.getOrElse(colorIndex - 1) { goldColor }
            } else {
                goldColor
            }
            ClearedCellBurst(row = r, col = c, color = baseColor)
        }

        val fullRows = (0 until n).filter { r ->
            (0 until n).all { c -> (r * n + c) in clearingCells }
        }
        val fullCols = (0 until n).filter { c ->
            (0 until n).all { r -> (r * n + c) in clearingCells }
        }

        val rng = Random(clearingCells.hashCode() * 31 + cells.sumOf { it.color.hashCode() })
        val particlesPerCell = if (cells.size <= 16) 6 else 4
        val particles = buildList {
            cells.forEach { cell ->
                val highlightColors = listOf(
                    cell.color,
                    lerp(cell.color, Color.White, 0.38f),
                    goldColor,
                    primaryColor,
                )
                repeat(particlesPerCell) { i ->
                    val baseAngle = (2.0 * PI * i / particlesPerCell) + rng.nextDouble(-0.45, 0.45)
                    val speed = rng.nextFloat() * 1.45f + 0.85f
                    val shape = when (i % 3) {
                        0 -> ParticleShape.DROPLET
                        1 -> ParticleShape.CONFETTI
                        else -> ParticleShape.SPARK_DIAMOND
                    }
                    add(
                        ClearParticle(
                            row = cell.row,
                            col = cell.col,
                            color = highlightColors[i % highlightColors.size],
                            vxCells = (cos(baseAngle) * speed).toFloat(),
                            vyCells = (sin(baseAngle) * speed - 0.35).toFloat(),
                            gravityCells = 1.65f + rng.nextFloat() * 0.7f,
                            sizeRatio = 0.11f + rng.nextFloat() * 0.11f,
                            startRotation = rng.nextFloat() * 360f,
                            spinDegrees = (if (rng.nextBoolean()) 1f else -1f) * (160f + rng.nextFloat() * 220f),
                            shape = shape,
                        ),
                    )
                }
            }
        }

        activeBurst = LineBurstSnapshot(
            cells = cells,
            fullRows = fullRows,
            fullCols = fullCols,
            particles = particles,
        )
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 410, easing = LinearEasing),
        )
    }

    val burst = activeBurst ?: return

    Canvas(modifier = modifier) {
        val t = progress.value.coerceIn(0f, 1f)
        if (t >= 1f) return@Canvas

        val n = GameUiState.BOARD_SIZE
        val gapPx = gapDp.toPx()
        val cellSizePx = (size.width - gapPx * (n - 1)) / n
        if (cellSizePx <= 0f) return@Canvas
        val stepPx = cellSizePx + gapPx

        // 1. Luminous sweep across cleared rows & columns
        val lineAlpha = if (t < 0.2f) {
            (t / 0.2f) * 0.72f
        } else {
            ((1f - t) / 0.8f).pow(1.5f) * 0.72f
        }.coerceIn(0f, 1f)

        if (lineAlpha > 0.01f) {
            burst.fullRows.forEach { r ->
                val topY = r * stepPx
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            goldColor.copy(alpha = lineAlpha * 0.45f),
                            Color.White.copy(alpha = lineAlpha * 0.85f),
                            goldColor.copy(alpha = lineAlpha * 0.45f),
                        ),
                    ),
                    topLeft = Offset(0f, topY - cellSizePx * 0.06f),
                    size = Size(size.width, cellSizePx * 1.12f),
                    cornerRadius = CornerRadius(cellSizePx * 0.25f, cellSizePx * 0.25f),
                )
            }
            burst.fullCols.forEach { c ->
                val leftX = c * stepPx
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            goldColor.copy(alpha = lineAlpha * 0.45f),
                            Color.White.copy(alpha = lineAlpha * 0.85f),
                            goldColor.copy(alpha = lineAlpha * 0.45f),
                        ),
                    ),
                    topLeft = Offset(leftX - cellSizePx * 0.06f, 0f),
                    size = Size(cellSizePx * 1.12f, size.height),
                    cornerRadius = CornerRadius(cellSizePx * 0.25f, cellSizePx * 0.25f),
                )
            }
        }

        // 2. Expanding shockwave ring per cleared cell
        val ringProgress = (t / 0.72f).coerceIn(0f, 1f)
        if (ringProgress < 1f) {
            val ringAlpha = (1f - ringProgress).pow(1.4f) * 0.75f
            val ringRadius = cellSizePx * (0.28f + 0.56f * ringProgress)
            val strokeWidth = cellSizePx * (0.10f * (1f - ringProgress * 0.65f))
            burst.cells.forEach { cell ->
                val cx = cell.col * stepPx + cellSizePx * 0.5f
                val cy = cell.row * stepPx + cellSizePx * 0.5f
                drawCircle(
                    color = lerp(cell.color, Color.White, 0.3f).copy(alpha = ringAlpha),
                    radius = ringRadius,
                    center = Offset(cx, cy),
                    style = Stroke(width = strokeWidth),
                )
            }
        }

        // 3. Color splash droplets, confetti, and diamond sparkles
        val easedMove = 1f - (1f - t).pow(2.2f)
        val particleAlpha = (1f - t).pow(1.25f).coerceIn(0f, 1f)
        val particleScale = (1f - 0.45f * t).coerceAtLeast(0.25f)

        burst.particles.forEach { p ->
            val originX = p.col * stepPx + cellSizePx * 0.5f
            val originY = p.row * stepPx + cellSizePx * 0.5f
            val px = originX + p.vxCells * cellSizePx * easedMove
            val py = originY + p.vyCells * cellSizePx * easedMove + p.gravityCells * cellSizePx * (t * t)
            val pSize = cellSizePx * p.sizeRatio * particleScale
            val tint = p.color.copy(alpha = particleAlpha)
            val center = Offset(px, py)

            when (p.shape) {
                ParticleShape.DROPLET -> {
                    drawCircle(
                        color = tint,
                        radius = pSize,
                        center = center,
                    )
                }

                ParticleShape.CONFETTI -> {
                    rotate(degrees = p.startRotation + p.spinDegrees * t, pivot = center) {
                        val w = pSize * 2.1f
                        val h = pSize * 1.05f
                        drawRoundRect(
                            color = tint,
                            topLeft = Offset(px - w * 0.5f, py - h * 0.5f),
                            size = Size(w, h),
                            cornerRadius = CornerRadius(h * 0.35f, h * 0.35f),
                        )
                    }
                }

                ParticleShape.SPARK_DIAMOND -> {
                    rotate(degrees = 45f + p.startRotation + p.spinDegrees * t, pivot = center) {
                        val side = pSize * 1.6f
                        drawRoundRect(
                            color = tint,
                            topLeft = Offset(px - side * 0.5f, py - side * 0.5f),
                            size = Size(side, side),
                            cornerRadius = CornerRadius(side * 0.18f, side * 0.18f),
                        )
                    }
                }
            }
        }
    }
}
