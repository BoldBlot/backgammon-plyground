package com.boldblot.backgammonplyground.core

/** The 21 rolls of two dice, always higher die first. */
object Rolls {
    val ALL: List<Dice> = (1..6).flatMap { a -> (1..a).map { b -> Dice(a, b) } }
    fun of(a: Int, b: Int) = Dice(maxOf(a, b), minOf(a, b))
    /** How many of the 36 throws make [d]. */
    fun ways(d: Dice) = if (d.isDouble) 1 else 2
}

/** The best play of one roll ([Move.NONE]: it cannot be played) and the roller's equity after it. */
data class RollPlay(val move: Move, val equity: Float)

/** The practice's result: [found] of [total] rolls to mark were marked right; [wrong] marks and the [missed] rolls. */
data class PracticeScore(val found: Int, val total: Int, val missed: List<Dice>, val wrong: List<Dice>)

/**
 * The Temperature map's figures (XG's Dice Distribution): every roll of the player on roll with its best play and
 * equity (normalized, the roller's). [plays] holds all 21 rolls.
 */
class RollMap(val plays: Map<Dice, RollPlay>) {
    init {
        require(plays.keys.containsAll(Rolls.ALL)) { "a roll is missing" }
    }

    fun equity(d: Dice): Float = plays.getValue(d).equity

    /** The average over the 36 throws. */
    val average: Float = (Rolls.ALL.sumOf { (Rolls.ways(it) * equity(it)).toDouble() } / 36).toFloat()

    val lowest: Float = Rolls.ALL.minOf { equity(it) }
    val highest: Float = Rolls.ALL.maxOf { equity(it) }

    /** +1 for a joker (more than [threshold] above the average), -1 for an anti-joker (as far below it), else 0. */
    fun swing(d: Dice, threshold: Float): Int = when {
        equity(d) - average > threshold -> 1
        average - equity(d) > threshold -> -1
        else -> 0
    }

    /** The throws out of 36 that are jokers ([kind] 1) or anti-jokers (-1). */
    fun throws(kind: Int, threshold: Float): Int = Rolls.ALL.filter { swing(it, threshold) == kind }.sumOf { Rolls.ways(it) }

    /** XG's Average column: the mean over the 11 throws that show [die]. */
    fun dieAverage(die: Int): Float =
        ((1..6).sumOf { other -> ((if (other == die) 1 else 2) * equity(Rolls.of(die, other))).toDouble() } / 11).toFloat()

    /** Best first. */
    fun ranked(): List<Dice> = Rolls.ALL.sortedByDescending { equity(it) }

    /**
     * What the practice wants for [d]: true = good, false = bad, null = no mark. [everyRoll]: every roll is good or
     * bad by the average; otherwise only jokers and anti-jokers by [threshold].
     */
    fun target(d: Dice, threshold: Float, everyRoll: Boolean): Boolean? = when {
        everyRoll -> equity(d) >= average
        else -> swing(d, threshold).let { if (it == 0) null else it > 0 }
    }

    fun score(marks: Map<Dice, Boolean>, threshold: Float, everyRoll: Boolean): PracticeScore {
        val targets = Rolls.ALL.filter { target(it, threshold, everyRoll) != null }
        val missed = targets.filter { marks[it] != target(it, threshold, everyRoll) }
        // A wrong mark: on a roll that wanted none, or the other one (that roll is also among the missed).
        val wrong = Rolls.ALL.filter { marks[it] != null && marks[it] != target(it, threshold, everyRoll) }
        return PracticeScore(targets.size - missed.size, targets.size, missed.filter { marks[it] == null }, wrong)
    }
}

/**
 * The colours of the map: a roll's shade by how far its equity is from the average. Up to three shades each way:
 * 1 pale (more than [pale] away), 2 solid (a joker or anti-joker: more than [joker]), 3 dark (more than [dark]).
 * [steps] is how many of them are used: 1 colours the jokers only, 2 adds the pale shade, 3 the dark one.
 */
data class HeatScale(val steps: Int, val pale: Float, val joker: Float, val dark: Float) {
    /** -3..3; 0 = close to the average. */
    fun shade(diff: Float): Int {
        val a = kotlin.math.abs(diff)
        val shade = when {
            steps >= 3 && a > dark -> 3
            a > joker -> 2
            steps >= 2 && a > pale -> 1
            else -> 0
        }
        return if (diff < 0) -shade else shade
    }

    /** The shades in use, worst first. */
    val shades: List<Int> get() = when (steps) {
        1 -> listOf(-2, 0, 2)
        2 -> listOf(-2, -1, 0, 1, 2)
        else -> listOf(-3, -2, -1, 0, 1, 2, 3)
    }

    /** Where [shade] starts, as a distance from the average (0 for the middle). */
    fun from(shade: Int): Float = when (kotlin.math.abs(shade)) {
        1 -> pale
        2 -> joker
        3 -> dark
        else -> 0f
    }
}
