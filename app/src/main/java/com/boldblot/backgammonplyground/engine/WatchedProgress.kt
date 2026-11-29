package com.boldblot.backgammonplyground.engine

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * What [EngineService.progress] shows. A search's end is final: its ticker runs on another thread and is only asked to
 * stop, so a write of its may come after the end; it is ignored (up to 0.9.35 it left "Searching" up for good, with
 * nothing to stop). Search ids only grow.
 */
internal class WatchedProgress {
    private val _flow = MutableStateFlow<SearchProgress?>(null)
    val flow: StateFlow<SearchProgress?> = _flow
    private var ended = 0L

    @Synchronized fun publish(p: SearchProgress) { if (p.id > ended) _flow.value = p }

    @Synchronized fun end(id: Long) {
        ended = maxOf(ended, id)
        if (_flow.value?.let { it.id <= ended } == true) _flow.value = null
    }
}
