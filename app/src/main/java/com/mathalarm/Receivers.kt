package com.mathalarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val id = i.getIntExtra("id", -1)
        val snoozed = i.getBooleanExtra("snoozed", false)
        val a = Store.get(c, id) ?: return
        if (!a.enabled) return
        if (!snoozed) Scheduler.schedule(c, a) // queue tomorrow's ring
        ContextCompat.startForegroundService(
            c,
            Intent(c, AlarmService::class.java).putExtra("id", id).putExtra("snoozed", snoozed)
        )
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        Store.load(c).filter { it.enabled }.forEach { Scheduler.schedule(c, it) }
    }
}
