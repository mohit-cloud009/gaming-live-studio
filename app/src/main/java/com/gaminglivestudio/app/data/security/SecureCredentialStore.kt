package com.gaminglivestudio.app.data.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.gaminglivestudio.app.domain.model.PlatformCredential
import com.gaminglivestudio.app.domain.model.StreamingPlatform

class SecureCredentialStore(context: Context) {

    private val prefs: SharedPreferences = createEncryptedPrefs(context)

    private fun createEncryptedPrefs(context: Context): SharedPreferences {
        return try {
            val masterKey = MasterKey.Builder(context.applicationContext)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                context.applicationContext,
                "gaming_live_studio_secure_creds",
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (e: Exception) {
            // Fallback only if Android Keystore is unavailable on certain emulators
            context.applicationContext.getSharedPreferences(
                "gaming_live_studio_creds_fallback",
                Context.MODE_PRIVATE
            )
        }
    }

    fun savePlatformConfig(
        platform: StreamingPlatform,
        rtmpUrl: String,
        streamKey: String?
    ) {
        prefs.edit().apply {
            putString(urlKey(platform), rtmpUrl.trim())
            if (streamKey != null) {
                putString(streamKeyName(platform), streamKey.trim())
            }
            apply()
        }
    }

    fun getRtmpUrl(platform: StreamingPlatform): String {
        val stored = prefs.getString(urlKey(platform), null)
        return if (!stored.isNullOrBlank()) stored else platform.defaultRtmpUrl
    }

    fun getStreamKey(platform: StreamingPlatform): String {
        return prefs.getString(streamKeyName(platform), "") ?: ""
    }

    fun getFullRtmpTarget(platform: StreamingPlatform): String? {
        val baseUrl = getRtmpUrl(platform).trimEnd('/')
        val key = getStreamKey(platform).trim()
        if (baseUrl.isBlank() || key.isBlank()) return null
        return "$baseUrl/$key"
    }

    fun getPlatformCredentialSummary(platform: StreamingPlatform): PlatformCredential {
        val url = getRtmpUrl(platform)
        val key = getStreamKey(platform)
        return PlatformCredential(
            platform = platform,
            rtmpUrl = url,
            maskedStreamKey = maskKey(key),
            hasStreamKey = key.isNotBlank()
        )
    }

    fun saveYouTubeApiKey(apiKey: String) {
        prefs.edit().putString("youtube_api_key", apiKey.trim()).apply()
    }

    fun getYouTubeApiKey(): String {
        return prefs.getString("youtube_api_key", "") ?: ""
    }

    fun clearStreamKey(platform: StreamingPlatform) {
        prefs.edit().remove(streamKeyName(platform)).apply()
    }

    private fun urlKey(platform: StreamingPlatform) = "rtmp_url_${platform.name}"
    private fun streamKeyName(platform: StreamingPlatform) = "stream_key_${platform.name}"

    companion object {
        fun maskKey(raw: String): String {
            if (raw.isBlank()) return "Not configured"
            if (raw.length <= 4) return "••••"
            return "••••••••••••" + raw.takeLast(4)
        }
    }
}
