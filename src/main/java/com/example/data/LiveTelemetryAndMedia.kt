package com.example.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.view.KeyEvent
import androidx.core.content.ContextCompat
import com.example.widget.WidgetSyncStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

data class LiveWeatherState(
    val tempCelsius: Int = 19,
    val highCelsius: Int = 22,
    val lowCelsius: Int = 12,
    val conditionLabel: String = "Partly Clear",
    val weatherCode: Int = 2,
    val locationName: String = "Local Weather",
    val sunriseTime: String = "06:32",
    val sunsetTime: String = "18:36",
    val daylightDuration: String = "12H 04M",
    val sunProgress: Float = 0.55f,
    val hourlyTempsC: List<Int> = listOf(16, 18, 21, 22, 20, 17, 15),
    val aqiScore: Int = 28,
    val aqiLabel: String = "GOOD",
    val pm25: String = "6.2",
    val humidityPct: Int = 48,
    val uvIndex: String = "3 Low",
    val isLiveData: Boolean = false,
    val hasLocationPermission: Boolean = false,
)

data class ExternalMediaState(
    val title: String,
    val artist: String,
    val isPlaying: Boolean,
    val sourceLabel: String = "System Media",
)

/**
 * Fetches real live weather & air quality from Open-Meteo (zero API key required),
 * anchored to the device's coarse GPS/network location when permission is granted,
 * with clean timezone fallback otherwise.
 */
object LiveWeatherFetcher {

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(7, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .build()
    }

    fun hasCoarseLocationPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    suspend fun fetchLiveWeather(context: Context): LiveWeatherState = withContext(Dispatchers.IO) {
        val hasPerm = hasCoarseLocationPermission(context)
        val cached = WidgetSyncStore.readCachedWeather(context, hasPerm)
        val coords = resolveCoordinates(context, hasPerm)

        val forecastUrl = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=${coords.first}&longitude=${coords.second}" +
            "&current=temperature_2m,relative_humidity_2m,weather_code" +
            "&hourly=temperature_2m" +
            "&daily=temperature_2m_max,temperature_2m_min,sunrise,sunset,uv_index_max" +
            "&timezone=auto&forecast_days=1"

        val aqiUrl = "https://air-quality-api.open-meteo.com/v1/air-quality" +
            "?latitude=${coords.first}&longitude=${coords.second}" +
            "&current=us_aqi,pm2_5&timezone=auto"

        val city = resolveCityName(context, coords.first, coords.second, hasPerm)

        var next = cached.copy(
            locationName = city,
            hasLocationPermission = hasPerm,
        )

        val forecastJson = runGet(forecastUrl)
        if (forecastJson != null) {
            runCatching {
                val root = JSONObject(forecastJson)
                val current = root.optJSONObject("current")
                val daily = root.optJSONObject("daily")
                val hourly = root.optJSONObject("hourly")

                val temp = current?.optDouble("temperature_2m", next.tempCelsius.toDouble())?.roundToInt()
                    ?: next.tempCelsius
                val humidity = current?.optInt("relative_humidity_2m", next.humidityPct) ?: next.humidityPct
                val code = current?.optInt("weather_code", next.weatherCode) ?: next.weatherCode

                val high = daily?.optJSONArray("temperature_2m_max")?.optDouble(0, temp + 3.0)?.roundToInt()
                    ?: (temp + 3)
                val low = daily?.optJSONArray("temperature_2m_min")?.optDouble(0, temp - 6.0)?.roundToInt()
                    ?: (temp - 6)
                val uvMax = daily?.optJSONArray("uv_index_max")?.optDouble(0, 3.0) ?: 3.0
                val sunriseIso = daily?.optJSONArray("sunrise")?.optString(0).orEmpty()
                val sunsetIso = daily?.optJSONArray("sunset")?.optString(0).orEmpty()

                val sunriseHHmm = extractHHmm(sunriseIso, "06:32")
                val sunsetHHmm = extractHHmm(sunsetIso, "18:36")
                val (daylightStr, sunPos) = computeSunStats(sunriseHHmm, sunsetHHmm)

                val tempsList = mutableListOf<Int>()
                val hArr = hourly?.optJSONArray("temperature_2m")
                if (hArr != null && hArr.length() >= 7) {
                    val step = (hArr.length() / 7).coerceAtLeast(1)
                    for (i in 0 until 7) {
                        val idx = (i * step).coerceIn(0, hArr.length() - 1)
                        tempsList.add(hArr.optDouble(idx, temp.toDouble()).roundToInt())
                    }
                }

                next = next.copy(
                    tempCelsius = temp,
                    highCelsius = maxOf(high, temp),
                    lowCelsius = minOf(low, temp),
                    conditionLabel = decodeWmoWeather(code),
                    weatherCode = code,
                    sunriseTime = sunriseHHmm,
                    sunsetTime = sunsetHHmm,
                    daylightDuration = daylightStr,
                    sunProgress = sunPos,
                    hourlyTempsC = if (tempsList.size == 7) tempsList else next.hourlyTempsC,
                    humidityPct = humidity.coerceIn(5, 100),
                    uvIndex = formatUv(uvMax),
                    isLiveData = true,
                )
            }
        }

        val aqiJson = runGet(aqiUrl)
        if (aqiJson != null) {
            runCatching {
                val root = JSONObject(aqiJson)
                val cur = root.optJSONObject("current")
                val usAqi = cur?.optInt("us_aqi", next.aqiScore) ?: next.aqiScore
                val pm25Val = cur?.optDouble("pm2_5", 6.2) ?: 6.2
                next = next.copy(
                    aqiScore = usAqi.coerceIn(1, 500),
                    aqiLabel = aqiCategoryLabel(usAqi),
                    pm25 = String.format(Locale.US, "%.1f", pm25Val),
                    isLiveData = true,
                )
            }
        }

        WidgetSyncStore.saveWeatherCache(context, next)
        next
    }

