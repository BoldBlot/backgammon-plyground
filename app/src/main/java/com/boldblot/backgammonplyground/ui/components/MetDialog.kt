package com.boldblot.backgammonplyground.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.boldblot.backgammonplyground.AppLog
import com.boldblot.backgammonplyground.core.KazarossMet
import java.util.Locale

/**
 * The match equity table (Kazaross XG2): the winning chance of the player needing the row's points against one needing
 * the column's. [away] (you, the opponent) is highlighted and scrolled to; null outside a match.
 */
@Composable
fun MetDialog(away: Pair<Int, Int>?, postCrawford: Boolean = false, onDismiss: () -> Unit) {
    var post by remember { mutableStateOf(postCrawford) }
    val across = rememberScrollState()
    val down = rememberScrollState()
    val cellWidth = 40.dp
    val cellHeight = 24.dp
    val density = LocalDensity.current
    LaunchedEffect(Unit) {
        AppLog.i("Match equity table opened at " + (away?.let { "${it.first}-away ${it.second}-away" } ?: "no match"))
        // Two cells before the current one stay in view.
        away?.let { (a, b) ->
            down.scrollTo(with(density) { (cellHeight * maxOf(0, a - 3)).roundToPx() })
            across.scrollTo(with(density) { (cellWidth * maxOf(0, b - 3)).roundToPx() })
        }
    }
    val n = KazarossMet.LENGTH
    @Composable
    fun Cell(text: String, head: Boolean = false, here: Boolean = false) {
        Text(
            text,
            Modifier.width(cellWidth).background(if (here) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface.copy(alpha = 0f)).padding(vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, maxLines = 1,
            fontWeight = if (head || here) FontWeight.Bold else FontWeight.Normal,
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Match equity table") },
        text = {
            Column {
                Text("Your winning chance (%) when you need the points down the side and your opponent those across the top (Kazaross XG2).", style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(selected = !post, onClick = { post = false }, label = { Text("Pre-Crawford") })
                    FilterChip(selected = post, onClick = { post = true }, label = { Text("Post-Crawford") })
                }
                // The points you need (down the side) and the opponent's (across) stay in view while the table scrolls.
                Row {
                    Cell("")
                    Row(Modifier.horizontalScroll(across)) { for (b in 1..n) Cell("$b", head = true, here = away?.second == b) }
                }
                Row(Modifier.weight(1f, fill = false).verticalScroll(down)) {
                    Column { for (a in 1..n) Cell("$a", head = true, here = away?.first == a) }
                    Column(Modifier.horizontalScroll(across)) {
                        for (a in 1..n) Row {
                            for (b in 1..n) Cell(
                                String.format(Locale.US, "%.1f", 100 * KazarossMet.mwc(a, b, post && minOf(a, b) == 1)),
                                here = away?.first == a && away.second == b,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("OK") } },
    )
}
