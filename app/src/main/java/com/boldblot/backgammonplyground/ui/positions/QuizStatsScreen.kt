package com.boldblot.backgammonplyground.ui.positions

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.boldblot.backgammonplyground.PlyGroundApp
import com.boldblot.backgammonplyground.core.SrsStats
import com.boldblot.backgammonplyground.core.QuizAnswer
import com.boldblot.backgammonplyground.core.QuizStats
import com.boldblot.backgammonplyground.core.QuizStatsReport
import com.boldblot.backgammonplyground.AppLog
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.collectAsState
import com.boldblot.backgammonplyground.core.QuizBucket
import com.boldblot.backgammonplyground.core.QuizTally
import com.boldblot.backgammonplyground.ui.components.GroupedBarChart
import com.boldblot.backgammonplyground.ui.components.LineChart
import com.boldblot.backgammonplyground.ui.components.fmt
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale
import com.boldblot.backgammonplyground.core.MyAnswer
import com.boldblot.backgammonplyground.data.AppJson
import kotlinx.serialization.decodeFromString

private enum class Period(val label: String, val days: Int) { WEEK("7 days", 7), MONTH("30 days", 30), ALL("All time", 0) }

private val dayFmt = SimpleDateFormat("d MMM", Locale.getDefault())

private fun pct(r: Double?) = if (r == null) "–" else "${fmt(r * 100, 0)}%"

private fun tallyText(t: QuizTally) = if (t.answered == 0) "–" else "${pct(t.rate)} of ${t.answered}"

