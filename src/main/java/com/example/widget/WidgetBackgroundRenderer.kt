package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.os.Bundle
import androidx.core.graphics.ColorUtils
import com.example.model.ColorPalette
import com.example.model.WidgetBackdrop
import com.example.model.WidgetConfig
import com.example.model.WidgetSurfaceStyle
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure-Android high-fidelity home screen widget renderer.
 * Draws exact superellipse squircles, real multi-pass frosted glass blur,
 * Aurora multi-stop gradient washes, selectable backdrop art, opacity,
 * and gradient accent rim borders — compatible with API 24+.
 */
object WidgetBackgroundRenderer {

    private val sourceCache = object : LinkedHashMap<Int, Bitmap>(4, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, Bitmap>?): Boolean {
            return size > 4
        }
    }

    data class WidgetPaletteColors(
        val primaryText: Int,
        val secondaryText: Int,
        val accentText: Int,
        val iconTint: Int,
    )

    fun resolveColors(
        config: WidgetConfig,
        isDark: Boolean,
        palette: ColorPalette,
        context: Context? = null,
    ): WidgetPaletteColors {
        val matched = context?.let {
            WallpaperColorMatcher.matchForBackdrop(it, config.backdrop, palette, isDark)
        }
        val basePrimary = matched?.vibrant ?: palette.previewHex.toInt()
        val baseSecondary = matched?.secondary ?: palette.accentHex.toInt()
        // Obsidian glass always pairs bright white headlines with soft luminous accents & cool slate denominators
        val accentText = ColorUtils.blendARGB(
            if (config.surfaceStyle == WidgetSurfaceStyle.AURORA_TINT) baseSecondary else basePrimary,
            Color.WHITE,
            0.54f,
        )
        return WidgetPaletteColors(
            primaryText = Color.WHITE,
            secondaryText = Color.argb(205, 168, 178, 198),
            accentText = accentText,
            iconTint = Color.argb(230, 255, 255, 255),
        )
    }

    /**
     * Resolves crisp, DPI-accurate, Binder-IPC-safe bitmap dimensions and true widthDp
     * matching the widget's exact resized grid size on home screen and lock screen.
     *
     * Returns Triple(widthPx, heightPx, referenceWidthDp).
     */
    fun targetSizePx(
        context: Context,
        appWidgetManager: AppWidgetManager?,
        appWidgetId: Int,
        defaultWidthDp: Float,
        defaultHeightDp: Float,
        optionsOverride: Bundle? = null,
    ): Triple<Int, Int, Float> {
        val options = optionsOverride ?: runCatching { appWidgetManager?.getAppWidgetOptions(appWidgetId) }.getOrNull()
        val isLandscape = context.resources.configuration.orientation ==
            android.content.res.Configuration.ORIENTATION_LANDSCAPE

        var wDp = defaultWidthDp
        var hDp = defaultHeightDp

        if (options != null) {
            val sizeList = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                runCatching {
                    @Suppress("DEPRECATION")
                    options.getParcelableArrayList<android.util.SizeF>(AppWidgetManager.OPTION_APPWIDGET_SIZES)
                }.getOrNull()
            } else null

            if (!sizeList.isNullOrEmpty()) {
                // Pick the size matching current orientation
                val chosen = if (isLandscape) {
                    sizeList.maxByOrNull { it.width }
                } else {
                    sizeList.minByOrNull { it.width }
                } ?: sizeList.first()
                if (chosen.width > 24f && chosen.height > 24f) {
                    wDp = chosen.width
                    hDp = chosen.height
                }
            } else {
                // Never mix minW with maxH inconsistently across orientations
                val minW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0).toFloat()
                val maxW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0).toFloat()
                val minH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0).toFloat()
                val maxH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0).toFloat()
                if (isLandscape && maxW > 40f && minH > 40f) {
                    wDp = maxW
                    hDp = minH
                } else if (minW > 40f && maxH > 40f) {
                    wDp = minW
                    hDp = maxH
                } else if (minW > 40f && minH > 40f) {
                    wDp = minW
                    hDp = minH
                }
            }
        }

        // Convert using real device DPI while keeping Binder IPC safely under ~840KB raw
        val density = context.resources.displayMetrics.density.coerceIn(1.5f, 4.0f)
        var outW = wDp * density
        var outH = hDp * density
        val maxPixels = 210_000f
        val area = outW * outH
        if (area > maxPixels && area > 0f) {
            val scale = kotlin.math.sqrt(maxPixels / area)
            outW *= scale
            outH *= scale
        }
        return Triple(
            outW.roundToInt().coerceIn(160, 720),
            outH.roundToInt().coerceIn(120, 620),
            wDp.coerceAtLeast(80f),
        )
    }

    fun render(
        context: Context,
        config: WidgetConfig,
        isDark: Boolean,
        palette: ColorPalette,
        widthPx: Int,
        heightPx: Int,
        overrideBackdropRes: Int? = null,
        referenceWidthDp: Float = 260f,
    ): Bitmap {
        val w = widthPx.coerceIn(120, 720)
        val h = heightPx.coerceIn(100, 620)
        val pxPerDp = w / referenceWidthDp.coerceAtLeast(80f)

        val output = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val squirclePath = buildSquirclePath(
            w = w.toFloat(),
            h = h.toFloat(),
            radiusPx = config.cornerRadiusDp * pxPerDp,
            smoothing = config.squircleSmoothing,
        )

        val contentLayer = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val lc = Canvas(contentLayer)

        // Match real colors extracted from the chosen wallpaper backdrop (or system wallpaper on Pure!)
        val matched = WallpaperColorMatcher.matchForBackdrop(context, config.backdrop, palette, isDark)
        val primaryColor = if (config.backdrop == WidgetBackdrop.NONE) {
            ColorUtils.blendARGB(palette.previewHex.toInt(), matched.vibrant, 0.55f)
        } else {
            matched.vibrant
        }
        val accentColor = if (config.backdrop == WidgetBackdrop.NONE) {
            ColorUtils.blendARGB(palette.accentHex.toInt(), matched.secondary, 0.55f)
        } else {
            matched.secondary
        }
        val backdropRes = overrideBackdropRes ?: config.backdrop.drawableRes
        val drawBackdrop = backdropRes != null && config.surfaceStyle != WidgetSurfaceStyle.SOLID_TONAL
        val useLightWash = matched.isLightBackdrop && config.backdrop != WidgetBackdrop.NONE

        // 1) Base fill behind everything — deep obsidian midnight core
        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        basePaint.color = when (config.surfaceStyle) {
            WidgetSurfaceStyle.SOLID_TONAL -> Color.rgb(12, 16, 24)
            WidgetSurfaceStyle.OUTLINE_WIRE -> Color.argb(
                (config.glassOpacity * 175).roundToInt().coerceIn(95, 195),
                6, 9, 14,
            )
            else -> Color.rgb(5, 7, 11)
        }
        lc.drawRect(0f, 0f, w.toFloat(), h.toFloat(), basePaint)

        // 2) Backdrop artwork with real 3-pass Gaussian-approximating frosted blur!
        if (drawBackdrop) {
            val raw = loadScaledBackdrop(context, backdropRes, w, h)
            if (raw != null) {
                val drawn = if (config.blurEnabled && config.blurStrength > 0.03f) {
                    applyFastBlur(raw, config.blurStrength, w, h)
                } else {
                    raw
                }
                val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    alpha = when (config.surfaceStyle) {
                        WidgetSurfaceStyle.OUTLINE_WIRE -> (config.glassOpacity * 145).roundToInt().coerceIn(75, 185)
                        WidgetSurfaceStyle.AURORA_TINT -> (185 + (1f - config.glassOpacity) * 45).roundToInt().coerceIn(150, 235)
                        else -> (175 + (1f - config.glassOpacity) * 40).roundToInt().coerceIn(145, 225)
                    }
                }
                val srcRect = Rect(0, 0, drawn.width, drawn.height)
                val dstRect = RectF(0f, 0f, w.toFloat(), h.toFloat())
                lc.drawBitmap(drawn, srcRect, dstRect, imgPaint)
                if (drawn !== raw) {
                    drawn.recycle()
                }
            }
        }

        // 3) Obsidian glass veil + corner radial color blooms matched to wallpaper
        val opacity = config.glassOpacity.coerceIn(0.30f, 1f)
        when (config.surfaceStyle) {
            WidgetSurfaceStyle.FROSTED_GLASS -> {
                val veilAlpha = (145 + opacity * 72).roundToInt().coerceIn(135, 228)
                val wash = LinearGradient(
                    0f, 0f, w.toFloat(), h.toFloat(),
                    Color.argb(veilAlpha, 5, 7, 11),
                    ColorUtils.setAlphaComponent(ColorUtils.blendARGB(Color.rgb(6, 9, 14), primaryColor, 0.24f), veilAlpha),
                    Shader.TileMode.CLAMP,
                )
                lc.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = wash })

                val cornerBloom = RadialGradient(
                    w * 0.90f, h * 0.90f, max(w, h) * 0.72f,
                    ColorUtils.setAlphaComponent(primaryColor, (105 * (0.4f + 0.6f * config.blurStrength)).roundToInt()),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP,
                )
                lc.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = cornerBloom })
            }

            WidgetSurfaceStyle.AURORA_TINT -> {
                val veilAlpha = (128 + opacity * 55).roundToInt().coerceIn(115, 200)
                val baseWash = LinearGradient(
                    0f, 0f, w.toFloat(), h.toFloat(),
                    intArrayOf(
                        ColorUtils.setAlphaComponent(ColorUtils.blendARGB(Color.rgb(8, 10, 16), primaryColor, 0.36f), veilAlpha),
                        Color.argb(212, 5, 7, 11),
                        ColorUtils.setAlphaComponent(ColorUtils.blendARGB(Color.rgb(8, 10, 16), accentColor, 0.42f), veilAlpha),
                    ),
                    floatArrayOf(0f, 0.50f, 1f),
                    Shader.TileMode.CLAMP,
                )
                lc.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = baseWash })

                val bloom1 = RadialGradient(
                    w * 0.14f, h * 0.16f, max(w, h) * 0.62f,
                    ColorUtils.setAlphaComponent(primaryColor, 145),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP,
                )
                lc.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = bloom1 })

                val bloom2 = RadialGradient(
                    w * 0.88f, h * 0.88f, max(w, h) * 0.64f,
                    ColorUtils.setAlphaComponent(accentColor, 140),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP,
                )
                lc.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = bloom2 })
            }

            WidgetSurfaceStyle.SOLID_TONAL -> {
                val grad = LinearGradient(
                    0f, 0f, 0f, h.toFloat(),
                    Color.rgb(16, 21, 30),
                    Color.rgb(10, 13, 20),
                    Shader.TileMode.CLAMP,
                )
                lc.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = grad })
            }

            WidgetSurfaceStyle.OUTLINE_WIRE -> {
                val tint = LinearGradient(
                    0f, 0f, w.toFloat(), h.toFloat(),
                    Color.argb((opacity * 125).roundToInt(), 7, 10, 16),
                    Color.argb((opacity * 145).roundToInt(), 4, 6, 10),
                    Shader.TileMode.CLAMP,
                )
                lc.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = tint })
            }
        }

        // 4) Soft top glass diffusion rim for subtle depth when blur is on
        if (config.blurEnabled && config.surfaceStyle != WidgetSurfaceStyle.SOLID_TONAL) {
            val topSheen = LinearGradient(
                0f, 0f, 0f, h * 0.42f,
                Color.argb((config.blurStrength * 48).roundToInt(), 255, 255, 255),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP,
            )
            lc.drawRect(0f, 0f, w.toFloat(), h * 0.42f, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = topSheen })
        }

        // 5) Mask content strictly to the exact anti-aliased squircle path via BitmapShader
        // (works identically across hardware GPUs, software Canvas, and Robolectric!)
        val shaderPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            shader = android.graphics.BitmapShader(
                contentLayer,
                Shader.TileMode.CLAMP,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawPath(squirclePath, shaderPaint)
        contentLayer.recycle()

        // 6) Crisp specular or gradient accent rim stroke around exact squircle edge
        val strokeWidth = if (config.surfaceStyle == WidgetSurfaceStyle.OUTLINE_WIRE) {
            max(2.2f, 1.8f * pxPerDp)
        } else if (config.useAccentBorder) {
            max(2.4f, 2.0f * pxPerDp)
        } else {
            max(1.4f, 1.0f * pxPerDp)
        }

        val inset = strokeWidth / 2f
        val borderPath = buildSquirclePath(
            w = w - strokeWidth,
            h = h - strokeWidth,
            radiusPx = (config.cornerRadiusDp * pxPerDp - inset).coerceAtLeast(2f),
            smoothing = config.squircleSmoothing,
            offsetX = inset,
            offsetY = inset,
        )
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
            shader = if (config.useAccentBorder) {
                LinearGradient(
                    0f, 0f, w.toFloat(), h.toFloat(),
                    intArrayOf(
                        ColorUtils.setAlphaComponent(ColorUtils.blendARGB(primaryColor, Color.WHITE, 0.25f), 225),
                        ColorUtils.setAlphaComponent(accentColor, 185),
                        Color.argb(90, 255, 255, 255),
                    ),
                    null,
                    Shader.TileMode.CLAMP,
                )
            } else {
                LinearGradient(
                    0f, 0f, 0f, h.toFloat(),
                    Color.argb(if (isDark) 88 else 190, 255, 255, 255),
                    Color.argb(
                        if (config.surfaceStyle == WidgetSurfaceStyle.OUTLINE_WIRE) 175 else 48,
                        if (isDark) 190 else 100,
                        if (isDark) 205 else 118,
                        if (isDark) 235 else 150,
                    ),
                    Shader.TileMode.CLAMP,
                )
            }
        }
        canvas.drawPath(borderPath, borderPaint)

        return output
    }

    private fun buildSquirclePath(
        w: Float,
        h: Float,
        radiusPx: Float,
        smoothing: Float,
        offsetX: Float = 0f,
        offsetY: Float = 0f,
    ): Path {
        val s = smoothing.coerceIn(0f, 1f)
        val maxSide = min(w, h) / 2f
        val r = radiusPx.coerceIn(0f, maxSide)
        val shoulder = min(maxSide, r * (1f + 0.36f * s))
        val handle = r * (0.448f - 0.30f * s)

        return Path().apply {
            moveTo(offsetX + shoulder, offsetY)
            lineTo(offsetX + w - shoulder, offsetY)
            cubicTo(offsetX + w - handle, offsetY, offsetX + w, offsetY + handle, offsetX + w, offsetY + shoulder)
            lineTo(offsetX + w, offsetY + h - shoulder)
            cubicTo(offsetX + w, offsetY + h - handle, offsetX + w - handle, offsetY + h, offsetX + w - shoulder, offsetY + h)
            lineTo(offsetX + shoulder, offsetY + h)
            cubicTo(offsetX + handle, offsetY + h, offsetX, offsetY + h - handle, offsetX, offsetY + h - shoulder)
            lineTo(offsetX, offsetY + shoulder)
            cubicTo(offsetX, offsetY + handle, offsetX + handle, offsetY, offsetX + shoulder, offsetY)
            close()
        }
    }

    private fun loadScaledBackdrop(context: Context, resId: Int, targetW: Int, targetH: Int): Bitmap? {
        val cached = synchronized(sourceCache) { sourceCache[resId] }
        val src = if (cached != null && !cached.isRecycled) {
            cached
        } else {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(context.resources, resId, opts)
            var sample = 1
            while (opts.outWidth / (sample * 2) >= targetW && opts.outHeight / (sample * 2) >= targetH) {
                sample *= 2
            }
            val decoded = BitmapFactory.decodeResource(
                context.resources,
                resId,
                BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                },
            ) ?: return null
            synchronized(sourceCache) {
                sourceCache[resId] = decoded
            }
            decoded
        }

        // Center-crop to exact target aspect ratio
        val srcAspect = src.width.toFloat() / src.height.toFloat()
        val dstAspect = targetW.toFloat() / targetH.toFloat()
        val cropRect = if (srcAspect > dstAspect) {
            val cropW = (src.height * dstAspect).roundToInt()
            val left = ((src.width - cropW) / 2).coerceAtLeast(0)
            Rect(left, 0, left + cropW, src.height)
        } else {
            val cropH = (src.width / dstAspect).roundToInt()
            val top = ((src.height - cropH) / 2).coerceAtLeast(0)
            Rect(0, top, src.width, top + cropH)
        }

        val out = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        Canvas(out).drawBitmap(src, cropRect, Rect(0, 0, targetW, targetH), Paint(Paint.FILTER_BITMAP_FLAG))
        return out
    }

    /**
     * Smooth 3-pass separable box blur (converges closely to a true Gaussian kernel!)
     * performed on an optimally scaled buffer for creamy real frosted glass on API 24+.
     */
    private fun applyFastBlur(source: Bitmap, strength: Float, targetW: Int, targetH: Int): Bitmap {
        val s = strength.coerceIn(0f, 1f)
        val downFactor = (0.34f + (1f - s) * 0.26f).coerceIn(0.28f, 0.62f)
        val bw = (targetW * downFactor).roundToInt().coerceIn(48, 220)
        val bh = (targetH * downFactor).roundToInt().coerceIn(36, 180)
        val radius = (1 + (s * 6f)).roundToInt().coerceIn(1, 7)

        val small = Bitmap.createScaledBitmap(source, bw, bh, true)
        val pixels = IntArray(bw * bh)
        small.getPixels(pixels, 0, bw, 0, 0, bw, bh)
        val temp = IntArray(bw * bh)

        repeat(3) {
            // Horizontal pass
            for (y in 0 until bh) {
                val rowOff = y * bw
                var rSum = 0
                var gSum = 0
                var bSum = 0
                var count = 0
                for (i in -radius..radius) {
                    val x = i.coerceIn(0, bw - 1)
                    val c = pixels[rowOff + x]
                    rSum += (c shr 16) and 0xFF
                    gSum += (c shr 8) and 0xFF
                    bSum += c and 0xFF
                    count++
                }
                for (x in 0 until bw) {
                    temp[rowOff + x] = Color.argb(255, rSum / count, gSum / count, bSum / count)
                    val outIdx = (x - radius).coerceIn(0, bw - 1)
                    val inIdx = (x + radius + 1).coerceIn(0, bw - 1)
                    val cOut = pixels[rowOff + outIdx]
                    val cIn = pixels[rowOff + inIdx]
                    rSum += ((cIn shr 16) and 0xFF) - ((cOut shr 16) and 0xFF)
                    gSum += ((cIn shr 8) and 0xFF) - ((cOut shr 8) and 0xFF)
                    bSum += (cIn and 0xFF) - (cOut and 0xFF)
                }
            }
            // Vertical pass
            for (x in 0 until bw) {
                var rSum = 0
                var gSum = 0
                var bSum = 0
                var count = 0
                for (i in -radius..radius) {
                    val y = i.coerceIn(0, bh - 1)
                    val c = temp[y * bw + x]
                    rSum += (c shr 16) and 0xFF
                    gSum += (c shr 8) and 0xFF
                    bSum += c and 0xFF
                    count++
                }
                for (y in 0 until bh) {
                    pixels[y * bw + x] = Color.argb(255, rSum / count, gSum / count, bSum / count)
                    val outIdx = (y - radius).coerceIn(0, bh - 1)
                    val inIdx = (y + radius + 1).coerceIn(0, bh - 1)
                    val cOut = temp[outIdx * bw + x]
                    val cIn = temp[inIdx * bw + x]
                    rSum += ((cIn shr 16) and 0xFF) - ((cOut shr 16) and 0xFF)
                    gSum += ((cIn shr 8) and 0xFF) - ((cOut shr 8) and 0xFF)
                    bSum += (cIn and 0xFF) - (cOut and 0xFF)
                }
            }
        }

        small.setPixels(pixels, 0, bw, 0, 0, bw, bh)
        val upscaled = Bitmap.createScaledBitmap(small, targetW, targetH, true)
        if (small !== upscaled) small.recycle()
        return upscaled
    }
}
