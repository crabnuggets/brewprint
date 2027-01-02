package com.brewprint.runout

import android.app.Notification
import android.app.NotificationManager
import android.app.job.JobScheduler
import android.content.Context
import com.brewprint.cloud.DraftNotifications
import com.brewprint.data.*
import java.time.Duration
import java.time.ZonedDateTime
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class BreakNotificationTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val jobs = context.getSystemService(JobScheduler::class.java)

    private fun at(time: String) = ZonedDateTime.parse("${time}+08:00[Asia/Singapore]")
    private val kii = Beans(id = "kii", batches = listOf(BeanBatch(id = "kii-1", weight = 200.0)))
    private fun brew(id: String, time: String, unloggedAfter: Boolean = false) =
        BrewRecord(id, at(time).toInstant().toEpochMilli(), kii, Grinder(), 20, Recipe(dose = 15.0), batchId = "kii-1", unloggedAfter = unloggedAfter)
    private val state = AppState(beans = listOf(kii), brews = listOf(brew("last", "2026-12-02T08:00")))

    private fun posted(): Notification? = shadowOf(manager).activeNotifications.singleOrNull()?.notification
    private fun planned(): Duration? = jobs.allPendingJobs.singleOrNull()?.let { Duration.ofMillis(it.minLatencyMillis) }

    @After fun hidden() { DraftNotifications.appVisible = false }

    @Test fun `a break is announced once, at 10 on the morning after its third whole day`() {
        BreakNotification.update(context, state, at("2026-12-02T10:00"))
        assertEquals(Duration.ofDays(4), planned())
        assertTrue("A restart keeps the plan", jobs.allPendingJobs.single().isPersisted)
        // Early on the day, the date is on hold but the morning isn't there yet.
        BreakNotification.update(context, state, at("2026-12-06T07:30"))
        assertEquals(Duration.ofMinutes(150), planned())
        assertEquals(null, posted())

        // Run late, such as after a restart.
        BreakNotification.update(context, state, at("2026-12-08T19:00"))
        val break_ = posted()!!
        assertEquals("Looks like a break from brewing", break_.extras.getCharSequence(Notification.EXTRA_TITLE).toString())
        assertEquals("No brews logged since 2 Dec. Your run-out date is on hold until the next one. Not a break? Tap to say so.",
            break_.extras.getCharSequence(Notification.EXTRA_TEXT).toString().replace('\u00A0', ' '))
        assertTrue(shadowOf(break_.contentIntent).savedIntent.getBooleanExtra(EXTRA_OPEN_BREW, false))
        assertEquals(null, planned())

        manager.cancelAll()
        BreakNotification.update(context, state, at("2026-12-09T10:00"))
        assertEquals(null, posted())
    }

    @Test fun `the next brew, or not a break, takes it down`() {
        BreakNotification.update(context, state, at("2026-12-06T10:00"))
        BreakNotification.update(context, state.copy(brews = listOf(brew("last", "2026-12-02T08:00", unloggedAfter = true))), at("2026-12-06T11:00"))
        assertEquals(null, posted())
        assertEquals(null, planned())
        // The next brew's own break is planned.
        BreakNotification.update(context, state.copy(brews = state.brews + brew("next", "2026-12-07T10:00")), at("2026-12-07T10:00"))
        assertEquals(Duration.ofDays(4), planned())
    }

    @Test fun `a break seen on Brew, or with nothing left, isn't announced`() {
        DraftNotifications.appVisible = true
        BreakNotification.update(context, state, at("2026-12-06T07:30"))
        DraftNotifications.appVisible = false
        BreakNotification.update(context, state, at("2026-12-06T10:00"))
        assertEquals(null, posted())

        val out = state.copy(beans = listOf(kii.copy(batches = listOf(BeanBatch(id = "kii-1", weight = 15.0)))), brews = listOf(brew("other", "2026-12-02T08:00")))
        BreakNotification.update(context, out, at("2026-12-06T10:00"))
        assertEquals(null, posted())
        assertEquals(null, planned())
    }
}
