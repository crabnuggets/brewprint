package com.brewprint.ui

import com.brewprint.data.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** A new brew's grind setting starts at its recipe's last brew on the grinder, and starts again when the choices change. */
class StartingGrindTest {
    private val ethiopia = Beans(name = "Ethiopia natural", roaster = "Sample Roaster")
    private val kenya = Beans(name = "Kenya washed", roaster = "Sample Roaster")
    private val fourSix = Recipe(name = "4:6", dose = 20.0, pulses = listOf(Pulse(water = 300.0, pourSeconds = 40)))
    private val tenPour = fourSix.copy(id = newId(), name = "10-pour")
    private val unused = fourSix.copy(id = newId(), name = "Never brewed")
    private val hand = Grinder(name = "Hand grinder", lastSetting = 105)
    private val electric = Grinder(name = "Electric", lastSetting = 9)
    private val state = AppState(
        beans = listOf(ethiopia, kenya), recipes = listOf(fourSix, tenPour, unused), grinders = listOf(hand, electric),
        brews = listOf(
            brew(5, ethiopia, tenPour, hand, 105),
            brew(4, ethiopia, fourSix, electric, 7),
            brew(3, kenya, fourSix, hand, 85),
            brew(2, ethiopia, fourSix, hand, 88),
            brew(1, ethiopia, fourSix, hand, 80),
        ),
    )

    private fun brew(day: Long, beans: Beans, recipe: Recipe, grinder: Grinder, setting: Int) =
        BrewRecord(startedAt = day * 86_400_000, beans = beans, recipe = recipe, grinder = grinder, setting = setting)

    private fun day(day: Long) = brewDay(day * 86_400_000, withTime = false).replace(' ', '\u00A0')

    private fun draft(beans: Beans?, recipe: Recipe?, grinder: Grinder = hand) =
        state.withStartingGrind(BrewDraft(beans = beans, recipe = recipe, grinder = grinder))

    @Test fun `it is the newest with the recipe on the grinder, the same beans first, else the last recorded`() {
        assertEquals(88, draft(ethiopia, fourSix).setting)
        assertEquals(85, draft(kenya, fourSix).setting)
        assertEquals(105, draft(kenya, tenPour).setting)
        assertEquals(7, draft(kenya, fourSix, electric).setting)
        assertEquals(105, draft(ethiopia, unused).setting)
        assertEquals(9, draft(ethiopia, tenPour, electric).setting)
        assertEquals(105, draft(ethiopia, null).setting)
    }

    @Test fun `another recipe or grinder replaces an adjusted setting, other beans keep it`() {
        val started = draft(ethiopia, fourSix)
        val adjusted = started.copy(setting = 90)
        assertEquals(105, pickForBrew(adjusted, state, "recipes", tenPour.id).setting)
        assertEquals(7, pickForBrew(adjusted, state, "grinders", electric.id).setting)
        assertEquals(90, pickForBrew(adjusted, state, "beans", kenya.id).setting)
        assertEquals(90, pickForBrew(adjusted, state, "recipes", fourSix.id).setting)
        assertEquals(90, pickForBrew(adjusted, state, "grinders", hand.id).setting)
        assertEquals(85, pickForBrew(started, state, "beans", kenya.id).setting)
        // Finish brew picks other beans when the brew's own were deleted: the coffee was ground at 88.
        assertEquals(88, pickForBrew(started.copy(stage = DraftStage.REVIEW), state, "beans", kenya.id).setting)
    }

    @Test fun `setup says which brew it came from`() {
        // The electric grinder has a newer brew with these beans and recipe, so this one says which grinder it means.
        assertEquals("From your last brew with these beans and recipe on this grinder, " + day(2), grindSource(draft(ethiopia, fourSix), state))
        assertEquals("From your last brew with this recipe, " + day(5), grindSource(draft(kenya, tenPour), state))
        assertEquals("No brews with this recipe yet", grindSource(draft(ethiopia, unused), state))
        assertEquals("No brews with this recipe on this grinder yet", grindSource(draft(ethiopia, tenPour, electric), state))
        assertNull(grindSource(draft(ethiopia, fourSix).copy(setting = 90), state))
        assertNull(grindSource(draft(ethiopia, null), state))
    }
}
