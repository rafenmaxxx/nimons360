package com.nimons360.data.provider

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager

data class DeviceStatusSnapshot(
    val batteryLevel: Int,
    val isCharging: Boolean,
    val internetStatus: String // "wifi" | "mobile"
)

class DeviceStatusProvider(private val context: Context) {

    fun snapshot(): DeviceStatusSnapshot {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val batteryLevel = readBatteryLevel(batteryIntent)
        val isCharging = readIsCharging(batteryIntent)
        val internetStatus = readInternetStatus()

        return DeviceStatusSnapshot(
            batteryLevel = batteryLevel,
            isCharging = isCharging,
            internetStatus = internetStatus
        )
    }

    private fun readBatteryLevel(batteryIntent: Intent?): Int {
        if (batteryIntent == null) return 0
        val level = batteryIntent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = batteryIntent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        if (level < 0 || scale <= 0) return 0
        return ((level * 100f) / scale).toInt().coerceIn(0, 100)
    }

    private fun readIsCharging(batteryIntent: Intent?): Boolean {
        if (batteryIntent == null) return false
        val status = batteryIntent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        return status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
    }

    private fun readInternetStatus(): String {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return "mobile"
        val caps = cm.getNetworkCapabilities(network) ?: return "mobile"

        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "wifi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "mobile"
            else -> "mobile"
        }
    }
}