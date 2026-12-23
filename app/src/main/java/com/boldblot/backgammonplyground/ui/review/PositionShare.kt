package com.boldblot.backgammonplyground.ui.review

import com.boldblot.backgammonplyground.core.TextDiagram
import com.boldblot.backgammonplyground.AppLog
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.filled.ContentCopy
import android.net.Uri
import android.content.ClipboardManager
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.boldblot.backgammonplyground.core.Depth
import com.boldblot.backgammonplyground.core.Board
import com.boldblot.backgammonplyground.core.CheckerAnalysis
import com.boldblot.backgammonplyground.core.CubeEval
import com.boldblot.backgammonplyground.core.Player
import com.boldblot.backgammonplyground.core.Opponent
import com.boldblot.backgammonplyground.core.PositionAnalysis
import com.boldblot.backgammonplyground.core.XgImport
import com.boldblot.backgammonplyground.data.ErrorUnit
import com.boldblot.backgammonplyground.ui.components.LocalErrorUnit
import com.boldblot.backgammonplyground.ui.components.err
import com.boldblot.backgammonplyground.core.DecisionKind
import com.boldblot.backgammonplyground.core.DecisionMath
import com.boldblot.backgammonplyground.core.DecisionRecord
import com.boldblot.backgammonplyground.core.MoveNotation
import com.boldblot.backgammonplyground.core.PositionIds
import com.boldblot.backgammonplyground.core.Severity
import com.boldblot.backgammonplyground.core.StudyPosition
import com.boldblot.backgammonplyground.core.XgRules
import com.boldblot.backgammonplyground.ui.components.PlayedBestBar
import com.boldblot.backgammonplyground.ui.components.drawDepthIcon
import com.boldblot.backgammonplyground.ui.components.eq
import com.boldblot.backgammonplyground.ui.theme.Quality
import kotlinx.coroutines.launch
import java.io.File

/**
 * What a review board shows: the position before or after the move ([after]), with the move's arrows or without
 * them ([arrows]). Two buttons turn them (see [ReviewViewChips]).
 */
enum class ReviewView(val arrows: Boolean, val after: Boolean) {
    ARROWS(true, false), BOARD(false, false), AFTER_ARROWS(true, true), AFTER(false, true);

    fun withArrows(on: Boolean) = of(on, after)
    fun withAfter(on: Boolean) = of(arrows, on)

    companion object {
        fun of(arrows: Boolean, after: Boolean) = entries.first { it.arrows == arrows && it.after == after }
    }
}

/**
 * The buttons that turn [ReviewView]: Arrows / Board (it names what a tap shows), Before / After (After greyed
 * out for a decision without a move), then a Save chip that saves the position to My positions ([onSave]; none when
 * it cannot be saved).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReviewViewChips(view: ReviewView, hasMove: Boolean, onPick: (ReviewView) -> Unit, onSave: (() -> Unit)?, modifier: Modifier = Modifier, onDeepDive: (() -> Unit)? = null,
    /** Another button at the end. */
    extra: (@Composable () -> Unit)? = null,
) {
    val after = view.after && hasMove
    FlowRow(
        modifier, horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        AssistChip(onClick = { onPick(view.withArrows(!view.arrows)) }, label = { Text(if (view.arrows) "Board" else "Arrows", maxLines = 1, softWrap = false) })
        AssistChip(
            onClick = { onPick(view.withAfter(!after)) }, enabled = hasMove,
            label = { Text(if (after) "Before" else "After", maxLines = 1, softWrap = false) },
        )
        if (onSave != null) {
            AssistChip(
                onClick = onSave, label = { Text("Save") },
                leadingIcon = { Icon(Icons.Default.BookmarkAdd, null, Modifier.size(AssistChipDefaults.IconSize)) },
            )
        }
        if (onDeepDive != null) {
            AssistChip(
                onClick = onDeepDive, label = { Text("Deep dive", maxLines = 1, softWrap = false) },
                leadingIcon = { com.boldblot.backgammonplyground.ui.components.DeepDiveIcon(null, Modifier.size(AssistChipDefaults.IconSize)) },
            )
        }
        extra?.invoke()
    }
}

/**
 * Keeps the room of [content] when it is not [shown] (in landscape the board takes what is left, so
 * it would change size between decisions with and without a played/best bar).
 */
@Composable
fun KeepRoom(shown: Boolean, content: @Composable () -> Unit) {
    if (shown) content() else Box(Modifier.alpha(0f).clearAndSetSemantics {}) { content() }
}

/** The played/best bar's room, for [KeepRoom] on decisions without one. */
@Composable
fun EmptyPlayedBestBar() = PlayedBestBar("", null, Severity.NONE, "", null, Modifier.padding(top = 4.dp))

/**
 * The board of a review showing [view] of decision [d]: the position after the move chosen in the
 * list ([candidate]), or after the move played when none is chosen; otherwise the position itself.
 * Returns the board and whether it is the position after a move.
 */
