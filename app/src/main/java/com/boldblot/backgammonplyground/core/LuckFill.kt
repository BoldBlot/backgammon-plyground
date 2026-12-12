package com.boldblot.backgammonplyground.core

/**
 * The luck of the rolls of a game that has none: an imported match, whose dice the app did not throw. The same
 * measure as a game played here ([AnalysisEngine.luck]), so it gets its luck-adjusted result too.
 */
object LuckFill {

    /** Whether some roll of [g] has no luck yet. */
    fun missing(g: GameState): Boolean = g.rolls.any { it.luck == null }

    /** [g] with the luck of every roll, and of the checker play made with it. */
    fun fill(engine: AnalysisEngine, g: GameState, matchLength: Int, jacoby: Boolean): GameState {
        // Each roll with the checker play that used it, paired as in [GameState.luckOf].
        val play = IntArray(g.rolls.size) { -1 }
        val next = IntArray(2)
        g.decisions.forEachIndexed { k, d ->
            if (d.kind != DecisionKind.CHECKER || d.dice == null) return@forEachIndexed
            var i = next[d.player]
            while (i < g.rolls.size && !(g.rolls[i].player == d.player && same(g.rolls[i].dice, d.dice))) i++
            if (i >= g.rolls.size) return@forEachIndexed
            next[d.player] = i + 1
            play[i] = k
        }
        val rolls = g.rolls.toMutableList()
        val decisions = g.decisions.toMutableList()
        for ((i, r) in g.rolls.withIndex()) {
            val d = play[i].takeIf { it >= 0 }?.let { g.decisions[it] }
            val luck = r.luck ?: run {
                // A roll without a play (the player resigned after it): the board and cube the game ended with.
                val ctx = CubeContext(
                    matchLength, d?.score ?: g.decisions.lastOrNull()?.score ?: listOf(0, 0), d?.crawford ?: g.crawford, jacoby,
                    d?.cube ?: g.cube, r.player,
                )
                engine.luck(d?.board ?: g.board, ctx, r.dice.d1, r.dice.d2, firstRoll = r.opening)
            }
            rolls[i] = r.copy(luck = luck)
            if (d != null) decisions[play[i]] = d.copy(luck = luck)
        }
        return g.copy(rolls = rolls, decisions = decisions)
    }

    /**
     * [to] with the luck [from] has and [to] lacks: a copy of the game made before the luck was worked out (a
     * review left open, the file's own analysis put back) must not take it away again.
     */
    fun keep(to: GameState, from: GameState): GameState {
        if (to.rolls.size != from.rolls.size || !missing(to)) return to
        return to.copy(
            rolls = to.rolls.mapIndexed { i, r ->
                val o = from.rolls[i]
                if (r.luck == null && o.player == r.player && same(o.dice, r.dice)) r.copy(luck = o.luck) else r
            },
            decisions = to.decisions.mapIndexed { i, d ->
                val o = from.decisions.getOrNull(i)
                if (d.luck == null && o != null && o.player == d.player && o.kind == d.kind) d.copy(luck = o.luck) else d
            },
        )
    }

    private fun same(a: Dice, b: Dice) = (a.d1 == b.d1 && a.d2 == b.d2) || (a.d1 == b.d2 && a.d2 == b.d1)
}
