package com.boldblot.backgammonplyground.data

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** When a match of [day] was played: [old] if it is already on that day, which keeps its time, else noon; null when the day isn't known. */
fun playedAtOn(day: LocalDate?, old: Long?, zone: ZoneId = ZoneId.systemDefault()): Long? = when {
    day == null -> null
    old != null && dayOf(old, zone) == day -> old
    else -> day.atTime(LocalTime.NOON).atZone(zone).toInstant().toEpochMilli()
}

/** The day of [at] where the user is. */
fun dayOf(at: Long, zone: ZoneId = ZoneId.systemDefault()): LocalDate = Instant.ofEpochMilli(at).atZone(zone).toLocalDate()