fun reviewBoard(d: DecisionRecord, view: ReviewView, candidate: Int?): Pair<Board, Boolean> {
    if (!view.after) return d.board to false
    val chosen = candidate?.let { d.checker?.candidates?.getOrNull(it)?.move }
    // An illegal play's board is on the record: applyMove only makes legal steps.
    if (chosen == null) d.illegal?.let { return it.after to true }
    val move = chosen ?: d.reviewMove ?: return d.board to false
    return d.board.applyMove(d.player, move) to true
}

/** Records what a board draws, so that it can be shared as a picture. */
class BoardCapture(
    val layer: GraphicsLayer,
    private val topLayer: GraphicsLayer? = null,
    private val bottomLayer: GraphicsLayer? = null,
) {
    private var topRecorded = false
    private var bottomRecorded = false

    /** For the board's modifier: draws it through [layer]. */
    val modifier: Modifier
        get() = Modifier.drawWithContent {
            layer.record { this@drawWithContent.drawContent() }
            drawLayer(layer)
        }

    /** Records into [layer] without drawing: for a hidden copy made only for a shared picture. */
    val recordOnly: Modifier
        get() = Modifier.drawWithContent { layer.record { this@drawWithContent.drawContent() } }

    /** Records the full top player strip without drawing it on screen. */
    val topModifier: Modifier
        get() = topLayer?.let { l ->
            Modifier.drawWithContent {
                topRecorded = true
                l.record { this@drawWithContent.drawContent() }
            }
        } ?: Modifier

    /** Records the full bottom player strip without drawing it on screen. */
    val bottomModifier: Modifier
        get() = bottomLayer?.let { l ->
            Modifier.drawWithContent {
                bottomRecorded = true
                l.record { this@drawWithContent.drawContent() }
            }
        } ?: Modifier

    suspend fun image(): ImageBitmap {
        val boardBmp = layer.toImageBitmap()
        val tl = topLayer?.takeIf { topRecorded }
        val bl = bottomLayer?.takeIf { bottomRecorded }
        if (tl == null && bl == null) return boardBmp
        val midBmp = boardBmp.asAndroidBitmap()
        val topBmp = tl?.let { runCatching { it.toImageBitmap().asAndroidBitmap() }.getOrNull() }?.takeIf { it.width > 0 && it.height > 0 }
        val botBmp = bl?.let { runCatching { it.toImageBitmap().asAndroidBitmap() }.getOrNull() }?.takeIf { it.width > 0 && it.height > 0 }
        if (topBmp == null && botBmp == null) return boardBmp
        val w = midBmp.width
        val topH = topBmp?.let { (it.height * (w.toFloat() / it.width)).toInt().coerceAtLeast(1) } ?: 0
        val botH = botBmp?.let { (it.height * (w.toFloat() / it.width)).toInt().coerceAtLeast(1) } ?: 0
        val out = android.graphics.Bitmap.createBitmap(w, topH + midBmp.height + botH, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(out)
        val paint = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)
        topBmp?.let { PositionShare.withSoftwareBitmap(it) { sw -> canvas.drawBitmap(sw, null, android.graphics.Rect(0, 0, w, topH), paint) } }
        PositionShare.withSoftwareBitmap(midBmp) { sw -> canvas.drawBitmap(sw, 0f, topH.toFloat(), paint) }
        botBmp?.let { PositionShare.withSoftwareBitmap(it) { sw -> canvas.drawBitmap(sw, null, android.graphics.Rect(0, topH + midBmp.height, w, topH + midBmp.height + botH), paint) } }
        return out.asImageBitmap()
    }
}

@Composable
fun rememberBoardCapture(): BoardCapture = BoardCapture(
    rememberGraphicsLayer(),
    rememberGraphicsLayer(),
    rememberGraphicsLayer(),
)

/** The player's name for a shared picture, or null while none is set (Data and help). */
@Composable
private fun chosenName(): String? {
    val app = LocalContext.current.applicationContext as? com.boldblot.backgammonplyground.PlyGroundApp
    return app?.settings?.settings?.collectAsState(initial = null)?.value?.chosenName
}

/**
 * The share menu's entries for decision [d]: its XGID, the board as shown ([capture]), and the board
 * with the top five plays (or the cube table). [title] heads the picture ("5-point match · score 2-1").
 */
@Composable
fun SharePositionItems(
    d: DecisionRecord, matchLength: Int, jacoby: Boolean, title: String, capture: BoardCapture,
    /** The match's opponent ([com.boldblot.backgammonplyground.core.MatchState.cpuLevel]): whose name marks its decisions. */
    opponent: String, onDone: () -> Unit,
) {
    val name = chosenName()
    val watched = Opponent.watchedNames(opponent)
    val mine = d.player == Player.HUMAN
    // Who made the marked decision.
    val tag = when {
        watched != null -> if (mine) watched.first else watched.second
        mine -> name ?: "played"
        else -> Opponent.displayName(opponent)
    }
    val study = StudyPosition.of(d, matchLength, jacoby)
    SharePositionItems(
        study?.let { PositionIds.toXgid(it.setup.copy(doubled = it.doubled)) }, title,
        PositionShare.analysisLines(d, XgRules.errorFactor(matchLength)), capture, playedTag = tag,
        analysisLabel = (d.checker?.label ?: d.cubeEval?.label)?.ifBlank { null }, onDone = onDone,
    )
}

