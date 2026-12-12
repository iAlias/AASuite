package com.viami.aamirror.mirror

import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.projection.MediaProjection
import android.os.Handler
import android.os.Looper
import android.util.Log

/**
 * Mirrors the phone screen onto a surface through a VirtualDisplay; the
 * system compositor letterboxes it. Android 14 forbids a second
 * createVirtualDisplay on the same projection, so the display is created
 * once and re-targeted with resize() + setSurface().
 */
class LocalScreenSource(private val projection: MediaProjection) : FrameSource {

    private val handler = Handler(Looper.getMainLooper())
    private var virtualDisplay: VirtualDisplay? = null

    override fun attach(target: SurfaceTarget) {
        Log.i(TAG, "mirror onto ${target.width}x${target.height}")
        val existing = virtualDisplay
        if (existing == null) {
            virtualDisplay = projection.createVirtualDisplay(
                "aa-mirror",
                target.width, target.height, target.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                target.surface, null, handler,
            )
        } else {
            existing.resize(target.width, target.height, target.densityDpi)
            existing.surface = target.surface
        }
    }

    override fun detach() {
        virtualDisplay?.surface = null
    }

    override fun release() {
        detach()
        virtualDisplay?.release()
        virtualDisplay = null
    }

    private companion object {
        const val TAG = "LocalScreenSource"
    }
}
