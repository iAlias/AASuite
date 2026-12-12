package com.viami.aamirror.car

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.util.Log
import androidx.car.app.CarAppService
import androidx.car.app.Session
import androidx.car.app.validation.HostValidator
import com.viami.aamirror.R

/**
 * ALLOW_ALL_HOSTS_VALIDATOR is acceptable for a personal sideloaded app;
 * a Play-Store app would pin the official host signatures.
 */
class MirrorCarAppService : CarAppService() {

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    override fun onDestroy() {
        instance = null
        holdsLocation = false
        super.onDestroy()
    }

    override fun createHostValidator(): HostValidator =
        HostValidator.ALLOW_ALL_HOSTS_VALIDATOR

    override fun onCreateSession(): Session = MirrorSession()

    private fun notification(): Notification {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(
                CHANNEL,
                getString(R.string.notification_channel_trip),
                NotificationManager.IMPORTANCE_LOW,
            )
        )
        return Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_speed)
            .setContentTitle(getString(R.string.trip_notification))
            .build()
    }

    companion object {
        private const val TAG = "MirrorCarAppService"
        private const val CHANNEL = "trip"
        private const val NOTIFICATION = 4
        private var instance: MirrorCarAppService? = null
        private var refused = false

        /** Whether Android lets this app follow the position from the car. */
        var holdsLocation = false
            private set

        /**
         * An app on the car's screen counts as being in the background, where
         * Android hands out no positions. A foreground service does get them,
         * but may only start while the app shows on the phone or Android Auto
         * vouches for it: worth trying again until it works.
         */
        fun holdLocation() {
            val service = instance ?: return
            if (holdsLocation) return
            try {
                if (Build.VERSION.SDK_INT >= 29) {
                    service.startForeground(
                        NOTIFICATION,
                        service.notification(),
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION,
                    )
                } else {
                    service.startForeground(NOTIFICATION, service.notification())
                }
                holdsLocation = true
            } catch (e: RuntimeException) {
                if (!refused) Log.w(TAG, "no foreground service for the location yet", e)
                refused = true
            }
        }

        fun releaseLocation() {
            instance?.stopForeground(STOP_FOREGROUND_REMOVE)
            holdsLocation = false
        }
    }
}
