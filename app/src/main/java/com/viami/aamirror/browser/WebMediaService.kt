package com.viami.aamirror.browser

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaDescription
import android.media.browse.MediaBrowser.MediaItem
import android.os.Build
import android.os.Bundle
import android.service.media.MediaBrowserService
import android.util.Log
import com.viami.aamirror.R
import com.viami.aamirror.vehicle.DashboardCard

/**
 * Makes AA Suite a media app for Android Auto, which is what puts it in the
 * panel next to the map. Running in the foreground is what lets the sound go
 * on, and start again after a pause, while another app is on the car screen.
 */
class WebMediaService : MediaBrowserService() {

    override fun onCreate() {
        super.onCreate()
        sessionToken = WebMedia.session(this).sessionToken
        instance = this
    }

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    /** Except for the phone's "resume" card: with the car gone there is nothing to resume. */
    override fun onGetRoot(clientPackage: String, clientUid: Int, hints: Bundle?): BrowserRoot? =
        if (hints?.getBoolean(BrowserRoot.EXTRA_RECENT) == true) null else BrowserRoot(ROOT, null)

    override fun onLoadChildren(parentId: String, result: Result<MutableList<MediaItem>>) {
        val youtube = MediaDescription.Builder()
            .setMediaId("youtube")
            .setTitle(getString(R.string.menu_youtube))
            .setSubtitle(getString(R.string.media_idle))
            .build()
        val dashboard = MediaDescription.Builder()
            .setMediaId(DashboardCard.ID)
            .setTitle(getString(R.string.menu_dashboard))
            .setSubtitle(getString(R.string.card_subtitle))
            .build()
        result.sendResult(
            mutableListOf(
                MediaItem(youtube, MediaItem.FLAG_PLAYABLE),
                MediaItem(dashboard, MediaItem.FLAG_PLAYABLE),
            )
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(
                CHANNEL,
                getString(R.string.notification_channel_media),
                NotificationManager.IMPORTANCE_LOW,
            )
        )
        val notification = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_cast)
            .setContentTitle(WebMedia.title)
            .setStyle(
                Notification.MediaStyle().setMediaSession(WebMedia.session(this).sessionToken)
            )
            .build()
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(
                NOTIFICATION, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION, notification)
        }
        return START_NOT_STICKY
    }

    companion object {
        private const val TAG = "WebMediaService"
        private const val ROOT = "root"
        private const val CHANNEL = "playback"
        private const val NOTIFICATION = 3
        private var instance: WebMediaService? = null

        /** Something started playing. */
        fun hold(context: Context) {
            try {
                context.startForegroundService(Intent(context, WebMediaService::class.java))
            } catch (e: IllegalStateException) {
                // Not allowed from the background: it plays on regardless for
                // as long as Android Auto itself keeps the app alive.
                Log.w(TAG, "playing without a foreground service", e)
            }
        }

        /** The page is gone, or the card paused. */
        fun rest() {
            instance?.run {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }
}
