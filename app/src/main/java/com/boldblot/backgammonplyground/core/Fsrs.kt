package com.boldblot.backgammonplyground.core

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.E
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Spaced repetition for the My positions quiz: the FSRS-6 scheduler (Free Spaced Repetition Scheduler) with its default
 * weights, no learning steps and no fuzz, so that the phone and the desktop schedule alike from the same quiz answers.
 *
 * The state of a position is never stored: it is replayed from its quiz answers ([replay]), which are synced anyway.
 *
 * Days are local calendar days, as in Anki: an answer at 22:00 and the next at 09:00 are one day apart, and a position
 * is due from the start of its day. So the functions that count days take the time zone ([ZoneId.systemDefault] unless told).
 *
 * The formulas and the default weights are those of the open-spaced-repetition project (py-fsrs 6.3.4, MIT licence,
 * Copyright (c) 2022 Open Spaced Repetition), written again here in Kotlin. Pure Kotlin on purpose: no Android classes.
 */
object Fsrs {
    /** The default FSRS-6 weights; the last one is the decay of the forgetting curve. */
    val W = doubleArrayOf(
        0.212, 1.2931, 2.3065, 8.2956, 6.4133, 0.8334, 3.0194, 0.001, 1.8722, 0.1666,
        0.796, 1.4835, 0.0614, 0.2629, 1.6483, 0.6014, 1.8729, 0.5425, 0.0912, 0.0658, 0.1542,
    )

    private val DECAY = -W[20]
    private val FACTOR = 0.9.pow(1.0 / DECAY) - 1
    private const val S_MIN = 0.001
    /** The longest interval, in days (as py-fsrs). */
    const val MAX_INTERVAL_DAYS = 36_500

    /** The four grades, as FSRS numbers them. */
    enum class Rating(val n: Int, val label: String) {
        AGAIN(1, "Again"), HARD(2, "Hard"), GOOD(3, "Good"), EASY(4, "Easy");

        companion object {
            fun of(name: String?): Rating? = entries.firstOrNull { it.name == name }
        }
    }

    /**
     * How the automatic grade of an answer is worked out when it is given (Settings → FSRS Quiz). A missed answer is always Again.
     * Without [useTime] a right answer is Good; with it, right in under [easyUnderMs] is Easy and right in over [hardOverMs] is Hard.
     * A neutral answer is [neutral].
     */
    data class GradeRules(
        val useTime: Boolean = true, val easyUnderMs: Long = 10_000, val hardOverMs: Long = 30_000, val neutral: Rating = Rating.HARD,
    )

    /** The automatic grade of an answer with [verdict] (a [com.boldblot.backgammonplyground.data.QuizVerdict] name) that took [thinkMs]. */
    fun autoGrade(verdict: String, thinkMs: Long?, rules: GradeRules = GradeRules()): Rating = when (verdict) {
        "WRONG" -> Rating.AGAIN
        "NEUTRAL" -> rules.neutral
        else -> when {
            !rules.useTime || thinkMs == null -> Rating.GOOD
            thinkMs < rules.easyUnderMs -> Rating.EASY
            thinkMs > rules.hardOverMs -> Rating.HARD
            else -> Rating.GOOD
        }
    }

    /**
     * A quiz answer, as the scheduler sees it. [auto] is the grade the rules gave it when it was given, kept with the answer so that
     * changing the rules later changes nothing already recorded and every device replays the same; [override] is the player's own.
     * [verdict] is a [com.boldblot.backgammonplyground.data.QuizVerdict] name.
     */
    data class Review(val at: Long, val verdict: String, val override: Rating? = null, val auto: Rating? = null)

    /** What the scheduler keeps of a position: stability (days to fall to 90 % recall), difficulty (1 to 10) and the dates. */
    data class CardState(
        val s: Double, val d: Double, val first: Long, val last: Long, val reps: Int,
        /** Times forgotten after it was known: an Again given a calendar day or more after the answer before (a repeat in the same session is not one). */
        val lapses: Int,
        /** When it was last answered Again after the first answer (a repeat in the same session included); null = never. Mastered needs it long ago. */
        val lastLapse: Long? = null,
    )

