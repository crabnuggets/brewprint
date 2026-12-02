package com.brewprint.data

import org.junit.Assert.*
import org.junit.Test

class ScaleWidgetTest {
    private val dot = PairedScale("AA:AA:AA:AA:AA:AA", "Dot")
    private val office = PairedScale("BB:BB:BB:BB:BB:BB", "Basic3")
    private val paired = AppState(scale = dot, scales = listOf(dot, office))
    private val brewing = paired.copy(draft = BrewDraft(stage = DraftStage.SHEET, scale = ScaleData()))
    private val live = ScaleLive(connected = true, grams = 15.24)

    private fun view(state: AppState = paired, live: ScaleLive = this.live, connected: Boolean = true, allowed: Boolean = true, hold: WidgetHold? = null, confirm: Boolean = false) =
        widgetView(state, live, connected, allowed, hold, confirm)

    @Test fun `the widget shows the reading with Tare and the power button`() {
        val view = view()
        assertEquals(WidgetView.Reading("Dot", 15.24), view)
        assertEquals(WidgetButton("Tare", "Tare", WidgetAction.TARE, primary = true), view.button(compact = false))
        assertEquals(WidgetPower.SHOWN, view.power)
        assertEquals("Scale, Dot, 15.2 grams", view.spoken)
        assertEquals("Scale, Dot, minus 3.1 grams", view(live = live.copy(grams = -3.1)).spoken)
    }

    @Test fun `a silent or stopped scale shows no reading and no Tare, never the last weight`() {
        val silent = view(live = live.copy(silent = true)) as WidgetView.Reading
        assertNull(silent.grams)
        assertEquals("No scale reading", silent.note)
        assertFalse(silent.button(compact = false).enabled)
        assertEquals("Scale, Dot, no scale reading", silent.spoken)
        assertEquals(WidgetView.NotConnected("Dot"), view(connected = false))
    }

    @Test fun `taring dims the reading and holds Tare, and a failed tare brings it back`() {
        val taring = view(live = live.copy(taring = true)) as WidgetView.Reading
        assertEquals("Taring", taring.note)
        assertFalse(taring.button(compact = false).enabled)
        val failed = view(live = live.copy(tareFailed = true)) as WidgetView.Reading
        assertEquals("The scale didn't tare", failed.note)
        assertTrue(failed.button(compact = false).enabled)
    }

    @Test fun `the compact layout shortens each note to one line`() {
        assertEquals("Didn't tare", (view(live = live.copy(tareFailed = true)) as WidgetView.Reading).note(compact = true))
        assertEquals("No reading", (view(live = live.copy(silent = true)) as WidgetView.Reading).note(compact = true))
        assertEquals("Brewing", (view(state = brewing) as WidgetView.Reading).note(compact = true))
        assertEquals("Taring", (view(live = live.copy(taring = true)) as WidgetView.Reading).note(compact = true))
        assertNull((view() as WidgetView.Reading).note(compact = true))
    }

    @Test fun `the power button asks first, with a short label in the compact layout`() {
        val armed = view(confirm = true)
        assertEquals(WidgetPower.ARMED, armed.power)
        assertEquals(WidgetButton("Turn off scale", "Turn off scale", WidgetAction.TURN_OFF, primary = true), armed.button(compact = false))
        assertEquals(WidgetButton("Turn off", "Turn off scale", WidgetAction.TURN_OFF, primary = true), armed.button(compact = true))
        // A confirmation never outlives the reading it was shown for, and with no reading there is no power button.
        assertEquals(WidgetPower.HIDDEN, view(live = live.copy(silent = true), confirm = true).power)
        assertEquals(WidgetAction.TARE, view(live = live.copy(silent = true), confirm = true).button(compact = false).action)
    }

    @Test fun `a brew using the scale offers Resume brew, with no Tare and no power button`() {
        val view = view(state = brewing, confirm = true)
        assertEquals(WidgetButton("Resume brew", "Resume brew", WidgetAction.RESUME_BREW, primary = true), view.button(compact = false))
        assertEquals(WidgetPower.HIDDEN, view.power)
        assertEquals("Brew in progress", (view as WidgetView.Reading).note)
        // Even with the scale gone, the brew is what the widget offers.
        assertEquals(WidgetAction.RESUME_BREW, view(state = brewing, connected = false).button(compact = false).action)
        assertFalse(brewing.widgetMayCommand(dot.address))
        assertTrue(paired.widgetMayCommand(dot.address))
        assertFalse(paired.widgetMayCommand(office.address))
    }

    @Test fun `with no scale, blocked, or waiting, the widget says so and offers the way on`() {
        assertEquals(WidgetAction.PAIR, view(state = AppState()).button(compact = false).action)
        assertEquals("Open Android settings", view(allowed = false).button(compact = false).label)
        assertEquals("Android settings", view(allowed = false).button(compact = true).label)
        assertEquals("Open Android settings", view(allowed = false).button(compact = true).spoken)
        val waiting = view(connected = false, hold = WidgetHold.WAITING)
        assertEquals(WidgetView.Waiting("Dot"), waiting)
        assertEquals("Turn the scale on", waiting.title)
        assertEquals(WidgetAction.CANCEL, waiting.button(compact = false).action)
        assertEquals(WidgetAction.CONNECT, view(connected = false).button(compact = false).action)
    }

    @Test fun `the widget holds every paired scale while it waits, then only the scale in use`() {
        assertEquals(listOf(dot, office), paired.scalesToHold(appOpen = false, now = 0, widget = WidgetHold.WAITING))
        assertEquals(listOf(dot), paired.scalesToHold(appOpen = false, now = 0, widget = WidgetHold.HOLDING))
        assertEquals(emptyList<PairedScale>(), paired.scalesToHold(appOpen = false, now = 0))
        assertEquals(listOf(dot, office), paired.scalesToHold(appOpen = true, now = 0, widget = WidgetHold.HOLDING))
    }

    @Test fun `use is a tap or the reading moving a gram, never the scale's wander`() {
        val idle = WidgetIdle(lastUse = 0)
        idle.reading(15.2, 1_000)
        (1..50).forEach { idle.reading(15.2 + (it % 3 - 1) * 0.1, 1_000L + it * 1_000) }
        assertEquals(WIDGET_HOLD_MILLIS, idle.endsAt())
        idle.reading(16.3, 100_000)
        assertEquals(100_000 + WIDGET_HOLD_MILLIS, idle.endsAt())
        idle.use(150_000)
        assertEquals(150_000 + WIDGET_HOLD_MILLIS, idle.endsAt())
    }

    @Test fun `a scale let go stays let go until Android sees it go`() {
        val released = WidgetReleased()
        released.add(dot.address)
        assertTrue(released.has(dot.address.lowercase()))
        assertFalse(released.has(office.address))
        // However often it advertises again while it stays on.
        assertTrue(released.has(dot.address))
        released.gone(dot.address.lowercase())
        assertFalse(released.has(dot.address))
    }
}
