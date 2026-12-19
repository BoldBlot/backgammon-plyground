package com.boldblot.backgammonplyground.data

import com.boldblot.backgammonplyground.core.PureTdNet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GpuCheckKeyTest {
    private val net = PureTdNet.entries.first()
    private val rest = gpuCheckKey(net).substringAfter('/')

    @Test fun currentKeyIsValid() = assertTrue(gpuCheckValid(gpuCheckKey(net), net))

    @Test fun buildNumberKeysOf102To104CarryOverWhileTheGpuCodeIsTheSame() {
        assertTrue(gpuCheckValid("103/$rest", net))
        assertTrue(gpuCheckValid("104/$rest", net))
        assertTrue(gpuCheckValid("g699d23e2258d/$rest", net))   // builds 105-106
        assertTrue(gpuCheckValid("g17056f7bc687/$rest", net))   // build 107 (0.9.27 only added the load limit's pauses)
        assertTrue(gpuCheckValid("g3f23f7f327da/$rest", net))   // builds 108-121 (0.10.0 only removed an unused C function)
        assertTrue(gpuCheckValid("g395a78682b4e/$rest", net, "1 48"))   // build 155's passing checks stay valid
        assertFalse(gpuCheckValid("g395a78682b4e/$rest", net, "none"))   // its "none" came from a check that failed at random
        assertTrue(gpuCheckValid("g7da79f923330/$rest", net, "none"))
        assertFalse(gpuCheckValid("101/$rest", net))
        assertFalse(gpuCheckValid("103/OTHER/x/y", net))
    }

    @Test fun settingFromAnOldCheck() {
        val s = Settings(gpuGames = true, gpuCheck = "1 48|103/$rest", puretdNet = net)
        assertEquals("48", s.gpuSetting()?.tile)
        assertNull(s.gpuOffReason())
        val stale = s.copy(gpuCheck = "1 48|g000000000000/$rest")
        assertNull(stale.gpuSetting())
        assertTrue(stale.gpuOffReason()!!.startsWith("the last check was for other GPU code"))
    }
}
