package com.brewprint.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** Whole days with no brew logged that make a break. */
const val BREAK_DAYS = 3
/** The days a pace is taken over. */
private const val PACE_DAYS = 14
/** A weight typed with too many digits still gives a date the calendar holds. */
private const val MAX_DAYS_LEFT = 36_500L

enum class RunOutStatus { ESTIMATE, ON_BREAK, OUT }

/**
 * Roughly when the user runs out of beans. [date] is null on a break, which puts it on hold, and with nothing left.
 * The MCP server answers by the same rules (run_out.ts); fixtures/run-out.json holds the two together.
 */
data class RunOut(
    val status: RunOutStatus,
    val date: LocalDate?,
    val gramsLeft: Double,
    val gramsPerDay: Double,
    val lastBrew: BrewRecord,
    val lastBrewDate: LocalDate,
    /** The days since the last brew make a break, unless "Not a break" says they had brews that weren't logged. */
    val breakLong: Boolean,
    /** The name of the beans last brewed, when their bag has no weight and so isn't counted. */
    val unweighed: String?,
)

/** A bag that counts: it has a weight, and hasn't been finished by buying its archived beans again. */
private val BeanBatch.counted get() = weight != null && !finished

/** The bag a brew came from. A brew from before batches came from the oldest. Null once the bag is deleted. */
private fun Beans.bagOf(brew: BrewRecord): BeanBatch? =
    if (brew.batchId == null) batchesNewestFirst.lastOrNull() else batches.find { it.id == brew.batchId }

/** Null while there is nothing to go by: no bag in the Library has a weight, or nothing has been brewed. */
fun AppState.runOut(today: LocalDate = LocalDate.now(), zone: ZoneId = ZoneId.systemDefault()): RunOut? {
    val active = beans.filter { !it.archived }
    val logged = brews.sortedBy { it.startedAt }.map { it to Instant.ofEpochMilli(it.startedAt).atZone(zone).toLocalDate() }
    val (last, lastDate) = logged.lastOrNull() ?: return null
    if (active.none { beans -> beans.batches.any { it.counted } }) return null

    // What each brew took from its bag: its dose, and after "Not a break" the usual pace for each day without one.
    val taken = logged.mapIndexed { index, (brew, date) ->
        val gap = daysBetween(date, logged.getOrNull(index + 1)?.second ?: today)
        brew to brew.recipe.dose + if (brew.unloggedAfter && gap >= BREAK_DAYS) gap * pace(logged.take(index + 1)) else 0.0
    }
    // Bags of the same beans are one amount, so it doesn't matter which of them a brew was logged to.
    val left = active.sumOf { beans ->
        val brewed = taken.filter { (brew) -> brew.beans.id == beans.id && beans.bagOf(brew)?.counted == true }.sumOf { it.second }
        (beans.batches.filter { it.counted }.sumOf { it.weight ?: 0.0 } - brewed).coerceAtLeast(0.0)
    }
    val pace = pace(logged)
    val daysLeft = Math.round(left / pace).coerceAtMost(MAX_DAYS_LEFT)
    val breakLong = daysBetween(lastDate, today) >= BREAK_DAYS
    val status = when {
        daysLeft <= 0 -> RunOutStatus.OUT
        breakLong && !last.unloggedAfter -> RunOutStatus.ON_BREAK
        else -> RunOutStatus.ESTIMATE
    }
    return RunOut(
        status = status,
        date = if (status == RunOutStatus.ESTIMATE) today.plusDays(daysLeft) else null,
        gramsLeft = left,
        gramsPerDay = pace,
        lastBrew = last,
        lastBrewDate = lastDate,
        breakLong = breakLong,
        unweighed = active.find { it.id == last.beans.id }
            ?.takeIf { beans -> beans.batches.isEmpty() || beans.bagOf(last)?.let { it.weight == null && !it.finished } == true }?.name,
    )
}

/** Whole days after [from] and before [to]. */
private fun daysBetween(from: LocalDate, to: LocalDate): Int = ChronoUnit.DAYS.between(from, to).toInt() - 1

/**
 * Grams a day over the [PACE_DAYS] days up to the last of [logged], which is in date order, or since the first brew when
 * that is more recent. A break's days are left out and earlier ones taken instead; shorter gaps count as days without coffee.
 */
private fun pace(logged: List<Pair<BrewRecord, LocalDate>>): Double {
    var days = 0
    var grams = 0.0
    var later: LocalDate? = null
    for ((brew, date) in logged.asReversed()) {
        if (date != later) {
            val gap = later?.let { daysBetween(date, it) } ?: 0
            days += 1 + if (gap < BREAK_DAYS) gap else 0
            if (days > PACE_DAYS) return grams / PACE_DAYS
            later = date
        }
        grams += brew.recipe.dose
    }
    return grams / days
}
