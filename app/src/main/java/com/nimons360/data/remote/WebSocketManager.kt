package com.nimons360.data.remote

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.nimons360.data.model.ws.MemberPresenceUpdatedPayload
import com.nimons360.data.model.ws.UpdatePresencePayload
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import android.util.Log
class WebSocketManager(
    private val endpoint: String, // wss://mad.labpro.hmif.dev/ws/live
    private val bearerTokenProvider: suspend () -> String
) {
    sealed class Event {
        data class MemberUpdated(val data: MemberPresenceUpdatedPayload, val serverTs: String) : Event()
        object Connected : Event()
        object Disconnected : Event()
        data class Error(val message: String) : Event()
    }

    private val client = OkHttpClient.Builder()
        .pingInterval(20, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private val gson = Gson()
    private var webSocket: WebSocket? = null
    private val isConnected = AtomicBoolean(false)

    private val _events = MutableSharedFlow<Event>(
        replay = 0,
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val events: SharedFlow<Event> = _events

    fun isSocketConnected(): Boolean = isConnected.get()

    suspend fun connect() {
        // supaya tidak duplicate
        disconnect()

        val token = bearerTokenProvider()
        val req = Request.Builder()
            .url(endpoint)
            .addHeader("Authorization", "Bearer $token")
            .build()

        webSocket = client.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                isConnected.set(true)
                _events.tryEmit(Event.Connected)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                Log.d("WebSocketManager", "Raw message: $text")
                handleIncomingSafely(text)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                isConnected.set(false)
                _events.tryEmit(Event.Disconnected)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                isConnected.set(false)
                val message = buildString {
                    append(t.message ?: "Unknown ws error")
                    if (response != null) append(" (http=${response.code})")
                }
                _events.tryEmit(Event.Error(message))
                _events.tryEmit(Event.Disconnected)
            }
        })
    }

    fun disconnect() {
        isConnected.set(false)
        webSocket?.close(1000, "Client close")
        webSocket = null
    }

    fun sendPing(timestampIso: String): Boolean {
        if (!isConnected.get()) return false

        val envelope = JsonObject().apply {
            addProperty("type", "ping")
            add("payload", JsonObject())
            addProperty("timestamp", timestampIso)
        }
        return webSocket?.send(envelope.toString()) == true
    }

    fun sendUpdatePresence(payload: UpdatePresencePayload, timestampIso: String): Boolean {
        if (!isConnected.get()) return false

        val envelope = JsonObject().apply {
            addProperty("type", "update_presence")
            add("payload", gson.toJsonTree(payload))
            addProperty("timestamp", timestampIso)
        }
        return webSocket?.send(envelope.toString()) == true
    }

    private fun handleIncomingSafely(raw: String) {
        try {
            val root = gson.fromJson(raw, JsonObject::class.java) ?: return
            val type = root.get("type")?.asString ?: return
            val ts = root.get("timestamp")?.asString ?: ""
            val payload = root.getAsJsonObject("payload") ?: JsonObject()

            when (type) {
                "pong" -> Unit
                "member_presence_updated" -> {
                    val data = gson.fromJson(payload, MemberPresenceUpdatedPayload::class.java)
                    _events.tryEmit(Event.MemberUpdated(data, ts))
                }
            }
        } catch (e: Exception) {
            _events.tryEmit(Event.Error("Failed to parse incoming ws message: ${e.message}"))
        }
    }
}