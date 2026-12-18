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
    /** eXtreme Gammon's Rollers, in analyses read from .xg files: "XG", with 0 (Roller), 1 (+) or 2 (++) dots. */
    data class XgRoller(val dots: Int) : DepthIconSpec { override val incomplete: Boolean get() = false }
    /** A play from XG's opening book: an open book. */
    data object Book : DepthIconSpec { override val incomplete: Boolean get() = false }
    /** A play XG rolled out: a die. */
    data object Rollout : DepthIconSpec { override val incomplete: Boolean get() = false }
}

/** Maps an analysis [Depth] (1-4 ply, T-Roller, or legacy game search) to its icon shape. */
fun depthIconSpec(depth: Depth, xg: Int? = null, book: Boolean = false, rollout: Boolean = false): DepthIconSpec {
    if (book) return DepthIconSpec.Book
    if (rollout) return DepthIconSpec.Rollout
    if (xg != null) return DepthIconSpec.XgRoller(xg)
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
fun DepthIcon(depth: Depth, modifier: Modifier = Modifier.size(width = 12.dp, height = 14.dp), cube: Boolean = false, xg: Int? = null, book: Boolean = false, rollout: Boolean = false) {
    val spec = depthIconSpec(depth, xg, book, rollout)
    val ink = MaterialTheme.colorScheme.onSurface
    val cutout = MaterialTheme.colorScheme.surface
    val desc = if (book) "XG opening book" else if (rollout) "XG rollout" else if (xg != null) "XG Roller" + "+".repeat(xg) else depth.label(cube = cube)
    Canvas(modifier.semantics { contentDescription = desc }) {
        val sx = size.width / 12f
        val sy = size.height / 14f
        when (spec) {
            is DepthIconSpec.Book -> {
                for (page in BOOK_PAGES) {
                    val p = Path().apply {
                        moveTo(page[0] * sx, page[1] * sy)
                        for (i in 2 until page.size step 2) lineTo(page[i] * sx, page[i + 1] * sy)
                        close()
                    }
                    drawPath(p, color = ink)
                }
                val lines = Path().apply {
                    for (s in BOOK_LINES) { moveTo(s[0] * sx, s[1] * sy); lineTo(s[2] * sx, s[3] * sy) }
                }
                drawPath(lines, color = cutout, style = Stroke(width = 0.8f * sx))
            }
            is DepthIconSpec.Rollout -> {
                drawRoundRect(color = ink, topLeft = Offset(0.8f * sx, 2f * sy), size = Size(10.4f * sx, 10f * sy), cornerRadius = CornerRadius(2.2f * sx, 2.2f * sy))
                for (c in ROLLOUT_PIPS) drawCircle(color = cutout, radius = 1.05f * sx, center = Offset(c[0] * sx, c[1] * sy))
            }
            is DepthIconSpec.XgRoller -> {
                drawRoundRect(color = ink, topLeft = Offset(0f, 0.6f * sy), size = Size(12f * sx, 9.4f * sy), cornerRadius = CornerRadius(2.1f * sx, 2.1f * sy))
                val letters = Path().apply {
                    for (s in XG_LETTERS) {
                        moveTo(s[0] * sx, s[1] * sy)
                        for (i in 2 until s.size step 2) lineTo(s[i] * sx, s[i + 1] * sy)
                    }
                }
                drawPath(letters, color = cutout, style = Stroke(width = XG_STROKE * sx))
                for (cx in xgDots(spec.dots)) drawCircle(color = ink, radius = 1.15f * sx, center = Offset(cx * sx, 12.5f * sy))
            }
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

/** The two pages of the open book on the icon's 12 x 14 grid (x, y pairs), and the text lines (x1, y1, x2, y2) cut out of them. */
private val BOOK_PAGES = listOf(
    floatArrayOf(0.6f, 2.0f, 5.5f, 3.4f, 5.5f, 11.6f, 0.6f, 10.2f),
    floatArrayOf(6.5f, 3.4f, 11.4f, 2.0f, 11.4f, 10.2f, 6.5f, 11.6f),
)
private val BOOK_LINES = listOf(
    floatArrayOf(1.9f, 4.6f, 4.3f, 5.3f), floatArrayOf(1.9f, 6.8f, 4.3f, 7.5f), floatArrayOf(1.9f, 9.0f, 4.3f, 9.7f),
    floatArrayOf(7.7f, 5.3f, 10.1f, 4.6f), floatArrayOf(7.7f, 7.5f, 10.1f, 6.8f), floatArrayOf(7.7f, 9.7f, 10.1f, 9.0f),
)

/** The pips (x, y) of the die of the rollout icon, on the 12 x 14 grid: a three, corner to corner. */
private val ROLLOUT_PIPS = listOf(floatArrayOf(3.6f, 4.6f), floatArrayOf(6f, 7f), floatArrayOf(8.4f, 9.4f))

/** "XG" as strokes on the icon's 12 x 14 grid (x, y pairs): the two strokes of the X, then the G. */
private val XG_LETTERS = listOf(
    floatArrayOf(1.5f, 2.6f, 5.0f, 8.0f),
    floatArrayOf(5.0f, 2.6f, 1.5f, 8.0f),
    floatArrayOf(10.6f, 3.1f, 8.0f, 2.8f, 6.9f, 4.0f, 6.9f, 6.6f, 8.0f, 7.8f, 10.3f, 7.6f, 10.3f, 5.6f, 8.8f, 5.6f),
)
private const val XG_STROKE = 1.15f

private fun xgDots(n: Int): FloatArray = when (n) {
    0 -> floatArrayOf()
    1 -> floatArrayOf(6.0f)
    else -> floatArrayOf(4.1f, 7.9f)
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
    xg: Int? = null,
    book: Boolean = false,
    rollout: Boolean = false,
) {
    val spec = depthIconSpec(depth, xg, book, rollout)
    val sx = width / 12f
    val sy = height / 14f
    val fill = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.FILL
    }
    val stroke = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE
    }
    when (spec) {
        is DepthIconSpec.Book -> {
            fill.color = ink
            for (page in BOOK_PAGES) {
                val p = android.graphics.Path().apply {
                    moveTo(left + page[0] * sx, top + page[1] * sy)
                    for (i in 2 until page.size step 2) lineTo(left + page[i] * sx, top + page[i + 1] * sy)
                    close()
                }
                canvas.drawPath(p, fill)
            }
            stroke.color = cutout
            stroke.strokeWidth = 0.8f * sx
            for (s in BOOK_LINES) canvas.drawLine(left + s[0] * sx, top + s[1] * sy, left + s[2] * sx, top + s[3] * sy, stroke)
        }
        is DepthIconSpec.Rollout -> {
            fill.color = ink
            canvas.drawRoundRect(left + 0.8f * sx, top + 2f * sy, left + 11.2f * sx, top + 12f * sy, 2.2f * sx, 2.2f * sy, fill)
            fill.color = cutout
            for (c in ROLLOUT_PIPS) canvas.drawCircle(left + c[0] * sx, top + c[1] * sy, 1.05f * sx, fill)
        }
        is DepthIconSpec.XgRoller -> {
            fill.color = ink
            canvas.drawRoundRect(left, top + 0.6f * sy, left + 12f * sx, top + 10.0f * sy, 2.1f * sx, 2.1f * sy, fill)
            val letters = android.graphics.Path().apply {
                for (s in XG_LETTERS) {
                    moveTo(left + s[0] * sx, top + s[1] * sy)
                    for (i in 2 until s.size step 2) lineTo(left + s[i] * sx, top + s[i + 1] * sy)
                }
            }
            stroke.color = cutout
            stroke.strokeWidth = XG_STROKE * sx
            canvas.drawPath(letters, stroke)
            for (cx in xgDots(spec.dots)) canvas.drawCircle(left + cx * sx, top + 12.5f * sy, 1.15f * sx, fill)
        }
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
