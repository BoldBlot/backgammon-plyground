package com.boldblot.backgammonplyground.data

import com.boldblot.backgammonplyground.AppLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Matches deleted together, which Undo brings back together. */
data class MatchDeletion(val ids: List<Long>, val errors: Boolean)

/**
 * Deleted matches wait here for [UNDO_MS] before they leave the database, so that Undo only has to forget the deletion. (A match deleted and
 * put in again would stay deleted on the other devices: for the sync, the deletion of a match is final.) Until then [hidden] keeps them
 * out of the lists and the statistics. [delete] takes one match out for good, with its errors if asked.
 */
class MatchDeletions(private val scope: CoroutineScope, private val waitMs: Long = UNDO_MS, private val delete: suspend (id: Long, errors: Boolean) -> Unit) {
    private val _waiting = MutableStateFlow<List<MatchDeletion>>(emptyList())
    /** The deletions that can still be undone, the last one at the end. */
    val waiting: StateFlow<List<MatchDeletion>> = _waiting.asStateFlow()
    private val jobs = HashMap<MatchDeletion, Job>()
    private val lock = Mutex()

    val hidden: Set<Long> get() = _waiting.value.flatMapTo(HashSet()) { it.ids }

    fun add(ids: List<Long>, errors: Boolean) {
        val d = MatchDeletion(ids - hidden, errors)
        if (d.ids.isEmpty()) return
        AppLog.i("Matches ${d.ids} deleted (errors too: $errors), can be undone for ${waitMs / 1000} s")
        _waiting.update { it + d }
        synchronized(jobs) { jobs[d] = scope.launch { delay(waitMs); finish(d) } }
    }

    /** Brings the matches deleted last back; false when there is nothing to undo any more. */
    suspend fun undo(): Boolean = lock.withLock {
        val d = _waiting.value.lastOrNull() ?: return false
        synchronized(jobs) { jobs.remove(d) }?.cancel()
        _waiting.update { it - d }
        AppLog.i("Matches ${d.ids}: deletion undone")
        true
    }

    /** Deletes what is waiting now: before a sync, and when the app closes. */
    suspend fun finishAll() = _waiting.value.forEach { finish(it) }

    private suspend fun finish(d: MatchDeletion) = lock.withLock {
        // Undone, or finished already.
        if (d !in _waiting.value) return
        d.ids.forEach { delete(it, d.errors) }
        _waiting.update { it - d }
        synchronized(jobs) { jobs.remove(d) }
        AppLog.i("Matches ${d.ids}: gone")
    }

    companion object {
        const val UNDO_MS = 10_000L
    }
}
