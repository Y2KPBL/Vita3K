package org.vita3k.emulator

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Debug
import kotlinx.coroutines.*

object CetusGuard {

    private var guardJob: Job? = null

    @JvmStatic
    fun startMonitoring(
        context: Context,
        ramThresholdMb: Int,
        onEmergencyRamCleanup: () -> Unit,
        onThermalThrottleAdjust: (newScaleFactor: Float) -> Unit
    ) {
        stopMonitoring()
        guardJob = CoroutineScope(Dispatchers.Default).launch {
            while (isActive) {
                delay(4000L) // Verifica a cada 4 segundos sem pesar na CPU

                // 1. Checagem de Temperatura da Bateria/SoC
                val tempCelsius = getDeviceTemperature(context)
                when {
                    tempCelsius >= 42.5f -> onThermalThrottleAdjust(0.85f) // Reduz 15% da escala para esfriar
                    tempCelsius >= 40.0f -> onThermalThrottleAdjust(0.92f) // Reduz 8% preventivamente
                    else -> onThermalThrottleAdjust(1.0f)                  // Temperatura fria: potência total
                }

                // 2. Checagem de RAM Real do Processo e do Sistema
                val usedPssMb = Debug.getPss() / 1024
                val actManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                val memInfo = ActivityManager.MemoryInfo()
                actManager.getMemoryInfo(memInfo)
                val freeSystemMb = memInfo.availMem / (1024 * 1024)

                if (usedPssMb >= ramThresholdMb || freeSystemMb < 450L) {
                    onEmergencyRamCleanup()
                }
            }
        }
    }

    @JvmStatic
    fun stopMonitoring() {
        guardJob?.cancel()
        guardJob = null
    }

    private fun getDeviceTemperature(context: Context): Float {
        return try {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val tempTenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 350) ?: 350
            tempTenths / 10.0f
        } catch (e: Exception) {
            35.0f
        }
    }
}
