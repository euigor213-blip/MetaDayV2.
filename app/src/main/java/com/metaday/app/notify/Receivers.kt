package com.metaday.app.notify

import android.Manifest
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.metaday.app.data.Db
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val id = i.getLongExtra("goalId", Scheduler.SUMMARY_ID)
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = Db.get(c).dao()
                val today = LocalDate.now().toString()
                val prog = dao.progressOnce(today).associate { it.goalId to it.value }
                if (id == Scheduler.SUMMARY_ID) {
                    val n = dao.goalsOnce().count { it.active && (prog[it.id] ?: 0.0) < it.target }
                    if (n > 0) post(c, 0, "MetaDay", "Você ainda tem $n ${if (n == 1) "meta pendente" else "metas pendentes"} hoje.")
                    Scheduler.schedule(c, id, "20:00", 127)
                } else {
                    val g = dao.goal(id)
                    if (g != null && g.active && g.reminderTime != null) {
                        if ((prog[g.id] ?: 0.0) < g.target) post(c, g.id.toInt() + 1, "MetaDay", "Hora de: ${g.title}.")
                        Scheduler.schedule(c, g.id, g.reminderTime, g.reminderDays)
                    }
                }
            } finally { pending.finish() }
        }
    }

    private fun post(c: Context, nid: Int, title: String, text: String) {
        if (ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
            android.os.Build.VERSION.SDK_INT >= 33) return
        val open = android.app.PendingIntent.getActivity(
            c, 0, Intent(c, com.metaday.app.ui.MainActivity::class.java),
            android.app.PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(c, Scheduler.CHANNEL)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title).setContentText(text)
            .setContentIntent(open).setAutoCancel(true).build()
        c.getSystemService(NotificationManager::class.java).notify(nid, n)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        Scheduler.rescheduleAll(c)
    }
}
