package com.volleymatchstate.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** The panel colours of a Mikasa V300W volleyball. */
private val panelYellow = Color(0xFFFACC15)
private val panelBlue = Color(0xFF1D4ED8)
private val seamColor = Color(0xFF0B1020)

/** Length of one panel and how far its S-curve leans, both in border widths. */
private const val PANEL_LENGTH = 2.2f
private const val SWIRL_LEAN = 2.4f

private const val SAMPLES = 16

/**
 * Draws a frame of interlocking S-curved panels, alternating yellow and blue,
 * along the edge of a rounded box. The pattern closes on itself without a seam.
 */
fun Modifier.swirlBorder(width: Dp, cornerRadius: Dp): Modifier = drawWithCache {
    val band = width.toPx()
    val inset = band / 2
    val radius = (cornerRadius.toPx() - inset).coerceAtLeast(0f)
    val centerLine = Path().apply {
        addRoundRect(
            RoundRect(inset, inset, size.width - inset, size.height - inset, CornerRadius(radius)),
        )
    }
    val measure = PathMeasure().apply { setPath(centerLine, false) }
    val length = measure.length
    // An even number of panels keeps the colours alternating where the frame closes.
    val count = (length / (band * PANEL_LENGTH) / 2).roundToInt().coerceAtLeast(1) * 2
    val pitch = length / count

    /** Maps a point of the unrolled strip onto the frame; across runs from 0 to 1. */
    fun point(along: Float, across: Float): Offset {
        val distance = along.mod(length)
        val tangent = measure.getTangent(distance)
        val normal = Offset(-tangent.y, tangent.x)
        return measure.getPosition(distance) + normal * ((across - 0.5f) * band)
    }

    /** Shift of a panel boundary along the strip: flat at both edges, steep between. */
    fun swirl(across: Float): Float {
        val eased = across * across * across * (across * (across * 6 - 15) + 10)
        return (eased - 0.5f) * band * SWIRL_LEAN
    }

    val panels = List(count) { index ->
        val start = index * pitch
        val end = start + pitch
        val steps = (0..SAMPLES).map { it / SAMPLES.toFloat() }
        val outline = buildList {
            steps.forEach { add(point(start + swirl(it), it)) }
            steps.forEach { add(point(start + swirl(1f) + it * pitch, 1f)) }
            steps.asReversed().forEach { add(point(end + swirl(it), it)) }
            steps.asReversed().forEach { add(point(start + swirl(0f) + it * pitch, 0f)) }
        }
        Path().apply {
            moveTo(outline.first().x, outline.first().y)
            outline.drop(1).forEach { lineTo(it.x, it.y) }
            close()
        }
    }

    onDrawWithContent {
        drawContent()
        panels.forEachIndexed { index, panel ->
            drawPath(panel, if (index % 2 == 0) panelYellow else panelBlue)
            drawPath(panel, seamColor, style = Stroke(1.dp.toPx()))
        }
    }
}
