package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.QuestionLevel
import com.example.ui.theme.LocalAkidahColors
import com.example.ui.theme.MudahDarkAura
import com.example.ui.theme.MudahDarkBgMid
import com.example.ui.theme.MudahDarkBgTop
import com.example.ui.theme.MudahDarkPattern
import com.example.ui.theme.MudahLightAura
import com.example.ui.theme.MudahLightBgMid
import com.example.ui.theme.MudahLightBgTop
import com.example.ui.theme.MudahLightPattern
import com.example.ui.theme.SedangDarkAura
import com.example.ui.theme.SedangDarkBgMid
import com.example.ui.theme.SedangDarkBgTop
import com.example.ui.theme.SedangDarkPattern
import com.example.ui.theme.SedangLightAura
import com.example.ui.theme.SedangLightBgMid
import com.example.ui.theme.SedangLightBgTop
import com.example.ui.theme.SedangLightPattern
import com.example.ui.theme.SulitDarkAura
import com.example.ui.theme.SulitDarkBgMid
import com.example.ui.theme.SulitDarkBgTop
import com.example.ui.theme.SulitDarkPattern
import com.example.ui.theme.SulitLightAura
import com.example.ui.theme.SulitLightBgMid
import com.example.ui.theme.SulitLightBgTop
import com.example.ui.theme.SulitLightPattern
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

private val KAWUNG_ANGLES_RAD = doubleArrayOf(
    Math.toRadians(45.0),
    Math.toRadians(135.0),
    Math.toRadians(225.0),
    Math.toRadians(315.0),
)

