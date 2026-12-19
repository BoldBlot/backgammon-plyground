package com.boldblot.backgammonplyground.core

import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random
import kotlin.math.abs

/**
 * The match cube's cash point by interpolation (the take value is piecewise linear in the cube life, with one kink) gives what 40 bisection steps give:
 * every score up to 25 away, cube level, owner, Crawford, and random probabilities.
 */
class CashPointClosedFormTest {
    @Test
    fun `the closed-form cash point equals the bisection`() {
        val met = MatchEquityTable()
        val rnd = Random(20261219)
        var worst = 0.0; var n = 0; var worstAt = ""
        try {
            for (crawford in listOf(false, true)) for (a in 1..25) for (b in 1..25) {
                if (crawford && a != 1 && b != 1) continue
                var v = 1
                while (v <= 16 && (v < a || v < b || v == 1)) {
                    repeat(6) {
                        val w = 0.02 + 0.96 * rnd.nextDouble()
                        val p1 = w * 0.5 * rnd.nextDouble(); val p2 = p1 * 0.4 * rnd.nextDouble()
                        val l = 1 - w
                        val p3 = l * 0.5 * rnd.nextDouble(); val p4 = p3 * 0.4 * rnd.nextDouble()
                        val q = listOf(w, p1, p2, p3, p4).map { it.toFloat() }
                        val x = 0.6 + 0.3 * rnd.nextDouble()
                        for (o in CubeView.values()) {
                            CASH_BISECTION = true
                            val m0 = MatchCube(met, q, a, b, crawford, x)
                            val d0 = m0.decision(o, v); val c0 = m0.cubeful(o, v)
                            CASH_BISECTION = false
                            val m1 = MatchCube(met, q, a, b, crawford, x)
                            val d1 = m1.decision(o, v); val c1 = m1.cubeful(o, v)
                            val diff = maxOf(abs(d0.first - d1.first), abs(d0.second - d1.second), abs(d0.third - d1.third), abs(c0 - c1))
                            if (diff > worst) { worst = diff; worstAt = "a=$a b=$b v=$v crawford=$crawford owner=$o w=$w x=$x" }
                            n++
                        }
                    }
                    v *= 2
                }
            }
        } finally { CASH_BISECTION = false }
        assertTrue("only $n cases", n > 10_000)
        assertTrue("worst difference $worst at $worstAt", worst < 1e-9)
    }
}
