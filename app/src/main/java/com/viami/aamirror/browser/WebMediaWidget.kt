package com.viami.aamirror.browser

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.viami.aamirror.R

/**
 * The same controls as a widget, for the Android Auto versions that show
 * widgets next to the map (and for the phone's home screen).
 */
class WebMediaWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) =
        refresh(context)

    override fun onReceive(context: Context, intent: Intent) {
        WebMedia.session(context)
        when (intent.action) {
            PLAY_PAUSE -> WebMedia.playPause()
            FORWARD -> WebMedia.forward()
            BACK -> WebMedia.back()
            else -> super.onReceive(context, intent)
        }
    }

    companion object {
        private const val PLAY_PAUSE = "com.viami.aamirror.PLAY_PAUSE"
        private const val FORWARD = "com.viami.aamirror.FORWARD"
        private const val BACK = "com.viami.aamirror.BACK"

        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val component = ComponentName(context, WebMediaWidget::class.java)
            if (manager.getAppWidgetIds(component).isEmpty()) return
            val views = RemoteViews(context.packageName, R.layout.widget_media).apply {
                setTextViewText(
                    R.id.widget_title, WebMedia.title ?: context.getString(R.string.media_idle)
                )
                setImageViewResource(
                    R.id.widget_play, if (WebMedia.playing) R.drawable.ic_pause else R.drawable.ic_play
                )
                setOnClickPendingIntent(R.id.widget_play, press(context, PLAY_PAUSE))
                setOnClickPendingIntent(R.id.widget_forward, press(context, FORWARD))
                setOnClickPendingIntent(R.id.widget_back, press(context, BACK))
            }
            manager.updateAppWidget(component, views)
        }

        private fun press(context: Context, action: String): PendingIntent =
            PendingIntent.getBroadcast(
                context, 0,
                Intent(context, WebMediaWidget::class.java).setAction(action),
                PendingIntent.FLAG_IMMUTABLE,
            )
    }
}
