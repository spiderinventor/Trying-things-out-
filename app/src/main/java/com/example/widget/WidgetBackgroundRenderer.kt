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
    ): WidgetPaletteColors {
        val usesLightPearl = config.backdrop == WidgetBackdrop.PEARL &&
            config.surfaceStyle != WidgetSurfaceStyle.SOLID_TONAL
        val useLightText = when {
            config.surfaceStyle == WidgetSurfaceStyle.SOLID_TONAL -> isDark
            usesLightPearl -> false
            config.backdrop != WidgetBackdrop.NONE &&
                config.backdrop != WidgetBackdrop.FOREST -> true
            config.backdrop == WidgetBackdrop.FOREST -> isDark
            else -> isDark
        }

        val basePrimary = palette.previewHex.toInt()
        val baseAccent = palette.accentHex.toInt()
        val accentText = if (useLightText) {
            ColorUtils.blendARGB(basePrimary, Color.WHITE, 0.48f)
        } else {
            ColorUtils.blendARGB(basePrimary, Color.BLACK, 0.16f)
        }

        return WidgetPaletteColors(
            primaryText = if (useLightText) Color.WHITE else Color.rgb(17, 23, 34),
            secondaryText = if (useLightText) {
                Color.argb(218, 224, 232, 248)
            } else {
                Color.argb(205, 50, 62, 82)
            },
            accentText = if (config.surfaceStyle == WidgetSurfaceStyle.AURORA_TINT && useLightText) {
                ColorUtils.blendARGB(baseAccent, Color.WHITE, 0.56f)
            } else {
                accentText
            },
            iconTint = if (useLightText) Color.argb(190, 255, 255, 255) else Color.argb(175, 28, 36, 52),
        )
    }

    /**
     * Resolves a crisp yet Binder-IPC-safe bitmap size matching the widget's real grid aspect ratio.
     */
    fun targetSizePx(
        appWidgetManager: AppWidgetManager?,
        appWidgetId: Int,
        defaultWidthDp: Float,
        defaultHeightDp: Float,
    ): Pair<Int, Int> {
        val options = runCatching { appWidgetManager?.getAppWidgetOptions(appWidgetId) }.getOrNull()
        val wDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
            ?.takeIf { it > 40 }?.toFloat() ?: defaultWidthDp
        val hDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)
            ?.takeIf { it > 40 }?.toFloat() ?: defaultHeightDp

        val maxEdge = if (wDp / hDp > 1.3f) 480f else 320f
        val scale = maxEdge / max(wDp, hDp)
        val outW = (wDp * scale).roundToInt().coerceIn(180, 520)
        val outH = (hDp * scale).roundToInt().coerceIn(140, 360)
        return outW to outH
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
        val w = widthPx.coerceIn(120, 640)
        val h = heightPx.coerceIn(100, 480)
        val pxPerDp = w / referenceWidthDp.coerceAtLeast(100f)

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

        val primaryColor = palette.previewHex.toInt()
        val accentColor = palette.accentHex.toInt()
        val backdropRes = overrideBackdropRes ?: config.backdrop.drawableRes
        val drawBackdrop = backdropRes != null && config.surfaceStyle != WidgetSurfaceStyle.SOLID_TONAL

        // 1) Base fill behind everything
        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        basePaint.color = when (config.surfaceStyle) {
            WidgetSurfaceStyle.SOLID_TONAL -> {
                val base = if (isDark) Color.rgb(22, 27, 38) else Color.rgb(242, 245, 252)
                ColorUtils.blendARGB(base, primaryColor, if (isDark) 0.14f else 0.08f)
            }
            WidgetSurfaceStyle.OUTLINE_WIRE -> {
                if (isDark) Color.argb((config.glassOpacity * 105).roundToInt(), 16, 21, 32)
                else Color.argb((config.glassOpacity * 95).roundToInt(), 248, 250, 255)
            }
            else -> {
                if (isDark) Color.rgb(16, 20, 30) else Color.rgb(236, 241, 250)
            }
        }
        lc.drawRect(0f, 0f, w.toFloat(), h.toFloat(), basePaint)

        // 2) Backdrop artwork with real separable stack blur!
        if (drawBackdrop) {
            val raw = loadScaledBackdrop(context, backdropRes, w, h)
            if (raw != null) {
                val drawn = if (config.blurEnabled && config.blurStrength > 0.04f) {
                    applyFastBlur(raw, config.blurStrength, w, h)
                } else {
                    raw
                }
                val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    alpha = when (config.surfaceStyle) {
                        WidgetSurfaceStyle.OUTLINE_WIRE -> (config.glassOpacity * 140).roundToInt().coerceIn(55, 195)
                        WidgetSurfaceStyle.AURORA_TINT -> (185 + (1f - config.glassOpacity) * 55).roundToInt().coerceIn(135, 240)
                        else -> (210 + (1f - config.glassOpacity) * 40).roundToInt().coerceIn(155, 255)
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

        // 3) Surface style wash (Frosted Glass / Aurora Tint / Outline Wire / Solid Tonal)
        val opacity = config.glassOpacity.coerceIn(0.30f, 1f)
        when (config.surfaceStyle) {
            WidgetSurfaceStyle.FROSTED_GLASS -> {
                val topAlpha = (if (isDark) 0.24f else 0.34f) + opacity * (if (isDark) 0.34f else 0.38f)
                val botAlpha = (if (isDark) 0.36f else 0.42f) + opacity * (if (isDark) 0.34f else 0.34f)
                val topColor = if (isDark) Color.rgb(18, 24, 38) else Color.rgb(252, 253, 255)
                val botColor = if (isDark) Color.rgb(12, 16, 26) else Color.rgb(235, 241, 252)
                val wash = if (config.backdrop == WidgetBackdrop.PEARL) {
                    LinearGradient(
                        0f, 0f, w.toFloat(), h.toFloat(),
                        ColorUtils.setAlphaComponent(Color.WHITE, (opacity * 115).roundToInt()),
                        ColorUtils.setAlphaComponent(Color.rgb(235, 240, 252), (opacity * 135).roundToInt()),
                        Shader.TileMode.CLAMP,
                    )
                } else {
                    LinearGradient(
                        0f, 0f, w.toFloat(), h.toFloat(),
                        ColorUtils.setAlphaComponent(topColor, (topAlpha.coerceIn(0.2f, 0.88f) * 255).roundToInt()),
                        ColorUtils.setAlphaComponent(botColor, (botAlpha.coerceIn(0.28f, 0.92f) * 255).roundToInt()),
                        Shader.TileMode.CLAMP,
                    )
                }
                lc.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = wash })

                // Soft frosted milky sheen when blur is enabled
                if (config.blurEnabled && config.blurStrength > 0.05f) {
                    val sheen = RadialGradient(
                        w * 0.22f, h * 0.14f, max(w, h) * 0.72f,
                        Color.argb((config.blurStrength * if (isDark) 58 else 115).roundToInt(), 255, 255, 255),
                        Color.TRANSPARENT,
                        Shader.TileMode.CLAMP,
                    )
                    lc.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = sheen })
                }
            }

            WidgetSurfaceStyle.AURORA_TINT -> {
                val baseWash = LinearGradient(
                    0f, 0f, w.toFloat(), h.toFloat(),
                    intArrayOf(
                        ColorUtils.setAlphaComponent(primaryColor, (opacity * 190).roundToInt().coerceIn(90, 230)),
                        ColorUtils.setAlphaComponent(accentColor, (opacity * 165).roundToInt().coerceIn(80, 215)),
                        ColorUtils.setAlphaComponent(
                            if (isDark) Color.rgb(16, 20, 34) else Color.rgb(228, 235, 252),
                            (opacity * 195).roundToInt().coerceIn(90, 225),
                        ),
                    ),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP,
                )
                lc.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = baseWash })

                // Luminous aurora orb blooms
                val bloom1 = RadialGradient(
                    w * 0.15f, h * 0.18f, max(w, h) * 0.62f,
                    ColorUtils.setAlphaComponent(ColorUtils.blendARGB(primaryColor, Color.WHITE, 0.35f), 135),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP,
                )
                lc.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = bloom1 })

                val bloom2 = RadialGradient(
                    w * 0.88f, h * 0.85f, max(w, h) * 0.58f,
                    ColorUtils.setAlphaComponent(ColorUtils.blendARGB(accentColor, Color.WHITE, 0.25f), 125),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP,
                )
                lc.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = bloom2 })
            }

            WidgetSurfaceStyle.SOLID_TONAL -> {
                val top = ColorUtils.blendARGB(
                    if (isDark) Color.rgb(28, 34, 48) else Color.rgb(248, 250, 255),
                    primaryColor,
                    if (isDark) 0.18f else 0.08f,
                )
                val bot = ColorUtils.blendARGB(
                    if (isDark) Color.rgb(18, 22, 32) else Color.rgb(232, 237, 248),
                    accentColor,
                    if (isDark) 0.12f else 0.05f,
                )
                val grad = LinearGradient(0f, 0f, 0f, h.toFloat(), top, bot, Shader.TileMode.CLAMP)
                lc.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = grad })
            }

            WidgetSurfaceStyle.OUTLINE_WIRE -> {
                val tint = LinearGradient(
                    0f, 0f, w.toFloat(), h.toFloat(),
                    Color.argb((opacity * 70).roundToInt(), if (isDark) 20 else 255, if (isDark) 26 else 255, if (isDark) 40 else 255),
                    Color.argb((opacity * 45).roundToInt(), if (isDark) 12 else 235, if (isDark) 16 else 242, if (isDark) 28 else 252),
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
     * Fast separable two-pass box/Gaussian blur performed on a downscaled buffer for instant performance
     * and silky smooth frosted blur on ALL Android API levels (24+).
     */
    private fun applyFastBlur(source: Bitmap, strength: Float, targetW: Int, targetH: Int): Bitmap {
        val s = strength.coerceIn(0f, 1f)
        val downFactor = 0.22f + (1f - s) * 0.28f
        val bw = (targetW * downFactor).roundToInt().coerceIn(28, 180)
        val bh = (targetH * downFactor).roundToInt().coerceIn(20, 140)
        val radius = (1 + (s * 7f)).roundToInt().coerceIn(1, 8)

        val small = Bitmap.createScaledBitmap(source, bw, bh, true)
        val pixels = IntArray(bw * bh)
        small.getPixels(pixels, 0, bw, 0, 0, bw, bh)
        val temp = IntArray(bw * bh)

        repeat(2) {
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
