package com.boldblot.backgammonplyground.ui.positions

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.boldblot.backgammonplyground.PlyGroundApp
import com.boldblot.backgammonplyground.AppLog
import com.boldblot.backgammonplyground.ui.components.fmt
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import com.boldblot.backgammonplyground.core.LabelChange
import com.boldblot.backgammonplyground.core.Labels
import com.boldblot.backgammonplyground.core.MyAnswer
import com.boldblot.backgammonplyground.core.Player
import com.boldblot.backgammonplyground.core.QuizAnswer
import com.boldblot.backgammonplyground.core.QuizLabelReport
import com.boldblot.backgammonplyground.core.QuizStats
import com.boldblot.backgammonplyground.core.QuizTally
import com.boldblot.backgammonplyground.core.Severity
import com.boldblot.backgammonplyground.data.AppJson
import com.boldblot.backgammonplyground.data.QuizAnswerEntity
import com.boldblot.backgammonplyground.data.QuizVerdict
import com.boldblot.backgammonplyground.data.Settings
import com.boldblot.backgammonplyground.ui.board.BoardView
import com.boldblot.backgammonplyground.ui.board.DiceView
import com.boldblot.backgammonplyground.ui.board.boardColorsFor
import com.boldblot.backgammonplyground.ui.components.ErrorPill
import com.boldblot.backgammonplyground.ui.components.LocalErrorUnit
import com.boldblot.backgammonplyground.ui.components.err

/** The kept answers as the statistics count them. */
internal fun quizAnswerOf(e: QuizAnswerEntity): QuizAnswer {
    val given = e.answer?.let { a -> runCatching { AppJson.decodeFromString<MyAnswer>(a) }.getOrNull() }
    return QuizAnswer(
        e.at, e.positionId, runCatching { QuizAnswer.Verdict.valueOf(e.verdict) }.getOrDefault(QuizAnswer.Verdict.NEUTRAL),
        e.error, e.cube, e.match, timedOut = given?.timedOut == true, repeat = given?.repeat == true,
    )
}

/** The cards of the round that cost the most, one per position, dearest first: answered, and neither right nor a repeat that didn't count. */
internal fun dearest(cards: List<QuizCard>, most: Int): List<QuizCard> = cards
    .filter { !it.result.practice && !it.result.timedOut && !it.result.right && it.result.error > 0f }
    .sortedByDescending { it.result.error / it.result.factor }.distinctBy { it.position.id }.take(most)

/** The labels of the round just ended. Only a quiz of My positions whose answers were kept changes the numbers over all quizzes. */
private suspend fun labelReport(app: PlyGroundApp, st: QuizState): QuizLabelReport {
    val cards = st.history.filter { !it.result.practice }
    val shown: (String) -> Boolean = { k -> k in st.settings.visible(setOf(k)) }
    val own = !st.friend && !st.detached && !st.setQuiz && !st.unrecorded
    val all = if (st.friend) emptyList() else QuizStats.forStats(app.positions.quizAnswers().map(::quizAnswerOf), st.countRepeats)
    val labels = HashMap<Long, Set<String>>()
    if (!st.friend) app.positions.positions(null).forEach { labels[it.id] = it.labels }
    // What this quiz sent to Learned is no longer among them.
    if (own) st.history.forEach { labels[it.position.id] = it.position.labels }
    return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
        val round = if (own) emptyList() else cards.mapIndexed { i, c ->
            QuizAnswer(0, i.toLong(), QuizAnswer.Verdict.valueOf(c.result.verdict.name), 0f, cube = c.result.cube != null, match = false)
        }
        QuizStats.labelReport(
            all, since = if (own) st.startedAt else Long.MAX_VALUE, labels = labels, shown = shown,
            apart = round, apartLabels = cards.withIndex().associate { (i, c) -> i.toLong() to c.position.labels },
        )
    }
}

/** How many weak and strong labels show before "More". */
private const val LABELS_SHOWN = 3

/**
 * What a quiz adds to its summary: how each label's share of right answers moved, the strong and weak labels over all quizzes, and the
 * costliest mistakes. [onOpen] opens a position, [onLabel] My positions filtered by a label.
 */
