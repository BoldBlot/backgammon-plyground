package com.boldblot.backgammonplyground.engine

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class BackgroundRunTest {
    @Test fun markerIsFoundOnlyInsideItsContext() = runBlocking {
        assertNull(currentCoroutineContext()[BackgroundRun])
        withContext(BackgroundRun()) { assertNotNull(currentCoroutineContext()[BackgroundRun]) }
    }
}