/** The quiz's statistics: how the answers kept so far went (not Quiz a friend). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuizStatsBody(app: PlyGroundApp, onOpenFolder: (Long) -> Unit, onOpenLabel: (String) -> Unit, modifier: Modifier = Modifier) {
    var period by remember { mutableStateOf(Period.MONTH) }
    var report by remember { mutableStateOf<QuizStatsReport?>(null) }
    var empty by remember { mutableStateOf(false) }
    // The answers of the period, oldest first, for the rolling average.
    var answers by remember { mutableStateOf<List<QuizAnswer>>(emptyList()) }
    var window by remember { mutableStateOf(10) }
    var byError by remember { mutableStateOf(false) }
    // Every answer kept, for the answers chart (it has its own choice of span).
    var every by remember { mutableStateOf<List<QuizAnswer>>(emptyList()) }
    val settings by app.settings.settings.collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    // Spaced repetition: worked out from all the answers, whatever the period above.
    var srs by remember { mutableStateOf<SrsStats.Report?>(null) }
    LaunchedEffect(settings?.srsRetentionPct, settings?.srsEnabled, settings?.srsLeechLapses) {
        val s = settings?.takeIf { it.srsEnabled } ?: run { srs = null; return@LaunchedEffect }
        val byPosition = app.positions.srsReviews()
        val active = app.positions.activeIds()
        srs = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { SrsStats.report(byPosition, active, s.srsRetention, System.currentTimeMillis(), java.time.ZoneId.systemDefault(), s.srsLeechLapses) }
    }
    LaunchedEffect(period, settings?.srsCountRepeats) {
        val countRepeats = settings?.srsCountRepeats ?: return@LaunchedEffect
        val raw = app.positions.quizAnswers().map {
            val parsed = it.answer?.let { a -> runCatching { AppJson.decodeFromString<MyAnswer>(a) }.getOrNull() }
            QuizAnswer(
                it.at, it.positionId,
                runCatching { QuizAnswer.Verdict.valueOf(it.verdict) }.getOrDefault(QuizAnswer.Verdict.NEUTRAL),
                it.error, it.cube, it.match,
                timedOut = parsed?.timedOut == true,
                repeat = parsed?.repeat == true,
            )
        }
        val all = QuizStats.forStats(raw, countRepeats)
        val skipped = raw.size - all.size
        if (skipped > 0) AppLog.i("Quiz statistics: skipped $skipped repeat answer${if (skipped == 1) "" else "s"} (count repeats off)")
        empty = raw.isEmpty()
        every = all
        val since = if (period.days == 0) 0L else System.currentTimeMillis() - period.days * 86_400_000L
        val links = app.positions.folderLinks()
        val folders = links.map { it.positionId to it.name }
        val labels = app.positions.positions(null).map { it.id to it.labels }
        val r = QuizStats.report(all, folders, since, folderIds = links.associate { it.name to it.categoryId }, labels = labels)
        answers = all.filter { it.at >= since }.sortedBy { it.at }
        report = r
    }
    run {
        val r = report
        Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (r == null) {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                return@Column
            }
            if (empty) {
                Text("No answers kept yet. Quiz your positions and they show up here (Quiz a friend is not counted).")
                return@Column
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Period.entries.forEach { p -> FilterChip(selected = period == p, onClick = { period = p }, label = { Text(p.label) }) }
            }
            val t = r.total
            Text(pct(t.rate), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.SemiBold)
            Text(
                "right of ${t.answered} answers · ${t.right} right · ${t.wrong} wrong · ${t.neutral} neutral",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row2("Streak", "${r.streak} day${if (r.streak == 1) "" else "s"} (best ${r.bestStreak})")
            Row2("Average equity lost per answer", r.averageError?.let { fmt(it, 3) } ?: "–")
            Row2("Checker plays", tallyText(r.checker))
            Row2("Cube decisions", tallyText(r.cube))
            Row2("Match positions", tallyText(r.match))
            Row2("Unlimited positions", tallyText(r.money))
            val points = r.days.filter { it.tally.answered > 0 }
            if (points.size >= 2) {
                Text("Right per day", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 10.dp))
                val shown = points.takeLast(60)
                LineChart(
                    values = shown.map { (it.tally.rate ?: 0.0) * 100 },
                    labels = shown.map { dayFmt.format(Date(LocalDate.ofEpochDay(it.day).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli())) + " · ${it.tally.answered} answers" },
                    valueFormat = { fmt(it, 0) + "%" },
                )
            }
            // The rolling average: right per cent over the last 10 / 20 / 50 / 100 answers, at each answer.
            if (answers.size >= 10) {
                Text("Rolling average", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(10, 20, 50, 100).forEach { n -> FilterChip(selected = window == n, onClick = { window = n }, label = { Text("Last $n") }) }
                }
                // % good (answers right) or the average error (mEq lost per answer).
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = !byError, onClick = { byError = false }, label = { Text("% good") })
                    FilterChip(selected = byError, onClick = { byError = true }, label = { Text("Average error") })
                }
                // Time-outs lost no known equity: the average error is over the other answers.
                val rated = if (byError) answers.filterNot { it.timedOut } else answers
                val rolling = (if (byError) QuizStats.rollingError(rated, window) else QuizStats.rolling(rated, window)).takeLast(200)
                if (rolling.size >= 2) LineChart(
                    values = rolling.map { if (byError) it.second * 1000 else it.second * 100 },
                    labels = rolling.map { (i, _) -> "Answer ${i + 1} · " + dayFmt.format(Date(rated[i].at)) },
                    valueFormat = { if (byError) fmt(it, 1) + " mEq" else fmt(it, 0) + "%" },
                    floorAt = 0.0, ceilingAt = if (byError) null else 100.0,
                ) else Text("Needs more than $window answers in this period.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            settings?.let { s ->
                val unit = s.quizAnswersUnit
                val count = s.quizAnswersCount.takeIf { it in unit.counts } ?: unit.usual
                fun choose(u: QuizBucket, n: Int) {
                    AppLog.i("Quiz statistics: answers per ${u.label.lowercase()}, last $n")
                    scope.launch { app.settings.update { it.copy(quizAnswersUnit = u, quizAnswersCount = n) } }
                }
                Text("Answers per ${unit.label.lowercase()}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    QuizBucket.entries.forEach { u -> FilterChip(selected = unit == u, onClick = { choose(u, u.usual) }, label = { Text(u.label) }) }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    unit.counts.forEach { n -> FilterChip(selected = count == n, onClick = { choose(unit, n) }, label = { Text("Last $n") }) }
                }
                val shown = remember(every, unit, count) { QuizStats.buckets(every, unit, count) }
                val format = java.time.format.DateTimeFormatter.ofPattern(if (unit == QuizBucket.MONTH) "MMM ''yy" else "d MMM", Locale.getDefault())
                GroupedBarChart(
                    groups = shown.map { it.first.format(format) },
                    series = listOf("Answers" to shown.map { it.second.toDouble() }),
                    valueFormat = { fmt(it, 0) },
                    verticalLabels = true,
                )
            }
            srs?.takeIf { it.scheduled > 0 || it.reviews > 0 }?.let { q ->
                Text("Spaced repetition", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 10.dp))
                Row2("Due now", "${q.dueNow} of ${q.scheduled} positions")
                if (q.leeches > 0) Row2("Recurring trouble", "${q.leeches} position${if (q.leeches == 1) "" else "s"}")
                Row2("New positions answered today", settings?.srsNewPerDay?.takeIf { it > 0 }?.let { "${q.newToday} of $it" } ?: "${q.newToday}")
                Row2(
                    "Remembered, last ${SrsStats.WINDOW_DAYS} days",
                    q.retention?.let { "${pct(it)} of ${q.reviews} (aim ${pct(q.target)})" } ?: "no review yet",
                )
                Text(
                    "Remembered counts the answers a day or more after the one before that were not graded Again. Due in the next days:",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val dayFormat = java.time.format.DateTimeFormatter.ofPattern("EEE", Locale.getDefault())
                GroupedBarChart(
                    groups = q.forecast.mapIndexed { i, (d, _) -> if (i == 0) "Today" else d.format(dayFormat) },
                    series = listOf("Due" to q.forecast.map { it.second.toDouble() }),
                    valueFormat = { if (it % 1.0 == 0.0) fmt(it, 0) else fmt(it, 1) },
                )
            }
            if (r.folders.isNotEmpty()) {
                Text("Hardest folders", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 10.dp))
                Text("Lowest right-rate first; folders with at least ${QuizStats.MIN_FOLDER} answers.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                r.folders.take(8).forEach { f ->
                    Row(Modifier.fillMaxWidth().clickable(enabled = f.id != null) { f.id?.let(onOpenFolder) }.padding(vertical = 4.dp)) {
                        Text(f.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        Text(tallyText(f.tally), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    }
                }
            }
            if (r.labels.isNotEmpty()) {
                Text("Hardest labels", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 10.dp))
                Text(
                    "Lowest right-rate first; labels with at least ${QuizStats.MIN_FOLDER} answers. In library: how many positions carry the label. " +
                        "Quiz: how the answers to them went. Tap a label to see its positions.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                r.labels.take(10).forEach { l ->
                    Row(Modifier.fillMaxWidth().clickable { onOpenLabel(l.label) }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(com.boldblot.backgammonplyground.core.Labels.title(l.label), style = MaterialTheme.typography.bodyMedium)
                            Text("in library: ${l.inLibrary}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("quiz: ${tallyText(l.tally)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
private fun Row2(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}
