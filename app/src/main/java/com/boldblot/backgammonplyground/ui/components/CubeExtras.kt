package com.boldblot.backgammonplyground.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.boldblot.backgammonplyground.AppLog
import com.boldblot.backgammonplyground.core.Board
import com.boldblot.backgammonplyground.core.CubeContext
import com.boldblot.backgammonplyground.core.CubeEval
import com.boldblot.backgammonplyground.core.CubeInformation
import com.boldblot.backgammonplyground.core.CubePointSet
import com.boldblot.backgammonplyground.core.PlayerCubeInfo
import com.boldblot.backgammonplyground.core.DecisionKind
import com.boldblot.backgammonplyground.core.DecisionRecord
import com.boldblot.backgammonplyground.core.Player
import com.boldblot.backgammonplyground.core.PositionIds
import com.boldblot.backgammonplyground.core.PositionSetup
import com.boldblot.backgammonplyground.core.RaceCounts
import java.util.Locale

/** The position behind a cube table, the doubler on roll: what its cube points and race counts are worked out from. */
data class CubeSituation(
    val board: Board, val ctx: CubeContext,
    /** The two players of a match the user only watched, the one in the user's place first. */
    val names: Pair<String, String>? = null,
) {
    companion object {
        /** The situation of [d]'s cube decision; a take or pass is seen from the doubler. */
        fun of(d: DecisionRecord, matchLength: Int, jacoby: Boolean): CubeSituation? {
            if (d.kind.isRaccoonDecision) return null
            val doubler = if (d.kind.isResponse) Player.other(d.player) else d.player
            return CubeSituation(d.board, CubeContext(matchLength, d.score, d.crawford, jacoby, d.cube, doubler))
        }
    }

    /** The XGID of the position, for the log. */
    val xgid: String
        get() = PositionIds.toXgid(
            PositionSetup(
                board, ctx.onRoll, cube = ctx.cube, matchLength = ctx.matchLength, score = ctx.score,
                crawford = ctx.crawford, jacoby = ctx.jacoby, format = "XGID",
            ),
        )
}

