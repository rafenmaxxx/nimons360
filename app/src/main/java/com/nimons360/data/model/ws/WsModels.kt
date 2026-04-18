package com.nimons360.data.model.ws

import com.google.gson.JsonObject
import com.google.gson.annotations.SerializedName

data class WsEnvelope<T>(
    @SerializedName("type") val type: String,
    @SerializedName("payload") val payload: T,
    @SerializedName("timestamp") val timestamp: String
)

// Client -> Server
data class UpdatePresencePayload(
    @SerializedName("name") val name: String,
    @SerializedName("latitude") val latitude: Double,
    @SerializedName("longitude") val longitude: Double,
    @SerializedName("rotation") val rotation: Double, // 0..360
    @SerializedName("batteryLevel") val batteryLevel: Int,
    @SerializedName("isCharging") val isCharging: Boolean,
    @SerializedName("internetStatus") val internetStatus: String, // "wifi" | "mobile"
    @SerializedName("metadata") val metadata: JsonObject = JsonObject()
)

// Server -> Client
data class MemberPresenceUpdatedPayload(
    @SerializedName("userId") val userId: String,
    @SerializedName("email") val email: String?,
    @SerializedName("fullName") val fullName: String?,
    @SerializedName("latitude") val latitude: Double,
    @SerializedName("longitude") val longitude: Double,
    @SerializedName("rotation") val rotation: Double,
    @SerializedName("batteryLevel") val batteryLevel: Int,
    @SerializedName("isCharging") val isCharging: Boolean,
    @SerializedName("internetStatus") val internetStatus: String?,
    @SerializedName("metadata") val metadata: JsonObject?
)