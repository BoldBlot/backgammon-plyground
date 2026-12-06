package com.boldblot.backgammonplyground.ui.deepdive

import com.boldblot.backgammonplyground.core.DeepDive
import com.boldblot.backgammonplyground.data.GridFill
import kotlin.math.abs

/** [GridPart.slot] of a part that is no followed play: the best play when none of the followed plays is. */
const val GREY_SLOT = -1

/** Part of a grid square, as fractions (0..1) of its width and height. */
data class GridPart(val x: Float, val y: Float, val w: Float, val h: Float, val slot: Int)

/** What a grid square draws: the background (grey: the best play is not followed; else empty) and the parts on it. */
data class GridParts(val greyBackground: Boolean, val parts: List<GridPart>)

/** A followed play's loss in one version ([slot] = its colour slot); null: it cannot be told there. */
data class GridEntry(val slot: Int, val loss: Float?)

/** The part of a play right at the limit: a sliver that still shows. */
const val SLIVER = 0.15f

/** How close a play that loses [loss] is: 1 for the best, falling to [SLIVER] at [limit]. */
fun closeness(loss: Float, limit: Float): Float = (1f - loss / limit).coerceIn(SLIVER, 1f)

/**
 * The parts of one grid square in Colour mode ([Settings.deepDiveGridFill]).
 * [entries]: the followed plays in slot order. [limit]: close means within this of the best play. [bestUnselected]:
 * the version is analyzed and none of the followed plays is the best, so grey says there is another best play.
 * [aspect]: the square's width over its height (blocks cut along the longer side).
 *
 * - Solid: the best followed play's colour over the whole square, grey when the best is not followed.
 * - Fixed bars: a column for every followed play, a bar as high as the play is close; none for plays out of the limit.
 * - Expandable bars: columns only for the plays within the limit, sharing the width.
 * - Blocks: the close plays as blocks whose areas follow their closeness, the best at the top left; an unfollowed
 *   best play joins as a grey block of the full closeness.
 */
fun gridParts(fill: GridFill, entries: List<GridEntry>, limit: Float, bestUnselected: Boolean, aspect: Float = 44f / 24f): GridParts {
    val close = entries.filter { it.loss != null && it.loss <= limit }.sortedWith(compareBy({ it.loss }, { it.slot }))
    val grey = bestUnselected
    return when (fill) {
        GridFill.SOLID -> {
            val best = entries.firstOrNull { it.loss != null && it.loss <= DeepDive.TIE }
            GridParts(grey, if (best != null && !grey) listOf(GridPart(0f, 0f, 1f, 1f, best.slot)) else emptyList())
        }
        GridFill.FIXED_BARS -> {
            val n = entries.size.coerceAtLeast(1)
            GridParts(grey, entries.mapIndexedNotNull { i, e ->
                val l = e.loss
                if (l == null || l > limit) null else closeness(l, limit).let { c -> GridPart(i / n.toFloat(), 1f - c, 1f / n, c, e.slot) }
            })
        }
        GridFill.BARS -> {
            val inOrder = close.sortedBy { it.slot }
            val n = inOrder.size.coerceAtLeast(1)
            GridParts(grey, inOrder.mapIndexed { i, e ->
                val c = closeness(e.loss!!, limit)
                GridPart(i / n.toFloat(), 1f - c, 1f / n, c, e.slot)
            })
        }
        GridFill.BLOCKS -> {
            val items = buildList {
                if (grey) add(GREY_SLOT to 1f)
                close.forEach { add(it.slot to closeness(it.loss!!, limit)) }
            }
            // A grey block never sits on a grey background.
            GridParts(false, treemap(items, 0f, 0f, 1f, 1f, aspect))
        }
    }
}

/** [items] (slot, weight), heaviest first, laid out in the rectangle: split where the sums balance, cut the longer side. */
internal fun treemap(items: List<Pair<Int, Float>>, x: Float, y: Float, w: Float, h: Float, aspect: Float): List<GridPart> {
    if (items.isEmpty()) return emptyList()
    if (items.size == 1) return listOf(GridPart(x, y, w, h, items[0].first))
    val total = items.sumOf { it.second.toDouble() }.toFloat()
    var acc = 0f
    var cut = 1
    var bestGap = Float.MAX_VALUE
    for (k in 1 until items.size) {
        acc += items[k - 1].second
        val gap = abs(acc - total / 2)
        if (gap < bestGap) { bestGap = gap; cut = k }
    }
    val first = items.subList(0, cut)
    val rest = items.subList(cut, items.size)
    val f = first.sumOf { it.second.toDouble() }.toFloat() / total
    return if (w * aspect >= h) {
        treemap(first, x, y, w * f, h, aspect) + treemap(rest, x + w * f, y, w * (1 - f), h, aspect)
    } else {
        treemap(first, x, y, w, h * f, aspect) + treemap(rest, x, y + h * f, w, h * (1 - f), aspect)
    }
}
