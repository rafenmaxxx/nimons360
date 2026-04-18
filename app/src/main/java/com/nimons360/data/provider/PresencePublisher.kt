
package com.nimons360.data.provider

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat

import android.util.Log
import com.nimons360.data.remote.WebSocketManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

class PresencePublisher(
    private val appContext: Context,
    private val webSocketManager: WebSocketManager,
    private val presenceSnapshotProvider: PresenceSnapshotProvider,
    private val orientationProvider: OrientationProvider,
    private val locationProvider: LocationProvider,
    private val timeProvider: TimeProvider
) {

    interface Listener {
        fun onConnected() {}
        fun onDisconnected() {}
        fun onError(message: String) {}
        fun onMemberPresenceUpdated(event: WebSocketManager.Event.MemberUpdated) {}
    }

    private val started = AtomicBoolean(false)
    private val connecting = AtomicBoolean(false)

    private var senderJob: Job? = null
    private var eventJob: Job? = null
    private var reconnectJob: Job? = null

    private fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarse = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        return fine || coarse
    }
    fun start(scope: CoroutineScope, listener: Listener? = null) {
        if (!started.compareAndSet(false, true)) return

        orientationProvider.start()
        if (hasLocationPermission()) {
            try {
                locationProvider.start()
            } catch (se: SecurityException) {
                listener?.onError("Location permission denied at runtime: ${se.message}")
            }
        } else {
            listener?.onError("Location permission not granted")
        }

        eventJob = scope.launch {
            webSocketManager.events.collect { event ->
                Log.d("PresencePublisher", "WS event received: $event")
                when (event) {
                    is WebSocketManager.Event.Connected -> {
                        listener?.onConnected()

                        // kalau sudah connected hentikan loop reconnect aktif (jika ada)
                        reconnectJob?.cancel()
                        reconnectJob = null
                    }

                    is WebSocketManager.Event.Disconnected -> {
                        listener?.onDisconnected()
                        scheduleReconnect(scope, listener)
                    }

                    is WebSocketManager.Event.Error -> {
                        listener?.onError(event.message)
                    }

                    is WebSocketManager.Event.MemberUpdated -> {
                        listener?.onMemberPresenceUpdated(event)
                    }
                }
            }
        }

        // Initial connect
        scheduleReconnect(scope, listener, immediate = true)

        // Send loop 1 detik: hanya kirim saat connected
        senderJob = scope.launch {
            while (isActive && started.get()) {
                if (webSocketManager.isSocketConnected()) {
                    val snapshot = presenceSnapshotProvider.buildOrNull()
                    if (snapshot == null) {
                        val ok = webSocketManager.sendPing(timeProvider.nowIsoUtc())
                        if (!ok) Log.w(TAG, "Ping skipped/failed: socket unavailable")
                    } else {
                        val ok = webSocketManager.sendUpdatePresence(
                            snapshot.payload,
                            snapshot.timestampIso
                        )
                        if (!ok) Log.w(TAG, "Presence send skipped/failed: socket unavailable")
                    }
                } else {
                    // Tidak kirim apa pun jika belum connected.
                    // Reconnect di-handle oleh scheduleReconnect.
                }

                delay(1_000L)
            }
        }
    }

    fun stop() {
        if (!started.compareAndSet(true, false)) return

        reconnectJob?.cancel()
        reconnectJob = null

        senderJob?.cancel()
        senderJob = null

        eventJob?.cancel()
        eventJob = null

        connecting.set(false)

        orientationProvider.stop()
        locationProvider.stop()

        webSocketManager.disconnect()
    }

    private fun scheduleReconnect(
        scope: CoroutineScope,
        listener: Listener?,
        immediate: Boolean = false
    ) {
        if (!started.get()) return
        if (reconnectJob?.isActive == true) return

        reconnectJob = scope.launch {
            var backoffMs = if (immediate) 0L else 1_000L

            while (isActive && started.get()) {
                if (webSocketManager.isSocketConnected()) return@launch

                if (backoffMs > 0L) delay(backoffMs)

                val success = connectSafely(listener)
                if (success) return@launch

                backoffMs = if (backoffMs == 0L) 1_000L else (backoffMs * 2).coerceAtMost(30_000L)
            }
        }
    }

    private suspend fun connectSafely(listener: Listener?): Boolean {
        if (!started.get()) return false
        if (!connecting.compareAndSet(false, true)) return false

        return try {
            webSocketManager.connect()
            true
        } catch (t: Throwable) {
            listener?.onError(t.message ?: "Failed to connect websocket")
            false
        } finally {
            connecting.set(false)
        }
    }

    companion object {
        private const val TAG = "PresencePublisher"
    }
}