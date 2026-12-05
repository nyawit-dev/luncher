package com.luncher.launcher.settings

import android.app.Activity
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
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
import org.json.JSONArray
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Nyawit TV in-app updates, no ADB needed: lists this fork's published GitHub releases
 * (newest first) under the installed version; OK on one downloads its APK and hands it to
 * the system installer (PackageInstaller), which asks the user to confirm. An update only
 * lands across builds signed with the same key (the CI signing secret); a build signed
 * otherwise is refused by the installer and reported with its status.
 */
class UpdateActivity : Activity() {

    private data class Release(val tag: String, val date: String, val sizeKb: Long, val apkUrl: String)

    private lateinit var status: TextView
    private lateinit var list: ListView
    private var releases: List<Release> = emptyList()
    private val main = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val pad = dp(40)
            setPadding(pad, dp(32), pad, dp(32))
        }
        val title = TextView(this).apply {
            text = getString(R.string.settings_update)
            textSize = 30f
        }
        val current = TextView(this).apply {
            text = getString(R.string.update_current, "v" + installedVersion())
            textSize = 18f
        }
        status = TextView(this).apply {
            text = getString(R.string.update_loading)
            textSize = 18f
        }
        list = ListView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
            divider = null
            onItemClickListener = AdapterView.OnItemClickListener { _, _, position, _ ->
                releases.getOrNull(position)?.let { install(it) }
            }
        }
        root.addView(title)
        root.addView(current)
        root.addView(status)
        root.addView(list)
        setContentView(root)
        loadReleases()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun installedVersion(): String = try {
        packageManager.getPackageInfo(packageName, 0).versionName ?: "?"
    } catch (e: Exception) {
        "?"
    }

    private fun loadReleases() {
        Thread {
            val found = try {
                fetchReleases()
            } catch (e: Exception) {
                null
            }
            main.post {
                if (found == null) {
                    status.text = getString(R.string.update_failed)
                } else {
                    releases = found.sortedWith { a, b -> compareVersions(b.tag, a.tag) }
                    list.adapter = ReleaseAdapter()
                    val latest = releases.firstOrNull()
                    status.text = when {
                        latest == null -> getString(R.string.update_no_versions)
                        compareVersions(installedVersion(), latest.tag) >= 0 ->
                            getString(R.string.update_up_to_date, latest.tag)
                        else -> getString(R.string.update_available, latest.tag)
                    }
                    if (releases.isNotEmpty()) {
                        list.requestFocus()
                        list.setSelection(0)
                    }
                }
            }
        }.start()
    }

    private fun fetchReleases(): List<Release> {
        val connection = (URL(RELEASES_URL).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", USER_AGENT)
        }
        check(connection.responseCode == HttpURLConnection.HTTP_OK) { "HTTP ${connection.responseCode}" }
        val array = JSONArray(connection.inputStream.bufferedReader().use { it.readText() })
        val found = mutableListOf<Release>()
        for (i in 0 until array.length()) {
            val release = array.optJSONObject(i) ?: continue
            val assets = release.optJSONArray("assets") ?: continue
            var apkUrl: String? = null
            var sizeKb = 0L
            for (j in 0 until assets.length()) {
                val asset = assets.optJSONObject(j) ?: continue
                if (asset.optString("name").lowercase().endsWith(".apk")) {
                    apkUrl = asset.optString("browser_download_url")
                    sizeKb = asset.optLong("size", 0) / 1024
                    break
                }
            }
            if (apkUrl.isNullOrBlank()) continue
            found += Release(
                tag = release.optString("tag_name", "?"),
                date = release.optString("published_at", "").take(10),
                sizeKb = sizeKb,
                apkUrl = apkUrl,
            )
        }
        return found
    }

    private fun install(release: Release) {
        status.text = getString(R.string.update_downloading, release.tag)
        list.isEnabled = false
        Thread {
            val apk = try {
                download(release)
            } catch (e: Exception) {
                null
            }
            main.post {
                list.isEnabled = true
                if (apk == null) {
                    status.text = getString(R.string.update_download_failed)
                } else {
                    installApk(apk)
                }
            }
        }.start()
    }

    private fun download(release: Release): File {
        val file = File(cacheDir, "update.apk")
        if (file.exists()) file.delete()
        val connection = (URL(release.apkUrl).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("User-Agent", USER_AGENT)
        }
        check(connection.responseCode == HttpURLConnection.HTTP_OK) { "HTTP ${connection.responseCode}" }
        connection.inputStream.use { input ->
            FileOutputStream(file).use { output -> input.copyTo(output) }
        }
        return file
    }

    private fun installApk(apk: File) {
        try {
            val installer = packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
                .apply { setAppPackageName(packageName) }
            val sessionId = installer.createSession(params)
            installer.openSession(sessionId).use { session ->
                apk.inputStream().use { input ->
                    session.openWrite("nyawit-tv.apk", 0, apk.length()).use { output ->
                        input.copyTo(output)
                        session.fsync(output)
                    }
                }
                val callback = Intent(this, InstallLaunchActivity::class.java)
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
                val pending = PendingIntent.getActivity(this, 0, callback, flags)
                session.commit(pending.intentSender)
            }
        } catch (e: Exception) {
            status.text = getString(R.string.update_install_failed, -1)
        }
    }

    private fun isInstalled(tag: String): Boolean =
        compareVersions(installedVersion(), tag) == 0

    /** Newest first: numeric dotted versions above legacy ci-N tags, then by their numbers. */
    private fun compareVersions(a: String, b: String): Int {
        val ka = versionKey(a)
        val kb = versionKey(b)
        if (ka != null && kb != null) {
            val n = maxOf(ka.size, kb.size)
            for (i in 0 until n) {
                val d = ka.getOrElse(i) { 0 } - kb.getOrElse(i) { 0 }
                if (d != 0) return d
            }
            return 0
        }
        if (ka != null) return 1
        if (kb != null) return -1
        return legacyNumber(a) - legacyNumber(b)
    }

    private fun versionKey(version: String): List<Int>? {
        val parts = version.removePrefix("v").split(".")
        if (parts.isEmpty() || parts.any { it.toIntOrNull() == null }) return null
        return parts.map { it.toInt() }
    }

    private fun legacyNumber(version: String): Int =
        Regex("""(\d+)$""").find(version)?.groupValues?.get(1)?.toIntOrNull() ?: 0

    private inner class ReleaseAdapter : BaseAdapter() {
        override fun getCount(): Int = releases.size

        override fun getItem(position: Int): Release = releases[position]

        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = layoutInflater.inflate(android.R.layout.simple_list_item_2, parent, false)
            val release = releases[position]
            view.findViewById<TextView>(android.R.id.text1).apply {
                val marks = mutableListOf<String>()
                if (position == 0) marks += "latest"
                if (isInstalled(release.tag)) marks += "installed"
                text = if (marks.isEmpty()) release.tag else "${release.tag} • ${marks.joinToString(" • ")}"
                textSize = 22f
            }
            view.findViewById<TextView>(android.R.id.text2).apply {
                text = "${release.date} • ${release.sizeKb} KB"
                textSize = 16f
            }
            return view
        }
    }

    private companion object {
        const val RELEASES_URL = "https://api.github.com/repos/nyawit-dev/luncher/releases?per_page=30"
        const val USER_AGENT = "NyawitTV-Updater"
        const val TIMEOUT_MS = 15_000
    }
}
