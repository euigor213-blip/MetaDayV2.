package com.metaday.app.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.metaday.app.data.Db
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.ZoneId

object Scheduler {
    const val CHANNEL = "lembretes"
    const val SUMMARY_ID = -1L
    private const val SUMMARY_TIME = "20:00"

    fun nextTrigger(time: String, mask: Int, from: LocalDateTime = LocalDateTime.now()): LocalDateTime? {
        val (h, m) = time.split(":").map { it.toInt() }
        for (i in 0..7) {
            val d = from.toLocalDate().plusDays(i.toLong())
            val dt = d.atTime(h, m)
            if (mask and (1 shl (d.dayOfWeek.value - 1)) != 0 && dt.isAfter(from)) return dt
        }
        return null
    }

    private fun pi(c: Context, id: Long): PendingIntent = PendingIntent.getBroadcast(
        c, if (id == SUMMARY_ID) 999999 else id.toInt(),
        Intent(c, ReminderReceiver::class.java).putExtra("goalId", id),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    fun schedule(c: Context, id: Long, time: String, mask: Int) {
        val am = c.getSystemService(AlarmManager::class.java)
        val at = nextTrigger(time, mask) ?: return
        val ms = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
        if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi(c, id))
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi(c, id))
    }

    fun cancel(c: Context, id: Long) = c.getSystemService(AlarmManager::class.java).cancel(pi(c, id))

    fun rescheduleAll(c: Context) {
        CoroutineScope(Dispatchers.IO).launch {
            schedule(c, SUMMARY_ID, SUMMARY_TIME, 127)
            Db.get(c).dao().goalsOnce().forEach {
                if (it.active && it.reminderTime != null) schedule(c, it.id, it.reminderTime, it.reminderDays)
                else cancel(c, it.id)
            }
        }
    }
}
