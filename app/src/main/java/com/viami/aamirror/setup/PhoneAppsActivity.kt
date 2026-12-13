package com.viami.aamirror.setup

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.CheckedTextView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import androidx.activity.ComponentActivity
import com.viami.aamirror.R

/** Phone-side choice of the apps the car menu opens with one tap. */
class PhoneAppsActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = getString(R.string.phone_apps_title)
        val density = resources.displayMetrics.density
        val apps = PhoneApps.installed(this)
        val names = apps.map { it.loadLabel(packageManager).toString() }
        val chosen = PhoneApps.packages(this)
        val row = android.R.layout.simple_list_item_multiple_choice

        val list = ListView(this).apply {
            choiceMode = ListView.CHOICE_MODE_MULTIPLE
            adapter = object : ArrayAdapter<String>(context, row, names) {
                override fun getView(position: Int, convertView: View?, parent: ViewGroup): View =
                    super.getView(position, convertView, parent).also { view ->
                        val icon = apps[position].loadIcon(packageManager)
                        val side = (36 * density).toInt()
                        icon.setBounds(0, 0, side, side)
                        (view as CheckedTextView).setCompoundDrawablesRelative(icon, null, null, null)
                        view.compoundDrawablePadding = side / 2
                    }
            }
            apps.forEachIndexed { i, app ->
                setItemChecked(i, app.activityInfo.packageName in chosen)
            }
            setOnItemClickListener { _, _, _, _ ->
                val ticked = apps.filterIndexed { i, _ -> isItemChecked(i) }
                PhoneApps.save(context, ticked.map { it.activityInfo.packageName }.toSet())
            }
        }
        setContentView(
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                fitsSystemWindows = true
                addView(
                    TextView(context).apply {
                        val pad = (16 * density).toInt()
                        setPadding(pad, pad, pad, pad)
                        setText(R.string.phone_apps_intro)
                    }
                )
                addView(list)
            }
        )
    }
}
