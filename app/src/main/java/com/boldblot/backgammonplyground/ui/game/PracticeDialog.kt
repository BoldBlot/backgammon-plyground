package com.boldblot.backgammonplyground.ui.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.boldblot.backgammonplyground.AppLog
import com.boldblot.backgammonplyground.PlyGroundApp
import com.boldblot.backgammonplyground.core.CpuLevel
import com.boldblot.backgammonplyground.core.MistakeRate
import com.boldblot.backgammonplyground.core.Player
import com.boldblot.backgammonplyground.core.PositionIds
import com.boldblot.backgammonplyground.core.PracticeStart
import com.boldblot.backgammonplyground.data.Settings
import com.boldblot.backgammonplyground.ui.board.boardColorsFor
import com.boldblot.backgammonplyground.ui.components.AdaptiveOptionDialog
import com.boldblot.backgammonplyground.ui.components.CheckerIcon
import com.boldblot.backgammonplyground.ui.components.DialogAction
import com.boldblot.backgammonplyground.ui.components.DialogTwoColumn
import kotlinx.coroutines.launch

/** One entry of the opponent's list: a level as New match has them. */
private data class Rival(val label: String, val level: CpuLevel, val mistakes: MistakeRate)

private fun rivals(s: Settings): List<Rival> = buildList {
    add(Rival(CpuLevel.NEW_BEST.label, CpuLevel.NEW_BEST, s.mistakes))
    add(Rival("PR <1 · World champion", CpuLevel.MAXIMUM, s.mistakes))
    add(Rival("PR <2 · World class", CpuLevel.STRONG, s.mistakes))
    MistakeRate.presets.forEach { add(Rival("${it.name} · ${it.description}", CpuLevel.MISTAKES, it.rate)) }
    if (MistakeRate.presets.none { it.rate == s.mistakes }) add(Rival("Custom · ${s.mistakes.settingsText}", CpuLevel.MISTAKES, s.mistakes))
}

/** Play from here: which side to play in [xgid] and against whom; [onPlay] opens the game by its number in [PlyGroundApp.practices]. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PracticeDialog(app: PlyGroundApp, xgid: String, onDismiss: () -> Unit, onPlay: (Long) -> Unit) {
    val s = app.settings.settings.collectAsState(initial = null).value ?: return
    val position = remember(xgid) { runCatching { PositionIds.parseXgid(xgid) }.getOrNull() }
    val problem = if (position == null) "This position can't be read." else PracticeStart.problem(position)
    if (position == null || problem != null) {
        AdaptiveOptionDialog("Play from here", onDismiss, primary = DialogAction("OK", onClick = onDismiss)) { Text(problem.orEmpty()) }
        return
    }
    val list = remember { rivals(s) }
    var chosen by rememberSaveable { mutableIntStateOf(list.indexOfFirst { it.level == s.cpuLevel && (it.level != CpuLevel.MISTAKES || it.mistakes == s.mistakes) }.coerceAtLeast(0)) }
    var player by rememberSaveable(xgid) { mutableIntStateOf(PracticeStart.decider(position)) }
    var open by remember { mutableStateOf(false) }
    val colors = boardColorsFor(s)
    AdaptiveOptionDialog(
        "Play from here", onDismiss,
        primary = DialogAction("Play") {
            val r = list[chosen]
            val id = System.nanoTime()
            app.practices[id] = PracticeStart(PracticeStart.seenBy(position, player), r.level, r.mistakes, s.opponentEngine)
            AppLog.i("Play from here: $xgid, side ${if (player == PracticeStart.decider(position)) "to decide" else "other"}, against ${r.label}")
            app.appScope.launch { app.settings.update { it.copy(cpuLevel = r.level, mistakes = r.mistakes) } }
            onPlay(id)
        },
        secondary = DialogAction("Cancel", onClick = onDismiss),
    ) { land ->
        DialogTwoColumn(
            land,
            left = {
                Text("Opponent", style = MaterialTheme.typography.titleSmall)
                Box {
                    OutlinedButton(onClick = { open = true }, Modifier.fillMaxWidth()) {
                        Text(list[chosen].label, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Icon(Icons.Default.ArrowDropDown, null)
                    }
                    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                        list.forEachIndexed { i, r -> DropdownMenuItem(text = { Text(r.label) }, onClick = { chosen = i; open = false }) }
                    }
                }
            },
            right = {
                Text("You play", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (p in listOf(PracticeStart.decider(position), Player.other(PracticeStart.decider(position)))) FilterChip(
                        selected = player == p, onClick = { player = p },
                        label = { Text(if (p == PracticeStart.decider(position)) "The side to decide" else "The other side") },
                        leadingIcon = { CheckerIcon(if (p == Player.HUMAN) colors.human else colors.cpu, rim = if (p == Player.HUMAN) colors.humanRim else colors.cpuRim) },
                    )
                }
            },
        )
        Text(
            "One game, with the score and the cube of the position" + (if (position.dice != null) "; the roll shown is played first" else "") +
                ". It doesn't count in your statistics, and a match in progress stays as it is.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp),
        )
    }
}
