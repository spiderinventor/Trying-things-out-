package com.example

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.view.LayoutInflater
import androidx.test.core.app.ApplicationProvider
import com.example.model.ColorPalette
import com.example.model.ThemeMode
import com.example.model.WidgetBackdrop
import com.example.model.WidgetConfig
import com.example.model.WidgetSurfaceStyle
import com.example.widget.CalendarHomeWidgetProvider
import com.example.widget.ClockHomeWidgetProvider
import com.example.widget.FocusHomeWidgetProvider
import com.example.widget.HabitsHomeWidgetProvider
import com.example.widget.MediaHomeWidgetProvider
import com.example.widget.WeatherHomeWidgetProvider
import com.example.widget.WidgetBackgroundRenderer
import com.example.widget.WidgetConfigureActivity
import com.example.widget.WidgetSyncStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.xmlpull.v1.XmlPullParser

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HomeWidgetsRegistrationTest {

    @Test
    fun allSixHomeWidgets_areRegisteredWithConfigureMetadataAndExported() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).setPackage(context.packageName)
        val receivers = context.packageManager.queryBroadcastReceivers(
            intent,
            PackageManager.GET_META_DATA,
        )
        val byClassName = receivers.associateBy { it.activityInfo.name }

        val expected = listOf(
            ClockHomeWidgetProvider::class.java.name,
            FocusHomeWidgetProvider::class.java.name,
            CalendarHomeWidgetProvider::class.java.name,
            WeatherHomeWidgetProvider::class.java.name,
            HabitsHomeWidgetProvider::class.java.name,
            MediaHomeWidgetProvider::class.java.name,
        )

        expected.forEach { providerName ->
            val info = byClassName[providerName]
            assertTrue("Missing widget provider receiver: $providerName", info != null)
            assertTrue("Widget provider must be exported: $providerName", info!!.activityInfo.exported)
            val metaResId = info.activityInfo.metaData?.getInt(AppWidgetManager.META_DATA_APPWIDGET_PROVIDER) ?: 0
            assertTrue("Missing appwidget.provider metadata XML for $providerName", metaResId != 0)
            context.resources.getXml(metaResId).use { parser ->
                var foundProviderTag = false
                var foundConfigure = false
                while (parser.next() != XmlPullParser.END_DOCUMENT) {
                    if (parser.name == "appwidget-provider") {
                        foundProviderTag = true
                        val cfg = parser.getAttributeValue(
                            "http://schemas.android.com/apk/res/android",
                            "configure",
                        )
                        foundConfigure = cfg == WidgetConfigureActivity::class.java.name
                        break
                    }
                }
                assertTrue("Expected <appwidget-provider> root tag for $providerName", foundProviderTag)
                assertTrue("Expected configure activity set for $providerName", foundConfigure)
            }
        }

        val cfgIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE)
            .setClass(context, WidgetConfigureActivity::class.java)
        val cfgActivities = context.packageManager.queryIntentActivities(cfgIntent, 0)
        assertTrue("WidgetConfigureActivity must handle APPWIDGET_CONFIGURE", cfgActivities.isNotEmpty())
    }

    @Test
    fun allSixWidgetLayouts_inflateAndProvidersUpdateCleanly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val inflater = LayoutInflater.from(context)
        val layouts = listOf(
            R.layout.widget_clock,
            R.layout.widget_focus,
            R.layout.widget_calendar,
            R.layout.widget_weather,
            R.layout.widget_habits,
            R.layout.widget_media,
        )
        layouts.forEach { layoutRes ->
            assertNotNull("Failed to inflate widget layout $layoutRes", inflater.inflate(layoutRes, null))
        }

        val manager = AppWidgetManager.getInstance(context)
        val shadowManager = Shadows.shadowOf(manager)
        val clockId = shadowManager.createWidget(ClockHomeWidgetProvider::class.java, R.layout.widget_clock)
        val focusId = shadowManager.createWidget(FocusHomeWidgetProvider::class.java, R.layout.widget_focus)
        val calendarId = shadowManager.createWidget(CalendarHomeWidgetProvider::class.java, R.layout.widget_calendar)
        val weatherId = shadowManager.createWidget(WeatherHomeWidgetProvider::class.java, R.layout.widget_weather)
        val habitsId = shadowManager.createWidget(HabitsHomeWidgetProvider::class.java, R.layout.widget_habits)
        val mediaId = shadowManager.createWidget(MediaHomeWidgetProvider::class.java, R.layout.widget_media)

        // Apply custom Aurora + Nebula + Blur global style and ensure all 6 render cleanly
        WidgetSyncStore.saveGlobalStyle(
            context = context,
            config = WidgetConfig(
                cornerRadiusDp = 32f,
                squircleSmoothing = 0.85f,
                surfaceStyle = WidgetSurfaceStyle.AURORA_TINT,
                glassOpacity = 0.78f,
                useAccentBorder = true,
                blurEnabled = true,
                blurStrength = 0.76f,
                backdrop = WidgetBackdrop.NEBULA,
            ),
            palette = ColorPalette.ALPINE_MINT,
            themeMode = ThemeMode.DARK,
        )

        ClockHomeWidgetProvider().onUpdate(context, manager, intArrayOf(clockId))
        FocusHomeWidgetProvider().onUpdate(context, manager, intArrayOf(focusId))
        CalendarHomeWidgetProvider().onUpdate(context, manager, intArrayOf(calendarId))
        WeatherHomeWidgetProvider().onUpdate(context, manager, intArrayOf(weatherId))
        HabitsHomeWidgetProvider().onUpdate(context, manager, intArrayOf(habitsId))
        MediaHomeWidgetProvider().onUpdate(context, manager, intArrayOf(mediaId))

        assertNotNull(shadowManager.getViewFor(clockId))
        assertNotNull(shadowManager.getViewFor(focusId))
        assertNotNull(shadowManager.getViewFor(calendarId))
        assertNotNull(shadowManager.getViewFor(weatherId))
        assertNotNull(shadowManager.getViewFor(habitsId))
        assertNotNull(shadowManager.getViewFor(mediaId))
    }

    @Test
    fun perWidgetOverride_andCustomRenderer_applyDistinctStylesAndBlur() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val auroraCfg = WidgetConfig(
            cornerRadiusDp = 30f,
            squircleSmoothing = 0.8f,
            surfaceStyle = WidgetSurfaceStyle.AURORA_TINT,
            blurEnabled = true,
            blurStrength = 0.8f,
            backdrop = WidgetBackdrop.SUNSET,
            useAccentBorder = true,
        )
        val sharpTonalCfg = WidgetConfig(
            cornerRadiusDp = 18f,
            squircleSmoothing = 0.4f,
            surfaceStyle = WidgetSurfaceStyle.SOLID_TONAL,
            blurEnabled = false,
            blurStrength = 0f,
            backdrop = WidgetBackdrop.NONE,
        )

        val auroraBmp = WidgetBackgroundRenderer.render(
            context, auroraCfg, true, ColorPalette.SOLAR_EMBER, 320, 160,
        )
        val tonalBmp = WidgetBackgroundRenderer.render(
            context, sharpTonalCfg, false, ColorPalette.NOCTURNE_COBALT, 320, 160,
        )
        assertEquals(320, auroraBmp.width)
        assertEquals(160, auroraBmp.height)
        assertEquals(320, tonalBmp.width)
        val auroraCenter = auroraBmp.getPixel(160, 80)
        val tonalCenter = tonalBmp.getPixel(160, 80)
        assertTrue("Center pixel should be opaque", android.graphics.Color.alpha(auroraCenter) > 200)
        assertTrue("Center pixel should be opaque", android.graphics.Color.alpha(tonalCenter) > 200)
        assertTrue("Aurora and Tonal styles should render distinct pixels", auroraCenter != tonalCenter)
        assertEquals("Outer corner of squircle should be transparent", 0, android.graphics.Color.alpha(auroraBmp.getPixel(0, 0)))

        WidgetSyncStore.saveWidgetOverride(context, 42, auroraCfg, ColorPalette.SOLAR_EMBER, ThemeMode.DARK)
        val resolved = WidgetSyncStore.resolveStyleForWidget(context, 42)
        assertTrue(resolved.isOverridden)
        assertEquals(WidgetSurfaceStyle.AURORA_TINT, resolved.config.surfaceStyle)
        assertEquals(WidgetBackdrop.SUNSET, resolved.config.backdrop)
        assertTrue(resolved.config.blurEnabled)

        WidgetSyncStore.clearWidgetOverride(context, 42)
        assertFalse(WidgetSyncStore.resolveStyleForWidget(context, 42).isOverridden)
    }

    @Test
    fun widgetSyncStore_updatesFocusWeatherAndMediaState() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        WidgetSyncStore.setFocusMinutes(context, 45)
        assertEquals(45, WidgetSyncStore.focusMinutes(context))

        val initialF = WidgetSyncStore.useFahrenheit(context)
        val toggledF = WidgetSyncStore.toggleFahrenheit(context)
        assertEquals(!initialF, toggledF)
        assertEquals(toggledF, WidgetSyncStore.useFahrenheit(context))

        val initialPlay = WidgetSyncStore.isMediaPlaying(context)
        assertEquals(!initialPlay, WidgetSyncStore.toggleMediaPlaying(context))
        val track0 = WidgetSyncStore.mediaTrackIndex(context)
        assertEquals((track0 + 1) % 3, WidgetSyncStore.advanceMediaTrack(context))
    }
}
