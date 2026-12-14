package com.viami.aamirror.setup

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import com.viami.aamirror.R
import com.viami.aamirror.browser.BrowserDisplay
import com.viami.aamirror.core.UrlResolver
import com.viami.aamirror.core.MirrorEvent
import com.viami.aamirror.core.MirrorGateway
import com.viami.aamirror.core.MirrorState
import com.viami.aamirror.core.ProjectionStatus
import com.viami.aamirror.input.BrightnessSaver
import com.viami.aamirror.input.MirrorAccessibilityService
import com.viami.aamirror.input.RotationLock
import com.viami.aamirror.mirror.MirrorService
import com.google.android.libraries.navigation.NavigationApi
import com.viami.aamirror.navigation.Navigation
import kotlinx.coroutines.launch

class SetupActivity : ComponentActivity() {

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    private val capture =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val data = result.data
            if (result.resultCode == Activity.RESULT_OK && data != null) {
                MirrorService.start(this, result.resultCode, data)
            } else {
                MirrorGateway.dispatch(MirrorEvent.PermissionDenied)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_setup)

        if (Build.VERSION.SDK_INT >= 33) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        findViewById<Button>(R.id.btn_capture).setOnClickListener { requestCapture() }
        findViewById<Button>(R.id.btn_accessibility).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        findViewById<Button>(R.id.btn_overlay).setOnClickListener {
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName"),
                )
            )
        }
        findViewById<Button>(R.id.btn_brightness).setOnClickListener {
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_WRITE_SETTINGS,
                    Uri.parse("package:$packageName"),
                )
            )
        }
        findViewById<Button>(R.id.btn_open_url).setOnClickListener { openUrlInCar() }
        findViewById<Button>(R.id.btn_bookmarks).setOnClickListener {
            startActivity(Intent(this, BookmarksActivity::class.java))
        }
        findViewById<Button>(R.id.btn_sign_in).setOnClickListener { signIn() }
        findViewById<Button>(R.id.btn_phone_apps).setOnClickListener {
            startActivity(Intent(this, PhoneAppsActivity::class.java))
        }
        findViewById<Button>(R.id.btn_dashboard).setOnClickListener {
            startActivity(Intent(this, DashboardSetupActivity::class.java))
        }
        findViewById<Button>(R.id.btn_nav_terms).setOnClickListener { askNavTerms() }
        findViewById<CheckBox>(R.id.check_media_card).apply {
            isChecked = MediaCard.isOn(context)
            setOnCheckedChangeListener { _, on -> MediaCard.set(context, on) }
        }
        findViewById<EditText>(R.id.edit_url).setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_GO) {
                openUrlInCar(); true
            } else {
                false
            }
        }

        lifecycleScope.launch {
            MirrorGateway.state.collect { render(it) }
        }

        handle(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(intent: Intent) {
        if (intent.getBooleanExtra(EXTRA_REQUEST_CAPTURE, false)) requestCapture()
        // Google's window shows only once the screen is up: onResume opens it.
        if (intent.getBooleanExtra(EXTRA_NAV_TERMS, false)) termsAsked = true
    }

    private var termsAsked = false

    private fun askNavTerms() {
        if (!Navigation.available(this) || NavigationApi.areTermsAccepted(application)) return
        NavigationApi.showTermsAndConditionsDialog(
            this, getString(R.string.app_name), getString(R.string.nav_terms_title),
        ) { showNavTerms() }
    }

    override fun onResume() {
        super.onResume()
        render(MirrorGateway.state.value)
        showNavTerms()
        if (termsAsked) {
            termsAsked = false
            window.decorView.post { askNavTerms() }
        }
    }

    /** Google's map in the car needs its terms accepted here, once. */
    private fun showNavTerms() {
        findViewById<Button>(R.id.btn_nav_terms).visibility =
            if (Navigation.available(this) && !NavigationApi.areTermsAccepted(application)) View.VISIBLE
            else View.GONE
    }

    private fun openUrlInCar() {
        val query = findViewById<EditText>(R.id.edit_url).text.toString()
        if (query.isBlank()) return
        if (BrowserDisplay.isOpen) {
            BrowserDisplay.loadUrl(UrlResolver.resolve(query))
            Toast.makeText(this, R.string.opened_in_car, Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, R.string.car_not_connected, Toast.LENGTH_LONG).show()
        }
    }

    private fun signIn() {
        val query = findViewById<EditText>(R.id.edit_url).text.toString()
        if (query.isBlank()) {
            Toast.makeText(this, R.string.sign_in_needs_url, Toast.LENGTH_LONG).show()
            return
        }
        startActivity(
            Intent(this, SignInActivity::class.java)
                .putExtra(SignInActivity.EXTRA_URL, UrlResolver.resolve(query))
        )
    }

    private fun requestCapture() {
        if (MirrorGateway.state.value.projection == ProjectionStatus.ACTIVE) return
        val manager =
            getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        capture.launch(manager.createScreenCaptureIntent())
    }

    private fun render(state: MirrorState) {
        findViewById<TextView>(R.id.txt_status).text = when {
            state.isMirroring -> getString(R.string.status_mirroring)
            state.projection == ProjectionStatus.ACTIVE -> getString(R.string.status_ready)
            state.projection == ProjectionStatus.REQUESTED -> getString(R.string.status_waiting)
            state.lastError != null -> state.lastError
            else -> getString(R.string.status_idle)
        }
        findViewById<TextView>(R.id.txt_accessibility).text =
            if (MirrorAccessibilityService.instance != null) {
                getString(R.string.accessibility_on)
            } else {
                getString(R.string.accessibility_off)
            }
        findViewById<TextView>(R.id.txt_overlay).text =
            if (RotationLock.canLock(this)) {
                getString(R.string.overlay_on)
            } else {
                getString(R.string.overlay_off)
            }
        findViewById<TextView>(R.id.txt_brightness).text =
            if (BrightnessSaver.canDim(this)) {
                getString(R.string.brightness_on)
            } else {
                getString(R.string.brightness_off)
            }
    }

    companion object {
        const val EXTRA_REQUEST_CAPTURE = "request_capture"
        const val EXTRA_NAV_TERMS = "nav_terms"
    }
}