/**
 * The "Cube information" (XG's name for the cube points window) and (races, with [race]) "Race counts" buttons under a
 * cube table. The window's state lives with the caller ([infoShown]), which opens it from its cubeless equity bar too.
 * [dots]: the roller's and the other player's checker colour and rim, for the window's headings.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CubeExtras(
    situation: CubeSituation, eval: CubeEval, rollerHuman: Boolean, race: Boolean,
    infoShown: Boolean, onInfoShown: (Boolean) -> Unit, dots: Pair<Pair<Color, Color>, Pair<Color, Color>>? = null,
) {
    val info = remember(situation, eval, infoShown) {
        if (infoShown) CubeInformation.of(eval.probs, situation.ctx, situation.board) else null
    }
    LaunchedEffect(info) {
        val i = info ?: return@LaunchedEffect
        AppLog.i(
            "Cube information ${situation.xgid}: roller ${i.roller}, opponent ${i.opponent} (x=${i.cubeLife})",
        )
    }
    var races by remember(situation) { mutableStateOf(false) }
    val verdicts = remember(situation, race) { if (race) RaceCounts.of(situation.board, situation.ctx.onRoll) else null }
    val possible = remember(situation, eval) { eval.cubeAvailable && eval.probs.size >= 5 }
    if (!possible && verdicts == null) return
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (possible) Chip("Cube information", Icons.Outlined.Info) { onInfoShown(true) }
        if (verdicts != null) Chip("Race counts", Icons.AutoMirrored.Outlined.List) {
            races = true
            AppLog.i("Race counts ${situation.xgid}: $verdicts")
        }
    }
    val names = situation.names
    val who = names?.let { if (rollerHuman) it.first else it.second } ?: if (rollerHuman) "you" else "the opponent"
    val other = names?.let { if (rollerHuman) it.second else it.first } ?: if (rollerHuman) "the opponent" else "you"
    info?.let { i ->
        val ctx = situation.ctx
        val cfg = LocalConfiguration.current
        val wide = cfg.screenWidthDp >= 600 || cfg.screenWidthDp > cfg.screenHeightDp
        AlertDialog(
            onDismissRequest = { onInfoShown(false) },
            properties = DialogProperties(usePlatformDefaultWidth = !wide),
            modifier = if (wide) Modifier.widthIn(max = 780.dp).fillMaxWidth(0.94f) else Modifier,
            title = { Text("Cube information") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text("${names?.let { "$who's" } ?: if (rollerHuman) "Your" else "The opponent's"} winning chance (on roll) is now ${percent(eval.probs[0].toDouble())}.", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(6.dp))
                    val blocks: List<@Composable (Modifier) -> Unit> = listOf(
                        { m -> PlayerBlock(m, who, dots?.first, i.roller) },
                        { m -> PlayerBlock(m, other, dots?.second, i.opponent) },
                    )
                    if (wide) Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) { blocks.forEach { it(Modifier.weight(1f)) } }
                    else Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { blocks.forEach { it(Modifier.fillMaxWidth()) } }
                    i.points?.let { p ->
                        Spacer(Modifier.height(10.dp))
                        TableRow("Gammon price", "Cube ${ctx.cube.value}", "Cube ${2 * ctx.cube.value}", bold = true)
                        TableRow(who.replaceFirstChar { it.uppercase() }, price(p.gammonNow.roller), price(p.gammonDoubled.roller))
                        TableRow(other.replaceFirstChar { it.uppercase() }, price(p.gammonNow.opponent), price(p.gammonDoubled.opponent))
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Estimates by Janowski's formulas from this analysis's gammon chances (cube life ${String.format(Locale.US, "%.2f", i.cubeLife)} " +
                            "for the live cube). As in XG, each player's points are those of a player who may double. The decision above comes from the engine and may differ." +
                            if (ctx.matchLength <= 0 && ctx.jacoby && ctx.cube.centred) " Jacoby: gammons do not count before a double." else "",
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = { TextButton(onClick = { onInfoShown(false) }) { Text("OK") } },
        )
    }
    if (races && verdicts != null) {
        AlertDialog(
            onDismissRequest = { races = false },
            title = { Text("Race counts") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text("For $who, on roll.", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(6.dp))
                    TableRow("", *verdicts.map { it.name }.toTypedArray(), bold = true)
                    TableRow("Counts", *verdicts.map { "${it.roller} : ${it.opponent}" }.toTypedArray())
                    TableRow("Double", *verdicts.map { yes(it.double) }.toTypedArray())
                    TableRow("Redouble", *verdicts.map { yes(it.redouble) }.toTypedArray())
                    TableRow("Opponent takes", *verdicts.map { yes(it.take) }.toTypedArray())
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Keith, Thorp and Trice's rules of thumb for races without contact, for money play. " +
                            "Counts are each side's after the rule's adjustments, the player on roll first.",
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = { TextButton(onClick = { races = false }) { Text("OK") } },
        )
    }
}

/** One player's half of XG's Cube Information: Take, Double, Cash and Too good point, dead and live, then the ratios. */
@Composable
private fun PlayerBlock(modifier: Modifier, name: String, dot: Pair<Color, Color>?, p: PlayerCubeInfo) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (dot != null) {
                Box(Modifier.size(12.dp).clip(CircleShape).background(dot.first).border(1.dp, dot.second, CircleShape))
                Spacer(Modifier.width(6.dp))
            }
            Text(name.replaceFirstChar { it.uppercase() }, Modifier.weight(1.4f), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            Text("Dead cube", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End)
            Text("Live cube", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End)
        }
        // A point that never comes is 100%, as XG shows it; a player who cannot double has none ("–").
        fun at(set: CubePointSet?, v: (CubePointSet) -> Double?) = if (set == null) "–" else percent2(v(set) ?: 1.0)
        TableRow("Take Point", percent2(p.takeDead), percent2(p.takeLive))
        TableRow("Double Point", at(p.dead) { it.double }, at(p.live) { it.double })
        TableRow("Cash Point", at(p.dead) { it.cash }, at(p.live) { it.cash })
        TableRow("Too Good Point", at(p.dead) { it.tooGood }, at(p.live) { it.tooGood })
        TableRow("Gammon ratio", percent2(p.gammonRatio), "")
        TableRow("Bg. ratio", percent2(p.bgRatio), "")
    }
}

@Composable
private fun Chip(label: String, icon: ImageVector, onClick: () -> Unit) {
    AssistChip(onClick = onClick, label = { Text(label) }, leadingIcon = { Icon(icon, null, Modifier.size(AssistChipDefaults.IconSize)) })
}

private fun yes(b: Boolean) = if (b) "Yes" else "No"

private fun percent(v: Double?, none: String = "–") = if (v == null) none else String.format(Locale.US, "%.1f%%", 100 * v)

private fun percent2(v: Double?) = if (v == null) "–" else String.format(Locale.US, "%.2f%%", 100 * v)

private fun price(v: Double) = String.format(Locale.US, "%.2f", v)

/** A label and equal columns after it. */
@Composable
private fun TableRow(label: String, vararg cells: String, bold: Boolean = false) {
    Row(Modifier.fillMaxWidth()) {
        val weight = if (bold) FontWeight.SemiBold else FontWeight.Normal
        Text(label, Modifier.weight(1.4f), style = MaterialTheme.typography.bodySmall, fontWeight = weight)
        for (c in cells) Text(c, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, fontWeight = weight, textAlign = TextAlign.End)
    }
}