/**
 * The share menu's entries for a saved position [p] (the quiz): its XGID, the board as shown, and the
 * board with the top five plays or the cube actions of [analysis]; [answerIndex] / [answerCube] mark the
 * player's answer, tagged with their name ("you" without one, and always for [friend]'s answers).
 */
@Composable
fun SharePositionItems(
    p: StudyPosition, analysis: PositionAnalysis?, answerIndex: Int?, answerCube: DecisionKind?, capture: BoardCapture,
    noAnalysis: (() -> Unit)? = null, friend: Boolean = false, onDone: () -> Unit,
) {
    val name = chosenName().takeUnless { friend }
    val lines = analysis?.let {
        PositionShare.analysisLines(
            p.board, Player.HUMAN, it.checker, it.cube, response = p.doubled, beavers = p.beavers,
            playedIndex = answerIndex, playedKind = answerCube, factor = XgRules.errorFactor(p.setup.matchLength),
        )
    }.orEmpty()
    val label = analysis?.shownLabel?.ifBlank { null }
    SharePositionItems(PositionIds.toXgid(p.setup.copy(doubled = p.doubled)), PositionShare.title(p, com.boldblot.backgammonplyground.ui.components.LocalScoreAway.current), lines, capture, playedTag = name ?: "you", analysisLabel = label, noAnalysis = noAnalysis, onDone = onDone)
}

/** The share menu's entries: [xgid] as text (if any), the board picture, and the board with [lines] (if any). */
@Composable
fun SharePositionItems(
    xgid: String?, title: String, lines: List<PositionShare.Line>, capture: BoardCapture, playedTag: String = "played",
    /** "PureTD 3-ply, pruned": the engine and depth of [lines], printed under them. */
    analysisLabel: String? = null,
    /** Without [lines]: the top-5 entry still shows and calls this (analyze first, or say why not). */
    noAnalysis: (() -> Unit)? = null,
    onDone: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val unit = LocalErrorUnit.current
    val chances = com.boldblot.backgammonplyground.ui.components.LocalShareChances.current
    // The players' checkers beside their scores in the picture's heading, in the board's colours.
    val app = context.applicationContext as? com.boldblot.backgammonplyground.PlyGroundApp
    val settings = app?.settings?.settings?.collectAsState(initial = null)?.value
    val checkers = settings?.let { com.boldblot.backgammonplyground.ui.board.boardColorsFor(it) }?.let {
        PositionShare.ScoreCheckers(it.human.toArgb(), it.humanRim.toArgb(), it.cpu.toArgb(), it.cpuRim.toArgb())
    }
    if (xgid != null) {
        ShareItem(
            "Share XGID…",
            onShare = { onDone(); PositionShare.text(context, xgid) },
            onCopy = { onDone(); PositionShare.copyText(context, xgid) },
        )
        fun diagram() = runCatching { TextDiagram.of(xgid) }
            .onFailure { AppLog.error("Text diagram of $xgid failed", it) }.getOrNull()
        ShareItem(
            "Share text diagram…",
            onShare = { onDone(); diagram()?.let { AppLog.i("Share text diagram $xgid"); PositionShare.text(context, it) } },
            onCopy = { onDone(); diagram()?.let { AppLog.i("Copy text diagram $xgid"); PositionShare.copyText(context, it) } },
        )
    }
    suspend fun board() = PositionShare.withAnalysis(capture.image().asAndroidBitmap(), title, emptyList(), null, unit, checkers = checkers)
    ShareItem(
        "Share board picture…",
        onShare = { onDone(); scope.launch { PositionShare.runShare(context, "board") { PositionShare.image(context, board(), "board") } } },
        onCopy = { onDone(); scope.launch { PositionShare.runShare(context, "copy-board") { PositionShare.copyImage(context, board(), "board") } } },
    )
    if (lines.isNotEmpty() || noAnalysis != null) {
        ShareItem(
            "Share board with top 5…",
            onShare = {
                onDone()
                if (lines.isEmpty()) noAnalysis?.invoke()
                else scope.launch { PositionShare.analysisImage(context, capture, title, lines, xgid, unit, playedTag, analysisLabel, checkers, chances) }
            },
            // Without an analysis there is nothing to copy yet.
            onCopy = if (lines.isEmpty()) null else ({
                onDone()
                scope.launch {
                    PositionShare.runShare(context, "copy-analysis") {
                        PositionShare.copyImage(context, PositionShare.withAnalysis(capture.image().asAndroidBitmap(), title, lines, xgid, unit, playedTag, analysisLabel, checkers, chances), "analysis")
                    }
                }
                Unit
            }),
        )
    }
}

