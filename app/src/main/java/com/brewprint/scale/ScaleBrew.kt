package com.brewprint.scale

import com.brewprint.data.*
import kotlin.math.abs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

// The thresholds of "Brewing with a scale" in docs/ux.md. Grams, grams a second, and milliseconds.
private const val STEADY_MILLIS = 1_000L
private const val STEADY_SPREAD = 1.0
private const val RISE_GRAMS = 2.0
private const val RISE_MILLIS = 300L
private const val TARGET_SLACK = 1.0
private const val DROP_GRAMS = 5.0
private const val RETURN_GRAMS = 3.0
/** During a wait, the next pulse starts early only once the reading has stood this far above the steady reading... */
private const val PULSE_GRAMS = 5.0
/** ...for this long. A hand pressing on the brewer lets go sooner; water stays. */
private const val PULSE_HOLD_MILLIS = 1_000L
/** During a wait the total on the scale cannot fall, so a fall of more than this from the highest reading is a hand or a swirl. */
private const val FALL_GRAMS = 1.0
/** A dripper weighs far more than this, and nothing else takes so much off the scale in drawdown. */
private const val LIFT_GRAMS = 20.0
/** A reading this close to 0 g counts as zero. */
internal const val ZERO_GRAMS = 1.0
/** How long a tare may take to reach about 0 g before it counts as failed. */
internal const val TARE_MILLIS = 1_500L

/**
 * Reads the scale into the active brew, as "Brewing with a scale" in docs/ux.md describes. Readings
 * arrive ten times a second; the draft is written only when something happens.
 */
class ScaleBrew(private val repository: BrewRepository, private val send: (ByteArray) -> Unit) {
    private val mutableLive = MutableStateFlow(ScaleLive())
    val live: StateFlow<ScaleLive> = mutableLive.asStateFlow()

    private var tareAt: Long? = null
    /** The scale did not zero after a tare command; its own tare button is needed. */
    private var tareFailed = false
    private var quietSince: Long? = null
    private var quietGrams = 0.0
    private var riseAt: Long? = null
    /** The last steady reading. Kept while the dripper is off, so its return can be recognised. */
    private var steady: Double? = null
    private var zeroed = false
    /** A wait may start the next pulse early: flow has stopped since the step began, and the reading has not fallen since. */
    private var detect = false
    /** The highest reading since [detect] was last armed. */
    private var peak = 0.0
    /** When the reading first stood [PULSE_GRAMS] above the steady reading, and when that rise began. */
    private var aboveSince: Long? = null
    private var pourFrom: Long? = null
    private var dripperOff = false
    private var lost = false
    private var lostForGood = false
    private var lastStep = -1
    /** The highest reading since the current step began. */
    private var high = 0.0
    /**
     * Where this pour began while the last pulse's Reached was still open: the reading then, or the last pulse's target
     * when that pour ended no more than [TARGET_SLACK] short of it. Until the reading rises [RISE_GRAMS] above it, no water for this
     * pulse has landed, so a steady reading is still the last pulse's.
     */
    private var carryFrom: Double? = null
    private var brewId: String? = null
    private val curve = mutableListOf<Double?>()
    /** The start of the timer [curve] belongs to, so a timer started again after Undo begins its own curve. */
    private var curveStart: Long? = null
    /** Flow for each second of [curve], shown live and not saved. */
    private val flows = mutableListOf<Double?>()

    fun tare(now: Long) {
        tareAt = now
        zeroed = false
        // A retry replaces the last failure; it is reported again only if this tare also fails.
        tareFailed = false
        mutableLive.update { it.copy(zeroed = false, taring = true, tareFailed = false) }
        ScaleProtocol.tareFrames().forEach(send)
    }

