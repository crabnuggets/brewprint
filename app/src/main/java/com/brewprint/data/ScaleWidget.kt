package com.brewprint.data

import kotlin.math.abs

/** How long the widget holds a scale without use, and how long it waits for one to come on. */
const val WIDGET_HOLD_MILLIS = 3 * 60_000L
/** How far the reading must move from where it settled to count as use. */
const val WIDGET_USE_GRAMS = 1.0
/** How long "Turn off scale" stays in place of "Tare" before it goes back, unless accessibility asks for longer. */
const val WIDGET_CONFIRM_MILLIS = 3_000L

/** What the widget is doing with the scales: waiting for one to come on, or holding the scale in use. */
enum class WidgetHold { WAITING, HOLDING }

/** What the scale widget shows. See "Scale widget" in docs/ux.md. */
sealed interface WidgetView {
    data object NoScale : WidgetView
    data object Blocked : WidgetView
    data class NotConnected(val name: String) : WidgetView
    data class Waiting(val name: String) : WidgetView
    /**
     * The scale in use is connected, or a brew is using it. [grams] is null while there is no usable reading.
     * [brewing] replaces Tare and the power button with "Resume brew"; [confirmOff] replaces Tare with "Turn off scale".
     */
    data class Reading(
        val name: String,
        val grams: Double?,
        val taring: Boolean = false,
        val tareFailed: Boolean = false,
        val brewing: Boolean = false,
        val confirmOff: Boolean = false,
    ) : WidgetView
}

/**
 * The widget's view of [state]. [connected] is whether the scale in use is connected, by any holder: the app on screen,
 * a brew or the widget. [allowed] is whether Android lets Brewprint use Bluetooth.
 */
fun widgetView(state: AppState, live: ScaleLive, connected: Boolean, allowed: Boolean, hold: WidgetHold?, confirmOff: Boolean): WidgetView {
    val scale = state.scale ?: return WidgetView.NoScale
    if (!allowed) return WidgetView.Blocked
    val brewing = state.scaleHeldByBrew
    if (connected || brewing) {
        val grams = live.grams?.takeIf { connected && live.connected && !live.silent }
        return WidgetView.Reading(
            name = scale.name,
            grams = grams,
            taring = grams != null && live.taring,
            tareFailed = grams != null && live.tareFailed,
            brewing = brewing,
            confirmOff = confirmOff && !brewing && grams != null,
        )
    }
    return if (hold == WidgetHold.WAITING) WidgetView.Waiting(scale.name) else WidgetView.NotConnected(scale.name)
}

/** What the widget's one action does. */
enum class WidgetAction { TARE, TURN_OFF, RESUME_BREW, CONNECT, CANCEL, PAIR, ANDROID_SETTINGS }

/** The widget's action: its visible label, what TalkBack says, whether it is the filled primary, and whether it works now. */
data class WidgetButton(val label: String, val spoken: String, val action: WidgetAction, val primary: Boolean, val enabled: Boolean = true)

/** The power button: hidden, showing, or filled while "Turn off scale" waits for a tap. */
enum class WidgetPower { HIDDEN, SHOWN, ARMED }

/** The action for this view. [compact] shortens labels that would not fit beside the power button. */
fun WidgetView.button(compact: Boolean): WidgetButton = when (this) {
    WidgetView.NoScale -> WidgetButton("Pair a scale", "Pair a scale", WidgetAction.PAIR, primary = false)
    WidgetView.Blocked -> WidgetButton(if (compact) "Android settings" else "Open Android settings", "Open Android settings", WidgetAction.ANDROID_SETTINGS, primary = false)
    is WidgetView.NotConnected -> WidgetButton("Connect", "Connect", WidgetAction.CONNECT, primary = false)
    is WidgetView.Waiting -> WidgetButton("Cancel", "Cancel", WidgetAction.CANCEL, primary = false)
    is WidgetView.Reading -> when {
        brewing -> WidgetButton("Resume brew", "Resume brew", WidgetAction.RESUME_BREW, primary = true)
        confirmOff -> WidgetButton(if (compact) "Turn off" else "Turn off scale", "Turn off scale", WidgetAction.TURN_OFF, primary = true)
        else -> WidgetButton("Tare", "Tare", WidgetAction.TARE, primary = true, enabled = grams != null && !taring)
    }
}

