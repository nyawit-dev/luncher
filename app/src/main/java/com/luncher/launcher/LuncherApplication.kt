package com.luncher.launcher

import android.app.Application
import com.luncher.domain.appearance.Appearance
import com.luncher.domain.appearance.AppearanceSettings
import com.luncher.domain.appearance.AppName
import com.luncher.domain.appearance.Background
import com.luncher.domain.appearance.Corners
import com.luncher.domain.appearance.HomeLayout
import com.luncher.domain.appearance.Side
import com.luncher.domain.appearance.TileStyle
import com.luncher.domain.appearance.VerticalAlignment
import com.luncher.domain.pictures.PictureId
import com.luncher.launcher.home.HomeGraph
import com.luncher.launcher.pictures.PREVIOUS_SEED_WALLPAPER_IDS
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
        var current = settings.read()
        val picture = current.background.picture
        when {
            picture != null && picture.value in PREVIOUS_SEED_WALLPAPER_IDS -> {
                // Upgrade path: a previous bundled wallpaper is the background. Creating the
                // library swaps it for the current seed (a library holding the user's own
                // pictures is left alone); repoint only if the new seed actually landed.
                if (graph.pictures.read().any { it.id.value == SEED_WALLPAPER_ID }) {
                    current = current.copy(
                        background = current.background.copy(picture = PictureId(SEED_WALLPAPER_ID)),
                    )
                    settings.write(current)
                }
            }
            picture == null && getSharedPreferences("appearance", MODE_PRIVATE).all.isEmpty() -> {
                graph.pictures // creates the library, with its bundled seed, before the index is read
                current = current.copy(
                    background = Background(picture = PictureId(SEED_WALLPAPER_ID), dim = 60),
                )
                settings.write(current)
            }
            else -> Unit
        }
        refreshAppearanceOnce(settings, current)
    }

    /**
     * Nyawit TV UI refresh (0.0.1 row pass), once: clock cluster on the right (clock itself
     * hidden up top, shown at the bottom right), console icons at a 3 by 2 shape in one
     * sliding row hugging the bottom over the clock (160dp at 20dp gaps), no name under
     * the tiles (the bottom-left detail block names the focused app), wallpaper dimmed
     * deeper. A marker in the appearance preferences keeps a later user choice from being
     * overwritten again.
     */
    private fun refreshAppearanceOnce(settings: AppearanceSettings, current: Appearance) {
        val preferences = getSharedPreferences("appearance", MODE_PRIVATE)
        if (preferences.getString("ui_refresh", null) == "v26") return
        settings.write(
            current.copy(
                tileStyle = TileStyle(corners = Corners.Radius(26)),
                tileGeometry = current.tileGeometry.copy(
                    tileWidthDp = 160,
                    gapDp = 20,
                    verticalAlignment = VerticalAlignment.BOTTOM,
                    appName = AppName.OFF,
                    layout = HomeLayout.CAROUSEL,
                ),
                topBar = current.topBar.copy(clockSide = Side.RIGHT, showTime = false, showDate = false),
                background = current.background.copy(dim = 60),
            ),
        )
        preferences.edit().putString("ui_refresh", "v26").apply()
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