@Composable
internal fun QuizResults(st: QuizState, app: PlyGroundApp, onOpen: (Long) -> Unit, onLabel: (String) -> Unit) {
    val report by produceState<QuizLabelReport?>(null, st.startedAt, st.answered) {
        value = runCatching { labelReport(app, st) }.onSuccess { r ->
            AppLog.i("Quiz results: ${r.changes.size} labels in the quiz, ${r.changes.count { (it.change ?: 0.0) != 0.0 }} moved, weak ${r.weak.map { it.first }}, strong ${r.strong.map { it.first }}")
        }.onFailure { AppLog.error("Quiz results failed", it) }.getOrNull()
    }
    report?.let { r ->
        if (r.changes.isNotEmpty()) Changes(r.changes, onLabel)
        if (r.strong.isNotEmpty() || r.weak.isNotEmpty()) StrongAndWeak(r, onLabel)
    }
    Mistakes(st, onOpen)
}

@Composable
private fun Title(text: String, note: String? = null) = Column(Modifier.padding(top = 8.dp)) {
    Text(text, style = MaterialTheme.typography.titleMedium)
    if (note != null) Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** Two lists side by side, or one under the other where it is narrow. */
@Composable
private fun Pair2(left: (@Composable ColumnScope.() -> Unit)?, right: (@Composable ColumnScope.() -> Unit)?) = BoxWithConstraints(Modifier.fillMaxWidth()) {
    val both = listOfNotNull(left, right)
    if (maxWidth < 560.dp || both.size == 1 && maxWidth < 760.dp) Column(verticalArrangement = Arrangement.spacedBy(14.dp)) { both.forEach { Column(Modifier.fillMaxWidth(), content = it) } }
    else Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
        both.forEach { Column(Modifier.weight(1f), content = it) }
        if (both.size == 1) Box(Modifier.weight(1f))
    }
}

/** "62%", or "62.4%" where the whole numbers would hide the change. */
internal fun changeText(before: Double, after: Double): Pair<String, String> {
    val digits = if (fmt(before * 100, 0) == fmt(after * 100, 0)) 1 else 0
    return "${fmt(before * 100, digits)}%" to "${fmt(after * 100, digits)}%"
}

@Composable
private fun Changes(all: List<LabelChange>, onLabel: (String) -> Unit) {
    val better = all.filter { (it.change ?: 0.0) > 0 }.sortedByDescending { it.change }
    val worse = all.filter { (it.change ?: 0.0) < 0 }.sortedBy { it.change }
    val first = all.filter { it.change == null }
    val same = all.filter { it.change == 0.0 }
    val apart = first.size == all.size
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Title(
            if (apart) "Labels in this quiz" else "Labels that moved",
            if (apart) null else "The share of right answers over all your quizzes, before and after this one. Tap a label to see its positions.",
        )
        if (better.isNotEmpty() || worse.isNotEmpty()) Pair2(
            better.takeIf { it.isNotEmpty() }?.let { l -> { Change("▲ Better", l, verdictColor(QuizVerdict.RIGHT), onLabel) } },
            worse.takeIf { it.isNotEmpty() }?.let { l -> { Change("▼ Worse", l, verdictColor(QuizVerdict.WRONG), onLabel) } },
        )
        fun list(l: List<LabelChange>) = l.joinToString(", ") { "${Labels.title(it.label)} (${it.quiz.right} of ${it.quiz.answered} right)" }
        val small = MaterialTheme.typography.bodySmall
        val grey = MaterialTheme.colorScheme.onSurfaceVariant
        if (apart) Text(list(first), style = MaterialTheme.typography.bodyMedium)
        else if (first.isNotEmpty()) Text("Answered for the first time: ${list(first)}", style = small, color = grey)
        if (same.isNotEmpty()) Text("No change: ${same.joinToString(", ") { Labels.title(it.label) }}", style = small, color = grey)
    }
}

