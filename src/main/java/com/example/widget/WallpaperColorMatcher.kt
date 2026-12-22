package com.example.widget

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.os.Build
import androidx.core.graphics.ColorUtils
import com.example.model.ColorPalette
import com.example.model.WidgetBackdrop
import java.util.concurrent.ConcurrentHashMap

/**
 * Extracts dominant and accent colors directly from the chosen wallpaper backdrop artwork
 * or Android's live system wallpaper colors (API 27+, zero storage permissions required!).
 * Cached in memory so matching colors costs virtually zero CPU/battery.
 */
data class MatchedWallpaperColors(
    val dominant: Int,
    val vibrant: Int,
    val secondary: Int,
    val isLightBackdrop: Boolean,
)

object WallpaperColorMatcher {

    private val backdropColorCache = ConcurrentHashMap<Int, MatchedWallpaperColors>()

    fun matchForBackdrop(
        context: Context,
        backdrop: WidgetBackdrop,
        fallbackPalette: ColorPalette,
        isSystemDark: Boolean,
    ): MatchedWallpaperColors {
        val fallbackPrimary = fallbackPalette.previewHex.toInt()
        val fallbackAccent = fallbackPalette.accentHex.toInt()

        val resId = backdrop.drawableRes
        if (resId == null) {
            // Pure style: pull real live colors from device system wallpaper (zero permission API 27+)
            val systemColors = readSystemWallpaperColors(context)
            if (systemColors != null) return systemColors
            return MatchedWallpaperColors(
                dominant = if (isSystemDark) Color.rgb(18, 24, 38) else Color.rgb(240, 244, 252),
                vibrant = fallbackPrimary,
                secondary = fallbackAccent,
                isLightBackdrop = !isSystemDark,
            )
        }

        backdropColorCache[resId]?.let { return it }

        val extracted = runCatching {
            val opts = BitmapFactory.Options().apply {
                inSampleSize = 8
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val bmp = BitmapFactory.decodeResource(context.resources, resId, opts) ?: return@runCatching null
            val small = Bitmap.createScaledBitmap(bmp, 24, 24, true)
            if (small !== bmp) bmp.recycle()
            val colors = extractFromTinyBitmap(small, fallbackPrimary, fallbackAccent)
            if (!small.isRecycled) small.recycle()
            colors
        }.getOrNull() ?: MatchedWallpaperColors(
            dominant = fallbackPrimary,
            vibrant = fallbackPrimary,
            secondary = fallbackAccent,
            isLightBackdrop = isKnownLightBackdrop(backdrop),
        )

        backdropColorCache[resId] = extracted
        return extracted
    }

    /**
     * Reads real colors from the user's current Android wallpaper via WallpaperManager.getWallpaperColors
     * (API 27+, no runtime permission required).
     */
    fun readSystemWallpaperColors(context: Context): MatchedWallpaperColors? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) return null
        return runCatching {
            val wm = WallpaperManager.getInstance(context) ?: return@runCatching null
            val wc = wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM) ?: return@runCatching null
            val primary = wc.primaryColor.toArgb()
            val secondary = wc.secondaryColor?.toArgb() ?: ColorUtils.blendARGB(primary, Color.WHITE, 0.25f)
            val tertiary = wc.tertiaryColor?.toArgb() ?: secondary
            val lum = ColorUtils.calculateLuminance(primary)
            MatchedWallpaperColors(
                dominant = primary,
                vibrant = secondary,
                secondary = tertiary,
                isLightBackdrop = lum > 0.56,
            )
        }.getOrNull()
    }

    private fun extractFromTinyBitmap(
        bmp: Bitmap,
        fallbackPrimary: Int,
        fallbackAccent: Int,
    ): MatchedWallpaperColors {
        val w = bmp.width
        val h = bmp.height
        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)

        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        var bestSatScore = -1f
        var vibrantColor = fallbackPrimary
        var secondSatScore = -1f
        var secondaryColor = fallbackAccent
        val hsv = FloatArray(3)
        val vibHsv = FloatArray(3)

        for (p in pixels) {
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            rSum += r
            gSum += g
            bSum += b

            Color.RGBToHSV(r, g, b, hsv)
            val sat = hsv[1]
            val valLum = hsv[2]
            // Prefer vibrant mid-bright hues for glass tinting
            val score = sat * (0.4f + 0.6f * (1f - kotlin.math.abs(valLum - 0.65f)))
            if (score > bestSatScore && valLum > 0.20f) {
                bestSatScore = score
                vibrantColor = p
                Color.colorToHSV(vibrantColor, vibHsv)
            }
        }

        // Second pass for complementary hue shifted >= 28 degrees away
        for (p in pixels) {
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            Color.RGBToHSV(r, g, b, hsv)
            val hueDiff = kotlin.math.min(
                kotlin.math.abs(hsv[0] - vibHsv[0]),
                360f - kotlin.math.abs(hsv[0] - vibHsv[0]),
            )
            val score = hsv[1] * (0.35f + 0.65f * hsv[2])
            if (hueDiff >= 28f && score > secondSatScore && hsv[2] > 0.18f) {
                secondSatScore = score
                secondaryColor = p
            }
        }

        val count = pixels.size.coerceAtLeast(1)
        val avg = Color.rgb((rSum / count).toInt(), (gSum / count).toInt(), (bSum / count).toInt())
        val isLight = ColorUtils.calculateLuminance(avg) > 0.48

        return MatchedWallpaperColors(
            dominant = avg,
            vibrant = vibrantColor,
            secondary = if (secondSatScore > 0.08f) secondaryColor else ColorUtils.blendARGB(vibrantColor, fallbackAccent, 0.45f),
            isLightBackdrop = isLight,
        )
    }

    private fun isKnownLightBackdrop(backdrop: WidgetBackdrop): Boolean =
        backdrop == WidgetBackdrop.PEARL ||
            backdrop == WidgetBackdrop.GLACIER ||
            backdrop == WidgetBackdrop.SAKURA
}
