package com.mathalarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.util.Calendar

object Scheduler {
    private const val SNOOZE_ACTION = "com.mathalarm.SNOOZE"
    const val SNOOZE_MINUTES = 5

    private fun daily(c: Context, id: Int) = PendingIntent.getBroadcast(
        c, id, Intent(c, AlarmReceiver::class.java).putExtra("id", id),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun snoozePending(c: Context, id: Int) = PendingIntent.getBroadcast(
        c, id,
        Intent(c, AlarmReceiver::class.java).setAction(SNOOZE_ACTION)
            .putExtra("id", id).putExtra("snoozed", true),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun showIntent(c: Context) = PendingIntent.getActivity(
        c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
    )

    /** Next occurrence: today if still ahead, otherwise tomorrow. */
    fun schedule(c: Context, a: Alarm) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, a.hour)
            set(Calendar.MINUTE, a.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }
        c.getSystemService(AlarmManager::class.java)
            .setAlarmClock(AlarmManager.AlarmClockInfo(cal.timeInMillis, showIntent(c)), daily(c, a.id))
    }

    /** One-shot re-ring in SNOOZE_MINUTES. */
    fun snooze(c: Context, id: Int) {
        val at = System.currentTimeMillis() + SNOOZE_MINUTES * 60_000L
        c.getSystemService(AlarmManager::class.java)
            .setAlarmClock(AlarmManager.AlarmClockInfo(at, showIntent(c)), snoozePending(c, id))
    }

    fun cancel(c: Context, a: Alarm) {
        val am = c.getSystemService(AlarmManager::class.java)
        am.cancel(daily(c, a.id))
        am.cancel(snoozePending(c, a.id))
    }
}
