package com.sandboxmod.via

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private val viaPackages = listOf("mark.via.gp", "mark.via")
    private val count = 5
    private lateinit var prefs: SharedPreferences

    @Suppress("DEPRECATION", "WorldReadableFiles")
    private fun openPrefs(): SharedPreferences = try {
        getSharedPreferences(Hook.PREFS, Context.MODE_WORLD_READABLE)
    } catch (e: SecurityException) {
        getSharedPreferences(Hook.PREFS, Context.MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = openPrefs()
        val pad = (16 * resources.displayMetrics.density).toInt()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }

        root.addView(TextView(this).apply {
            text = "Pick a sandbox for Via. Each one keeps its own logins, cookies and site data."
            textSize = 16f
        })

        val group = RadioGroup(this)
        val current = prefs.getInt(Hook.KEY_SANDBOX, 1)
        for (i in 1..count) {
            group.addView(RadioButton(this).apply {
                id = i
                text = "Sandbox $i"
                isChecked = i == current
            })
        }
        root.addView(group)

        val status = TextView(this).apply { textSize = 14f }

        fun selected() = group.checkedRadioButtonId.coerceIn(1, count)

        root.addView(button("Apply and restart Via") {
            prefs.edit().putInt(Hook.KEY_SANDBOX, selected()).commit()
            root(viaPackages.joinToString("; ") { "am force-stop $it" })
            status.text = "Sandbox ${selected()} selected. Open Via to use it."
        })

        root.addView(button("Wipe selected sandbox (fresh start)") {
            val n = selected()
            val cmds = viaPackages.joinToString("; ") { pkg ->
                "am force-stop $pkg; rm -rf /data/data/$pkg/app_webview_sb_$n"
            }
            val ok = root(cmds)
            status.text = if (ok) "Sandbox $n wiped." else "Wipe needs root access."
        })

        root.addView(status)
        setContentView(root, ViewGroup.LayoutParams(-1, -1))
    }

    private fun button(label: String, onClick: () -> Unit) = Button(this).apply {
        text = label
        setOnClickListener { onClick() }
    }

    private fun root(cmd: String): Boolean = try {
        val p = Runtime.getRuntime().exec(arrayOf("su", "-c", cmd))
        p.waitFor() == 0
    } catch (e: Exception) {
        Toast.makeText(this, "Root not available: close Via manually", Toast.LENGTH_LONG).show()
        false
    }
}
