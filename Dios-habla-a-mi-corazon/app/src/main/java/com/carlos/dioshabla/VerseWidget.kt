package com.carlos.dioshabla

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews

class VerseWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        Scheduler.scheduleMidnight(context)
        Store.ensureToday(context)
        for (id in appWidgetIds) {
            appWidgetManager.updateAppWidget(id, build(context, appWidgetManager, id))
        }
    }

    override fun onEnabled(context: Context) {
        Scheduler.scheduleMidnight(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        appWidgetManager.updateAppWidget(appWidgetId, build(context, appWidgetManager, appWidgetId))
    }

    companion object {
        private const val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

        fun updateAll(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, VerseWidget::class.java))
            for (id in ids) {
                mgr.updateAppWidget(id, build(ctx, mgr, id))
            }
        }

        private fun broadcast(ctx: Context, action: String, code: Int): PendingIntent {
            val i = Intent(ctx, ActionReceiver::class.java)
            i.action = action
            return PendingIntent.getBroadcast(ctx, code, i, FLAGS)
        }

        fun build(ctx: Context, mgr: AppWidgetManager, id: Int): RemoteViews {
            val v = Store.current(ctx)
            val rv = RemoteViews(ctx.packageName, R.layout.widget_verse)
            rv.setTextViewText(R.id.w_cat, Cats.name(v.cat).uppercase())
            rv.setTextViewText(R.id.w_text, "«" + v.text + "»")
            rv.setTextViewText(R.id.w_ref, v.ref)
            rv.setTextViewText(R.id.w_refl, v.refl)
            val h = mgr.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 250)
            rv.setViewVisibility(R.id.w_refl, if (h >= 200) View.VISIBLE else View.GONE)
            rv.setTextViewText(R.id.w_fav, if (Store.isFav(ctx, v.id)) "♥ Guardada" else "♡ Guardar")

            rv.setOnClickPendingIntent(R.id.w_next, broadcast(ctx, Act.NEXT, 1))
            rv.setOnClickPendingIntent(R.id.w_fav, broadcast(ctx, Act.FAV, 2))

            val share = Util.chooser(v)
            share.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            rv.setOnClickPendingIntent(R.id.w_share, PendingIntent.getActivity(ctx, 3, share, FLAGS))

            val open = Intent(ctx, MainActivity::class.java)
            rv.setOnClickPendingIntent(R.id.w_root, PendingIntent.getActivity(ctx, 0, open, FLAGS))
            return rv
        }
    }
}
