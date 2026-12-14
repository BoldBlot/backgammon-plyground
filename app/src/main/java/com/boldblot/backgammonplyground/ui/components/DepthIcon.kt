package com.boldblot.backgammonplyground.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.boldblot.backgammonplyground.core.Depth
import kotlin.math.roundToInt

/** Visual shape of [DepthIcon], derived purely from [Depth]. */
sealed interface DepthIconSpec {
    val incomplete: Boolean

    data class PlyBars(val filled: Int, override val incomplete: Boolean) : DepthIconSpec
    data class TRoller(val dots: Int, override val incomplete: Boolean) : DepthIconSpec
}

/** Maps an analysis [Depth] (1-4 ply, T-Roller, or legacy game search) to its icon shape. */
fun depthIconSpec(depth: Depth): DepthIconSpec {
    val search = depth.search
    return if (search != null && search.games > 0) {
        val dots = when {
            search.games <= 48 -> 1
            search.games <= 144 -> 2
            else -> 3
        }
        DepthIconSpec.TRoller(dots = dots, incomplete = depth.incomplete)
    } else {
        val plies = search?.plies ?: depth.plies
        DepthIconSpec.PlyBars(filled = plies.coerceIn(1, 4), incomplete = depth.incomplete)
    }
}

/**
 * Compact monochrome analysis-depth icon: 4 stacked horizontal bars for 1-4 ply searches, or a
 * T badge with 1-3 dots for T-Roller and legacy game searches.
 */
@Composable
fun DepthIcon(depth: Depth, modifier: Modifier = Modifier.size(width = 12.dp, height = 14.dp), cube: Boolean = false) {
    val spec = depthIconSpec(depth)
    val ink = MaterialTheme.colorScheme.onSurface
    val cutout = MaterialTheme.colorScheme.surface
    val desc = depth.label(cube = cube)
    Canvas(modifier.semantics { contentDescription = desc }) {
        val sx = size.width / 12f
        val sy = size.height / 14f
        when (spec) {
            is DepthIconSpec.PlyBars -> {
                val ys = floatArrayOf(10.6f, 7.4f, 4.2f, 1.0f)
                for (i in 0..3) {
                    val active = i < spec.filled
                    val topIncomplete = spec.incomplete && i == spec.filled - 1
                    if (topIncomplete) {
                        drawRoundRect(
                            color = ink.copy(alpha = 0.75f),
                            topLeft = Offset(1.2f * sx, (ys[i] + 0.3f) * sy),
                            size = Size(9.6f * sx, 1.7f * sy),
                            cornerRadius = CornerRadius(0.8f * sx, 0.8f * sy),
                            style = Stroke(width = 0.7f * sx),
                        )
                    } else {
                        drawRoundRect(
                            color = if (active) ink else ink.copy(alpha = 0.18f),
                            topLeft = Offset(1f * sx, ys[i] * sy),
                            size = Size(10f * sx, 2.3f * sy),
                            cornerRadius = CornerRadius(0.9f * sx, 0.9f * sy),
                        )
                    }
                }
            }
            is DepthIconSpec.TRoller -> {
                drawRoundRect(
                    color = if (spec.incomplete) ink.copy(alpha = 0.72f) else ink,
                    topLeft = Offset(0.8f * sx, 0.6f * sy),
                    size = Size(10.4f * sx, 9.4f * sy),
                    cornerRadius = CornerRadius(2.1f * sx, 2.1f * sy),
                )
                val tPath = Path().apply {
                    moveTo(3.1f * sx, 2.7f * sy)
                    lineTo(8.9f * sx, 2.7f * sy)
                    lineTo(8.9f * sx, 4.1f * sy)
                    lineTo(6.75f * sx, 4.1f * sy)
                    lineTo(6.75f * sx, 8.4f * sy)
                    lineTo(5.25f * sx, 8.4f * sy)
                    lineTo(5.25f * sx, 4.1f * sy)
                    lineTo(3.1f * sx, 4.1f * sy)
                    close()
                }
                drawPath(tPath, color = cutout)
                val dotXs = when (spec.dots) {
                    1 -> floatArrayOf(6.0f)
                    2 -> floatArrayOf(4.1f, 7.9f)
                    else -> floatArrayOf(2.6f, 6.0f, 9.4f)
                }
                for (cx in dotXs) {
                    if (spec.incomplete) {
                        drawCircle(
                            color = ink,
                            radius = 1.05f * sx,
                            center = Offset(cx * sx, 12.5f * sy),
                            style = Stroke(width = 0.65f * sx),
                        )
                    } else {
                        drawCircle(
                            color = ink,
                            radius = 1.15f * sx,
                            center = Offset(cx * sx, 12.5f * sy),
                        )
                    }
                }
            }
        }
    }
}