    fun connected(on: Boolean, now: Long) {
        if (!on) {
            // Even with the sheet closed, a dose can't be weighed against a tare the scale may have lost.
            repository.changeDraft { it.afterScaleLost() }
            lose(now)
            flush()
            quietSince = null
            riseAt = null
            zeroed = false
        }
        mutableLive.update { it.copy(connected = on, grams = if (on) it.grams else null, flow = 0.0, steady = false, zeroed = false, following = following()) }
    }

    fun battery(percent: Int) = mutableLive.update { it.copy(battery = percent) }

    /**
     * A tare that hasn't reached about 0 g by its deadline has failed, whether or not usable readings arrive,
     * so a silent or overloaded scale can't leave "Taring the brewer" on screen.
     */
    fun expireTare(now: Long) {
        val at = tareAt ?: return
        if (now - at < TARE_MILLIS) return
        tareAt = null
        tareFailed = true
        mutableLive.update { it.copy(taring = false, tareFailed = true) }
    }

    /**
     * The scale went silent, disconnected, overloaded or was forgotten: a running scale brew follows the clock.
     * This does not depend on the pairing, so forgetting the scale mid-brew still hands the brew to the clock.
     * With no timer, or no draft yet, it drops the zero and the stale weight, so neither looks live on the next sheet.
     */
    fun lose(now: Long) {
        expireTare(now)
        val draft = repository.state.value.draft ?: return disarm()
        val timer = draft.timer ?: return disarm()
        val recipe = draft.recipe ?: return
        if (draft.scale == null || !TimerNow(recipe, timer, now).active) return
        if (draft.id != brewId) attach(draft)
        if (lost) return
        lost = true
        repository.updateTimer { d, timer, recipe -> d.copy(timer = timer.followClock(recipe, now), scale = d.scale?.copy(curve = curve.toList())) }
        mutableLive.update { it.copy(following = following()) }
    }

    /** Before the first pour the scale went silent or overloaded: its zero is no longer known and its last weight is stale, so neither is shown until a reading returns. */
    private fun disarm() {
        zeroed = false
        quietSince = null
        riseAt = null
        mutableLive.update { it.copy(steady = false, zeroed = false, grams = null, silent = true) }
    }

    fun reading(now: Long, grams: Double, flow: Double, overload: Boolean) {
        if (overload) { expireTare(now); return lose(now) }
        // Only the scale's own zero makes its display match the targets, so a reading near 0 g is the proof of a tare.
        if (abs(grams) <= ZERO_GRAMS) { tareAt = null; tareFailed = false }
        expireTare(now)
        if (abs(flow) < QUIET_FLOW && (quietSince == null || abs(grams - quietGrams) <= STEADY_SPREAD)) {
            if (quietSince == null) { quietSince = now; quietGrams = grams }
        } else quietSince = null
        if (flow >= QUIET_FLOW) { if (riseAt == null) riseAt = now } else riseAt = null
        val quiet = quietSince?.let { now - it >= STEADY_MILLIS } == true
        val draft = repository.state.value.draft
        if (draft?.id != brewId) attach(draft)
        // An untared scale cannot arm the start; a running brew keeps reading it either way.
        if (draft != null && (draft.timer != null || tareAt == null && !tareFailed)) follow(draft, now, grams, flow, quiet)
        mutableLive.update {
            it.copy(connected = true, silent = false, grams = grams, flow = flow.coerceAtLeast(0.0), steady = quiet, zeroed = zeroed, tareFailed = tareFailed, taring = tareAt != null,
                following = following(), curve = curve.toList(), flows = flows.toList())
        }
    }

    /** Starts following [draft], picking up any curve it already saved. */
    private fun attach(draft: BrewDraft?) {
        brewId = draft?.id
        steady = null
        zeroed = false
        detect = false
        dripperOff = false
        lost = false
        lostForGood = false
        lastStep = -1
        curve.clear()
        curve.addAll(draft?.scale?.curve.orEmpty())
        curveStart = draft?.timer?.startedAt
        flows.clear()
        flows.addAll(List(curve.size) { null })
    }

