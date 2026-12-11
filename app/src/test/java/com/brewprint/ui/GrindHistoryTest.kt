package com.brewprint.ui

import com.brewprint.data.*
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Which brews a beans' grind history draws, and what its summary says. */
class GrindHistoryTest {
    private val roasted = LocalDate.of(2026, 11, 3)
    private val bought = LocalDate.of(2026, 11, 24)
    private val old = BeanBatch(roastDate = roasted.toString(), addedAt = 1)
    private val new = BeanBatch(roastDate = bought.toString(), addedAt = 2)
    private val kii = Beans(name = "Kii", roaster = "Tim Wendelboe", batches = listOf(old, new))
    private val comandante = Grinder(name = "Comandante")
    private val ode = Grinder(name = "Ode")
    private val recipe = Recipe(name = "Three-pulse filter", dose = 15.0, pulses = listOf(Pulse(water = 240.0, pourSeconds = 30)))

    private fun brew(batch: BeanBatch?, day: Int, setting: Int, grinder: Grinder = comandante, nextTime: String = "", beans: Beans = kii) = BrewRecord(
        startedAt = LocalDate.parse(batch?.roastDate ?: "2026-10-01").plusDays(day.toLong()).atTime(8, 0).toInstant(ZoneOffset.UTC).toEpochMilli(),
        beans = beans.copy(batches = emptyList()), grinder = grinder, setting = setting, recipe = recipe, journal = Journal(nextTime = nextTime),
        batchId = batch?.id, roastDate = batch?.roastDate,
    )

    private val lastBag = listOf(brew(old, 4, 27), brew(old, 6, 26), brew(old, 9, 26, nextTime = "Try one tick coarser"), brew(old, 13, 25), brew(old, 17, 25))
    private val thisBag = listOf(brew(new, 3, 26), brew(new, 5, 26), brew(new, 7, 25), brew(new, 10, 25, nextTime = "Try one tick finer"), brew(new, 11, 24), brew(new, 12, 24))

    private fun histories(brews: List<BrewRecord>, beans: Beans = kii, grinders: List<Grinder> = listOf(comandante, ode)) = grindHistories(beans, brews, grinders, ZoneOffset.UTC)

    @Test fun `the current bag is drawn over the one before, and the summary says where each landed`() {
        val history = histories(lastBag + thisBag + brew(kii.batches[0], 2, 30, beans = Beans(name = "Other", roaster = "Other"))).single()
        assertEquals(listOf(3, 5, 7, 10, 11, 12), history.bold.points.map { it.day })
        assertEquals(listOf(4, 6, 9, 13, 17), history.lighter!!.points.map { it.day })
        assertEquals("Comandante · now 24 ticks · last bag ended at 25 ticks", grindSummary(history, named = true))
        assertEquals("Now 24 ticks · last bag ended at 25 ticks", grindSummary(history, named = false))
        assertEquals("Try one tick finer", history.nextTime)
        assertEquals("Grind by days off roast, Comandante. Roasted 24 Nov, 6 brews, 26 to 24 ticks. Roasted 3 Nov, 5 brews, 27 to 25 ticks.", grindDescription(history).replace(" 2026", ""))
        assertEquals("10 days off roast, Roasted 24 Nov, 25 ticks, Next time", grindPointDescription(history.bold.points[3], history.bold).replace(" 2026", ""))
    }

    @Test fun `only bags of three dated brews on one grinder count, and older bags aren't drawn`() {
        assertTrue(histories(thisBag.take(2)).isEmpty())
        // Brews without a roast date don't count towards the three, and are counted in the note.
        val undated = listOf(brew(null, 0, 20), brew(null, 1, 21))
        assertTrue(histories(thisBag.take(2) + undated).isEmpty())
        assertEquals(2, histories(thisBag.take(3) + undated).single().undated)
        // A third, older bag is left out.
        val first = BeanBatch(roastDate = "2026-10-01", addedAt = 0)
        val three = kii.copy(batches = listOf(first, old, new))
        val history = histories(listOf(brew(first, 5, 30)) + lastBag + thisBag, three).single()
        assertEquals(listOf(6, 5), listOf(history.bold.points.size, history.lighter!!.points.size))
    }

    @Test fun `settings on two grinders are never mixed, and the one used last comes first`() {
        val onOde = listOf(brew(new, 11, 9, ode), brew(new, 12, 9, ode), brew(new, 13, 10, ode))
        val both = histories(lastBag + thisBag.take(4) + onOde)
        assertEquals(listOf("Ode", "Comandante"), both.map { it.name })
        assertEquals(listOf(9, 9, 10), both[0].bold.points.map { it.brew.setting })
        assertNull(both[0].lighter)
        assertEquals(listOf(4, 5), listOf(both[1].bold.points.size, both[1].lighter!!.points.size))
        // A renamed grinder keeps its history under its new name; one deleted keeps the name its brews saved.
        assertEquals("Ode Gen 2", histories(onOde, grinders = listOf(ode.copy(name = "Ode Gen 2"))).single().name)
        assertEquals("Ode", histories(onOde, grinders = emptyList()).single().name)
        assertTrue(severalGrinders(onOde + thisBag, kii.id))
        assertEquals("Ode 9 ticks", beansRowText(onOde[0], grinderNamed = true).facts.substringBefore(" · "))
        assertEquals("9 ticks", beansRowText(onOde[0]).facts.substringBefore(" · "))
    }

    @Test fun `just bought again, the last bag is drawn alone and there is no now`() {
        val again = kii.copy(batches = kii.batches + BeanBatch(roastDate = "2026-12-08", addedAt = 3))
        val history = histories(lastBag + thisBag, again).single()
        assertEquals(6, history.bold.points.size)
        assertNull(history.lighter)
        assertNull(history.now)
        assertEquals("Comandante · last bag ended at 24 ticks", grindSummary(history, named = true))
    }
}
