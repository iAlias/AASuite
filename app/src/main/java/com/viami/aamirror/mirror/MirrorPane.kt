package com.viami.aamirror.mirror

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.util.TypedValue
import android.view.Display
import android.view.Gravity
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import com.viami.aamirror.R
import com.viami.aamirror.car.Pane
import com.viami.aamirror.car.Stage
import com.viami.aamirror.core.AspectFit
import com.viami.aamirror.core.MirrorGateway
import com.viami.aamirror.core.MirrorSettings
import com.viami.aamirror.core.MirrorState
import com.viami.aamirror.core.ProjectionStatus
import com.viami.aamirror.core.TouchMapper
import com.viami.aamirror.input.MirrorAccessibilityService
import com.viami.aamirror.setup.StartRequests
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * The phone screen as a [Pane] of the car screen. With [launchPackage] it
 * also opens that app on the phone, so one tap on the menu leads straight to it.
 */
class MirrorPane(var launchPackage: String? = null) :
    Pane, SurfaceHolder.Callback, DisplayManager.DisplayListener {

    private lateinit var app: Context
    private var scope: CoroutineScope? = null
    private var picture: SurfaceView? = null
    private var message: TextView? = null
    private var width = 0
    private var height = 0

    override fun aspect(context: Context): Float {
        val (phoneWidth, phoneHeight) = PhoneDisplay.currentSize(context)
        return phoneWidth.toFloat() / phoneHeight
    }

    override fun open(context: Context): View {
        app = context.applicationContext
        val picture = SurfaceView(context).also { it.holder.addCallback(this) }
        val message = TextView(context).apply {
            setBackgroundColor(Color.BLACK)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        this.picture = picture
        this.message = message
        displays().registerDisplayListener(this, Handler(Looper.getMainLooper()))
        scope = MainScope().also { scope ->
            scope.launch { MirrorGateway.state.collect(::tell) }
            launchPackage?.let { name ->
                scope.launch {
                    // Any earlier and the app would cover the capture request.
                    MirrorGateway.state.first { it.projection == ProjectionStatus.ACTIVE }
                    launchPhoneApp(name)
                }
            }
        }
        return FrameLayout(context).apply {
            addView(picture)
            addView(message)
        }
    }

    /** Asks for the capture on the phone, unless it was already given or asked for. */
    fun ensureProjection(context: Context) {
        if (MirrorGateway.state.value.projection != ProjectionStatus.NONE) return
        StartRequests.requestCapturePermission(context)
        Stage.toast(R.string.car_confirm_on_phone)
    }

    /**
     * The system letterboxes the phone into whatever surface it gets. To fill
     * the pane instead the surface grows until it covers it, in the phone's
     * own proportions, and the pane cuts off what sticks out.
     */
    override fun resize(width: Int, height: Int, whole: Boolean) {
        this.width = width
        this.height = height
        message?.setTextSize(TypedValue.COMPLEX_UNIT_PX, width / 26f)
        val (phoneWidth, phoneHeight) = PhoneDisplay.currentSize(app)
        val scale = maxOf(width.toFloat() / phoneWidth, height.toFloat() / phoneHeight)
        picture?.layoutParams = if (MirrorSettings.fillScreen) {
            FrameLayout.LayoutParams(
                (phoneWidth * scale).toInt(), (phoneHeight * scale).toInt(), Gravity.CENTER
            )
        } else {
            FrameLayout.LayoutParams(width, height)
        }
    }

    override fun close() {
        displays().unregisterDisplayListener(this)
        scope?.cancel()
        scope = null
        picture?.holder?.let { MirrorGateway.detachSurface(it.surface) }
        picture = null
        message = null
    }

    override fun surfaceCreated(holder: SurfaceHolder) = Unit

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        val densityDpi = picture?.resources?.displayMetrics?.densityDpi ?: return
        MirrorGateway.attachSurface(SurfaceTarget(holder.surface, width, height, densityDpi))
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) =
        MirrorGateway.detachSurface(holder.surface)

    override fun onDisplayAdded(displayId: Int) = Unit

    override fun onDisplayRemoved(displayId: Int) = Unit

    /** The phone turned: it may want another place, and covers it in another way. */
    override fun onDisplayChanged(displayId: Int) {
        if (displayId == Display.DEFAULT_DISPLAY) Stage.refresh()
    }

    private fun tell(state: MirrorState) {
        val message = message ?: return
        message.visibility = if (state.isMirroring) View.GONE else View.VISIBLE
        message.setText(
            when {
                state.lastError != null -> R.string.car_status_error
                state.projection == ProjectionStatus.REQUESTED -> R.string.car_status_confirm
                else -> R.string.car_status_idle
            }
        )
    }

    override fun tap(x: Float, y: Float) {
        if (!MirrorGateway.state.value.isMirroring) return
        val (phoneWidth, phoneHeight) = PhoneDisplay.currentSize(app)
        val point = if (MirrorSettings.fillScreen) {
            TouchMapper.mapTapFill(x, y, width, height, phoneWidth, phoneHeight)
        } else {
            val content = AspectFit.fit(phoneWidth, phoneHeight, width, height)
            TouchMapper.mapTap(x, y, content, phoneWidth, phoneHeight)
        }
        Log.i(TAG, "tap car=($x, $y) phone=${phoneWidth}x$phoneHeight -> $point")
        if (point == null) return
        press { MirrorAccessibilityService.tap(point.x, point.y) }
    }

    override fun scroll(distanceX: Float, distanceY: Float) {
        if (!MirrorGateway.state.value.isMirroring) return
        val (phoneWidth, phoneHeight) = PhoneDisplay.currentSize(app)
        // Scale car-surface distances up to phone pixels, then swipe as a
        // finger would move: end = start - distance, anchored at screen center.
        val scaleX: Float
        val scaleY: Float
        if (MirrorSettings.fillScreen) {
            val crop = AspectFit.sourceCrop(phoneWidth, phoneHeight, width, height)
            scaleX = crop.width.toFloat() / width
            scaleY = crop.height.toFloat() / height
        } else {
            val content = AspectFit.fit(phoneWidth, phoneHeight, width, height)
            scaleX = phoneWidth.toFloat() / content.width
            scaleY = phoneHeight.toFloat() / content.height
        }
        val startX = phoneWidth / 2f
        val startY = phoneHeight / 2f
        val endX = (startX - distanceX * scaleX).coerceIn(1f, phoneWidth - 1f)
        val endY = (startY - distanceY * scaleY).coerceIn(1f, phoneHeight - 1f)
        press { MirrorAccessibilityService.swipe(startX, startY, endX, endY, durationMs = 100) }
    }

    private fun launchPhoneApp(packageName: String) {
        val intent: Intent? = app.packageManager.getLaunchIntentForPackage(packageName)
        when {
            intent == null -> Stage.toast(R.string.car_app_missing)
            MirrorAccessibilityService.launch(intent) -> Unit
            // Advanced Protection (Android 17) revokes accessibility from apps that
            // are not accessibility tools; "display over other apps" also lets a
            // background app open activities, so the app still opens, view only.
            Settings.canDrawOverlays(app) -> app.startActivity(intent)
            else -> Stage.toast(R.string.car_overlay_missing)
        }
    }

    private fun displays() = app.getSystemService(DisplayManager::class.java)

    companion object {
        private const val TAG = "MirrorPane"

        /** Sends something to the phone, or says why it did not get there. */
        fun press(send: () -> Boolean) {
            if (!send()) Stage.toast(R.string.car_accessibility_missing)
        }
    }
}
