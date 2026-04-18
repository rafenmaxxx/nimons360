package com.nimons360.data.provider

import com.google.gson.JsonObject
import com.nimons360.data.model.ws.UpdatePresencePayload

data class PresenceSnapshot(
    val payload: UpdatePresencePayload,
    val timestampIso: String
)

class PresenceSnapshotProvider(
    private val locationProvider: LocationProvider,
    private val orientationProvider: OrientationProvider,
    private val deviceStatusProvider: DeviceStatusProvider,
    private val timeProvider: TimeProvider,
    private val currentUserNameProvider: () -> String
) {
    fun buildOrNull(): PresenceSnapshot? {
        val loc = locationProvider.location.value ?: return null
        val status = deviceStatusProvider.snapshot()

        val payload = UpdatePresencePayload(
            name = currentUserNameProvider(),
            latitude = loc.latitude,
            longitude = loc.longitude,
            rotation = orientationProvider.headingDeg.value,
            batteryLevel = status.batteryLevel,
            isCharging = status.isCharging,
            internetStatus = status.internetStatus,
            metadata = JsonObject()
        )

        return PresenceSnapshot(
            payload = payload,
            timestampIso = timeProvider.nowIsoUtc()
        )
    }
}