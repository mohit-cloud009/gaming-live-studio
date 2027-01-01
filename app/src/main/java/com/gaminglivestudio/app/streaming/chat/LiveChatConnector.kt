package com.gaminglivestudio.app.streaming.chat

import com.gaminglivestudio.app.domain.model.ChatMessage
import com.gaminglivestudio.app.domain.model.StreamingPlatform
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.Socket
import java.net.URL
import java.util.UUID

/**
 * Connects to official platform live chat endpoints:
 * - Twitch: Anonymous read-only IRC over TCP (irc.chat.twitch.tv:6667)
 * - YouTube Live: YouTube Data API v3 liveChatMessages.list polling (requires API key + liveChatId)
 */
class LiveChatConnector {

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _connectionStatus = MutableStateFlow("Disconnected")
    val connectionStatus: StateFlow<String> = _connectionStatus.asStateFlow()

    private var chatJob: Job? = null

    fun connectTwitchIrc(scope: CoroutineScope, channelName: String) {
        disconnect()
        val channel = channelName.trim().lowercase().removePrefix("#")
        if (channel.isBlank()) {
            _connectionStatus.value = "Enter a Twitch channel name to connect chat"
            return
        }

        chatJob = scope.launch(Dispatchers.IO) {
            _connectionStatus.value = "Connecting to Twitch #$channel..."
            var socket: Socket? = null
            try {
                socket = Socket("irc.chat.twitch.tv", 6667)
                val writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream()))
                val reader = BufferedReader(InputStreamReader(socket.getInputStream()))

                val anonNick = "justinfan${(10000..99999).random()}"
                writer.write("NICK $anonNick\r\n")
                writer.write("JOIN #$channel\r\n")
                writer.flush()

                _connectionStatus.value = "Connected to Twitch #$channel"

                while (isActive) {
                    val line = reader.readLine() ?: break
                    if (line.startsWith("PING")) {
                        writer.write("PONG :tmi.twitch.tv\r\n")
                        writer.flush()
                    } else if (line.contains("PRIVMSG")) {
                        parseTwitchPrivMsg(line)?.let { msg ->
                            appendMessage(msg)
                        }
                    }
                }
            } catch (e: Exception) {
                _connectionStatus.value = "Twitch chat error: ${e.message ?: "Disconnected"}"
            } finally {
                try {
                    socket?.close()
                } catch (_: Exception) {
                }
            }
        }
    }

    fun connectYouTubeChat(scope: CoroutineScope, liveChatId: String, apiKey: String) {
        disconnect()
        if (liveChatId.isBlank() || apiKey.isBlank()) {
            _connectionStatus.value = "Requires YouTube Data API v3 Key & LiveChatId"
            return
        }

        chatJob = scope.launch(Dispatchers.IO) {
            _connectionStatus.value = "Polling YouTube Live Chat..."
            var pageToken: String? = null
            while (isActive) {
                try {
                    val urlStr = buildString {
                        append("https://www.googleapis.com/youtube/v3/liveChat/messages")
                        append("?liveChatId=").append(liveChatId.trim())
                        append("&part=snippet,authorDetails")
                        append("&key=").append(apiKey.trim())
                        if (!pageToken.isNullOrBlank()) {
                            append("&pageToken=").append(pageToken)
                        }
                    }
                    val conn = URL(urlStr).openConnection() as HttpURLConnection
                    conn.requestMethod = "GET"
                    conn.connectTimeout = 8000
                    conn.readTimeout = 8000

                    if (conn.responseCode == 200) {
                        val body = conn.inputStream.bufferedReader().use { it.readText() }
                        val json = JSONObject(body)
                        pageToken = json.optString("nextPageToken", "").takeIf { it.isNotBlank() }
                        val pollMs = json.optLong("pollingIntervalMillis", 4000L).coerceAtLeast(2000L)
                        val items = json.optJSONArray("items")
                        if (items != null) {
                            for (i in 0 until items.length()) {
                                val item = items.getJSONObject(i)
                                val id = item.optString("id", UUID.randomUUID().toString())
                                val author = item.optJSONObject("authorDetails")
                                    ?.optString("displayName", "Viewer") ?: "Viewer"
                                val text = item.optJSONObject("snippet")
                                    ?.optString("displayMessage", "") ?: ""
                                if (text.isNotBlank()) {
                                    appendMessage(
                                        ChatMessage(
                                            id = id,
                                            username = author,
                                            message = text,
                                            platform = StreamingPlatform.YOUTUBE,
                                            timestampMillis = System.currentTimeMillis(),
                                            badgeColorHex = 0xFFFF3B5C
                                        )
                                    )
                                }
                            }
                        }
                        _connectionStatus.value = "Connected to YouTube Live Chat"
                        conn.disconnect()
                        delay(pollMs)
                    } else {
                        _connectionStatus.value = "YouTube API HTTP ${conn.responseCode}"
                        conn.disconnect()
                        delay(5000L)
                    }
                } catch (e: Exception) {
                    _connectionStatus.value = "YouTube chat error: ${e.message}"
                    delay(5000L)
                }
            }
        }
    }

    fun appendMessage(msg: ChatMessage) {
        _messages.update { current ->
            if (current.any { it.id == msg.id }) current
            else (current + msg).takeLast(50)
        }
    }

    fun clearMessages() {
        _messages.value = emptyList()
    }

    fun disconnect() {
        chatJob?.cancel()
        chatJob = null
        _connectionStatus.value = "Disconnected"
    }

    companion object {
        fun parseTwitchPrivMsg(rawLine: String): ChatMessage? {
            // Format: :user!user@user.tmi.twitch.tv PRIVMSG #channel :hello world
            val userEnd = rawLine.indexOf('!')
            val privIdx = rawLine.indexOf("PRIVMSG ")
            if (userEnd <= 1 || privIdx < 0) return null
            val username = rawLine.substring(1, userEnd)
            val msgStart = rawLine.indexOf(" :", privIdx)
            if (msgStart < 0 || msgStart + 2 >= rawLine.length) return null
            val text = rawLine.substring(msgStart + 2)
            return ChatMessage(
                id = "${System.nanoTime()}_$username",
                username = username,
                message = text,
                platform = StreamingPlatform.TWITCH,
                timestampMillis = System.currentTimeMillis(),
                badgeColorHex = 0xFF9146FF
            )
        }
    }
}