    /** The grade of an answer: the player's override, else the grade it got when given. An answer from before 0.11.0 has none: the default rules without a time. */
    fun rate(r: Review): Rating = r.override ?: r.auto ?: autoGrade(r.verdict, null)

    private fun clampD(d: Double) = min(max(d, 1.0), 10.0)

    private fun initialD(r: Rating, clamp: Boolean): Double {
        val d = W[4] - E.pow(W[5] * (r.n - 1)) + 1
        return if (clamp) clampD(d) else d
    }

    private fun nextD(d: Double, r: Rating): Double {
        val delta = -(W[6] * (r.n - 3))
        val damped = d + (10.0 - d) * delta / 9.0
        return clampD(W[7] * initialD(Rating.EASY, clamp = false) + (1 - W[7]) * damped)
    }

    /** The chance of recalling a position [days] whole days after its last review, with stability [s]. */
    fun retrievability(s: Double, days: Int): Double = (1 + FACTOR * days / s).pow(DECAY)

    private fun shortTermS(s: Double, r: Rating): Double {
        var up = exp(W[17] * (r.n - 3 + W[18])) * s.pow(-W[19])
        if (r != Rating.AGAIN) up = max(up, 1.0)
        return max(s * up, S_MIN)
    }

    private fun nextS(d: Double, s: Double, rec: Double, r: Rating): Double {
        val out = if (r == Rating.AGAIN) {
            min(
                W[11] * d.pow(-W[12]) * ((s + 1).pow(W[13]) - 1) * exp((1 - rec) * W[14]),
                s / exp(W[17] * W[18]),
            )
        } else {
            val hard = if (r == Rating.HARD) W[15] else 1.0
            val easy = if (r == Rating.EASY) W[16] else 1.0
            s * (1 + exp(W[8]) * (11 - d) * s.pow(-W[9]) * (exp((1 - rec) * W[10]) - 1) * hard * easy)
        }
        return max(out, S_MIN)
    }

    private fun dayOf(ms: Long, zone: ZoneId): LocalDate = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()

    /** Whole calendar days from [from] to [to] (never negative). */
    private fun daysBetween(from: Long, to: Long, zone: ZoneId): Int =
        ChronoUnit.DAYS.between(dayOf(from, zone), dayOf(to, zone)).coerceIn(0L, 1_000_000L).toInt()

    /** The state after [r], from the state before it (null = the first answer). */
    fun step(state: CardState?, r: Review, zone: ZoneId = ZoneId.systemDefault()): CardState {
        val rating = rate(r)
        if (state == null) {
            return CardState(max(W[rating.n - 1], S_MIN), initialD(rating, clamp = true), r.at, r.at, 1, 0)
        }
        val days = daysBetween(state.last, r.at, zone)
        val s = if (days < 1) shortTermS(state.s, rating) else nextS(state.d, state.s, retrievability(state.s, days), rating)
        val lapse = rating == Rating.AGAIN && days >= 1
        return state.copy(
            s = s, d = nextD(state.d, rating), last = r.at, reps = state.reps + 1,
            // Any Again is remembered for mastery (even one given the same day, in a repeat), but only one a day or more later counts as a lapse.
            lapses = state.lapses + if (lapse) 1 else 0, lastLapse = if (rating == Rating.AGAIN) r.at else state.lastLapse,
        )
    }

    /** The state after all of [reviews] (any order), or null for none. */
    fun replay(reviews: List<Review>, zone: ZoneId = ZoneId.systemDefault()): CardState? =
        reviews.sortedBy { it.at }.fold(null as CardState?) { st, r -> step(st, r, zone) }

    /** What the labels and sorts need of a position's answers: its [state] and the [grade] of its last answer (by time). */
    data class Memory(val state: CardState, val grade: Rating)

