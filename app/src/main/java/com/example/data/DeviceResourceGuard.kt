package com.example.data

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager

enum class DeviceThermalTier {
    COOL,
    WARM,
    THROTTLING,
}

data class RenderSafetyProfile(
    val availableRamMb: Long,
    val isLowMemory: Boolean,
    val thermalTier: DeviceThermalTier,
    val batteryTempCelsius: Float,
    val useChunkedRendering: Boolean,
    val segmentDurationMs: Long,
    val maxOutputLongEdgePx: Int,
    val cooldownPauseMs: Long,
    val summaryLabel: String,
)

/**
 * System #4 (Part A): Hardware RAM & Thermal Guard.
 *
 * Inspects real Android RAM pressure ([ActivityManager.MemoryInfo]), [PowerManager] thermal status
 * (API 29+), and battery temperature to select safe chunked segment lengths, prevent 4GB/6GB
 * mid-range OOM crashes on long exports, and insert brief cooling pauses if the SoC warms up.
 */
object DeviceResourceGuard {

    fun evaluateRenderSafety(
        context: Context,
        totalTimelineDurationMs: Long,
    ): RenderSafetyProfile {
        val appContext = context.applicationContext
        val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        val hasMem = runCatching { am?.getMemoryInfo(memInfo) }.isSuccess
        val availMb = if (hasMem) (memInfo.availMem / (1024L * 1024L)) else 1024L
        val isLowMem = hasMem && (memInfo.lowMemory || availMb < 650L)

        val powerThermal = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val pm = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
            when (pm?.currentThermalStatus ?: PowerManager.THERMAL_STATUS_NONE) {
                PowerManager.THERMAL_STATUS_NONE,
                PowerManager.THERMAL_STATUS_LIGHT -> DeviceThermalTier.COOL
                PowerManager.THERMAL_STATUS_MODERATE -> DeviceThermalTier.WARM
                else -> DeviceThermalTier.THROTTLING
            }
        } else {
            DeviceThermalTier.COOL
        }

        val batteryIntent = runCatching {
            appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 300) ?: 300
        val batteryTempC = tempTenths / 10f

        val effectiveThermal = when {
            powerThermal == DeviceThermalTier.THROTTLING || batteryTempC >= 43.5f -> DeviceThermalTier.THROTTLING
            powerThermal == DeviceThermalTier.WARM || batteryTempC >= 39.5f -> DeviceThermalTier.WARM
            else -> DeviceThermalTier.COOL
        }

        return computeProfileFromMetrics(
            totalTimelineDurationMs = totalTimelineDurationMs,
            availableRamMb = availMb,
            isLowMemory = isLowMem,
            thermalTier = effectiveThermal,
            batteryTempCelsius = batteryTempC,
        )
    }

    fun computeProfileFromMetrics(
        totalTimelineDurationMs: Long,
        availableRamMb: Long,
        isLowMemory: Boolean,
        thermalTier: DeviceThermalTier,
        batteryTempCelsius: Float = 32f,
    ): RenderSafetyProfile {
        val segmentDurationMs = when {
            isLowMemory || availableRamMb < 650L || thermalTier == DeviceThermalTier.THROTTLING -> 45_000L
            thermalTier == DeviceThermalTier.WARM || availableRamMb < 1_100L -> 60_000L
            else -> 75_000L
        }
        val shouldChunk = totalTimelineDurationMs > 80_000L ||
            (totalTimelineDurationMs > 45_000L && (isLowMemory || thermalTier == DeviceThermalTier.THROTTLING))

        val maxLongEdge = when {
            isLowMemory || thermalTier == DeviceThermalTier.THROTTLING -> 1280 // 720p guard
            else -> 1920 // Full HD
        }

        val cooldownMs = when (thermalTier) {
            DeviceThermalTier.COOL -> if (isLowMemory) 400L else 0L
            DeviceThermalTier.WARM -> 900L
            DeviceThermalTier.THROTTLING -> 1_800L
        }

        val label = buildString {
            append(if (shouldChunk) "Chunked ${segmentDurationMs / 1000L}s" else "Single-Pass")
            append(" • RAM ${availableRamMb}MB")
            when (thermalTier) {
                DeviceThermalTier.COOL -> append(" • Cool")
                DeviceThermalTier.WARM -> append(" • Warm Guard")
                DeviceThermalTier.THROTTLING -> append(" • Thermal Safe (720p)")
            }
        }

        return RenderSafetyProfile(
            availableRamMb = availableRamMb,
            isLowMemory = isLowMemory,
            thermalTier = thermalTier,
            batteryTempCelsius = batteryTempCelsius,
            useChunkedRendering = shouldChunk,
            segmentDurationMs = segmentDurationMs,
            maxOutputLongEdgePx = maxLongEdge,
            cooldownPauseMs = cooldownMs,
            summaryLabel = label,
        )
    }
}
