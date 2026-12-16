package com.carlos.dioshabla

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class SystemReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Store.ensureToday(context)
        Scheduler.scheduleMidnight(context)
        VerseWidget.updateAll(context)
    }
}

class ActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Act.NEXT -> Store.draw(context)
            Act.FAV -> Store.toggleFav(context, Store.current(context).id)
        }
        VerseWidget.updateAll(context)
    }
}
