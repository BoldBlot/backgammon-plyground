package com.boldblot.backgammonplyground.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.boldblot.backgammonplyground.AppLog

/** Action chip shown in the header (landscape) or footer (portrait) of [AdaptiveOptionDialog]. */
data class DialogAction(val label: String, val enabled: Boolean = true, val onClick: () -> Unit)

/**
 * Shared option/form dialog frame.
 * - Landscape (`width > height && width >= 560dp`): full usable width, 40dp header row with
 *   title, optional [headerExtra] and inline action chips, scrollable body with visible scrollbar.
 * - Portrait: 92% width (max 520dp), 48dp header row, scrollable body, footer row for actions.
 */
@Composable
fun AdaptiveOptionDialog(
    title: String,
    onDismiss: () -> Unit,
    primary: DialogAction? = null,
    secondary: DialogAction? = null,
    tertiary: DialogAction? = null,
    headerExtra: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.(isLandscape: Boolean) -> Unit,
) {
    val cfg = LocalConfiguration.current
    val land = cfg.screenWidthDp > cfg.screenHeightDp && cfg.screenWidthDp >= 560
    val scroll = rememberScrollState()
    LaunchedEffect(Unit) {
        AppLog.i("Dialog: $title (landscape=$land, ${cfg.screenWidthDp}x${cfg.screenHeightDp}dp)")
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            Modifier.fillMaxSize().safeDrawingPadding().imePadding(),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier.fillMaxSize().clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = onDismiss,
                ),
            )
            Surface(
                shape = RoundedCornerShape(if (land) 14.dp else 24.dp),
                tonalElevation = 6.dp,
                modifier = if (land) {
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                        .heightIn(max = (cfg.screenHeightDp * 0.94f).dp)
                } else {
                    Modifier
                        .fillMaxWidth(0.92f)
                        .widthIn(max = 520.dp)
                        .heightIn(max = (cfg.screenHeightDp * 0.85f).dp)
                },
            ) {
                Column {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = if (land) 40.dp else 48.dp)
                            .padding(horizontal = if (land) 12.dp else 16.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            title,
                            Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = if (land) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                        )
                        headerExtra?.invoke(this)
                        if (land) ActionChips(tertiary, secondary, primary)
                    }
                    HorizontalDivider(thickness = 0.5.dp)
                    Column(
                        Modifier
                            .weight(1f, fill = false)
                            .scrollbar(scroll)
                            .verticalScroll(scroll)
                            .padding(
                                start = if (land) 12.dp else 16.dp,
                                end = if (land) 16.dp else 20.dp,
                                top = 8.dp,
                                bottom = 8.dp,
                            ),
                    ) {
                        content(land)
                    }
                    if (!land && (primary != null || secondary != null || tertiary != null)) {
                        HorizontalDivider(thickness = 0.5.dp)
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        ) {
                            ActionChips(tertiary, secondary, primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionChips(tertiary: DialogAction?, secondary: DialogAction?, primary: DialogAction?) {
    val cs = MaterialTheme.colorScheme
    listOf(tertiary to false, secondary to false, primary to true).forEach { (action, inverted) ->
        if (action == null) return@forEach
        Surface(
            onClick = action.onClick,
            enabled = action.enabled,
            shape = RoundedCornerShape(8.dp),
            color = when {
                !inverted -> Color.Transparent
                action.enabled -> cs.onSurface
                else -> cs.onSurface.copy(alpha = 0.12f)
            },
            border = if (inverted) null else BorderStroke(
                1.dp,
                if (action.enabled) cs.outlineVariant else cs.outlineVariant.copy(alpha = 0.55f),
            ),
        ) {
            Text(
                action.label,
                Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                softWrap = false,
                color = when {
                    !action.enabled -> cs.onSurface.copy(alpha = 0.38f)
                    inverted -> cs.surface
                    else -> cs.onSurfaceVariant
                },
            )
        }
    }
}

/** Side-by-side weighted columns in landscape, stacked vertically in portrait. */
@Composable
fun DialogTwoColumn(
    isLandscape: Boolean,
    leftWeight: Float = 1f,
    rightWeight: Float = 1f,
    left: @Composable ColumnScope.() -> Unit,
    right: @Composable ColumnScope.() -> Unit,
) {
    if (isLandscape) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(leftWeight), content = left)
            Column(Modifier.weight(rightWeight), content = right)
        }
    } else {
        Column(Modifier.fillMaxWidth()) {
            left()
            right()
        }
    }
}

/** Chip group with the label on the left in landscape and stacked above in portrait. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LabeledChipGroup(
    isLandscape: Boolean,
    label: String,
    labelWidth: Dp = 88.dp,
    modifier: Modifier = Modifier,
    chips: @Composable () -> Unit,
) {
    if (isLandscape) {
        Row(
            modifier.fillMaxWidth().padding(bottom = 4.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                label,
                Modifier.width(labelWidth).padding(top = 12.dp),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                content = { chips() },
            )
        }
    } else {
        Column(modifier.fillMaxWidth().padding(bottom = 4.dp)) {
            Text(
                label,
                Modifier.padding(top = 6.dp),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), content = { chips() })
        }
    }
}
