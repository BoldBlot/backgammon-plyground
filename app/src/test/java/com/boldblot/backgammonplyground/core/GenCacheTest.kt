package com.boldblot.backgammonplyground.core

import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class GenCacheTest {
    @Test fun twoCallersAtOnceShareOneBuild() = runTest {
        val builds = AtomicInteger()
        val cache = GenCache { builds.incrementAndGet(); delay(50); "v" }
        val got = listOf(async { cache.get() }, async { cache.get() }).awaitAll()
        assertEquals(listOf("v", "v"), got)
        assertEquals(1, builds.get())
        cache.get()
        assertEquals(1, builds.get())
    }

    @Test fun forgetAfterBuildBuildsAgain() = runTest {
        val builds = AtomicInteger()
        val cache = GenCache { builds.incrementAndGet() }
        cache.get(); cache.forget(); cache.get()
        assertEquals(2, builds.get())
    }

    @Test fun forgetDuringBuildIsNotKept() = runTest {
        val builds = AtomicInteger()
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val cache = GenCache { val n = builds.incrementAndGet(); if (n == 1) { started.complete(Unit); release.await() }; n }
        val first = async { cache.get() }
        started.await()
        cache.forget()          // a write lands while the first build runs
        release.complete(Unit)
        assertEquals(1, first.await())      // that caller still gets its (older) result
        assertEquals(2, cache.get())        // but it was not kept
        assertEquals(2, builds.get())
    }
}
