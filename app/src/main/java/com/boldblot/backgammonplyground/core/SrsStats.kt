package com.boldblot.backgammonplyground.core

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** The numbers of the Spaced repetition card in the quiz statistics (0.11.0), worked out from the quiz answers. */
object SrsStats {
    const val WINDOW_DAYS = 30
    const val FORECAST_DAYS = 7

    /**
     * [retention]: the share of the reviews of the last [WINDOW_DAYS] days that were not Again, among those that came a calendar day or more after
     * the position's previous answer (a true test of memory; null = none yet), out of [reviews]. [forecast]: the positions due on each
     * of the next [FORECAST_DAYS] days, today first (today also holds what is overdue). [dueNow] and [newToday] as the Due quiz sees them.
     */
    data class Report(
        val retention: Double?, val reviews: Int, val target: Double,
        val forecast: List<Pair<LocalDate, Int>>, val dueNow: Int, val newToday: Int, val scheduled: Int,
        /** Positions in My positions forgotten [Settings.srsLeechLapses] times or more (0 when the badge is off). */
        val leeches: Int = 0,
    )

    /** [byPosition]: the answers of each position; [active]: the positions in My positions (Learned ones are not scheduled). */
    fun report(byPosition: Map<Long, List<Fsrs.Review>>, active: Set<Long>, target: Double, now: Long, zone: ZoneId, leechLapses: Int = 0): Report {
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val since = now - WINDOW_DAYS * 86_400_000L
        var tested = 0
        var kept = 0
        val days = IntArray(FORECAST_DAYS)
        var dueNow = 0
        var newToday = 0
        var scheduled = 0
        var leeches = 0
        for ((id, list) in byPosition) {
            val sorted = list.sortedBy { it.at }
            // True retention: the answers a day or more after the one before, in the window.
            for (i in 1 until sorted.size) {
                val r = sorted[i]
                if (r.at >= since && ChronoUnit.DAYS.between(Instant.ofEpochMilli(sorted[i - 1].at).atZone(zone).toLocalDate(), Instant.ofEpochMilli(r.at).atZone(zone).toLocalDate()) >= 1) {
                    tested++
                    if (Fsrs.rate(r) != Fsrs.Rating.AGAIN) kept++
                }
            }
            val st = Fsrs.replay(sorted, zone) ?: continue
            if (Fsrs.isNewToday(st, now, zone)) newToday++
            if (id !in active) continue
            scheduled++
            if (Fsrs.isLeech(st, leechLapses)) leeches++
            val ahead = ChronoUnit.DAYS.between(today, Fsrs.dueDay(st, target, zone)).toInt()
            if (ahead <= 0) dueNow++
            if (ahead < FORECAST_DAYS) days[maxOf(ahead, 0)]++
        }
        return Report(
            if (tested == 0) null else kept.toDouble() / tested, tested, target,
            days.mapIndexed { i, n -> today.plusDays(i.toLong()) to n }, dueNow, newToday, scheduled, leeches,
        )
    }
}
