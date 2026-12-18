package com.boldblot.backgammonplyground.core

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * A value built on demand and kept until [forget]. Callers that ask while it is being built wait for that build and
 * share it (one build, not one each). A [forget] during a build stops that result from being kept: the next caller
 * builds again. [forget] never waits (it may run on a database invalidation thread).
 */
class GenCache<T : Any>(private val build: suspend () -> T) {
    @Volatile private var value: T? = null
    @Volatile private var gen = 0
    private val lock = Mutex()

    suspend fun get(): T {
        value?.let { return it }
        return lock.withLock {
            value?.let { return@withLock it }
            val g = gen
            val built = build()
            if (g == gen) value = built
            built
        }
    }

    fun forget() { gen++; value = null }
}
