package com.luncher.launcher.settings

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.BaseAdapter
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast

/**
 * Nyawit TV auto-start after boot: the apps a TV can open, plus Never. Choosing one stores
 * its package in the `autostart` preferences the BootReceiver and the home screen read;
 * Never clears it. The current choice is marked in the list and named above it.
 */
class AutoStartActivity : Activity() {

    private data class Choice(val label: String, val packageName: String?)

    private lateinit var status: TextView
    private lateinit var list: ListView
    private var choices: List<Choice> = emptyList()
    private val main = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val pad = dp(40)
            setPadding(pad, dp(32), pad, dp(32))
        }
        val title = TextView(this).apply {
            text = getString(R.string.settings_auto_start)
            textSize = 30f
        }
        status = TextView(this).apply {
            text = getString(R.string.autostart_loading)
            textSize = 18f
        }
        list = ListView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
            divider = null
            onItemClickListener = AdapterView.OnItemClickListener { _, _, position, _ ->
                choices.getOrNull(position)?.let { choose(it) }
            }
        }
        root.addView(title)
        root.addView(status)
        root.addView(list)
        setContentView(root)
        loadChoices()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun preferences() = getSharedPreferences(FILE, MODE_PRIVATE)

    private fun currentLabel(): String {
        val pkg = preferences().getString(KEY_PACKAGE, null) ?: return getString(R.string.autostart_none)
        return choices.firstOrNull { it.packageName == pkg }?.label ?: pkg
    }

    private fun loadChoices() {
        Thread {
            val apps = queryApps()
            main.post {
                choices = listOf(Choice(getString(R.string.autostart_never), null)) + apps
                list.adapter = ChoiceAdapter()
                status.text = getString(R.string.autostart_current, currentLabel())
                val stored = preferences().getString(KEY_PACKAGE, null)
                val currentIndex = choices.indexOfFirst { it.packageName == stored }
                list.setSelection(if (currentIndex > 0) currentIndex else 0)
                list.post { list.requestFocus() }
            }
        }.start()
    }

    @Suppress("DEPRECATION")
    private fun queryApps(): List<Choice> {
        val pm = packageManager
        val byPackage = linkedMapOf<String, String>()
        for (category in listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)) {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(category)
            for (resolved in pm.queryIntentActivities(intent, 0)) {
                val pkg = resolved.activityInfo.packageName
                if (pkg == packageName || pkg in byPackage) continue
                byPackage[pkg] = resolved.loadLabel(pm).toString()
            }
        }
        return byPackage.entries
            .sortedBy { it.value.lowercase() }
            .map { Choice(it.value, it.key) }
    }

    private fun choose(choice: Choice) {
        val editor = preferences().edit()
        if (choice.packageName == null) {
            editor.remove(KEY_PACKAGE)
        } else {
            editor.putString(KEY_PACKAGE, choice.packageName)
        }
        editor.apply()
        Toast.makeText(this, getString(R.string.autostart_set, choice.label), Toast.LENGTH_SHORT).show()
        finish()
    }

    private inner class ChoiceAdapter : BaseAdapter() {
        override fun getCount(): Int = choices.size

        override fun getItem(position: Int): Choice = choices[position]

        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = layoutInflater.inflate(android.R.layout.simple_list_item_2, parent, false)
            val choice = choices[position]
            val stored = preferences().getString(KEY_PACKAGE, null)
            view.findViewById<TextView>(android.R.id.text1).apply {
                text = if (choice.packageName == stored) "${choice.label} • current" else choice.label
                textSize = 22f
            }
            view.findViewById<TextView>(android.R.id.text2).apply {
                text = choice.packageName ?: ""
                textSize = 14f
            }
            return view
        }
    }

    private companion object {
        const val FILE = "autostart"
        const val KEY_PACKAGE = "package"
    }
}
