package com.boldblot.backgammonplyground.ui.review

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.boldblot.backgammonplyground.PlyGroundApp
import com.boldblot.backgammonplyground.data.QueuedDecision

/** The analysis queue: the decision being analyzed, and those that wait. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueScreen(app: PlyGroundApp, onBack: () -> Unit) {
    val q by app.queue.state.collectAsState()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Analysis queue") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                actions = { TextButton(onClick = app.queue::stop, enabled = q.left > 0) { Text("Stop all") } },
            )
        },
    ) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize().padding(horizontal = 16.dp)) {
            if (q.left == 0) item {
                Column(Modifier.padding(vertical = 8.dp)) {
                    Text(if (q.done > 0) "Done: ${q.done} analyzed" else "Nothing is queued", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "To analyze a decision more deeply, hold it in a review and choose \"Add to queue\", or add all your mistakes from the review's ⋮ menu.",
                        Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            q.running?.let { d ->
                item(key = "running") {
                    Column(Modifier.padding(bottom = 8.dp)) {
                        Text("Analyzing: ${q.done + 1} of ${q.total}", style = MaterialTheme.typography.titleSmall)
                        LinearProgressIndicator(progress = { q.done / q.total.coerceAtLeast(1).toFloat() }, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp))
                        QueuedText(d)
                    }
                    HorizontalDivider()
                }
            }
            items(q.waiting, key = { "${it.game.matchId}-${it.game.number}-${it.index}" }) { d ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    QueuedText(d, Modifier.weight(1f).padding(vertical = 6.dp))
                    IconButton(onClick = { app.queue.toTop(d) }, enabled = d != q.waiting.first()) { Icon(Icons.Default.VerticalAlignTop, "Do this one next") }
                    IconButton(onClick = { app.queue.remove(d) }) { Icon(Icons.Default.Close, "Take out of the queue") }
                }
                HorizontalDivider()
            }
            item {
                Text(
                    "It runs in the background, behind the analysis of the game you play. What is done is kept; what still waits is dropped when the app closes.",
                    Modifier.padding(vertical = 10.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun QueuedText(d: QueuedDecision, modifier: Modifier = Modifier) = Column(modifier) {
    Text(d.text, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    Text(
        d.match + "\n" + (if (d.isCube) "cube " else "checker play ") + d.level,
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