    private fun following(): String? = when {
        lostForGood -> "Scale reading changed"
        lost -> "Scale disconnected"
        dripperOff -> "Dripper off"
        else -> null
    }

    private fun follow(draft: BrewDraft, now: Long, grams: Double, flow: Double, quiet: Boolean) {
        val recipe = draft.recipe ?: return
        val data = draft.scale ?: return
        val timer = draft.timer ?: return armed(draft, now, grams, quiet)
        val view = TimerNow(recipe, timer, now)
        if (!view.active) return flush()
        record(timer, now, grams, flow)
        if (view.step != lastStep) {
            // Only a forward step this reader saw, with the scale connected and the dripper on, can carry the last pulse
            // over. Undo stepping back into a pour must not: its reading already holds this pulse's water.
            val followed = lastStep in 0 until view.step && !lost && !dripperOff
            carryFrom = if (followed && view.phase == TimerPhase.POUR && view.pulse > 0 && data.reached.getOrNull(view.pulse - 1) == null) {
                // A pour the scale ended at its target minus the slack starts the window from the target, so the slack
                // cannot use up the window. A pour ended well short, by "Pour done", starts it from the reading.
                val target = view.schedule[view.pulse - 1].cumulativeWater
                if (grams >= target - TARGET_SLACK) maxOf(grams, target) else grams
            } else null
            lastStep = view.step
            // Drawdown keeps the last pour's peak, so a dripper already off at its first reading still shows as a fall.
            // The peak is capped at the final target, so a brief press on the brewer cannot become a lift.
            high = if (view.phase == TimerPhase.DRAWDOWN) maxOf(minOf(high, view.schedule.last().cumulativeWater), grams) else grams
            detect = false
        }
        if (view.paused) detect = false
        // In drawdown only a steady reading raises the peak, so putting the dripper back with a bump cannot make it read as off.
        if (view.phase != TimerPhase.DRAWDOWN || quiet) high = maxOf(high, grams)
        val last = steady
        // Water only accumulates, so in drawdown the dripper coming off shows as a fall from the highest reading,
        // even before the water has settled.
        val dropped = if (view.phase == TimerPhase.DRAWDOWN) grams < high - LIFT_GRAMS else last != null && grams < last - DROP_GRAMS
        when {
            lostForGood -> return
            lost -> {
                lost = false
                if (last != null && grams >= last - RETURN_GRAMS) { detect = false; guide(now) } else lostForGood = true
                return
            }
            dripperOff -> {
                // Water only accumulates, so the dripper is back once a steady reading is no lower than before the lift.
                // The last steady reading can predate water poured since, when the dripper came off before it settled.
                if (last != null && quiet && grams >= last - RETURN_GRAMS) { dripperOff = false; detect = false; guide(now) }
                return
            }
            dropped -> {
                // After the last pour a drop is the dripper coming off; before it, guidance pauses until it is back.
                if (view.phase == TimerPhase.DRAWDOWN) {
                    if (data.liftSeconds == null) save { it.copy(liftSeconds = view.brewSeconds) }
                } else {
                    dripperOff = true
                    repository.updateTimer { d, t, r -> d.copy(timer = t.followClock(r, now)) }
                }
                return
            }
        }
        if (quiet) steady = grams
        when (view.phase) {
            TimerPhase.POUR -> {
                // After a late pour's short wait, or "Start pulse N", this pour can begin before the last one settled.
                val from = carryFrom
                if (from != null && high >= from + RISE_GRAMS) carryFrom = null
                else if (from != null && quiet) {
                    carryFrom = null
                    save { it.copy(reached = it.reached.with(view.pulse - 1, grams)) }
                }
                if (timer.byWeight && !view.paused && grams >= view.schedule[view.pulse].cumulativeWater - TARGET_SLACK) {
                    repository.updateTimer { d, t, r -> d.copy(timer = t.reachTarget(r, now)) }
                }
            }
            TimerPhase.WAIT -> {
                if (quiet && !view.paused && !detect) {
                    detect = true
                    peak = grams
                    aboveSince = null
                    if (data.reached.getOrNull(view.pulse) == null) save { it.copy(reached = it.reached.with(view.pulse, grams)) }
                }
                if (detect) peak = maxOf(peak, grams)
                // Water only moves from the dripper into the server, so a fall is a hand on the brewer or a swirl.
                if (detect && grams < peak - FALL_GRAMS) detect = false
                if (detect && timer.byWeight && last != null && grams >= last + PULSE_GRAMS) {
                    val since = aboveSince ?: now.also { aboveSince = it; pourFrom = riseAt ?: it }
                    if (now - since >= PULSE_HOLD_MILLIS) {
                        detect = false
                        aboveSince = null
                        // The pulse starts when the water began to land, not when it was confirmed.
                        val from = pourFrom ?: since
                        repository.updateTimer { d, t, r -> d.copy(timer = t.skip(r, now, at = from)) }
                    }
                } else aboveSince = null
            }
            TimerPhase.DRAWDOWN -> if (quiet) {
                // A steady reading back near the highest one means the dripper is on again: that fall was a swirl, not a lift.
                if (data.liftSeconds != null) save { it.copy(liftSeconds = null) }
                else if (data.water == null) save { it.copy(water = grams, reached = it.reached.with(recipe.pulses.lastIndex, grams)) }
            }
            else -> {}
        }
    }

