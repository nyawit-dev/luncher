package com.luncher.launcher.settings

import android.app.Activity
import android.content.ComponentName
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
 * Nyawit TV top-bar search: every launchable app on the box (TV apps and the rest,
 * deduped by the platform query), in label order. OK on one opens it the way the home
 * tiles do: its leanback entry point when it has one, else its launcher intent.
 */
class SearchActivity : Activity() {

    private data class Entry(val label: String, val packageName: String, val activityName: String)

    private lateinit var list: ListView
    private var entries: List<Entry> = emptyList()
    private val main = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val pad = dp(40)
            setPadding(pad, dp(32), pad, dp(32))
        }
        val title = TextView(this).apply {
            text = getString(R.string.search_title)
            textSize = 30f
        }
        list = ListView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
            divider = null
            onItemClickListener = AdapterView.OnItemClickListener { _, _, position, _ ->
                entries.getOrNull(position)?.let { open(it) }
            }
        }
        root.addView(title)
        root.addView(list)
        setContentView(root)
        Thread {
            val found = graph.installedApps.tvApps()
                .filter { it.launchable.packageName != packageName }
                .sortedBy { it.label.lowercase() }
                .map { Entry(it.label, it.launchable.packageName, it.launchable.activityName) }
            main.post {
                entries = found
                list.adapter = EntryAdapter()
                list.setSelection(0)
                list.post { list.requestFocus() }
            }
        }.start()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    @Suppress("DEPRECATION")
    private fun open(entry: Entry) {
        val pm = packageManager
        val explicit = Intent().setComponent(ComponentName(entry.packageName, entry.activityName))
        val leanback = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
            .addCategory(Intent.CATEGORY_DEFAULT)
            .setPackage(entry.packageName)
        val attempted = listOfNotNull(explicit, leanback, pm.getLaunchIntentForPackage(entry.packageName))
        for (intent in attempted) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                startActivity(intent)
                finish()
                return
            } catch (e: Exception) {
                // Try the next way of opening this app.
            }
        }
        Toast.makeText(this, R.string.search_unavailable, Toast.LENGTH_SHORT).show()
    }

    private inner class EntryAdapter : BaseAdapter() {
        override fun getCount(): Int = entries.size

        override fun getItem(position: Int): Entry = entries[position]

        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = layoutInflater.inflate(android.R.layout.simple_list_item_2, parent, false)
            val entry = entries[position]
            view.findViewById<TextView>(android.R.id.text1).apply {
                text = entry.label
                textSize = 22f
            }
            view.findViewById<TextView>(android.R.id.text2).apply {
                text = entry.packageName
                textSize = 14f
            }
            return view
        }
    }
}
