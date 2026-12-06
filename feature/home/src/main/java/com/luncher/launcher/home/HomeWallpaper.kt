package com.luncher.launcher.home

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.ColorDrawable
import com.luncher.domain.appearance.Background
import com.luncher.domain.wallpaper.Wallpaper
import com.luncher.launcher.ui.TileFrost
import com.luncher.launcher.ui.color
import com.luncher.launcher.ui.screenSize
import com.luncher.launcher.ui.R as UiR
import kotlin.math.max

/**
 * The home screen's wallpaper: the process's [Wallpaper], at the screen's size, as [activity]'s
 * window background, followed from [start] to [stop]. The picture once it's ready, the home
 * screen's plain color without one, and while it's drawn (saved in the background editor; again,
 * as the screen changed size or Luncher was updated), when [HomeWorking]'s window says why.
 *
 * A start reads a wallpaper kept on the main thread (in [Wallpaper.show]), so the first frame has
 * it, as the tiles' images. A drawing goes on when the home screen stops, and shows when it's back.
 * [onPicture] is told whether a picture shows, the first time and whenever that changes;
 * [onFrost], the frosted copy of the picture shown, the Frosted tiles' backdrop, or none, whenever
 * it changes.
 */
internal class HomeWallpaper(
    private val activity: Activity,
    private val wallpaper: Wallpaper<Bitmap>,
    private val onPicture: (Boolean) -> Unit,
    private val onFrost: (TileFrost?) -> Unit,
) {

    private val plain = ColorDrawable(activity.color(UiR.color.background))

    /** The image the window shows, null for the plain color, once [applied]. */
    private var shown: Bitmap? = null
    private var applied = false

    private val follow: () -> Unit = { apply(wallpaper.state) }

    fun start() {
        wallpaper.addListener(follow)
        apply(wallpaper.state)
    }

    fun stop() {
        wallpaper.removeListener(follow)
    }

    /** Asks for [background]'s wallpaper, which shows as [Wallpaper] tells, between [start] and [stop]. */
    fun show(background: Background) {
        val screen = activity.screenSize()
        wallpaper.show(background, screen.width, screen.height)
    }

    private fun apply(state: Wallpaper.State<Bitmap>) {
        val ready = state as? Wallpaper.State.Ready
        setImage(ready?.image, ready?.frost)
    }

    private fun setImage(image: Bitmap?, frost: Bitmap?) {
        if (applied && image === shown) return
        val pictureChanged = !applied || (image == null) != (shown == null)
        applied = true
        shown = image
        activity.window.setBackgroundDrawable(if (image == null) plain else BitmapDrawable(activity.resources, image))
        if (pictureChanged) onPicture(image != null)
        // The frost covers what the wallpaper does: the window, which it fills at its size, the screen's.
        onFrost(if (image != null && frost != null) TileFrost(frost, image.width, image.height) else null)
    }

    /**
     * Nyawit TV console backdrop: [source] is a focused app's banner, softened into a
     * full-screen ambient behind the tiles, or null to bring the wallpaper back. The
     * wallpaper's frost is dropped while an app's art shows.
     */
    fun showFocusedArt(source: Bitmap?) {
        if (source == null) {
            apply(wallpaper.state)
        } else {
            setImage(ambient(source), null)
        }
    }

    /** [source] covered into the screen and softened, so it reads as atmosphere, not a picture. */
    private fun ambient(source: Bitmap): Bitmap {
        val screen = activity.screenSize()
        val smallWidth = 320
        val smallHeight = (smallWidth * source.height / source.width).coerceAtLeast(1)
        val small = Bitmap.createScaledBitmap(source, smallWidth, smallHeight, true)
        val soft = blur(small, 8)
        if (soft !== small) small.recycle()
        val scale = maxOf(screen.width.toFloat() / soft.width, screen.height.toFloat() / soft.height)
        val scaledWidth = (soft.width * scale).toInt().coerceAtLeast(1)
        val scaledHeight = (soft.height * scale).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(soft, scaledWidth, scaledHeight, true)
        if (scaled !== soft) soft.recycle()
        val screenBitmap = Bitmap.createBitmap(screen.width, screen.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(screenBitmap)
        canvas.drawBitmap(scaled, (screen.width - scaledWidth) / 2f, (screen.height - scaledHeight) / 2f, null)
        val dim = Paint().apply { color = 0x66000000 }
        canvas.drawRect(0f, 0f, screen.width.toFloat(), screen.height.toFloat(), dim)
        scaled.recycle()
        return screenBitmap
    }

    /** A box blur of [source], radius [radius] px, over a copy of its pixels. */
    private fun blur(source: Bitmap, radius: Int): Bitmap {
        val width = source.width
        val height = source.height
        if (width < 2 || height < 2 || radius < 1) return source
        val pixels = IntArray(width * height)
        val tmp = IntArray(width * height)
        source.getPixels(pixels, 0, width, 0, 0, width, height)
        val span = 2 * radius + 1
        for (y in 0 until height) {
            val row = y * width
            var a = 0
            var r = 0
            var g = 0
            var b = 0
            for (x in -radius..radius) {
                val c = pixels[row + x.coerceIn(0, width - 1)]
                a += c ushr 24
                r += (c shr 16) and 0xFF
                g += (c shr 8) and 0xFF
                b += c and 0xFF
            }
            for (x in 0 until width) {
                tmp[row + x] = ((a / span) shl 24) or ((r / span) shl 16) or ((g / span) shl 8) or (b / span)
                val out = pixels[row + (x - radius).coerceIn(0, width - 1)]
                val inn = pixels[row + (x + radius + 1).coerceIn(0, width - 1)]
                a += (inn ushr 24) - (out ushr 24)
                r += ((inn shr 16) and 0xFF) - ((out shr 16) and 0xFF)
                g += ((inn shr 8) and 0xFF) - ((out shr 8) and 0xFF)
                b += (inn and 0xFF) - (out and 0xFF)
            }
        }
        for (x in 0 until width) {
            var a = 0
            var r = 0
            var g = 0
            var b = 0
            for (y in -radius..radius) {
                val c = tmp[y.coerceIn(0, height - 1) * width + x]
                a += c ushr 24
                r += (c shr 16) and 0xFF
                g += (c shr 8) and 0xFF
                b += c and 0xFF
            }
            for (y in 0 until height) {
                pixels[y * width + x] =
                    ((a / span) shl 24) or ((r / span) shl 16) or ((g / span) shl 8) or (b / span)
                val out = tmp[(y - radius).coerceIn(0, height - 1) * width + x]
                val inn = tmp[(y + radius + 1).coerceIn(0, height - 1) * width + x]
                a += (inn ushr 24) - (out ushr 24)
                r += ((inn shr 16) and 0xFF) - ((out shr 16) and 0xFF)
                g += ((inn shr 8) and 0xFF) - ((out shr 8) and 0xFF)
                b += (inn and 0xFF) - (out and 0xFF)
            }
        }
        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    }
}
