package com.boldblot.backgammonplyground.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.boldblot.backgammonplyground.AppLog
import com.boldblot.backgammonplyground.core.Bearoff
import com.boldblot.backgammonplyground.core.Board
import com.boldblot.backgammonplyground.core.Player
import com.boldblot.backgammonplyground.core.RaceCounts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Race counts: both players' pip count, effective pip count and wastage, then the Keith, Thorp and Trice rules for [onRoll]. [who] is on roll
 * ("you"); [names]: the player on roll and the other. Shows nothing when the position is no race.
 */
@Composable
fun RaceDialog(board: Board, onRoll: Int, who: String, names: List<String>, onDismiss: () -> Unit) {
    val verdicts = remember(board, onRoll) { RaceCounts.of(board, onRoll) } ?: return
    val players = listOf(onRoll, Player.other(onRoll))
    val home = players.map { Bearoff.home(board, it) != null }
    // Worked out off the UI thread: a full home board takes a moment the first time.
    val epc by produceState<List<Double?>?>(null, board) {
        val t0 = System.currentTimeMillis()
        value = withContext(Dispatchers.Default) { players.map { Bearoff.epc(board, it) } }
        AppLog.i("Race counts: EPC $value in ${System.currentTimeMillis() - t0} ms")
    }
    LaunchedEffect(board, onRoll) { AppLog.i("Race counts opened: pips ${players.map { board.pipCount(it) }}, $verdicts") }
    AdaptiveOptionDialog("Race counts", onDismiss, primary = DialogAction("OK", onClick = onDismiss)) { land ->
        fun figure(i: Int, value: (Double) -> Double) = if (!home[i]) "–" else epc?.get(i)?.let { String.format(Locale.US, "%.2f", value(it)) } ?: "…"
        DialogTwoColumn(
            land,
            left = {
                TableRow("", *names.map { it.removePrefix("the ").replaceFirstChar { c -> c.uppercase() } }.toTypedArray(), bold = true)
                TableRow("Pip count", *players.map { "${board.pipCount(it)}" }.toTypedArray())
                TableRow("Effective pip count", figure(0) { it }, figure(1) { it })
                TableRow("Wastage", figure(0) { it - board.pipCount(players[0]) }, figure(1) { it - board.pipCount(players[1]) })
                Text(
                    if (false in home) "The effective pip count (EPC) needs all checkers at home." else "EPC: the average number of rolls to bear off × 49/6. Wastage: EPC − pip count.",
                    Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!land) HorizontalDivider(Modifier.padding(vertical = 8.dp))
            },
            right = {
                Text("For $who, on roll.", style = MaterialTheme.typography.bodySmall)
                TableRow("", *verdicts.map { it.name }.toTypedArray(), bold = true)
                TableRow("Counts", *verdicts.map { "${it.roller} : ${it.opponent}" }.toTypedArray())
                TableRow("Double", *verdicts.map { yes(it.double) }.toTypedArray())
                TableRow("Redouble", *verdicts.map { yes(it.redouble) }.toTypedArray())
                TableRow("Opponent takes", *verdicts.map { yes(it.take) }.toTypedArray())
                Text(
                    "Keith, Thorp and Trice's rules of thumb for races without contact, for money play. Counts are each side's after the rule's adjustments, the player on roll first.",
                    Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
        )
    }
}
