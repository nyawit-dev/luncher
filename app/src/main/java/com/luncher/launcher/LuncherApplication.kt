package com.luncher.launcher

import android.app.Application
import com.luncher.domain.appearance.Background
import com.luncher.domain.pictures.PictureId
import com.luncher.launcher.home.HomeGraph
import com.luncher.launcher.pictures.OLD_SEED_WALLPAPER_ID
import com.luncher.launcher.pictures.SEED_WALLPAPER_ID
import com.luncher.launcher.settings.SettingsGraph
import com.luncher.launcher.ui.Foreground

/** Holds the single [AppGraph] for the process, and gives each feature its part of it. */
class LuncherApplication : Application(), HomeGraph.Owner, SettingsGraph.Owner {

    private var current: AppGraph? = null

    override fun onCreate() {
        super.onCreate()
        Foreground.register(this)
        seedBundledWallpaperBackground()
    }

    /**
     * Nyawit TV, first run only: put the bundled Bahaya Sawit wallpaper behind the home
     * screen, dimmed so the tiles stay readable at TV distance. A user who later chooses no
     * wallpaper (the appearance preferences then hold other keys) is never seeded again.
     */
    private fun seedBundledWallpaperBackground() {
        val settings = graph.appearanceSettings
        val current = settings.read()
        val picture = current.background.picture
        when {
            picture?.value == OLD_SEED_WALLPAPER_ID -> {
                // Upgrade path: the previous bundled wallpaper is the background. Creating the
                // library swaps it for the current seed (a library holding the user's own
                // pictures is left alone); repoint only if the new seed actually landed.
                if (graph.pictures.read().any { it.id.value == SEED_WALLPAPER_ID }) {
                    settings.write(
                        current.copy(
                            background = current.background.copy(picture = PictureId(SEED_WALLPAPER_ID)),
                        ),
                    )
                }
            }
            picture == null && getSharedPreferences("appearance", MODE_PRIVATE).all.isEmpty() -> {
                graph.pictures // creates the library, with its bundled seed, before the index is read
                settings.write(
                    current.copy(
                        background = Background(picture = PictureId(SEED_WALLPAPER_ID), dim = 40),
                    ),
                )
            }
            else -> Unit
        }
    }

    /**
     * Created on first use. Instrumented tests set a graph with fakes before starting an activity,
     * and set a fresh `AppGraph(app)` afterwards; nothing else assigns it.
     */
    var graph: AppGraph
        get() = current ?: AppGraph(this).also { current = it }
        set(value) {
            current = value
        }

    override val homeGraph: HomeGraph get() = graph

    override val settingsGraph: SettingsGraph get() = graph
}