@Composable
private fun ColumnScope.Change(title: String, rows: List<LabelChange>, colour: Color, onLabel: (String) -> Unit) {
    Text(title, color = colour, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(bottom = 2.dp))
    val grey = MaterialTheme.colorScheme.onSurfaceVariant
    rows.forEach { c ->
        val (before, after) = changeText(c.before.rate ?: 0.0, c.after.rate ?: 0.0)
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).clickable { onLabel(c.label) }.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(Labels.title(c.label), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${c.quiz.right} of ${c.quiz.answered}", Modifier.width(58.dp), style = MaterialTheme.typography.bodySmall, color = grey, textAlign = TextAlign.End, maxLines = 1)
            Text("$before →", Modifier.width(72.dp), style = MaterialTheme.typography.bodyMedium, color = grey, textAlign = TextAlign.End, maxLines = 1)
            Text(after, Modifier.padding(start = 6.dp).width(48.dp), style = MaterialTheme.typography.bodyMedium, color = colour, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
private fun StrongAndWeak(r: QuizLabelReport, onLabel: (String) -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    val rate = r.overall.rate ?: 0.0
    Title("Strong and weak labels", "Over all your quizzes, labels with at least ${QuizStats.MIN_FOLDER} answers, against your ${fmt(rate * 100, 0)}% right in all (the line in each bar).")
    Pair2(
        r.weak.takeIf { it.isNotEmpty() }?.let { l -> { Rates("Weak points", l, rate, QuizVerdict.WRONG, onLabel) } },
        r.strong.takeIf { it.isNotEmpty() }?.let { l -> { Rates("Strong points", l, rate, QuizVerdict.RIGHT, onLabel) } },
    )
}

@Composable
private fun ColumnScope.Rates(title: String, all: List<Pair<String, QuizTally>>, overall: Double, verdict: QuizVerdict, onLabel: (String) -> Unit) {
    var more by rememberSaveable(title) { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
        if (all.size > LABELS_SHOWN) TextButton(onClick = { more = !more }) { Text(if (more) "Less" else "More") }
    }
    val rows = if (more) all else all.take(LABELS_SHOWN)
    val colour = verdictChipColor(verdict)
    rows.forEach { (label, t) ->
        val rate = (t.rate ?: 0.0).toFloat()
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).clickable { onLabel(label) }.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(Labels.title(label), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Box(Modifier.width(72.dp).height(8.dp).clip(RoundedCornerShape(3.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
                Box(Modifier.width(72.dp * rate).fillMaxHeight().background(colour))
                Box(Modifier.padding(start = 70.dp * overall.toFloat()).width(2.dp).fillMaxHeight().background(MaterialTheme.colorScheme.onSurface))
            }
            Text("${fmt(rate * 100.0, 0)}% of ${t.answered}", Modifier.width(88.dp), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End, maxLines = 1)
        }
    }
}

/** One list under the other, a row as the lists of My positions have them. */
@Composable
private fun Mistakes(st: QuizState, onOpen: (Long) -> Unit) {
    val cards = dearest(st.history, 3)
    if (cards.isEmpty()) return
    Column {
        Title(if (cards.size == 1) "The mistake" else "The costliest mistakes")
        cards.forEach { c ->
            val p = c.position.position
            val r = c.result
            val open = !(st.detached || r.deleted || r.removed != null)
            ListRow(
                selected = null, onClick = { if (open) onOpen(c.position.id) }, onLongClick = null,
                board = { m ->
                    BoardView(
                        board = p.board, modifier = m, colors = boardColorsFor(st.settings), mirrored = st.settings.mirrorBoard,
                        dice = listOfNotNull(p.dice?.let { DiceView(Player.HUMAN, it.highFirst) }), cube = p.setup.cube, cubeOffered = p.doubled, showNumbers = false,
                    )
                },
                title = "You: " + (r.youText ?: r.cubeAnswer?.label ?: decisionText(p, r.move, r.cube)),
                pill = { ErrorPill(err(-r.error / r.factor, LocalErrorUnit.current), r.severity.takeIf { it != Severity.NONE } ?: Severity.INACCURACY, mono = true) },
            ) {
                Text(
                    "Best: " + (r.bestText ?: r.bestCubeAnswer?.label ?: decisionText(p, r.bestMove, r.bestCube)),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
