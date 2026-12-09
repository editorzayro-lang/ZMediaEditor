package com.example.engine.video

import android.app.ActivityManager
import android.content.Context
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaFormat
import android.os.Build
import android.os.PowerManager
import android.os.StatFs
import com.example.domain.model.DeviceCapabilities

object DeviceCapabilityInspector {

    fun inspect(context: Context): DeviceCapabilities {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)

        val totalRamMb = memInfo.totalMem / (1024L * 1024L)
        val availRamMb = memInfo.availMem / (1024L * 1024L)
        val cpuCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)

        var supportsHevc = false
        var supports4k = false
        var maxWidth = 1920
        var maxHeight = 1080

        try {
            val codecList = MediaCodecList(MediaCodecList.REGULAR_CODECS)
            for (info in codecList.codecInfos) {
                if (!info.isEncoder) continue
                for (type in info.supportedTypes) {
                    if (type.equals(MediaFormat.MIMETYPE_VIDEO_HEVC, ignoreCase = true)) {
                        supportsHevc = true
                        check4kSupport(info, type)?.let { (w, h) ->
                            if (w >= 3840) supports4k = true
                            if (w > maxWidth) maxWidth = w
                            if (h > maxHeight) maxHeight = h
                        }
                    } else if (type.equals(MediaFormat.MIMETYPE_VIDEO_AVC, ignoreCase = true)) {
                        check4kSupport(info, type)?.let { (w, h) ->
                            if (w >= 3840) supports4k = true
                            if (w > maxWidth) maxWidth = w
                            if (h > maxHeight) maxHeight = h
                        }
                    }
                }
            }
        } catch (_: Throwable) {
            // Fallback safe defaults on restricted environments (e.g. Robolectric)
        }

        val stat = StatFs(context.filesDir.absolutePath)
        val freeStorageMb = (stat.availableBlocksLong * stat.blockSizeLong) / (1024L * 1024L)

        val lowMem = totalRamMb < 4096 || memInfo.lowMemory
        val tier = when {
            totalRamMb >= 7500 && cpuCores >= 8 -> "High-Performance Studio"
            totalRamMb >= 4096 -> "Balanced Mobile"
            else -> "Low-Memory Safe Mode"
        }

        return DeviceCapabilities(
            totalRamMb = totalRamMb,
            availableRamMb = availRamMb,
            cpuCores = cpuCores,
            supportsHevcEncode = supportsHevc,
            supports4kEncode = supports4k,
            maxSupportedWidth = maxWidth.coerceAtMost(3840),
            maxSupportedHeight = maxHeight.coerceAtMost(2160),
            freeStorageMb = freeStorageMb,
            performanceTier = tier,
            lowMemoryModeRecommended = lowMem
        )
    }

    private fun check4kSupport(info: MediaCodecInfo, mime: String): Pair<Int, Int>? {
        return try {
            val caps = info.getCapabilitiesForType(mime)
            val vc = caps.videoCapabilities ?: return null
            val upperW = vc.supportedWidths.upper
            val upperH = vc.supportedHeights.upper
            upperW to upperH
        } catch (_: Throwable) {
            null
        }
    }

    fun getThermalStatusLabel(context: Context): String {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return "Normal"
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        return when (pm.currentThermalStatus) {
            PowerManager.THERMAL_STATUS_NONE,
            PowerManager.THERMAL_STATUS_LIGHT -> "Cool & Optimal"
            PowerManager.THERMAL_STATUS_MODERATE -> "Warm (Auto-Throttling Ready)"
            PowerManager.THERMAL_STATUS_SEVERE,
            PowerManager.THERMAL_STATUS_CRITICAL -> "Hot (Recommend Cooling Pause)"
            else -> "Optimal"
        }
    }
}