val WidgetView.power: WidgetPower get() = when {
    // With no reading there is nothing to confirm against, so the power button waits for the reading too.
    this !is WidgetView.Reading || brewing || grams == null -> WidgetPower.HIDDEN
    confirmOff -> WidgetPower.ARMED
    else -> WidgetPower.SHOWN
}

/** The line under the reading, if any: the brew, taring, a failed tare or a missing reading. */
val WidgetView.Reading.note: String? get() = note(compact = false)

/** [note], shortened in the compact layout so it stays on one line beside the reading. */
fun WidgetView.Reading.note(compact: Boolean): String? = if (compact) when {
    brewing -> "Brewing"
    grams == null -> "No reading"
    taring -> "Taring"
    tareFailed -> "Didn't tare"
    else -> null
} else when {
    brewing -> "Brew in progress"
    grams == null -> "No scale reading"
    taring -> "Taring"
    tareFailed -> "The scale didn't tare"
    else -> null
}

/** The title in place of a reading. */
val WidgetView.title: String? get() = when (this) {
    WidgetView.NoScale -> "No scale paired"
    WidgetView.Blocked -> "Blocked by Android"
    is WidgetView.NotConnected -> "Not connected"
    is WidgetView.Waiting -> "Turn the scale on"
    is WidgetView.Reading -> null
}

/** A reading to 0.1 g, as the Scale screen shows it. */
fun widgetGrams(grams: Double): String = java.math.BigDecimal.valueOf(grams).setScale(1, java.math.RoundingMode.HALF_UP).toPlainString()

/** What TalkBack says for the widget's body, which is one stop. */
val WidgetView.spoken: String get() = when (this) {
    WidgetView.NoScale -> "Scale, no scale paired"
    WidgetView.Blocked -> "Scale, blocked by Android"
    is WidgetView.NotConnected -> "Scale, $name, not connected"
    is WidgetView.Waiting -> "Scale, waiting for the scale"
    is WidgetView.Reading -> {
        val reading = grams?.let { if (widgetGrams(it).startsWith("-")) "minus ${widgetGrams(-it)} grams" else "${widgetGrams(it)} grams" }
        listOfNotNull("Scale", name, reading, note?.lowercase()).joinToString(", ")
    }
}

/** Whether a widget's Tare or power off for [address] may act now: it is still the scale in use and no brew is using it. */
fun AppState.widgetMayCommand(address: String?): Boolean = address != null && scale?.address == address && !scaleHeldByBrew

/**
 * Times the widget's hold: a tap, or the reading moving [WIDGET_USE_GRAMS] from where it settled, is use, and the hold
 * ends [WIDGET_HOLD_MILLIS] after the last use. The scale's ±0.1 g wander never counts.
 */
class WidgetIdle(private var lastUse: Long) {
    private var settled: Double? = null

    fun use(now: Long) { lastUse = now }

    fun reading(grams: Double?, now: Long) {
        if (grams == null) return
        val from = settled
        if (from == null) { settled = grams; return }
        if (abs(grams - from) >= WIDGET_USE_GRAMS) { settled = grams; lastUse = now }
    }

    fun endsAt(): Long = lastUse + WIDGET_HOLD_MILLIS
}

/**
 * Scales let go while they stayed on, so Android reporting them again straight after (they advertise again once
 * released) does not take them back. Only Android seeing one go, or "Connect", clears it.
 */
class WidgetReleased {
    private val addresses = mutableSetOf<String>()

    fun add(address: String) { addresses += address.uppercase() }

    fun clear() = addresses.clear()

    /** Whether [address] was let go and Android has not yet seen it go. */
    fun has(address: String): Boolean = address.uppercase() in addresses

    /** Android saw [address] go. */
    fun gone(address: String) { addresses -= address.uppercase() }
}
