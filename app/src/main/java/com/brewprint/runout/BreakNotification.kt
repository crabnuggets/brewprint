package com.brewprint.runout

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.brewprint.MainActivity
import com.brewprint.R
import com.brewprint.cloud.DraftNotifications
import com.brewprint.data.AppState
import com.brewprint.data.BREAK_DAYS
import com.brewprint.data.BrewRepository
import com.brewprint.data.RunOutStatus
import com.brewprint.data.runOut
import com.brewprint.ui.BREAK_TITLE
import com.brewprint.ui.runOutDetail
import java.time.Duration
import java.time.LocalTime
import java.time.ZonedDateTime

/** Asks [MainActivity] to show Brew, where the run-out card takes the answer. */
const val EXTRA_OPEN_BREW = "com.brewprint.OPEN_BREW"

/**
 * One notification for each break from brewing, at 10:00 on the morning after its third whole day, or the next time Android
 * lets Brewprint run. The phone plans it itself, with a job that outlasts a restart, so it needs no connection. It shows
 * only where the user already allows Brewprint's notifications: nothing asks for them for its sake.
 */
object BreakNotification {
    const val CHANNEL = "brewing-breaks"
    private const val ID = 4
    private const val JOB = 1
    private val TIME = LocalTime.of(10, 0)
    /** The last brew before the break already announced, or seen on Brew, and when it started: its date can be corrected. */
    private const val TOLD = "break-notification"

    fun createChannel(context: Context) {
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, "Breaks from brewing", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "When your run-out date goes on hold because no brews were logged for three days"
            },
        )
    }

    /** Announces a break that is due, plans the next one's announcement, or takes the last one down once the break is over. */
    fun update(context: Context, state: AppState, now: ZonedDateTime = ZonedDateTime.now()) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val jobs = context.getSystemService(JobScheduler::class.java)
        val told = context.getSharedPreferences(TOLD, Context.MODE_PRIVATE)
        val runOut = state.runOut(now.toLocalDate(), now.zone)
        val onBreak = runOut?.status == RunOutStatus.ON_BREAK
        val since = runOut?.lastBrew?.run { "$id $startedAt" }
        if (!onBreak) manager.cancel(ID)
        if (runOut == null || runOut.status == RunOutStatus.OUT || runOut.lastBrew.unloggedAfter || told.getString(TOLD, null) == since) return jobs.cancel(JOB)
        val due = runOut.lastBrewDate.plusDays(BREAK_DAYS + 1L).atTime(TIME).atZone(now.zone)
        // With the app on screen, Brew itself says there is a break.
        val seen = onBreak && DraftNotifications.appVisible
        if (!seen && now < due) {
            jobs.schedule(JobInfo.Builder(JOB, ComponentName(context, BreakNotificationJob::class.java))
                .setMinimumLatency(Duration.between(now, due).toMillis()).setPersisted(true).build())
            return
        }
        jobs.cancel(JOB)
        told.edit().putString(TOLD, since).apply()
        if (!seen) manager.notify(ID, notification(context, runOutDetail(runOut, now.toLocalDate()) + " Not a break? Tap to say so."))
    }

    private fun notification(context: Context, text: String): Notification {
        createChannel(context)
        return Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_beans)
            .setContentTitle(BREAK_TITLE)
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setCategory(Notification.CATEGORY_REMINDER)
            .setContentIntent(PendingIntent.getActivity(
                context, 20, Intent(context, MainActivity::class.java).putExtra(EXTRA_OPEN_BREW, true).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            ))
            .build()
    }
}

/** Runs when a break's announcement is due. Brews may have changed since it was planned, so it is worked out again. */
class BreakNotificationJob : JobService() {
    override fun onStartJob(params: JobParameters): Boolean {
        BreakNotification.update(applicationContext, BrewRepository.get(applicationContext).state.value)
        return false
    }

    override fun onStopJob(params: JobParameters) = false
}
