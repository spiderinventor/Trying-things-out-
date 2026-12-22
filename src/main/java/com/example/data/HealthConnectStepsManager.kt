package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.result.contract.ActivityResultContract
import androidx.annotation.RequiresApi
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class HealthConnectAvailability {
    AVAILABLE,
    PROVIDER_UPDATE_REQUIRED,
    UNAVAILABLE,
}

data class HealthStepsSnapshot(
    val availability: HealthConnectAvailability = HealthConnectAvailability.UNAVAILABLE,
    val hasReadPermission: Boolean = false,
    val todaySteps: Int? = null,
    val isSyncedFromHealthConnect: Boolean = false,
)

/**
 * Integrates directly with native Android Health Connect (`androidx.health.connect.client`)
 * to aggregate today's real step count (`StepsRecord.COUNT_TOTAL`) with graceful fallback
 * on devices where Health Connect is unavailable or permission has not been granted yet.
 */
object HealthConnectStepsManager {

    private const val HEALTH_CONNECT_PROVIDER_PKG = "com.google.android.apps.healthdata"
    const val READ_STEPS_PERMISSION = "android.permission.health.READ_STEPS"

    fun requiredPermissions(): Set<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            setOf(HealthPermission.getReadPermission(StepsRecord::class))
        } else {
            setOf(READ_STEPS_PERMISSION)
        }

    fun checkAvailability(context: Context): HealthConnectAvailability {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return HealthConnectAvailability.UNAVAILABLE
        }
        return runCatching {
            when (HealthConnectClient.getSdkStatus(context, HEALTH_CONNECT_PROVIDER_PKG)) {
                HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
                HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED
                else -> HealthConnectAvailability.UNAVAILABLE
            }
        }.getOrDefault(HealthConnectAvailability.UNAVAILABLE)
    }

    suspend fun readTodayStepsSnapshot(context: Context): HealthStepsSnapshot = withContext(Dispatchers.IO) {
        val availability = checkAvailability(context)
        if (availability != HealthConnectAvailability.AVAILABLE || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return@withContext HealthStepsSnapshot(availability = availability)
        }
        readStepsApi26(context)
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private suspend fun readStepsApi26(context: Context): HealthStepsSnapshot {
        val client = runCatching { HealthConnectClient.getOrCreate(context) }.getOrNull()
            ?: return HealthStepsSnapshot(availability = HealthConnectAvailability.UNAVAILABLE)

        val granted = runCatching { client.permissionController.getGrantedPermissions() }.getOrNull()
            ?: return HealthStepsSnapshot(availability = HealthConnectAvailability.AVAILABLE)

        val requiredPerm = HealthPermission.getReadPermission(StepsRecord::class)
        if (requiredPerm !in granted) {
            return HealthStepsSnapshot(
                availability = HealthConnectAvailability.AVAILABLE,
                hasReadPermission = false,
            )
        }

        val totalSteps = runCatching {
            val now = Instant.now()
            val startOfDay = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant()
            val response = client.aggregate(
                AggregateRequest(
                    metrics = setOf(StepsRecord.COUNT_TOTAL),
                    timeRangeFilter = TimeRangeFilter.between(startOfDay, now),
                ),
            )
            (response[StepsRecord.COUNT_TOTAL] ?: 0L).toInt().coerceAtLeast(0)
        }.getOrNull()

        return HealthStepsSnapshot(
            availability = HealthConnectAvailability.AVAILABLE,
            hasReadPermission = true,
            todaySteps = totalSteps,
            isSyncedFromHealthConnect = totalSteps != null,
        )
    }

    fun createPermissionContract(): ActivityResultContract<Set<String>, Set<String>> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            return PermissionController.createRequestPermissionResultContract()
        }
        return object : ActivityResultContract<Set<String>, Set<String>>() {
            override fun createIntent(context: Context, input: Set<String>): Intent = Intent()
            override fun parseResult(resultCode: Int, intent: Intent?): Set<String> = emptySet()
        }
    }

    fun openHealthConnectOnboarding(context: Context): Boolean = runCatching {
        val uriString =
            "market://details?id=$HEALTH_CONNECT_PROVIDER_PKG&url=healthconnect%3A%2F%2Fonboarding"
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setPackage("com.android.vending")
            data = Uri.parse(uriString)
            putExtra("overlay", true)
            putExtra("callerId", context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}