    /** Before the first pour: a steady reading near 0 g arms the start; a rise from there starts the timer. */
    private fun armed(draft: BrewDraft, now: Long, grams: Double, quiet: Boolean) {
        if (draft.scaleStep != ScaleStep.ARMED || draft.stage != DraftStage.SHEET) { zeroed = false; return }
        // Lifting the brewer disarms until it is back and steady at 0 g, so putting it down cannot start the timer.
        if (grams < -ZERO_GRAMS) zeroed = false
        if (quiet) { zeroed = abs(grams) <= ZERO_GRAMS; steady = grams }
        val rise = riseAt
        if (zeroed && rise != null && now - rise >= RISE_MILLIS && grams >= RISE_GRAMS) {
            zeroed = false
            repository.changeDraft { it.copy(timer = BrewTimer(startedAt = rise, byWeight = true)) }
        }
    }

    /** One reading a second from the first pour, with a gap for each second the scale was lost. */
    private fun record(timer: BrewTimer, now: Long, grams: Double, flow: Double) {
        if (timer.startedAt != curveStart) { curveStart = timer.startedAt; curve.clear(); flows.clear() }
        val second = ((now - timer.startedAt) / 1000).toInt()
        if (second < 0) return
        while (curve.size < second) { curve.add(null); flows.add(null) }
        if (curve.size == second) {
            val seen = !lost && !lostForGood
            curve.add(grams.takeIf { seen })
            flows.add(flow.coerceAtLeast(0.0).takeIf { seen })
        }
    }

    /** Weight guides the brew again, from where the clock has taken it. */
    private fun guide(now: Long) = repository.updateTimer { d, t, r -> d.copy(timer = t.advanced(r, now).copy(byWeight = true)) }

    /**
     * Saves the curve samples still held in memory. Runs after the timer stops, at the next reading or when the scale
     * disconnects or is released, so leaving the app or switching the scale off cannot lose them.
     */
    private fun flush() {
        val draft = repository.state.value.draft ?: return
        if (draft.id == brewId && draft.scale != null && draft.scale.curve != curve) save { it }
    }

    private fun save(transform: (ScaleData) -> ScaleData) = repository.changeDraft { d ->
        d.copy(scale = d.scale?.let(transform)?.copy(curve = curve.toList()))
    }
}

private fun List<Double?>.with(index: Int, value: Double): List<Double?> =
    (0 until maxOf(size, index + 1)).map { if (it == index) value else getOrNull(it) }
