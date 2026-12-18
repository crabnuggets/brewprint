package com.brewprint.ui

import com.brewprint.data.*
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Which recipes and brews a beans' grind history shows, and what their rows say. */
class GrindHistoryTest {
    private val roasted = LocalDate.of(2026, 11, 3)
    private val bought = LocalDate.of(2026, 11, 24)
    private val old = BeanBatch(roastDate = roasted.toString(), addedAt = 1)
    private val new = BeanBatch(roastDate = bought.toString(), addedAt = 2)
    private val kii = Beans(name = "Kii", roaster = "Tim Wendelboe", batches = listOf(old, new))
    private val comandante = Grinder(name = "Comandante")
    private val ode = Grinder(name = "Ode")
    private val recipe = Recipe(name = "Three-pulse filter", dose = 15.0, pulses = listOf(Pulse(water = 240.0, pourSeconds = 30)))

    private val iced = Recipe(name = "Iced pour-over", dose = 20.0, pulses = listOf(Pulse(water = 200.0, pourSeconds = 40)))

    private fun brew(batch: BeanBatch?, day: Int, setting: Int, grinder: Grinder = comandante, recipe: Recipe = this.recipe, nextTime: String = "", beans: Beans = kii) = BrewRecord(
        startedAt = LocalDate.parse(batch?.roastDate ?: "2026-10-01").plusDays(day.toLong()).atTime(8, 0).toInstant(ZoneOffset.UTC).toEpochMilli(),
        beans = beans.copy(batches = emptyList()), grinder = grinder, setting = setting, recipe = recipe, journal = Journal(nextTime = nextTime),
        batchId = batch?.id, roastDate = batch?.roastDate,
    )

    private val lastBag = listOf(brew(old, 4, 27), brew(old, 6, 26), brew(old, 9, 26, nextTime = "Try one tick coarser"), brew(old, 13, 25), brew(old, 17, 25))
    private val thisBag = listOf(brew(new, 3, 26), brew(new, 5, 26), brew(new, 7, 25), brew(new, 10, 25, nextTime = "Try one tick finer"), brew(new, 11, 24), brew(new, 12, 24))

    private fun histories(brews: List<BrewRecord>, beans: Beans = kii, grinders: List<Grinder> = listOf(comandante, ode), recipes: List<Recipe> = listOf(recipe, iced)) = grindHistories(beans, brews, grinders, recipes, ZoneOffset.UTC)
    private fun facts(recipe: GrindRecipe) = grindFacts(recipe).substringAfter(" · ", "")

    @Test fun `each recipe keeps its own settings, the one brewed last first`() {
        val onIced = listOf(brew(old, 6, 20, recipe = iced), brew(new, 8, 20, recipe = iced), brew(new, 11, 19, recipe = iced, nextTime = "Same grind"))
        val history = histories(lastBag + onIced + thisBag + brew(new, 13, 30, beans = Beans(name = "Other", roaster = "Other"))).single()
        assertEquals("Comandante", history.name)
        assertEquals(listOf("Three-pulse filter", "Iced pour-over"), history.recipes.map { it.name })
        assertEquals(listOf(24, 19), history.recipes.map { it.latest.setting })
        assertEquals(listOf("last bag 25 ticks", "last bag 20 ticks"), history.recipes.map(::facts))
        val (filter, cold) = history.recipes
        assertEquals(listOf(listOf(3, 5, 7, 10, 11, 12), listOf(4, 6, 9, 13, 17)), filter.bags.map { bag -> bag.points.map { it.day } })
        assertEquals(listOf(listOf(20, 19), listOf(20)), cold.bags.map { bag -> bag.points.map { it.brew.setting } })
        assertEquals("Grind by days off roast, Three-pulse filter. Roasted 24 Nov, 6 brews, 26 to 24 ticks. Roasted 3 Nov, 5 brews, 27 to 25 ticks.", grindDescription(filter).replace(" 2026", ""))
        assertEquals("10 days off roast, Roasted 24 Nov, 25 ticks, Next time", grindPointDescription(filter.bags[0].points[3], filter.bags[0]).replace(" 2026", ""))
        // A renamed recipe keeps its history under its new name; one deleted keeps the name its brews saved.
        assertEquals(listOf("Pulse", "Iced pour-over"), histories(lastBag + onIced + thisBag, recipes = listOf(recipe.copy(name = "Pulse"))).single().recipes.map { it.name })
    }

    @Test fun `three brews on a grinder show its history, and two dated ones a recipe's chart`() {
        assertTrue(histories(thisBag.take(2)).isEmpty())
        // Brews without a roast date count, but aren't drawn.
        val undated = listOf(brew(null, 0, 20), brew(null, 1, 21))
        histories(thisBag.take(1) + undated).single().recipes.single().let { assertTrue(it.bags.isEmpty()); assertEquals(26, it.latest.setting) }
        histories(thisBag.take(2) + undated).single().recipes.single().let { assertEquals(2, it.bags.single().points.size); assertEquals(2, it.undated) }
        val none = histories(undated + brew(null, 2, 22)).single().recipes.single()
        assertTrue(none.bags.isEmpty())
        assertEquals("", facts(none))
        // A third, older bag is left out.
        val first = BeanBatch(roastDate = "2026-10-01", addedAt = 0)
        val three = kii.copy(batches = listOf(first, old, new))
        assertEquals(listOf(6, 5), histories(listOf(brew(first, 5, 30)) + lastBag + thisBag, three).single().recipes.single().bags.map { it.points.size })
    }

    @Test fun `settings on two grinders are never mixed, and the one used last comes first`() {
        val onOde = listOf(brew(new, 11, 9, ode), brew(new, 12, 9, ode), brew(new, 13, 10, ode))
        val both = histories(lastBag + thisBag.take(4) + onOde)
        assertEquals(listOf("Ode", "Comandante"), both.map { it.name })
        assertEquals(listOf(9, 9, 10), both[0].recipes.single().bags.single().points.map { it.brew.setting })
        assertEquals(listOf(4, 5), both[1].recipes.single().bags.map { it.points.size })
        // A renamed grinder keeps its history under its new name; one deleted keeps the name its brews saved.
        assertEquals("Ode Gen 2", histories(onOde, grinders = listOf(ode.copy(name = "Ode Gen 2"))).single().name)
        assertEquals("Ode", histories(onOde, grinders = emptyList()).single().name)
        assertTrue(severalGrinders(onOde + thisBag, kii.id))
        assertEquals("Ode 9 ticks", beansRowText(onOde[0], grinderNamed = true).facts.substringBefore(" · "))
        assertEquals("9 ticks", beansRowText(onOde[0]).facts.substringBefore(" · "))
    }

    @Test fun `just bought again, the last bag is drawn alone and the row says so`() {
        val again = kii.copy(batches = kii.batches + BeanBatch(roastDate = "2026-12-08", addedAt = 3))
        val history = histories(lastBag + thisBag, again).single().recipes.single()
        assertEquals(6, history.bags.single().points.size)
        assertEquals(24, history.latest.setting)
        assertEquals("last bag", facts(history))
    }
}
