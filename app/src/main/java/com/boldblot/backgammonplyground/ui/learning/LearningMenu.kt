package com.boldblot.backgammonplyground.ui.learning

import androidx.compose.material.icons.filled.BarChart
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.filled.GpsFixed

/** The learning tools a screen offers; [map], [practice] and [hits] null while it has no position for them. */
class LearningTools(
    val table: () -> Unit, val map: (() -> Unit)?, val practice: (() -> Unit)?, val hits: (() -> Unit)?,
    /** Race counts; null while the two sides can still hit each other. */
    val race: (() -> Unit)? = null,
)

@Composable
fun LearningToolsMenu(expanded: Boolean, onDismiss: () -> Unit, tools: LearningTools) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(
            text = { Text("Match equity table") }, leadingIcon = { Icon(Icons.Default.GridOn, null) },
            onClick = { onDismiss(); tools.table() },
        )
        DropdownMenuItem(
            text = { Text("Temperature map") }, leadingIcon = { Icon(Icons.Default.Thermostat, null) },
            enabled = tools.map != null, onClick = { onDismiss(); tools.map?.invoke() },
        )
        DropdownMenuItem(
            text = { Text("Practice good / bad rolls") }, leadingIcon = { Icon(Icons.Default.TrackChanges, null) },
            enabled = tools.practice != null, onClick = { onDismiss(); tools.practice?.invoke() },
        )
        DropdownMenuItem(
            text = { Text("Mark the rolls that hit") }, leadingIcon = { Icon(Icons.Default.GpsFixed, null) },
            enabled = tools.hits != null, onClick = { onDismiss(); tools.hits?.invoke() },
        )
        DropdownMenuItem(
            text = { Text("Race counts") }, leadingIcon = { Icon(Icons.Default.BarChart, null) },
            enabled = tools.race != null, onClick = { onDismiss(); tools.race?.invoke() },
        )
    }
}

/** The open book. */
@Composable
fun LearningToolsButton(tools: LearningTools) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) { Icon(Icons.AutoMirrored.Filled.MenuBook, "Learning tools") }
        LearningToolsMenu(open, { open = false }, tools)
    }
}
