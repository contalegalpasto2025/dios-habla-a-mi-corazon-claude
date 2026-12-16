package com.carlos.dioshabla

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.time.LocalDate
import java.time.ZoneId

object Act {
    const val NEXT = "com.carlos.dioshabla.NEXT"
    const val FAV = "com.carlos.dioshabla.FAV"
    const val MIDNIGHT = "com.carlos.dioshabla.MIDNIGHT"
}

object Util {
    fun shareText(v: Verse): String =
        "«" + v.text + "»\n— " + v.ref + " (Biblia Torres Amat)\n\nDios habla a mi corazón"

    fun chooser(v: Verse): Intent {
        val send = Intent(Intent.ACTION_SEND)
        send.type = "text/plain"
        send.putExtra(Intent.EXTRA_TEXT, shareText(v))
        return Intent.createChooser(send, "Compartir versículo")
    }
}

object Scheduler {
    /** Programa el cambio de versículo para las 00:00 (hora local). */
    fun scheduleMidnight(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val next = LocalDate.now().plusDays(1)
            .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() + 3000L
        val intent = Intent(ctx, SystemReceiver::class.java)
        intent.action = Act.MIDNIGHT
        val pi = PendingIntent.getBroadcast(
            ctx, 77, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pi)
    }
}