@Composable
fun Modifier.batikBackdrop(
    questionLevel: QuestionLevel? = null,
): Modifier {
    val akidahColors = LocalAkidahColors.current
    val isDark = akidahColors.isDark

    val targetTop = when (questionLevel) {
        QuestionLevel.LEVEL_1 -> if (isDark) MudahDarkBgTop else MudahLightBgTop
        QuestionLevel.LEVEL_2 -> if (isDark) SedangDarkBgTop else SedangLightBgTop
        QuestionLevel.LEVEL_3 -> if (isDark) SulitDarkBgTop else SulitLightBgTop
        null -> MaterialTheme.colorScheme.background
    }
    val targetMid = when (questionLevel) {
        QuestionLevel.LEVEL_1 -> if (isDark) MudahDarkBgMid else MudahLightBgMid
        QuestionLevel.LEVEL_2 -> if (isDark) SedangDarkBgMid else SedangLightBgMid
        QuestionLevel.LEVEL_3 -> if (isDark) SulitDarkBgMid else SulitLightBgMid
        null -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    }
    val targetPattern = when (questionLevel) {
        QuestionLevel.LEVEL_1 -> if (isDark) MudahDarkPattern else MudahLightPattern
        QuestionLevel.LEVEL_2 -> if (isDark) SedangDarkPattern else SedangLightPattern
        QuestionLevel.LEVEL_3 -> if (isDark) SulitDarkPattern else SulitLightPattern
        null -> akidahColors.gold
    }
    val targetAura = when (questionLevel) {
        QuestionLevel.LEVEL_1 -> if (isDark) MudahDarkAura else MudahLightAura
        QuestionLevel.LEVEL_2 -> if (isDark) SedangDarkAura else SedangLightAura
        QuestionLevel.LEVEL_3 -> if (isDark) SulitDarkAura else SulitLightAura
        null -> Color.Transparent
    }

    val animSpec = tween<Color>(durationMillis = 550)
    val bgTop by animateColorAsState(targetTop, animSpec, label = "batikTop")
    val bgMid by animateColorAsState(targetMid, animSpec, label = "batikMid")
    val patternBase by animateColorAsState(targetPattern, animSpec, label = "batikPattern")
    val auraBase by animateColorAsState(targetAura, animSpec, label = "batikAura")

    val strokeAlpha = when (questionLevel) {
        QuestionLevel.LEVEL_1 -> if (isDark) 0.14f else 0.13f
        QuestionLevel.LEVEL_2 -> if (isDark) 0.16f else 0.15f
        QuestionLevel.LEVEL_3 -> if (isDark) 0.18f else 0.16f
        null -> if (isDark) 0.11f else 0.12f
    }
    val fillAlpha = when (questionLevel) {
        QuestionLevel.LEVEL_1 -> if (isDark) 0.055f else 0.05f
        QuestionLevel.LEVEL_2 -> if (isDark) 0.065f else 0.06f
        QuestionLevel.LEVEL_3 -> if (isDark) 0.075f else 0.065f
        null -> if (isDark) 0.045f else 0.05f
    }
    val klowonganColor = patternBase.copy(alpha = strokeAlpha)
    val petalFillColor = patternBase.copy(alpha = fillAlpha)
    val isenGoldColor = akidahColors.gold.copy(alpha = if (isDark) 0.13f else 0.15f)
    val weaveColor = akidahColors.gold.copy(alpha = if (isDark) 0.04f else 0.05f)
    val auraAlpha = if (questionLevel == null) 0f else if (isDark) 0.22f else 0.18f

    val tileDp = when (questionLevel) {
        QuestionLevel.LEVEL_3 -> 78.dp
        QuestionLevel.LEVEL_2 -> 84.dp
        else -> 90.dp
    }

    return this.drawBehind {
        // 1. Warm Batik cloth gradient base
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(bgTop, bgMid, bgTop),
            ),
        )

        if (auraAlpha > 0f) {
            val auraRadius = max(size.width, size.height) * 0.65f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        auraBase.copy(alpha = auraAlpha),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.42f),
                    radius = auraRadius,
                ),
                center = Offset(size.width * 0.5f, size.height * 0.42f),
                radius = auraRadius,
            )
        }

        val step = tileDp.toPx()
        val halfStep = step * 0.5f
        val petalLen = step * 0.46f
        val innerOffset = step * 0.055f
        val midLen = (innerOffset + petalLen) * 0.52f
        val petalWidth = petalLen * 0.40f

        val cols = (size.width / step).toInt() + 2
        val rows = (size.height / step).toInt() + 2

        val strokeMain = Stroke(width = 1.2.dp.toPx())
        val strokeFine = Stroke(width = 0.85.dp.toPx())
        val dotLarge = 1.6.dp.toPx()
        val dotSmall = 1.1.dp.toPx()

        // 2. Subtle Parang-inspired diagonal cloth rhythm lines
        val diagMax = size.width + size.height
        var d = -size.height
        while (d < diagMax) {
            drawLine(
                color = weaveColor,
                start = Offset(d, 0f),
                end = Offset(d + size.height, size.height),
                strokeWidth = 0.8.dp.toPx(),
            )
            d += halfStep
        }

        // Reusable paths to avoid per-tile allocations
        val petalPath = Path()
        val truntumPath = Path()
        val diamondPath = Path()

        // 3. Classic Batik Kawung rosettes + Isen-isen Cecek + Truntum intersection blossoms
        for (r in -1..rows) {
            for (c in -1..cols) {
                val cx = c * step
                val cy = r * step

                // Kawung 4-petal motif
                for (angle in KAWUNG_ANGLES_RAD) {
                    val ux = cos(angle).toFloat()
                    val uy = sin(angle).toFloat()
                    val nx = -uy
                    val ny = ux

                    val sx = cx + ux * innerOffset
                    val sy = cy + uy * innerOffset
                    val tx = cx + ux * petalLen
                    val ty = cy + uy * petalLen
                    val mx = cx + ux * midLen
                    val my = cy + uy * midLen

                    petalPath.reset()
                    petalPath.moveTo(sx, sy)
                    petalPath.quadraticTo(
                        mx + nx * petalWidth,
                        my + ny * petalWidth,
                        tx,
                        ty,
                    )
                    petalPath.quadraticTo(
                        mx - nx * petalWidth,
                        my - ny * petalWidth,
                        sx,
                        sy,
                    )
                    petalPath.close()

                    drawPath(path = petalPath, color = petalFillColor)
                    drawPath(path = petalPath, color = klowonganColor, style = strokeMain)

                    // Isen-isen cecek (twin wax dots near petal tip)
                    drawCircle(
                        color = isenGoldColor,
                        radius = dotSmall,
                        center = Offset(cx + ux * (petalLen * 0.62f), cy + uy * (petalLen * 0.62f)),
                    )
                    drawCircle(
                        color = klowonganColor,
                        radius = dotSmall * 0.85f,
                        center = Offset(cx + ux * (petalLen * 0.78f), cy + uy * (petalLen * 0.78f)),
                    )
                }

                // Central Kawung diamond & cecek core
                val coreR = step * 0.065f
                diamondPath.reset()
                diamondPath.moveTo(cx, cy - coreR)
                diamondPath.lineTo(cx + coreR, cy)
                diamondPath.lineTo(cx, cy + coreR)
                diamondPath.lineTo(cx - coreR, cy)
                diamondPath.close()
                drawPath(path = diamondPath, color = isenGoldColor, style = strokeFine)
                drawCircle(
                    color = isenGoldColor,
                    radius = dotLarge,
                    center = Offset(cx, cy),
                )

                // Intersecting Batik Truntum star blossom at staggered midpoint
                val mx = cx + halfStep
                val my = cy + halfStep
                val trOuter = step * 0.145f
                val trInner = step * 0.05f

                truntumPath.reset()
                for (i in 0 until 8) {
                    val a = Math.toRadians(i * 45.0)
                    val rad = if (i % 2 == 0) trOuter else trInner
                    val px = mx + (cos(a) * rad).toFloat()
                    val py = my + (sin(a) * rad).toFloat()
                    if (i == 0) truntumPath.moveTo(px, py) else truntumPath.lineTo(px, py)
                }
                truntumPath.close()
                drawPath(path = truntumPath, color = petalFillColor)
                drawPath(path = truntumPath, color = isenGoldColor, style = strokeFine)
                drawCircle(
                    color = klowonganColor,
                    radius = dotSmall,
                    center = Offset(mx, my),
                )

                // Extra Batik border dots & inner ring detail on Sedang / Sulit
                if (questionLevel == QuestionLevel.LEVEL_2 || questionLevel == QuestionLevel.LEVEL_3) {
                    drawCircle(
                        color = isenGoldColor,
                        radius = step * 0.17f,
                        center = Offset(cx, cy),
                        style = strokeFine,
                    )
                }
                if (questionLevel == QuestionLevel.LEVEL_3) {
                    val cecekDist = trOuter * 1.32f
                    drawCircle(color = klowonganColor, radius = dotSmall, center = Offset(mx + cecekDist, my))
                    drawCircle(color = klowonganColor, radius = dotSmall, center = Offset(mx - cecekDist, my))
                    drawCircle(color = klowonganColor, radius = dotSmall, center = Offset(mx, my + cecekDist))
                    drawCircle(color = klowonganColor, radius = dotSmall, center = Offset(mx, my - cecekDist))
                }
            }
        }
    }
}

@Composable
fun Modifier.islamicGeometricBackdrop(
    questionLevel: QuestionLevel? = null,
): Modifier = batikBackdrop(questionLevel = questionLevel)

@Composable
fun BlockTile(
    color: Color,
    cornerRadius: Dp = 6.dp,
    alpha: Float = 1f,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val highlight = Color.White.copy(alpha = 0.28f * alpha)
    val shadow = Color.Black.copy(alpha = 0.22f * alpha)

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        color.copy(alpha = alpha),
                        color.copy(
                            red = (color.red * 0.86f).coerceIn(0f, 1f),
                            green = (color.green * 0.86f).coerceIn(0f, 1f),
                            blue = (color.blue * 0.86f).coerceIn(0f, 1f),
                            alpha = alpha,
                        ),
                    ),
                ),
            )
            .border(width = 1.dp, color = highlight, shape = shape),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(width = 0.8.dp, color = shadow, shape = shape),
        )
    }
}
