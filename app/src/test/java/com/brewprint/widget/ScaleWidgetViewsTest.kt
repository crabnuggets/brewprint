package com.brewprint.widget

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import com.brewprint.R
import com.brewprint.data.WidgetView
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Applies the widget's real RemoteViews, as a launcher would, in each layout. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ScaleWidgetViewsTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val reading = WidgetView.Reading("Dot", 15.24)

    private enum class Size { FULL, COMPACT, NARROW }

    private fun render(view: WidgetView, size: Size): View =
        ScaleWidget.build(context, view, compact = size != Size.FULL, narrow = size == Size.NARROW).apply(context, FrameLayout(context))

    private fun View.text(id: Int) = findViewById<TextView>(id).text.toString()
    private fun View.shown(id: Int) = findViewById<View>(id).visibility == View.VISIBLE

    @Test fun `every view applies in every layout`() {
        val views = listOf(
            WidgetView.NoScale, WidgetView.Blocked, WidgetView.NotConnected("Dot"), WidgetView.Waiting("Dot"), reading,
            reading.copy(confirmOff = true), reading.copy(grams = null), reading.copy(taring = true), reading.copy(tareFailed = true),
            reading.copy(brewing = true),
        )
        for (view in views) for (size in Size.entries) assertNotNull("$view $size", render(view, size).findViewById(R.id.widget_button))
    }

    @Test fun `the reading shows with Tare and the power button where it fits`() {
        val full = render(reading, Size.FULL)
        assertEquals("15.2 g", full.text(R.id.widget_grams))
        assertEquals("Tare", full.text(R.id.widget_button))
        assertTrue(full.shown(R.id.widget_power))
        assertEquals("Dot", full.text(R.id.widget_name))
        assertTrue(render(reading, Size.COMPACT).shown(R.id.widget_power))
        assertFalse(render(reading, Size.NARROW).shown(R.id.widget_power))
    }

    @Test fun `turning off shows where it can be cancelled, and never on the narrowest layout`() {
        val armed = reading.copy(confirmOff = true)
        assertEquals("Turn off scale", render(armed, Size.FULL).text(R.id.widget_button))
        val compact = render(armed, Size.COMPACT)
        assertEquals("Turn off", compact.text(R.id.widget_button))
        assertEquals("Turn off scale", compact.findViewById<View>(R.id.widget_button).contentDescription)
        assertEquals("Cancel turning off scale", compact.findViewById<View>(R.id.widget_power).contentDescription)
        val narrow = render(armed, Size.NARROW)
        assertEquals("Tare", narrow.text(R.id.widget_button))
        assertFalse(narrow.shown(R.id.widget_power))
    }

    @Test fun `notes shorten in the compact layouts and stay on one line`() {
        val failed = reading.copy(grams = 3.1, tareFailed = true)
        assertEquals("The scale didn't tare", render(failed, Size.FULL).text(R.id.widget_note))
        val narrow = render(failed, Size.NARROW)
        assertEquals("Didn't tare", narrow.text(R.id.widget_note))
        assertEquals(1, narrow.findViewById<TextView>(R.id.widget_note).maxLines)
    }

    @Test fun `no reading has no power button and Tare unavailable`() {
        val silent = render(reading.copy(grams = null), Size.FULL)
        assertEquals("– g", silent.text(R.id.widget_grams))
        assertFalse(silent.shown(R.id.widget_power))
        assertFalse(silent.findViewById<View>(R.id.widget_button).isEnabled)
    }

    @Test fun `titles take the reading's place, and the short label keeps its spoken form`() {
        val blocked = render(WidgetView.Blocked, Size.NARROW)
        assertTrue(blocked.shown(R.id.widget_title_row))
        assertFalse(blocked.shown(R.id.widget_grams))
        assertEquals("Blocked by Android", blocked.text(R.id.widget_title))
        assertEquals("Android settings", blocked.text(R.id.widget_button))
        assertEquals("Open Android settings", blocked.findViewById<View>(R.id.widget_button).contentDescription)
        assertFalse(render(WidgetView.Waiting("Dot"), Size.FULL).shown(R.id.widget_top))
    }
}