    private fun runGet(url: String): String? = runCatching {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "YCustomWidgets/2.0 (Android)")
            .build()
        client.newCall(req).execute().use { resp ->
            if (resp.isSuccessful) resp.body?.string() else null
        }
    }.getOrNull()

    @SuppressLint("MissingPermission")
    private fun resolveCoordinates(context: Context, hasPermission: Boolean): Pair<Double, Double> {
        if (hasPermission) {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            if (lm != null) {
                val candidates = buildList {
                    runCatching { lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) }.getOrNull()?.let(::add)
                    runCatching { lm.getLastKnownLocation(LocationManager.GPS_PROVIDER) }.getOrNull()?.let(::add)
                    runCatching { lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER) }.getOrNull()?.let(::add)
                }
                val best: Location? = candidates.maxByOrNull { it.time }
                if (best != null) {
                    return best.latitude to best.longitude
                }
            }
        }
        return fallbackCoordinatesForTimezone()
    }

    private fun fallbackCoordinatesForTimezone(): Pair<Double, Double> {
        val tzId = TimeZone.getDefault().id
        return when {
            tzId.contains("Tokyo") || tzId.contains("Asia/Tokyo") -> 35.6762 to 139.6503
            tzId.contains("London") || tzId.contains("Europe/London") -> 51.5072 to -0.1276
            tzId.contains("Paris") || tzId.contains("Berlin") -> 48.8566 to 2.3522
            tzId.contains("New_York") -> 40.7128 to -74.0060
            tzId.contains("Chicago") -> 41.8781 to -87.6298
            tzId.contains("Sydney") -> -33.8688 to 151.2093
            else -> 37.7749 to -122.4194
        }
    }

    @Suppress("DEPRECATION")
    private fun resolveCityName(context: Context, lat: Double, lon: Double, hasPermission: Boolean): String {
        if (hasPermission && Geocoder.isPresent()) {
            val city = runCatching {
                Geocoder(context, Locale.getDefault()).getFromLocation(lat, lon, 1)
                    ?.firstOrNull()
                    ?.let { addr -> addr.locality ?: addr.subAdminArea ?: addr.adminArea }
            }.getOrNull()
            if (!city.isNullOrBlank()) return city
        }
        val tzId = TimeZone.getDefault().id
        val rawCity = tzId.substringAfterLast('/', "").replace('_', ' ')
        return if (rawCity.isNotBlank() && rawCity != "GMT" && rawCity != "UTC") rawCity else "San Francisco"
    }

    private fun decodeWmoWeather(code: Int): String = when (code) {
        0 -> "Clear Sky"
        1, 2 -> "Partly Clear"
        3 -> "Overcast"
        45, 48 -> "Misty Fog"
        51, 53, 55 -> "Light Drizzle"
        61, 63, 65 -> "Rain Showers"
        71, 73, 75 -> "Snowfall"
        80, 81, 82 -> "Passing Rain"
        95, 96, 99 -> "Thunderstorm"
        else -> "Partly Clear"
    }

    private fun aqiCategoryLabel(aqi: Int): String = when {
        aqi <= 50 -> "GOOD"
        aqi <= 100 -> "MODERATE"
        aqi <= 150 -> "SENSITIVE"
        else -> "UNHEALTHY"
    }

    private fun formatUv(uv: Double): String {
        val rounded = uv.roundToInt().coerceAtLeast(0)
        val band = when {
            rounded <= 2 -> "Low"
            rounded <= 5 -> "Mod"
            rounded <= 7 -> "High"
            else -> "Max"
        }
        return "$rounded $band"
    }

    private fun extractHHmm(iso: String, fallback: String): String {
        val tPart = iso.substringAfter('T', "")
        return if (tPart.length >= 5) tPart.substring(0, 5) else fallback
    }

    private fun computeSunStats(sunrise: String, sunset: String): Pair<String, Float> {
        val srMin = parseHHmmMinutes(sunrise) ?: (6 * 60 + 32)
        val ssMin = parseHHmmMinutes(sunset) ?: (18 * 60 + 36)
        val dur = (ssMin - srMin).coerceAtLeast(60)
        val dH = dur / 60
        val dM = dur % 60
        val cal = Calendar.getInstance()
        val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val progress = ((nowMin - srMin).toFloat() / dur.toFloat()).coerceIn(0.06f, 0.94f)
        return String.format(Locale.US, "%02dH %02dM", dH, dM) to progress
    }

    private fun parseHHmmMinutes(hhmm: String): Int? {
        val parts = hhmm.split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        return h * 60 + m
    }
}

