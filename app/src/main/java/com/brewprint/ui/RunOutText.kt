package com.brewprint.ui

import com.brewprint.data.RunOut
import com.brewprint.data.RunOutStatus
import java.time.LocalDate
import java.time.format.DateTimeFormatter

internal const val BREAK_TITLE = "Looks like a break from brewing"

/** The run-out card's title; its date never breaks across lines. */
internal fun runOutTitle(runOut: RunOut, today: LocalDate): String = when (runOut.status) {
    RunOutStatus.ON_BREAK -> BREAK_TITLE
    RunOutStatus.OUT -> "About out of beans"
    RunOutStatus.ESTIMATE -> "Beans run out around ${day(runOut.date ?: today, today, "EEE, d MMM")}"
}

/** The line under it: a break or the answer to it first, then a bag the date leaves out, then what it goes by. */
internal fun runOutDetail(runOut: RunOut, today: LocalDate): String {
    val lastBrew = day(runOut.lastBrewDate, today, "d MMM")
    return when {
        runOut.status == RunOutStatus.ON_BREAK -> "No brews logged since $lastBrew. Your run-out date is on hold until the next one."
        runOut.breakLong && runOut.lastBrew.unloggedAfter -> "Counting your usual pace since $lastBrew"
        runOut.unweighed != null -> "${runOut.unweighed}'s bag isn't counted: it has no weight"
        runOut.status == RunOutStatus.OUT -> "Going by the bag weights you entered"
        else -> "At your current pace"
    }
}

/** [date] in [pattern], with the year when it isn't this one. */
private fun day(date: LocalDate, today: LocalDate, pattern: String): String =
    date.format(DateTimeFormatter.ofPattern(if (date.year == today.year) pattern else "$pattern uuuu")).replace(' ', '\u00A0')
