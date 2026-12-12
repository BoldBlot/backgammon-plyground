package com.boldblot.backgammonplyground.core

/**
 * The cube points of a position: the winning chances (of the player on roll) at which the cube decision changes.
 * Estimated from the analysis's winning chances by Janowski's formulas ([moneyJanowski], [MatchCube]), with the
 * shares of gammons and backgammons among wins and among losses held as the analysis has them.
 */
data class CubePointSet(
    /** From this winning chance, doubling is at least as good as not doubling; null: at no chance. */
    val double: Double?,
    /** Above this winning chance the opponent should pass. */
    val cash: Double?,
    /** Above this winning chance it is too good to double (play on for the gammon); null: never. */
    val tooGood: Double?,
) {
    /** The opponent's take point: the winning chance they need to take. */
    val take: Double? get() = cash?.let { 1 - it }
}

/** The worth of a gammon against a single game, for a winner: (gammon - single) / (single win - single loss). */
data class GammonPrices(val roller: Double, val opponent: Double)

data class CubePoints(
    val dead: CubePointSet,
    val live: CubePointSet,
    /** The cube life of [live]. */
    val cubeLife: Double,
    /** At the cube as it is, and after a double (and take). */
    val gammonNow: GammonPrices,
    val gammonDoubled: GammonPrices,
) {
    companion object {
        /** Null when the player on roll cannot double (the opponent's cube, the Crawford game, a dead cube at this score). */
        fun of(probs: List<Float>, ctx: CubeContext, board: Board, x: Double = cubeLife(board)): CubePoints? {
            if (probs.size < 5) return null
            val me = ctx.onRoll
            val v = ctx.cube.value
            val owner = when (ctx.cube.owner) {
                -1 -> CubeView.CENTRED
                me -> CubeView.MINE
                else -> return null
            }
            val w0 = probs[0].toDouble()
            val winShare = if (w0 > 1e-6) floatArrayOf((probs[1] / w0).toFloat(), (probs[2] / w0).toFloat()) else floatArrayOf(0f, 0f)
            val loseShare = if (w0 < 1 - 1e-6) floatArrayOf((probs[3] / (1 - w0)).toFloat(), (probs[4] / (1 - w0)).toFloat()) else floatArrayOf(0f, 0f)
            fun chances(w: Double) = listOf(
                w.toFloat(), (w * winShare[0]).toFloat(), (w * winShare[1]).toFloat(),
                ((1 - w) * loseShare[0]).toFloat(), ((1 - w) * loseShare[1]).toFloat(),
            )

            val match = ctx.matchLength > 0
            val table = MatchEquityTable()
            val a = if (match) ctx.matchLength - ctx.score[me] else 0
            val b = if (match) ctx.matchLength - ctx.score[Player.other(me)] else 0
            if (match && (ctx.crawford || v >= a)) return null

            /** (No double, double/take, double/pass) at winning chance [w] with cube life [life]. */
            fun decision(w: Double, life: Double): Triple<Double, Double, Double> {
                val p = chances(w)
                if (match) return MatchCube(table, p, a, b, false, life).decision(owner, v)
                return Triple(moneyJanowski(p, life, owner, ctx.jacoby), 2 * moneyJanowski(p, life, CubeView.THEIRS, false), 1.0)
            }

            fun set(life: Double): CubePointSet {
                var double: Double? = null
                var cash: Double? = null
                var tooGood: Double? = null
                for (i in 1..STEPS) {
                    val w = i.toDouble() / STEPS
                    val (nd, dt, dp) = decision(w, life)
                    if (double == null && minOf(dt, dp) >= nd - EPS) double = w
                    if (cash == null && dt >= dp - EPS) cash = w
                    if (cash != null && tooGood == null && w < 1 && nd > dp + EPS) tooGood = w
                    if (double != null && tooGood != null) break
                }
                return CubePointSet(double, cash, tooGood)
            }

            fun prices(cube: Int): GammonPrices {
                if (!match) return GammonPrices(0.5, 0.5)
                val win = table.after(a, b, false, cube, 0)
                val lose = table.after(a, b, false, 0, cube)
                val spread = win - lose
                if (spread < 1e-9) return GammonPrices(0.0, 0.0)
                return GammonPrices(
                    (table.after(a, b, false, 2 * cube, 0) - win) / spread,
                    (lose - table.after(a, b, false, 0, 2 * cube)) / spread,
                )
            }

            return CubePoints(set(0.0), set(x), x, prices(v), prices(2 * v))
        }

        private const val STEPS = 2000
        private const val EPS = 1e-7
    }
}