/**
 * Real Android Media playback controller + live NotificationListener session stream.
 * - `AudioManager.dispatchMediaKeyEvent` works immediately on all Android phones without special permissions.
 * - When the user optionally enables Notification Access, `FormaMediaListenerService` streams real
 *   Spotify / YouTube Music / system media title, artist, and playing state in real time!
 */
object LiveMediaBridge {
    private val _externalMedia = MutableStateFlow<ExternalMediaState?>(null)
    val externalMedia: StateFlow<ExternalMediaState?> = _externalMedia.asStateFlow()

    internal fun publishExternalSession(state: ExternalMediaState?) {
        _externalMedia.value = state
    }

    fun isSystemMusicActive(context: Context): Boolean = runCatching {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        am?.isMusicActive == true
    }.getOrDefault(false)

    fun dispatchPlayPause(context: Context) {
        dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
    }

    fun dispatchNext(context: Context) {
        dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT)
    }

    fun dispatchPrevious(context: Context) {
        dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
    }

    private fun dispatchMediaKey(context: Context, keyCode: Int) {
        runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        }
    }

    fun isNotificationAccessEnabled(context: Context): Boolean = runCatching {
        val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners") ?: return false
        val cn = ComponentName(context, FormaMediaListenerService::class.java)
        flat.contains(cn.flattenToString()) || flat.contains(cn.flattenToShortString())
    }.getOrDefault(false)

    fun openNotificationListenerSettings(context: Context) {
        runCatching {
            val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}

class FormaMediaListenerService : NotificationListenerService() {

    private var listenerRegistered = false
    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        pushFirstController(controllers)
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        runCatching {
            val msm = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
            val comp = ComponentName(this, FormaMediaListenerService::class.java)
            if (!listenerRegistered) {
                msm.addOnActiveSessionsChangedListener(sessionsListener, comp)
                listenerRegistered = true
            }
            pushFirstController(msm.getActiveSessions(comp))
        }
    }

    override fun onListenerDisconnected() {
        runCatching {
            if (listenerRegistered) {
                val msm = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
                msm?.removeOnActiveSessionsChangedListener(sessionsListener)
                listenerRegistered = false
            }
        }
        LiveMediaBridge.publishExternalSession(null)
        super.onListenerDisconnected()
    }

    private fun pushFirstController(controllers: List<MediaController>?) {
        val active = controllers?.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: controllers?.firstOrNull()

        if (active == null) {
            LiveMediaBridge.publishExternalSession(null)
            return
        }
        val meta = active.metadata
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: "Now Playing"
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: active.packageName.substringAfterLast('.')
        val isPlaying = active.playbackState?.state == PlaybackState.STATE_PLAYING
        val source = active.packageName.substringAfterLast('.').replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
        }
        LiveMediaBridge.publishExternalSession(
            ExternalMediaState(
                title = title,
                artist = artist,
                isPlaying = isPlaying,
                sourceLabel = source,
            ),
        )
    }
}

/**
 * Hardware step counter reader attached only while active to save battery.
 */
class LiveStepsSensor(private val context: Context) {

    fun hasStepPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACTIVITY_RECOGNITION) ==
            PackageManager.PERMISSION_GRANTED

    fun register(onStepsDelta: (Int) -> Unit): () -> Unit {
        if (!hasStepPermission()) return {}
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return {}
        val sensor = sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) ?: return {}
        var initialBaseline = -1f
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                val total = event?.values?.firstOrNull() ?: return
                if (initialBaseline < 0f) initialBaseline = total
                val delta = (total - initialBaseline).toInt().coerceAtLeast(0)
                onStepsDelta(delta)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        return { runCatching { sm.unregisterListener(listener) } }
    }
}
