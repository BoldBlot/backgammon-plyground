package com.boldblot.backgammonplyground.data

import com.boldblot.backgammonplyground.AppLog
import com.boldblot.backgammonplyground.core.DecisionRecord
import com.boldblot.backgammonplyground.core.Depth
import com.boldblot.backgammonplyground.core.EngineKind
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Decision [index] of game [game], to be analyzed with [engine] at [checker] or [cube]; [match] and [text] name it in the queue's list. */
data class QueuedDecision(
    val game: GameKey, val index: Int, val engine: EngineKind, val checker: Depth, val cube: Depth, val match: String, val text: String,
    /** A cube decision, for the level shown. */
    val isCube: Boolean = false,
) {
    val key: Pair<GameKey, Int> get() = game to index
    val level: String get() = if (isCube) cube.label(cube = true) else checker.label()
}

/** What the queue shows: [running] is being analyzed, [waiting] follow in this order, [done] are finished since it was last empty. */
data class QueueState(val running: QueuedDecision? = null, val waiting: List<QueuedDecision> = emptyList(), val done: Int = 0) {
    val left: Int get() = waiting.size + if (running != null) 1 else 0
    val total: Int get() = left + done

    /** [new] at the end. One that waits already takes the new level and keeps its place; the one running can be asked for again. */
    fun add(new: List<QueuedDecision>): QueueState {
        val asked = new.associateBy { it.key }
        val kept = waiting.map { asked[it.key] ?: it }
        val known = waiting.mapTo(HashSet()) { it.key }
        return copy(waiting = kept + asked.values.filter { it.key !in known }, done = if (left == 0) 0 else done)
    }

    fun remove(d: QueuedDecision) = copy(waiting = waiting.filter { it.key != d.key })
    fun toTop(d: QueuedDecision) = copy(waiting = waiting.filter { it.key == d.key } + waiting.filter { it.key != d.key })
    fun without(matchId: Long) = copy(waiting = waiting.filter { it.game.matchId != matchId })
    fun next() = copy(running = waiting.firstOrNull(), waiting = waiting.drop(1))
    fun finished() = copy(running = null, done = done + 1)
}

/**
 * Decisions picked for a deeper analysis, done one after another in the background. [analyze] searches one and stores it, and returns the
 * new record; null when it is gone or has changed. The queue lives as long as the app.
 */
class DecisionQueue(private val scope: CoroutineScope, private val analyze: suspend (QueuedDecision) -> DecisionRecord?) {
    private val _state = MutableStateFlow(QueueState())
    val state: StateFlow<QueueState> = _state.asStateFlow()

    private val _analyzed = MutableSharedFlow<Pair<QueuedDecision, DecisionRecord>>(extraBufferCapacity = 64)
    /** Each decision once it is analyzed and stored, for a review that shows it. */
    val analyzed: SharedFlow<Pair<QueuedDecision, DecisionRecord>> = _analyzed.asSharedFlow()

    private var job: Job? = null

    @Synchronized
    private fun change(f: (QueueState) -> QueueState) { _state.value = f(_state.value) }

    @Synchronized
    fun add(decisions: List<QueuedDecision>) {
        if (decisions.isEmpty()) return
        change { it.add(decisions) }
        AppLog.i("Analysis queue: ${decisions.size} asked for at ${decisions.first().level}, ${_state.value.left} in it")
        // The worker clears [job] under this lock when nothing is left, so what is added then starts a new one.
        if (job == null) job = scope.launch { work() }
    }

    fun remove(d: QueuedDecision) = change { it.remove(d) }
    fun toTop(d: QueuedDecision) = change { it.toTop(d) }
    fun forget(matchId: Long) = change { it.without(matchId) }

    /** Empties the queue; the search running is stopped and changes nothing. */
    @Synchronized
    fun stop() {
        AppLog.i("Analysis queue stopped, ${_state.value.left} left")
        job?.cancel()
        job = null
        change { QueueState() }
    }

    @Synchronized
    private fun take(): QueuedDecision? {
        change { it.next() }
        return _state.value.running.also { if (it == null) job = null }
    }

    private suspend fun work() {
        while (true) {
            val d = take() ?: return
            val t0 = System.nanoTime()
            try {
                val r = analyze(d)
                AppLog.i("Analysis queue: match ${d.game.matchId} game ${d.game.number} decision ${d.index + 1} at ${d.level} in ${(System.nanoTime() - t0) / 1_000_000} ms" + if (r == null) ", gone or changed" else "")
                if (r != null) _analyzed.emit(d to r)
            } catch (c: CancellationException) {
                throw c
            } catch (e: Exception) {
                AppLog.error("Analysis queue: match ${d.game.matchId} game ${d.game.number} decision ${d.index + 1} failed", e)
            }
            change { it.finished() }
        }
    }
}
