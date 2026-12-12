package com.boldblot.backgammonplyground.ui.review

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.boldblot.backgammonplyground.core.Depth
import com.boldblot.backgammonplyground.core.EngineKind
import com.boldblot.backgammonplyground.data.Settings
import com.boldblot.backgammonplyground.ui.components.AnalysisLevelPicker

/** What "Analyze again" was asked to do. */
data class ReanalyzeRequest(
    val engine: EngineKind,
    val checker: Depth,
    val cube: Depth,
    /** The whole match rather than the game shown. */
    val wholeMatch: Boolean = false,
    /** The computer's decisions too. */
    val cpu: Boolean = true,
)

/**
 * Engine and depths for analyzing again, starting from the analysis settings. [gameNumber]
 * (game review only) offers this game or the whole match, and the computer's decisions.
 */
@Composable
fun ReanalyzeDialog(
    settings: Settings, gameNumber: Int?, onDismiss: () -> Unit,
    /** The computer's decisions are on by default: as in the settings, or because some of them were never analyzed. */
    cpuDefault: Boolean = settings.cpuAnalysis,
    /** A match position or game: the match depths in Settings to start from, and the searches by played-out games on offer. */
    match: Boolean = false,
    /** The whole match (from the game quiz's menu): no game to pick, the computer's decisions on offer. */
    wholeMatch: Boolean = false,
    title: String = "Analyze again",
    onStart: (ReanalyzeRequest) -> Unit,
) {
    val landscape = androidx.compose.ui.platform.LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    var r by remember { mutableStateOf(ReanalyzeRequest(settings.analysisEngine, settings.checkerDepth(match), settings.cubeDepth(match), wholeMatch = wholeMatch, cpu = cpuDefault)) }
    // The options below the depths: this game or the match, the computer's decisions.
    val options: @Composable () -> Unit = {
        if (gameNumber != null || wholeMatch) {
            Spacer(Modifier.height(if (landscape) 4.dp else 10.dp))
            if (gameNumber != null) SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf(false to "Game $gameNumber", true to "Whole match").forEachIndexed { i, (whole, label) ->
                    SegmentedButton(
                        selected = r.wholeMatch == whole, onClick = { r = r.copy(wholeMatch = whole) },
                        shape = SegmentedButtonDefaults.itemShape(i, 2),
                    ) { Text(label, maxLines = 1) }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("The computer's decisions too", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                Switch(r.cpu, { r = r.copy(cpu = it) })
            }
            Text(
                "The new analysis replaces the old one, in the review and in your statistics.",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        // Wider than the default, so that four depth buttons fit across (and two columns in landscape).
        modifier = Modifier.fillMaxWidth(0.94f).widthIn(max = if (landscape) 760.dp else 520.dp),
        properties = DialogProperties(usePlatformDefaultWidth = false),
        title = if (landscape) null else ({ Text(title) }),
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (landscape) Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 4.dp))
                AnalysisLevelPicker(
                    engine = r.engine, onEngine = { r = r.copy(engine = it) },
                    checker = r.checker, cube = r.cube, onChange = { c, cube -> r = r.copy(checker = c, cube = cube) }, match = match,
                    landscape = landscape, extra = if (landscape) options else null,
                )
                if (!landscape) options()
            }
        },
        confirmButton = { TextButton(onClick = { onStart(r) }) { Text("Analyze") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