    /** The [Memory] after [reviews] (any order), or null for none. */
    fun memory(reviews: List<Review>, zone: ZoneId = ZoneId.systemDefault()): Memory? {
        val state = replay(reviews, zone) ?: return null
        return Memory(state, rate(reviews.maxWith(compareBy { it.at })))
    }

    /** Whole days from the last review to the next one so that the chance of recall is [retention]; at least 1. */
    fun intervalDays(s: Double, retention: Double): Int =
        min(MAX_INTERVAL_DAYS.toDouble(), max(1.0, Math.rint(s / FACTOR * (retention.pow(1.0 / DECAY) - 1)))).toInt()

    /** The day the position is due: its last review's day plus the interval. A position due today is due now. */
    fun dueDay(st: CardState, retention: Double, zone: ZoneId): LocalDate =
        dayOf(st.last, zone).plusDays(intervalDays(st.s, retention).toLong())

    fun isDue(st: CardState, retention: Double, now: Long, zone: ZoneId): Boolean =
        !dueDay(st, retention, zone).isAfter(dayOf(now, zone))

    /** No lapse for this many days, besides the stability, for a position to count as mastered. */
    const val MASTERED_QUIET_DAYS = 180

    /** Mastered: its memory lasts [masteredDays] days or more (stability), and it has not been forgotten for [MASTERED_QUIET_DAYS] days. */
    fun isMastered(st: CardState, masteredDays: Int, now: Long, zone: ZoneId = ZoneId.systemDefault()): Boolean =
        masteredDays > 0 && st.s >= masteredDays && (st.lastLapse == null || daysBetween(st.lastLapse, now, zone) >= MASTERED_QUIET_DAYS)

    /** Recurring trouble: forgotten [lapseLimit] times or more ([lapseLimit] 0 = the badge is off). */
    fun isLeech(st: CardState, lapseLimit: Int): Boolean = lapseLimit > 0 && st.lapses >= lapseLimit

    /** An answer to a position already answered in this quiz session was recalled seconds after seeing the answer: never Easy. */
    fun capForRepeat(r: Rating): Rating = if (r == Rating.EASY) Rating.GOOD else r

    /** The chance of recall now (whole calendar days since the last review). */
    fun retrievabilityNow(st: CardState, now: Long, zone: ZoneId): Double = retrievability(st.s, daysBetween(st.last, now, zone))

    /** The position answered for the first time today, in [zone]'s calendar. */
    fun isNewToday(st: CardState, now: Long, zone: ZoneId): Boolean =
        dayOf(st.first, zone) == dayOf(now, zone)

    /** The ids a Due quiz asks: [due] with the least recall first, then [fresh] up to what is left of the day's cap. */
    data class Queue(val due: List<Long>, val fresh: List<Long>, val capLeft: Int, val newAvailable: Int) {
        val ids: List<Long> get() = due + fresh
    }

    /**
     * The Due queue over [candidates] (position ids, already in the order new ones should come: the worst blunders first).
     * [states] holds the replayed state of every position that has answers. [newPerDay] <= 0 means no cap. A position
     * answered for the first time today counts against the cap, and stays out of [Queue.fresh] since it has a state.
     */
    fun queue(candidates: List<Long>, states: Map<Long, CardState>, retention: Double, newPerDay: Int, now: Long, zone: ZoneId): Queue {
        val due = candidates.filter { id -> states[id]?.let { isDue(it, retention, now, zone) } == true }
            .sortedBy { retrievabilityNow(states.getValue(it), now, zone) }
        val new = candidates.filter { it !in states }
        val doneToday = states.values.count { isNewToday(it, now, zone) }
        val left = if (newPerDay <= 0) Int.MAX_VALUE else (newPerDay - doneToday).coerceAtLeast(0)
        return Queue(due, new.take(left), if (newPerDay <= 0) -1 else left, new.size)
    }
}
