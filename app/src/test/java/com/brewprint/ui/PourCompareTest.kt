package com.brewprint.ui

import com.brewprint.data.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The record's plan line as brewed, and which brews a record can be compared with. */
class PourCompareTest {
    // Three pulses of 50 g: 5 s pours, 10 s waits, planned to start at 0, 15 and 30 s.
    private val recipe = Recipe(name = "Three", dose = 10.0, pulses = listOf(Pulse(water = 50.0, pourSeconds = 5, waitSeconds = 10), Pulse(water = 50.0, pourSeconds = 5, waitSeconds = 10), Pulse(water = 50.0, pourSeconds = 5)))

    @Test fun `each pour rises from its actual start, so a late pulse doesn't push the line`() {
        assertEquals(listOf(0 to 0.0, 0 to 0.0, 5 to 50.0, 24 to 50.0, 29 to 100.0, 40 to 100.0, 45 to 150.0), planLine(recipe, listOf(0, 24, 40)))
    }

    @Test fun `a pour cut short by the next pulse reaches its target at that start`() {
        // "Pour done" or a skip started pulse 2 at 3 s, before pulse 1's planned pour would end.
        assertEquals(listOf(0 to 0.0, 0 to 0.0, 3 to 50.0, 3 to 50.0, 8 to 100.0, 20 to 100.0, 25 to 150.0), planLine(recipe, listOf(0, 3, 20)))
    }

    @Test fun `the line ends with the last pulse that started`() {
        assertEquals(listOf(0 to 0.0, 0 to 0.0, 5 to 50.0, 18 to 50.0, 23 to 100.0), planLine(recipe, listOf(0, 18)))
        assertEquals(listOf(0 to 0.0, 0 to 0.0, 5 to 50.0, 18 to 50.0, 23 to 100.0), planLine(recipe, listOf(0, 18, null)))
    }

    private fun brew(id: String, at: Long, recipeId: String = "r", scale: Boolean = true) = BrewRecord(id = id, startedAt = at, beans = Beans(name = "Kii"), grinder = Grinder(name = "C40"), setting = 24, recipe = recipe.copy(id = recipeId),
        scale = if (scale) ScaleData(curve = listOf(0.0, 50.0)) else null)

    @Test fun `only the recipe's other scale brews are offered, the latest earlier one first`() {
        val mine = brew("mine", 100)
        val brews = listOf(mine, brew("older", 50), brew("old", 80), brew("later", 150), brew("clock", 90, scale = false), brew("other", 95, recipeId = "s"), brew("empty", 85).copy(scale = ScaleData(curve = listOf(null))))
        val candidates = comparable(mine, brews)
        assertEquals(listOf("later", "old", "older"), candidates.map { it.id })
        assertEquals("old", firstComparison(mine, candidates)?.id)
        // The first brew of a recipe is offered the earliest after it.
        val first = brew("first", 10)
        assertEquals("older", firstComparison(first, comparable(first, brews + first))?.id)
    }

    @Test fun `a different plan is another pulse count, pour or wait, or ratio, but not rescaled grams`() {
        assertFalse(differentPlan(recipe, recipe.scaledTo(10.4)))
        assertTrue(differentPlan(recipe, recipe.copy(pulses = recipe.pulses.dropLast(1))))
        assertTrue(differentPlan(recipe, recipe.copy(pulses = recipe.pulses.mapIndexed { index, pulse -> if (index == 1) pulse.copy(waitSeconds = 15) else pulse })))
        assertTrue(differentPlan(recipe, recipe.copy(dose = 9.0)))
    }
}
