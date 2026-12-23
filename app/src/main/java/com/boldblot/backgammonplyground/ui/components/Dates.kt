package com.boldblot.backgammonplyground.ui.components

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/*
 * Every date the app shows is written year first, 2026-12-22, whatever the phone's language: it sorts as it reads, and a
 * phone often has one language for its texts and another for its dates.
 */

private val day = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.ROOT)
private val minute = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.ROOT)
private val short = DateTimeFormatter.ofPattern("MM-dd", Locale.ROOT)
private val month = DateTimeFormatter.ofPattern("yyyy-MM", Locale.ROOT)

private fun local(at: Long) = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault())

/** "2026-12-22". */
fun dateText(at: Long): String = day.format(local(at))
fun dateText(d: LocalDate): String = day.format(d)

/** "2026-12-22 18:46": where two things of one day must be told apart. */
fun dateTimeText(at: Long): String = minute.format(local(at))

/** "12-22": under a graph, where the year is clear. */
fun chartDate(at: Long): String = short.format(local(at))
fun chartDate(d: LocalDate): String = short.format(d)

/** "2026-12". */
fun monthText(d: LocalDate): String = month.format(d)