/** A share menu entry, with a button that puts the same on the clipboard instead. */
@Composable
fun ShareItem(text: String, onShare: () -> Unit, onCopy: (() -> Unit)?, leading: (@Composable () -> Unit)? = null) {
    DropdownMenuItem(
        text = { Text(text) },
        onClick = onShare,
        leadingIcon = leading,
        trailingIcon = onCopy?.let { copy -> { IconButton(onClick = copy) { Icon(Icons.Default.ContentCopy, "Copy to clipboard") } } },
    )
}

/** Sharing positions as text or pictures (Messenger, WhatsApp, email…). */
object PositionShare {
    /** The players' checker colours (ARGB), drawn beside their scores in the heading. */
    data class ScoreCheckers(val human: Int, val humanRim: Int, val cpu: Int, val cpuRim: Int)

    /** One row of the analysis under a shared board: a play or cube action, its equity and its error. */
    data class Line(val text: String, val equity: Float, val diff: Float, val severity: Severity, val played: Boolean, val tag: String? = null,
        /** "Win 62.3% (G 18.1% B 1.2%) · Lose 37.7% (G 12.0% B 0.3%)": drawn under the row when the picture asks for chances. */
        val chances: String? = null,
        /** A line of text under all the rows (a cube decision's chances), not a row: it has no equity and no highlight. */
        val note: Boolean = false,
        /** The encoded depth ([Depth.code]) of a candidate move, drawn as a depth icon at the left of the row. */
        val plies: Int? = null,
        /** The dots of the "XG" icon drawn instead, for a play one of XG's Rollers evaluated ([XgImport.rollerDots]). */
        val xg: Int? = null,
        /** The play is from XG's opening book: a book icon is drawn ([XgImport.isBook]). */
        val book: Boolean = false,
        /** The play was rolled out by XG: a die icon is drawn ([XgImport.isRollout]). */
        val rollout: Boolean = false)