private fun argbWithAlpha(argb: Int, alpha: Float): Int = android.graphics.Color.argb(
    (android.graphics.Color.alpha(argb) * alpha).roundToInt().coerceIn(0, 255),
    android.graphics.Color.red(argb),
    android.graphics.Color.green(argb),
    android.graphics.Color.blue(argb),
)

/**
 * Draws the analysis-depth icon for [depth] onto an Android [android.graphics.Canvas] inside
 * `[left, left + width] × [top, top + height]`, reusing [depthIconSpec] and the same geometry
 * as [DepthIcon].
 */
fun drawDepthIcon(
    canvas: android.graphics.Canvas,
    depth: Depth,
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    ink: Int,
    cutout: Int,
) {
    val spec = depthIconSpec(depth)
    val sx = width / 12f
    val sy = height / 14f
    val fill = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.FILL
    }
    val stroke = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE
    }
    when (spec) {
        is DepthIconSpec.PlyBars -> {
            val ys = floatArrayOf(10.6f, 7.4f, 4.2f, 1.0f)
            for (i in 0..3) {
                val active = i < spec.filled
                val topIncomplete = spec.incomplete && i == spec.filled - 1
                if (topIncomplete) {
                    stroke.color = argbWithAlpha(ink, 0.75f)
                    stroke.strokeWidth = 0.7f * sx
                    val l = left + 1.2f * sx
                    val t = top + (ys[i] + 0.3f) * sy
                    canvas.drawRoundRect(
                        l, t, l + 9.6f * sx, t + 1.7f * sy,
                        0.8f * sx, 0.8f * sy, stroke,
                    )
                } else {
                    fill.color = if (active) ink else argbWithAlpha(ink, 0.18f)
                    val l = left + 1f * sx
                    val t = top + ys[i] * sy
                    canvas.drawRoundRect(
                        l, t, l + 10f * sx, t + 2.3f * sy,
                        0.9f * sx, 0.9f * sy, fill,
                    )
                }
            }
        }
        is DepthIconSpec.TRoller -> {
            fill.color = if (spec.incomplete) argbWithAlpha(ink, 0.72f) else ink
            canvas.drawRoundRect(
                left + 0.8f * sx, top + 0.6f * sy,
                left + 11.2f * sx, top + 10.0f * sy,
                2.1f * sx, 2.1f * sy, fill,
            )
            val tPath = android.graphics.Path().apply {
                moveTo(left + 3.1f * sx, top + 2.7f * sy)
                lineTo(left + 8.9f * sx, top + 2.7f * sy)
                lineTo(left + 8.9f * sx, top + 4.1f * sy)
                lineTo(left + 6.75f * sx, top + 4.1f * sy)
                lineTo(left + 6.75f * sx, top + 8.4f * sy)
                lineTo(left + 5.25f * sx, top + 8.4f * sy)
                lineTo(left + 5.25f * sx, top + 4.1f * sy)
                lineTo(left + 3.1f * sx, top + 4.1f * sy)
                close()
            }
            fill.color = cutout
            canvas.drawPath(tPath, fill)
            val dotXs = when (spec.dots) {
                1 -> floatArrayOf(6.0f)
                2 -> floatArrayOf(4.1f, 7.9f)
                else -> floatArrayOf(2.6f, 6.0f, 9.4f)
            }
            for (cx in dotXs) {
                if (spec.incomplete) {
                    stroke.color = ink
                    stroke.strokeWidth = 0.65f * sx
                    canvas.drawCircle(left + cx * sx, top + 12.5f * sy, 1.05f * sx, stroke)
                } else {
                    fill.color = ink
                    canvas.drawCircle(left + cx * sx, top + 12.5f * sy, 1.15f * sx, fill)
                }
            }
        }
    }
}
