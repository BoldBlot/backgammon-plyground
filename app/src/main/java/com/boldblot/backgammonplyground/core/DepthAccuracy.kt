package com.boldblot.backgammonplyground.core

/**
 * What each search loses on the real-match benchmark (the 945 hard checker positions and the hard cube set, XG rollouts as
 * the truth, PureTD 5L, 2026-11-27), mEq per decision; and the gap of a depth to the top search (T-Roller 288). Values
 * not measured are estimated from their neighbours ([Loss.estimated]).
 */
object DepthAccuracy {
    data class Loss(val mEq: Double, val estimated: Boolean = false)

    /** The top search the gap is measured to: T-Roller 288 (checker play 1.50; cube D/ND 0.64, takes 1.16). */
    private const val TOP_CHECKER = 1.50
    private const val TOP_CUBE = (0.64 + 1.16) / 2

    fun checker(d: Depth): Loss? {
        val s = d.search
        if (s != null) {
            if (GameSearch.isTRoller(s)) {
                val base = when (s.games) { 48 -> 1.79; 144 -> 1.67; else -> 1.50 }
                // The T3 / T2 gates measured on 4L only: about as accurate, a little worse (+0.03).
                return if (GameSearch.gateOf(s) == GameSearch.TGate.OFF) Loss(base) else Loss(base + 0.03, estimated = true)
            }
            return if (s == GameSearch.FAST4) Loss(2.05) else Loss(1.51, estimated = true)
        }
        return when (d.plies) {
            1 -> Loss(4.34)
            2 -> if (d.filter == MoveFilter.FAST) Loss(3.42) else Loss(3.54)
            3 -> if (d.filter == MoveFilter.FAST) Loss(2.48) else Loss(2.44)
            4 -> if (d.filter == MoveFilter.FAST) Loss(2.05) else Loss(2.00)
            else -> if (d.plies > 4) Loss(1.95, estimated = true) else null
        }
    }

    /** Cube decisions: the mean of D/ND and take/pass. */
    fun cube(d: Depth): Loss? {
        val s = d.search
        if (s != null && GameSearch.isTRoller(s)) return when (s.games) {
            48 -> Loss((0.97 + 1.53) / 2); 144 -> Loss((0.82 + 1.39) / 2); else -> Loss(TOP_CUBE)
        }
        if (s != null) return Loss((0.70 + 1.20) / 2, estimated = true)
        return when (d.plies) {
            1 -> Loss((8.21 + 2.91) / 2)
            2 -> Loss((6.97 + 4.12) / 2)
            3 -> if (d.filter == MoveFilter.FAST) Loss((1.26 + 2.94) / 2) else Loss((1.18 + 3.12) / 2)
            4 -> if (d.filter == MoveFilter.FAST) Loss((1.33 + 2.50) / 2, estimated = true) else Loss((1.39 + 2.37) / 2)
            else -> null
        }
    }

    /** 4-ply reference losses for unlimited games (where T-Roller does not apply). */
    private fun refChecker(d: Depth): Double = if (d.filter == MoveFilter.FAST) 2.05 else 2.00
    private fun refCube(d: Depth): Double = if (d.filter == MoveFilter.FAST) (1.33 + 2.50) / 2 else (1.39 + 2.37) / 2

    /**
     * The gap to the reference search, mEq per decision (0 for the reference itself).
     * Matches compare to T-Roller 288; unlimited games ([match] = false) compare to 4-ply.
     */
    fun gap(d: Depth, isCube: Boolean, match: Boolean = true): Loss? {
        val l = (if (isCube) cube(d) else checker(d)) ?: return null
        val ref = when {
            match && isCube -> TOP_CUBE
            match -> TOP_CHECKER
            isCube -> refCube(d)
            else -> refChecker(d)
        }
        return Loss(maxOf(0.0, l.mEq - ref), l.estimated)
    }
}