    fun text(context: Context, text: String) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(send, "Share position"))
    }

    fun copyText(context: Context, text: String) {
        clipboard(context).setPrimaryClip(ClipData.newPlainText("Backgammon position", text))
        copied(context)
    }

    fun copyImage(context: Context, bitmap: Bitmap, name: String) {
        val uri = imageFile(context, bitmap, "$COPY$name") ?: return
        clipboard(context).setPrimaryClip(ClipData.newUri(context.contentResolver, "Backgammon position", uri))
        AppLog.i("Copied picture: $name")
        copied(context)
    }

    private fun clipboard(context: Context) = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager

    /** Android 13 and later say so themselves. */
    private fun copied(context: Context) {
        if (android.os.Build.VERSION.SDK_INT < 33) Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
    }

    private const val COPY = "copy-"

    /** [bitmap] as a PNG the FileProvider can hand out. A copied picture stays until the next copy: the clipboard only holds its address. */
    private fun imageFile(context: Context, bitmap: Bitmap, name: String): Uri? {
        val dir = File(context.cacheDir, "images").also { it.mkdirs() }
        val copy = name.startsWith(COPY)
        dir.listFiles()?.filter { it.name.startsWith("PlyGround-$COPY") == copy }?.forEach { it.delete() }
        // A new name each time it is copied, so an app that cached the last picture's address reads the new one.
        val file = File(dir, "PlyGround-$name" + (if (copy) "-${System.currentTimeMillis()}" else "") + ".png")
        runCatching { file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) } }
            .onFailure { AppLog.error("Picture $name could not be written", it); Toast.makeText(context, "The picture could not be made.", Toast.LENGTH_SHORT).show(); return null }
        return FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    }

    fun image(context: Context, bitmap: Bitmap, name: String) {
        val uri = imageFile(context, bitmap, name) ?: return
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "Share position"))
    }

    /** Runs a share action, logging and showing a short message on failure while letting coroutine cancellation propagate. */
    internal suspend fun <R> runShare(context: Context, kind: String, block: suspend () -> R): R? =
        runCatching { block() }
            .onFailure {
                if (it is kotlinx.coroutines.CancellationException) throw it
                AppLog.error("Share ($kind) failed", it)
                Toast.makeText(context, "Could not share the picture.", Toast.LENGTH_SHORT).show()
            }
            .getOrNull()

    /** Uses [bitmap] directly when software-backed, or copies a HARDWARE bitmap to ARGB_8888 for [draw] and recycles the copy afterwards. */
    internal fun <R> withSoftwareBitmap(bitmap: Bitmap, draw: (Bitmap) -> R): R =
        withSoftware(
            value = bitmap,
            isHardware = { it.config == Bitmap.Config.HARDWARE },
            copy = { checkNotNull(it.copy(Bitmap.Config.ARGB_8888, false)) { "Could not copy hardware bitmap to ARGB_8888" } },
            recycle = { if (!it.isRecycled) it.recycle() },
            draw = draw,
        )

    /** Pure helper behind [withSoftwareBitmap] so copying and recycling of temporaries can be tested on the host JVM. */
    internal fun <T, R> withSoftware(
        value: T,
        isHardware: (T) -> Boolean,
        copy: (T) -> T,
        recycle: (T) -> Unit,
        draw: (T) -> R,
    ): R {
        val hw = isHardware(value)
        val sw = if (hw) copy(value) else value
        return try {
            draw(sw)
        } finally {
            if (hw && sw !== value) recycle(sw)
        }
    }

    /** Shares the board as [capture] shows it with [lines] (the top 5 or the cube actions) under it. */
    suspend fun analysisImage(
        context: Context, capture: BoardCapture, title: String, lines: List<Line>, xgid: String?, unit: ErrorUnit,
        playedTag: String = "played", analysisLabel: String? = null, checkers: ScoreCheckers? = null, chances: Boolean = false,
    ) {
        runShare(context, "analysis") {
            image(context, withAnalysis(capture.image().asAndroidBitmap(), title, lines, xgid, unit, playedTag, analysisLabel, checkers, chances), "analysis")
        }
    }

    /** The analysis of decision [d] for a shared picture (see the other [analysisLines]). */
    fun analysisLines(d: DecisionRecord, factor: Float): List<Line> {
        if (d.kind.isRaccoonDecision) return emptyList()
        return analysisLines(
            d.board, d.player, d.checker, d.cubeEval, response = d.kind.isResponse, beavers = d.beavers || d.kind == DecisionKind.BEAVER,
            playedIndex = d.reviewIndex, playedKind = d.reviewKind, factor = factor,
        )
    }

    /** [probs] (win, gammon, backgammon, lose gammon, lose backgammon; the roller's) as text; [swap]: seen from the other side. */
    fun chancesText(probs: List<Float>, swap: Boolean = false): String? {
        if (probs.size < 5) return null
        val q = if (swap) listOf(1f - probs[0], probs[3], probs[4], probs[1], probs[2]) else probs
        val (win, lose) = com.boldblot.backgammonplyground.ui.components.odds(q)
        return "Win $win · Lose $lose"
    }

    /**
     * The analysis for a shared picture: the five best plays of [checker] (and the one played, [playedIndex],
     * if it is not among them), or else the cube actions of [cube] ([response]: take / pass, otherwise the
     * doubler's). [playedKind] marks the cube action taken; with [playedAnswer] (Analyze Position's whole cube
     * decision, "Double, take") the row of that answer is marked, at the level of the whole decision's error.
     * Empty without an analysis.
     */
    fun analysisLines(
        board: Board, player: Int, checker: CheckerAnalysis?, cube: CubeEval?, response: Boolean, beavers: Boolean,
        playedIndex: Int?, playedKind: DecisionKind?, factor: Float, playedAnswer: DecisionKind? = null,
        /** Another play to list even past the top five (it is marked in a second set of lines, see [marked]). */
        alsoIndex: Int? = null,
    ): List<Line> {
        fun line(text: String, equity: Float, best: Float, played: Boolean) =
            Line(text, equity, equity - best, XgRules.severity((best - equity) * factor), played)
        val a = checker
        if (a != null && a.candidates.isNotEmpty()) {
            val shown = (a.candidates.indices.take(5) + listOfNotNull(playedIndex, alsoIndex).filter { it >= 5 && it < a.candidates.size }).distinct().sorted()
            return shown.map { i ->
                val c = a.candidates[i]
                line("${i + 1}. ${MoveNotation.format(board, player, c.move)}", c.equity, a.bestEquity, i == playedIndex)
                    .copy(chances = chancesText(c.probs), plies = c.plies, xg = XgImport.rollerDots(c, a), book = XgImport.isBook(c, a), rollout = XgImport.isRollout(c, a))
            }
        }
        val e = cube ?: return emptyList()
        if (response) {
            // As in XG, a take decision shows the doubler's rows; the answer's row carries the taker's error.
            val beaverRow = beavers || playedKind == DecisionKind.BEAVER
            val optimal = if (e.cubeAvailable) maxOf(e.noDouble, DecisionMath.afterDouble(e, beaverRow)) else DecisionMath.afterDouble(e, beaverRow)
            fun answer(text: String, kind: DecisionKind, value: Float) = line(text, value, optimal, playedKind == kind)
                .let { if (it.played) it.copy(severity = XgRules.severity(DecisionMath.takeError(e, kind, beaverRow) * factor)) else it }
            return listOfNotNull(
                if (e.cubeAvailable) line("No double", e.noDouble, optimal, false) else null,
                answer("Double, take", DecisionKind.TAKE, e.doubleTake),
                answer("Double, pass", DecisionKind.PASS, e.doublePass),
                if (beaverRow) answer("Double, beaver", DecisionKind.BEAVER, 2 * e.doubleTake) else null,
                chancesText(e.probs)?.let { chancesNote(it) },
            )
        }
        val best = maxOf(e.noDouble, DecisionMath.afterDouble(e, beavers))
        val doubled = playedKind == DecisionKind.DOUBLE
        val takeRow = if (doubled && playedAnswer != null) playedAnswer == DecisionKind.TAKE else e.doubleTake <= e.doublePass
        val lines = listOf(
            line("No double", e.noDouble, best, playedKind == DecisionKind.NO_DOUBLE),
            line("Double, take", e.doubleTake, best, doubled && takeRow),
            line("Double, pass", e.doublePass, best, doubled && !takeRow),
        )
        // The chances of the position are one line under all the rows, not under No double.
        val note = chancesText(e.probs)?.let { chancesNote(it) }
        if (!doubled || playedAnswer == null) return lines + listOfNotNull(note)
        val whole = (DecisionMath.doubleError(e, doubled = true, beavers = beavers) + DecisionMath.takeError(e, playedAnswer, beavers)) * factor
        return lines.map { if (it.played) it.copy(severity = XgRules.severity(whole)) else it } + listOfNotNull(note)
    }

    private fun chancesNote(text: String) = Line("Chances: $text", 0f, 0f, Severity.NONE, false, note = true)

    /**
     * The analysis lines of saved position [p] with two decisions marked, each with its own tag: what was played in
     * the game ([played], "played") and my answer ([mine], "my answer"); a row that is both carries both tags.
     */
    fun marked(
        p: com.boldblot.backgammonplyground.core.StudyPosition, a: com.boldblot.backgammonplyground.core.PositionAnalysis,
        played: com.boldblot.backgammonplyground.core.MyAnswer?, mine: com.boldblot.backgammonplyground.core.MyAnswer?,
    ): List<Line> {
        fun index(ans: com.boldblot.backgammonplyground.core.MyAnswer?): Int? {
            val m = ans?.move ?: return null
            val target = p.board.applyMove(Player.HUMAN, m)
            return a.checker?.candidates?.indexOfFirst { p.board.applyMove(Player.HUMAN, it.move) == target }?.takeIf { it >= 0 }
        }
        val factor = XgRules.errorFactor(p.setup.matchLength)
        fun lines(ans: com.boldblot.backgammonplyground.core.MyAnswer?, also: Int?) = analysisLines(
            p.board, Player.HUMAN, a.checker, a.cube, response = p.doubled, beavers = p.beavers,
            playedIndex = index(ans), playedKind = ans?.cube, factor = factor, playedAnswer = ans?.expect, alsoIndex = also,
        )
        val first = lines(played, index(mine))
        val second = lines(mine, index(played))
        return first.zip(second) { x, y ->
            when {
                x.played && y.played -> x.copy(tag = "played, my answer")
                x.played -> x.copy(tag = "played")
                y.played -> y.copy(tag = "my answer")
                else -> x
            }
        }
    }

    /** [board] under [title], with the analysis [lines] and the [xgid] below it (if any), on a white card. */
    /** Shared pictures dark (Display setting "Shared pictures"), set from the settings in MainActivity. */
    @Volatile var dark = false
    val background get() = if (dark) android.graphics.Color.rgb(0x30, 0x30, 0x30) else android.graphics.Color.WHITE
    val ink get() = if (dark) android.graphics.Color.rgb(0xEE, 0xEE, 0xEE) else android.graphics.Color.rgb(0x22, 0x22, 0x22)
    val inkGrey get() = if (dark) android.graphics.Color.rgb(0xAA, 0xAA, 0xAA) else android.graphics.Color.rgb(0x66, 0x66, 0x66)

    fun withAnalysis(
        board: Bitmap, title: String, allLines: List<Line>, xgid: String?, unit: ErrorUnit = ErrorUnit.EQ, playedTag: String = "played",
        analysisLabel: String? = null, checkers: ScoreCheckers? = null, chances: Boolean = false,
    ): Bitmap {
        val w = board.width
        val pad = w / 30f
        val text = w / 30f
        val small = text * 0.7f
        val top = pad + text * 1.45f
        // The chances note of a cube decision is only drawn when the picture asks for chances.
        val shown = if (chances) allLines else allLines.filterNot { it.note }
        val label = analysisLabel?.takeIf { shown.isNotEmpty() }?.let(::netLabel)
        val credit = label?.let(::creditLine)
        if (shown.isNotEmpty()) AppLog.i("Picture: analysis '${label ?: ""}', credit '${credit ?: ""}', tag '${shown.firstOrNull { it.played }?.let { it.tag ?: playedTag } ?: ""}'")
        // The footer: "Analysis: …" with boldblot.com at its right end (pictures with an analysis).
        val footer = shown.isNotEmpty()
        // A row is a block (its highlight): the play's line, the chances line under it if any, with room above and below.
        val gap = text * 0.3f
        fun block(l: Line) = if (l.note) text * 1.2f else if (chances && l.chances != null) text * 2.65f else text * 1.75f
        val below = (if (shown.isNotEmpty()) pad + shown.sumOf { (block(it) + gap).toDouble() }.toFloat() + text * 0.4f else 0f) + (if (footer) small * 1.6f else 0f) + (if (credit != null) small * 1.4f else 0f) +
            (if (xgid != null) small * 2 else 0f) + pad / 2
        val h = (top + board.height + below).toInt()
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        c.drawColor(background)
        val dark = ink
        val grey = inkGrey
        val iconH = text * 0.95f
        val iconW = iconH * (12f / 14f)
        val iconGap = text * 0.45f
        val sans = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = text; color = dark }
        val bold = Paint(sans).apply { typeface = Typeface.DEFAULT_BOLD }
        val mono = Paint(sans).apply { typeface = Typeface.MONOSPACE; textAlign = Paint.Align.RIGHT }
        drawTitle(c, title, pad, pad + text, bold, checkers)
        withSoftwareBitmap(board) { sw -> c.drawBitmap(sw, 0f, top, null) }
        var y = top + board.height + pad
        for (l in shown) {
            val h = block(l)
            val mid = y + h / 2 + text * 0.35f
            if (l.note) {
                c.drawText(l.text, pad, mid, Paint(sans).apply { textSize = small; color = grey })
                y += h + gap
                continue
            }
            val rowTint = if (l.played) tint(Quality.row(l.severity).toArgb()) else background
            if (l.played) {
                // The decision made: a tint of its error level's colour behind the play and its chances, and the level in its tag.
                c.drawRect(pad / 2, y, w - pad / 2, y + h, Paint().apply { color = rowTint })
            }
            val withChances = chances && l.chances != null
            // The play's line; with chances under it, the pair is centred in the block, and the equity beside both.
            val line1 = if (withChances) y + text * 1.15f else mid
            val textX = if (l.plies != null) pad + iconW + iconGap else pad
            l.plies?.let { plies ->
                val iconTop = line1 - text * 0.35f - iconH / 2f
                drawDepthIcon(c, Depth.of(plies), pad, iconTop, iconW, iconH, dark, rowTint, xg = l.xg, book = l.book, rollout = l.rollout)
            }
            c.drawText(l.text + if (l.played) "   (${l.tag ?: playedTag} · ${l.severity.label})" else "", textX, line1, if (l.played) bold else sans)
            c.drawText(eq(l.equity), w - pad - text * 5.5f, mid, mono)
            if (l.diff < -0.0005f) {
                c.drawText(err(l.diff, unit), w - pad, mid, Paint(mono).apply { color = Quality.picture(l.severity, PositionShare.dark).toArgb() })
            } else if (l.diff > 0.0005f) {
                // The gain of an answer the opponent would wrongly allow, as in XG: grey, never an error colour.
                c.drawText(err(l.diff, unit), w - pad, mid, Paint(mono).apply { color = grey })
            }
            if (withChances) {
                val chancesX = if (l.plies != null) textX else pad + text * 1.2f
                c.drawText(l.chances!!, chancesX, line1 + small * 1.45f, Paint(sans).apply { textSize = small * 0.9f; color = grey })
            }
            y += h + gap
        }
        y += text * 0.4f
        if (footer) {
            y += small * 0.1f
            val foot = Paint(sans).apply { textSize = small; color = grey }
            if (label != null) {
                // A long label (", prefilter" after a T-Roller's) would run into the site's name: drawn smaller then.
                val caption = "Analysis: $label"
                val scale = footerLabelScale(foot.measureText(caption), foot.measureText(SITE), w - 2 * pad, small)
                c.drawText(caption, pad, y, if (scale < 1f) Paint(foot).apply { textSize = small * scale } else foot)
            }
            c.drawText(SITE, w - pad, y, Paint(foot).apply { textAlign = Paint.Align.RIGHT })
            if (credit != null) {
                y += small * 1.4f
                c.drawText(credit, pad, y, foot)
            }
            y += small * 1.6f
        }
        if (xgid != null) {
            y += small * 0.5f
            c.drawText(xgid, pad, y, Paint(sans).apply { textSize = small; color = grey; typeface = Typeface.MONOSPACE })
        }
        return out
    }

    /**
     * The credit under an analysis label: PureTD's search in PlyGround is Bold Blot's, and so are the games it plays out
     * (T-Roller, the roller). Nothing for 1-ply (the network alone) or for another program's analysis.
     */
    fun creditLine(label: String): String? = when {
        !label.startsWith("PureTD") -> null
        ROLLER.containsMatchIn(label) -> "Search and roller by Bold Blot"
        (SEARCH_PLIES.find(label)?.groupValues?.get(1)?.toInt() ?: 1) >= 2 -> "Search by Bold Blot"
        else -> null
    }

    private val ROLLER = Regex("""T-Roller|\b\d/\d+/\d+\b""")
    private val SEARCH_PLIES = Regex("""(\d)-ply""")

    /** The site named at the foot of a picture with an analysis. */
    const val SITE = "boldblot.com"

    /**
     * The scale (1 when it fits) at which the footer's analysis label, [labelWidth] wide at full size, is drawn so that it ends at
     * least [gap] before the site's name, [siteWidth] wide at the right end of the [lineWidth] between the margins.
     */
    fun footerLabelScale(labelWidth: Float, siteWidth: Float, lineWidth: Float, gap: Float): Float {
        val room = lineWidth - siteWidth - gap
        return if (labelWidth <= room) 1f else (room / labelWidth).coerceAtLeast(0f)
    }

    /**
     * An analysis label as a shared picture prints it: PureTD's network named either way, "PureTD 5L 3-ply"
     * for the wide network (recorded as plain "PureTD") beside "PureTD 4L 3-ply" for the compact one.
     */
    fun netLabel(label: String): String = PLAIN_PURETD.replace(label, "PureTD 5L")

    private val PLAIN_PURETD = Regex("""^PureTD(?! 4L\b)(?=\s|,|$)""")

    /** [argb] lightened most of the way to white: the background of the decision made. */
    private fun tint(argb: Int): Int {
        // Light: most of the way to white; dark: most of the way to the dark grey background.
        fun mix(c: Int) = if (dark) c + ((0x30 - c) * 0.72f).toInt() else c + ((255 - c) * 0.82f).toInt()
        return android.graphics.Color.rgb(mix(android.graphics.Color.red(argb)), mix(android.graphics.Color.green(argb)), mix(android.graphics.Color.blue(argb)))
    }

    /**
     * [title] at ([x], [y]); with [checkers], a checker of each player's colour before their score
     * ("5-point match · ● 2–1 ●", your score by your checker), as on the screens.
     */
    private fun drawTitle(c: Canvas, title: String, x: Float, y: Float, paint: Paint, checkers: ScoreCheckers?) {
        val m = SCORE.find(title)
        if (checkers == null || m == null) {
            c.drawText(title, x, y, paint)
            return
        }
        val size = paint.textSize
        val r = size * 0.36f
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = size * 0.07f }
        var at = x
        fun text(t: String) { c.drawText(t, at, y, paint); at += paint.measureText(t) }
        fun checker(colour: Int, rimColour: Int) {
            val cx = at + r
            val cy = y - size * 0.35f
            c.drawCircle(cx, cy, r, fill.apply { color = colour })
            c.drawCircle(cx, cy, r, rim.apply { color = rimColour })
            at += 2 * r + size * 0.2f
        }
        text(title.substring(0, m.range.first))
        checker(checkers.human, checkers.humanRim)
        text(if (m.groupValues[1].isNotEmpty()) "${m.groupValues[1]}\u2013${m.groupValues[2]}" else "${m.groupValues[3]}-away, ${m.groupValues[4]}-away")
        at += size * 0.2f
        checker(checkers.cpu, checkers.cpuRim)
        text(title.substring(m.range.last + 1).trimStart().let { if (it.isEmpty()) it else " $it" })
    }

    /** "5-point match · 2-1", or with [away] "3-away, 4-away" (Settings → Display). */
    private fun scoreHeading(matchLength: Int, score: List<Int>, away: Boolean): String = when {
        matchLength == 0 -> "Unlimited game"
        away -> "${matchLength - score[0]}-away, ${matchLength - score[1]}-away"
        else -> "$matchLength-point match · ${score[0]}-${score[1]}"
    }

    /** The score in a heading: "2-1" after "N-point match · ". */
    private val SCORE = Regex("""(?<=match · )(\d+)-(\d+)|(\d+)-away, (\d+)-away""")

    /** The heading of a shared picture of saved position [p], as for a decision. */
    fun title(p: StudyPosition, away: Boolean = false): String = buildString {
        val s = p.setup
        append(scoreHeading(s.matchLength, s.score, away))
        if (s.crawford) append(" Crawford")
        if (s.cube.value > 1) append(" · Cube ${s.cube.value}")
        p.dice?.let { append(" · Roll $it") }
        if (p.doubled) append(" · Doubled")
    }

    /** "5-point match · 2-1 · Cube 2 · Roll 64" (or "Unlimited game"), the heading of a shared picture. */
    fun title(d: DecisionRecord, matchLength: Int, away: Boolean = false): String = buildString {
        append(scoreHeading(matchLength, d.score, away))
        if (d.crawford) append(" Crawford")
        if (d.cube.value > 1) append(" · Cube ${d.cube.value}")
        d.dice?.let { append(" · Roll $it") }
    }
}
