package com.gaminglivestudio.app.domain.recommender

import android.app.ActivityManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.gaminglivestudio.app.domain.model.BitratePreset
import com.gaminglivestudio.app.domain.model.NetworkQuality
import com.gaminglivestudio.app.domain.model.StreamFps
import com.gaminglivestudio.app.domain.model.StreamSettings
import com.gaminglivestudio.app.domain.model.VideoResolution

data class RecommendationResult(
    val settings: StreamSettings,
    val networkQuality: NetworkQuality,
    val reason: String
)

object StreamSettingsRecommender {

    fun recommendForDevice(context: Context): RecommendationResult {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(memInfo)
        val totalRamGb = memInfo.totalMem / (1024.0 * 1024.0 * 1024.0)
        val cpuCores = Runtime.getRuntime().availableProcessors()

        val (uploadKbps, networkQuality) = estimateNetworkUploadKbps(context)

        return computeRecommendation(
            totalRamGb = totalRamGb,
            cpuCores = cpuCores,
            estimatedUploadKbps = uploadKbps,
            networkQuality = networkQuality
        )
    }

    fun computeRecommendation(
        totalRamGb: Double,
        cpuCores: Int,
        estimatedUploadKbps: Int,
        networkQuality: NetworkQuality
    ): RecommendationResult {
        val isHighEnd = totalRamGb >= 7.0 && cpuCores >= 8
        val isMidRange = totalRamGb >= 3.5 && cpuCores >= 6

        val resolution: VideoResolution
        val fps: StreamFps
        val bitratePreset: BitratePreset

        when {
            estimatedUploadKbps >= 5000 && isHighEnd -> {
                resolution = VideoResolution.RES_1080P
                fps = StreamFps.FPS_60
                bitratePreset = BitratePreset.KBPS_4000
            }
            estimatedUploadKbps >= 3500 && (isHighEnd || isMidRange) -> {
                resolution = VideoResolution.RES_720P
                fps = StreamFps.FPS_60
                bitratePreset = BitratePreset.KBPS_3000
            }
            estimatedUploadKbps >= 2200 && isMidRange -> {
                resolution = VideoResolution.RES_720P
                fps = StreamFps.FPS_30
                bitratePreset = BitratePreset.KBPS_2000
            }
            estimatedUploadKbps >= 1200 -> {
                resolution = VideoResolution.RES_480P
                fps = StreamFps.FPS_30
                bitratePreset = BitratePreset.KBPS_1000
            }
            else -> {
                resolution = VideoResolution.RES_480P
                fps = StreamFps.FPS_24
                bitratePreset = BitratePreset.KBPS_500
            }
        }

        val reason = buildString {
            append("Detected ~${"%.1f".format(totalRamGb)} GB RAM, $cpuCores CPU cores, ")
            append("network ${networkQuality.label} (~${estimatedUploadKbps} Kbps up). ")
            append("Recommended ${resolution.label} @ ${fps.label}, ${bitratePreset.label}.")
        }

        return RecommendationResult(
            settings = StreamSettings(
                resolution = resolution,
                fps = fps,
                bitratePreset = bitratePreset,
                adaptiveBitrateEnabled = true,
                autoReconnectEnabled = true
            ),
            networkQuality = networkQuality,
            reason = reason
        )
    }

    fun estimateNetworkUploadKbps(context: Context): Pair<Int, NetworkQuality> {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return 2500 to NetworkQuality.GOOD
        val network = cm.activeNetwork ?: return 0 to NetworkQuality.OFFLINE
        val caps = cm.getNetworkCapabilities(network) ?: return 0 to NetworkQuality.OFFLINE

        if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
            return 0 to NetworkQuality.OFFLINE
        }

        val reportedUp = caps.linkUpstreamBandwidthKbps.coerceAtLeast(0)
        val estimated = if (reportedUp > 0) reportedUp else {
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) 6000 else 2500
        }

        val quality = when {
            estimated >= 6000 -> NetworkQuality.EXCELLENT
            estimated >= 3000 -> NetworkQuality.GOOD
            estimated >= 1500 -> NetworkQuality.FAIR
            estimated > 0 -> NetworkQuality.POOR
            else -> NetworkQuality.OFFLINE
        }
        return estimated to quality
    }
}
