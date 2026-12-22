package com.viami.aamirror.setup

import android.annotation.SuppressLint
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.text.method.DigitsKeyListener
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.viami.aamirror.R
import com.viami.aamirror.browser.StylePicker
import com.viami.aamirror.core.TankMeter
import com.viami.aamirror.vehicle.CarDatum
import com.viami.aamirror.vehicle.TripStore
import com.viami.aamirror.vehicle.VehicleConfig
import com.viami.aamirror.vehicle.VehicleMonitor

/** Phone-side setup of the dashboard: fuel price, usual consumption, tank size, style. */
class DashboardSetupActivity : ComponentActivity() {

    /** Asked for here too, so that the car finds them already granted. */
    private val permissions =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = getString(R.string.dashboard_setup_title)
        val config = VehicleConfig.load(this)

        val pad = (24 * resources.displayMetrics.density).toInt()
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }
        fun label(text: String) = form.addView(
            TextView(this).apply {
                this.text = text
                setPadding(0, pad / 2, 0, 0)
            }
        )
        fun number(text: Int, value: Float?): EditText {
            label(getString(text))
            return EditText(this).apply {
                // By itself a number field takes either the comma or the point,
                // depending on the phone's language, and drops the other.
                keyListener = DigitsKeyListener.getInstance("0123456789,.")
                setRawInputType(InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
                val plain = value?.toBigDecimal()?.stripTrailingZeros()?.toPlainString().orEmpty()
                setText(plain.replace('.', ','))
                form.addView(this)
            }
        }

        label(getString(R.string.dashboard_setup_intro))
        val price = number(R.string.fuel_price, config.euroPerLitre)
        val average = number(R.string.usual_average, config.kmPerLitre)
        average.setHint(R.string.usual_average_hint)
        val tank = number(R.string.tank_litres, config.tankLitres)
        val weather = CheckBox(this).apply {
            setText(R.string.dashboard_weather)
            isChecked = config.weather
        }
        form.addView(weather)
        form.addView(
            Button(this).apply {
                setText(R.string.save)
                setOnClickListener {
                    val euro = price.within(VehicleConfig.PRICES)
                    val litres = tank.within(VehicleConfig.TANKS)
                    val unknown = average.text.isBlank()
                    val usual = if (unknown) null else average.within(TankMeter.PLAUSIBLE)
                    if (euro == null || litres == null || (usual == null && !unknown)) {
                        return@setOnClickListener
                    }
                    // Loaded again: the style may have been chosen meanwhile.
                    val saved = VehicleConfig.load(this@DashboardSetupActivity)
                    save(
                        saved.copy(
                            euroPerLitre = euro, kmPerLitre = usual, tankLitres = litres,
                            weather = weather.isChecked,
                        )
                    )
                }
            }
        )

        val store = TripStore(this)
        store.tank().kmPerLitre(config.tankLitres)?.let {
            label(getString(R.string.measured_average, it.shown(1)))
        }
        val trip = store.trip()
        trip.kmPerLitre?.let {
            val euro = trip.litres * config.euroPerLitre
            label(getString(R.string.last_trip, trip.km.shown(1), euro.shown(2), it.shown(1)))
        }
        val shared = CarDatum.entries.filter { it.name in store.shared }
        if (shared.isNotEmpty()) {
            fun words(data: List<CarDatum>) =
                data.joinToString { getString(it.label).lowercase() }.ifEmpty { "–" }
            label(
                getString(R.string.car_shares, words(shared), words(CarDatum.entries - shared.toSet()))
            )
        }
        label(getString(R.string.dashboard_styles))
        form.addView(gallery(config))
        setContentView(
            ScrollView(this).apply {
                fitsSystemWindows = true
                addView(form)
            }
        )
        if (savedInstanceState == null) permissions.launch(VehicleMonitor.permissions.toTypedArray())
    }

    /** The same page as in the car, where a tap chooses the dashboard. */
    @SuppressLint("SetJavaScriptEnabled")
    private fun gallery(config: VehicleConfig) = WebView(this).apply {
        settings.javaScriptEnabled = true
        // Without one Android keeps the page from showing its own pictures.
        webViewClient = WebViewClient()
        val density = resources.displayMetrics.density
        addJavascriptInterface(
            StylePicker(applicationContext, onHeight = { pixels ->
                // As tall as the list: the form around it is what scrolls.
                layoutParams = layoutParams.apply { height = (pixels * density).toInt() }
            }),
            "car",
        )
        loadUrl("file:///android_asset/dashboard/index.html#scegli=${Uri.encode(config.style)}${if (config.interior) "&auto" else ""}")
        val metrics = resources.displayMetrics
        // Until the page tells its own.
        val height = minOf(metrics.widthPixels, metrics.heightPixels) * 1.1f
        layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, height.toInt())
    }

    private fun save(config: VehicleConfig) {
        config.save(this)
        VehicleMonitor.config = config
        Toast.makeText(this, R.string.dashboard_saved, Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun Float.shown(digits: Int) = "%.${digits}f".format(this)

    /** What was typed, if a car can have it; otherwise the field says what it expects. */
    private fun EditText.within(range: ClosedFloatingPointRange<Float>): Float? {
        text.toString().replace(',', '.').toFloatOrNull()?.let { if (it in range) return it }
        error = getString(R.string.out_of_range, range.start.shown(1), range.endInclusive.shown(1))
        requestFocus() // which shows the message
        return null
    }
}
