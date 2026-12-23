package com.boldblot.backgammonplyground.ui.deepdive

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.boldblot.backgammonplyground.AppLog
import com.boldblot.backgammonplyground.ui.components.AdaptiveOptionDialog
import com.boldblot.backgammonplyground.ui.components.DialogAction
import com.boldblot.backgammonplyground.ui.components.DialogTwoColumn
import androidx.compose.ui.platform.LocalFocusManager
import com.boldblot.backgammonplyground.data.DivePalette
import com.boldblot.backgammonplyground.data.GridFill
import com.boldblot.backgammonplyground.data.Settings

private val SlotNames = listOf("Play 1", "Play 2", "Play 3", "Play 4", "Too good", "Double")

/** What each fill does, in a line. */
private fun GridFill.note(): String = when (this) {
    GridFill.SOLID -> "The colour of the best followed play fills the square; grey when the best play is not one you follow."
    GridFill.FIXED_BARS -> "A column for every followed play, a bar as high as the play is close to the best. A grey background: another play is best, so the bars are shorter."
    GridFill.BARS -> "Only the plays within the close limit get a column; the more plays are close, the narrower the bars. A grey background: another play is best."
    GridFill.BLOCKS -> "Blocks that fill the square, as big as the plays are close; the best at the top left. A grey block: a play you do not follow is best."
}

/**
 * Settings → Deep dive, the colours of the chart and grid: how the grid fills a square in Colour mode, and the palette
 * (standard, two for colour blindness, or your own). The grid and chart follow at once.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiveColourSettings(s: Settings, update: (f: (Settings) -> Settings) -> Unit) {
    val colours = DiveColours.of(s.deepDivePalette, s.deepDiveCustomColours)
    Text("Grid fill (Colour)", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (f in GridFill.entries) FilterChip(
            selected = s.deepDiveGridFill == f,
            onClick = { AppLog.i("Deep dive settings: grid fill ${f.name}"); update { it.copy(deepDiveGridFill = f) } },
            leadingIcon = { FillPreview(f, colours) },
            label = { Text(f.label) },
        )
    }
    Text(s.deepDiveGridFill.note(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    if (s.deepDiveGridFill != GridFill.SOLID) Text(
        "On cube grids the verdict fills the square and the nearest other action (the one that would win if the closest " +
            "decision turned over) gets a part as big as it is close.",
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Text("Colours", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (p in DivePalette.entries) FilterChip(
            selected = s.deepDivePalette == p,
            onClick = {
                AppLog.i("Deep dive settings: palette ${p.name}")
                // Custom starts from the colours shown now.
                update { it.copy(deepDivePalette = p, deepDiveCustomColours = if (p == DivePalette.CUSTOM && it.deepDiveCustomColours.isBlank()) DiveColours.encode(colours.all) else it.deepDiveCustomColours) }
            },
            label = { Text(p.label) },
        )
    }
    Text(s.deepDivePalette.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    var editing by remember { mutableStateOf<Int?>(null) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
        colours.all.forEachIndexed { k, c ->
            val custom = s.deepDivePalette == DivePalette.CUSTOM
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.then(if (custom) Modifier.clickable { editing = k } else Modifier)) {
                Box(Modifier.size(32.dp).background(c, CircleShape).border(1.dp, MaterialTheme.colorScheme.outline, CircleShape))
                Text(SlotNames[k], style = MaterialTheme.typography.labelSmall)
            }
        }
    }
    if (s.deepDivePalette == DivePalette.CUSTOM) Text("Tap a colour to change it.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(
        "Play 1 to 4 are the followed plays and the cube actions (no double, take, pass, beaver); Too good is the cube grid's " +
            "\"too good to double\"; Double is the cube's Double, as against No double. The red-green and blue-yellow sets are " +
            "suggestions picked to differ in lightness as well as hue; if they do not suit you, use Custom.",
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    editing?.let { k ->
        ColourDialog(SlotNames[k], colours.all[k], onDismiss = { editing = null }) { picked ->
            editing = null
            val list = colours.all.toMutableList().also { it[k] = picked }
            AppLog.i("Deep dive settings: custom colour ${SlotNames[k]} ${"%06X".format(picked.toArgb() and 0xFFFFFF)}")
            update { it.copy(deepDiveCustomColours = DiveColours.encode(list)) }
        }
    }
}

/** A square of three close plays (losses 0, .008, .014 against a .020 limit) drawn in fill [f]. */
@Composable
private fun FillPreview(f: GridFill, colours: DiveColours) {
    val parts = remember(f) {
        gridParts(f, listOf(GridEntry(0, 0f), GridEntry(1, 0.008f), GridEntry(2, 0.014f), GridEntry(3, 0.03f)), 0.02f, bestUnselected = false, aspect = 28f / 16f)
    }
    val empty = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
    Canvas(Modifier.size(width = 28.dp, height = 16.dp).clip(RoundedCornerShape(3.dp))) {
        drawRect(empty)
        for (p in parts.parts) drawRect(colours.plays[p.slot], Offset(p.x * size.width, p.y * size.height), Size(p.w * size.width, p.h * size.height))
    }
}

private val PickerColours = listOf(
    0xFF000000, 0xFFE69F00, 0xFF56B4E9, 0xFF009E73, 0xFFF0E442, 0xFF0072B2, 0xFFD55E00, 0xFFCC79A7,
    0xFF4477AA, 0xFFEE6677, 0xFF228833, 0xFFCCBB44, 0xFF66CCEE, 0xFFAA3377, 0xFFBBBBBB, 0xFFFFFFFF,
    0xFF1E88E5, 0xFFF4511E, 0xFF8E24AA, 0xFF00897B, 0xFF43A047, 0xFFFFBE26, 0xFF882255, 0xFF117733,
    0xFF332288, 0xFF88CCEE, 0xFFDDCC77, 0xFFAA4499, 0xFFCC3311, 0xFF009988, 0xFFEE7733, 0xFF777777,
).map { Color(it) }

/** A colour from a grid of safe choices, or typed as six hex digits. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ColourDialog(title: String, current: Color, onDismiss: () -> Unit, onPick: (Color) -> Unit) {
    var hex by remember { mutableStateOf("%06X".format(current.toArgb() and 0xFFFFFF)) }
    val typed = hex.trim().removePrefix("#").takeIf { it.length == 6 }?.toLongOrNull(16)?.let { Color((it or 0xFF000000L).toInt()) }
    val focus = LocalFocusManager.current
    AdaptiveOptionDialog(
        title = title,
        onDismiss = onDismiss,
        secondary = DialogAction("Cancel", onClick = onDismiss),
        primary = DialogAction("Use", enabled = typed != null, onClick = { typed?.let(onPick) }),
    ) { isLandscape ->
        DialogTwoColumn(
            isLandscape = isLandscape,
            leftWeight = 1.4f,
            rightWeight = 0.8f,
            left = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = if (isLandscape) 0.dp else 10.dp),
                ) {
                    for (c in PickerColours) Box(
                        Modifier.size(36.dp).background(c, CircleShape)
                            .border(if (c == (typed ?: current)) 3.dp else 1.dp, if (c == (typed ?: current)) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
                            .clickable {
                                focus.clearFocus()
                                hex = "%06X".format(c.toArgb() and 0xFFFFFF)
                            },
                    )
                }
            },
            right = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(hex, { hex = it.take(7) }, label = { Text("Hex, RRGGBB") }, singleLine = true, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.size(width = 48.dp, height = 36.dp).background(typed ?: current, RoundedCornerShape(6.dp)).border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(6.dp)))
                }
                Spacer(Modifier.height(2.dp))
            },
        )
    }
}
