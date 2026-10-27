package com.example.dynamic_island.producers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.telephony.TelephonyManager
import android.util.Log
import com.example.dynamic_island.state.IslandEventManager
import com.example.dynamic_island.state.PillContent

/**
 * Universal System Event Receiver.
 * Listens for system-level triggers:
 * - Battery charging state & percentage
 * - Phone call incoming / off-hook / idle
 */
class SystemEventReceiver(
    private val context: Context,
    private val eventManager: IslandEventManager
) : BroadcastReceiver() {

    companion object {
        private const val TAG = "SystemEventReceiver"
    }

    private var isRegistered = false

    fun register() {
        if (isRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(TelephonyManager.ACTION_PHONE_STATE_CHANGED)
        }
        // RECEIVER_NOT_EXPORTED: this receiver only listens for protected
        // system broadcasts, so it must never accept broadcasts from other apps.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(this, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            context.registerReceiver(this, filter)
        }
        isRegistered = true
        Log.d(TAG, "Registered SystemEventReceiver")
    }

    fun unregister() {
        if (!isRegistered) return
        try {
            context.unregisterReceiver(this)
            isRegistered = false
            Log.d(TAG, "Unregistered SystemEventReceiver")
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onReceive(ctx: Context?, intent: Intent?) {
        intent ?: return
        when (intent.action) {
            Intent.ACTION_POWER_CONNECTED -> {
                val batteryLevel = getBatteryLevel(ctx)
                eventManager.onChargingEvent(
                    PillContent.Charging(
                        batteryLevel = batteryLevel,
                        isFastCharging = false,
                        chargingType = "Charging"
                    )
                )
            }

            Intent.ACTION_BATTERY_CHANGED -> {
                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                        status == BatteryManager.BATTERY_STATUS_FULL
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                val batteryPct = if (level >= 0 && scale > 0) (level * 100 / scale) else level

                val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1)
                val isFast = plugged == BatteryManager.BATTERY_PLUGGED_AC ||
                        plugged == BatteryManager.BATTERY_PLUGGED_WIRELESS

                if (isCharging && batteryPct >= 0) {
                    // Update charging if active
                }
            }

            TelephonyManager.ACTION_PHONE_STATE_CHANGED -> {
                val stateStr = intent.getStringExtra(TelephonyManager.EXTRA_STATE)
                val incomingNumber = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER) ?: "Unknown"

                when (stateStr) {
                    TelephonyManager.EXTRA_STATE_RINGING -> {
                        eventManager.onCallUpdated(
                            PillContent.Call(
                                callerName = incomingNumber,
                                callerNumber = incomingNumber,
                                isIncoming = true,
                                isOngoing = false
                            )
                        )
                    }
                    TelephonyManager.EXTRA_STATE_OFFHOOK -> {
                        eventManager.onCallUpdated(
                            PillContent.Call(
                                callerName = incomingNumber,
                                callerNumber = incomingNumber,
                                isIncoming = false,
                                isOngoing = true
                            )
                        )
                    }
                    TelephonyManager.EXTRA_STATE_IDLE -> {
                        eventManager.onCallUpdated(null)
                    }
                }
            }
        }
    }

    private fun getBatteryLevel(ctx: Context?): Int {
        ctx ?: return 80
        val batteryIntent = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        return if (level >= 0 && scale > 0) (level * 100 / scale) else 80
    }
}
