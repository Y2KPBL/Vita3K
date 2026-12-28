package org.vita3k.emulator.ui

import android.app.ActivityManager
import android.content.Context
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.GLES20
import android.os.Build

object CetusHardwareTuner {

    data class DeviceProfileResult(
        val deviceName: String,
        val gpuName: String,
        val totalRamGb: Float,
        val recommendedMode: String, // "LEVE", "MEDIO" ou "PESADO"
        val resolutionScale: Float,
        val targetFps: Int,
        val smartFrameSkip: Boolean,
        val heavyPassSkip: Boolean,
        val isFallbackEstimate: Boolean
    )

    fun detectAndRecommend(context: Context): DeviceProfileResult {
        val deviceName = "${Build.MANUFACTURER} ${Build.MODEL}".trim()
        val gpuName = detectGpuRenderer()
        val totalRamGb = getTotalRamGb(context)
        val gpuLower = gpuName.lowercase()

        // 1. Perfis calibrados para GPUs conhecidas
        return when {
            // Poco C71 e aparelhos Mali-G57 / G52 / G31 / PowerVR de entrada
            gpuLower.contains("mali-g57") ||
            gpuLower.contains("mali-g52") ||
            gpuLower.contains("mali-g31") ||
            gpuLower.contains("powervr") ||
            totalRamGb <= 4.2f -> {
                DeviceProfileResult(
                    deviceName = deviceName,
                    gpuName = gpuName,
                    totalRamGb = totalRamGb,
                    recommendedMode = "LEVE",
                    resolutionScale = 0.50f,
                    targetFps = 65,
                    smartFrameSkip = true,
                    heavyPassSkip = true,
                    isFallbackEstimate = false
                )
            }

            // Intermediários (Mali-G68/G76/G77, Adreno 610/618/619/620/642L)
            gpuLower.contains("mali-g68") ||
            gpuLower.contains("mali-g76") ||
            gpuLower.contains("mali-g77") ||
            gpuLower.contains("adreno (tm) 61") ||
            gpuLower.contains("adreno (tm) 62") ||
            gpuLower.contains("adreno (tm) 64") -> {
                DeviceProfileResult(
                    deviceName = deviceName,
                    gpuName = gpuName,
                    totalRamGb = totalRamGb,
                    recommendedMode = "MEDIO",
                    resolutionScale = 0.75f,
                    targetFps = 65,
                    smartFrameSkip = false,
                    heavyPassSkip = true,
                    isFallbackEstimate = false
                )
            }

            // Topo de linha (Adreno 650/660/730/740/750, Mali-G78/G710/G715, Immortalis, Xclipse)
            gpuLower.contains("adreno (tm) 65") ||
            gpuLower.contains("adreno (tm) 66") ||
            gpuLower.contains("adreno (tm) 7") ||
            gpuLower.contains("mali-g78") ||
            gpuLower.contains("mali-g71") ||
            gpuLower.contains("immortalis") ||
            gpuLower.contains("xclipse") -> {
                DeviceProfileResult(
                    deviceName = deviceName,
                    gpuName = gpuName,
                    totalRamGb = totalRamGb,
                    recommendedMode = "PESADO",
                    resolutionScale = 1.00f,
                    targetFps = 95,
                    smartFrameSkip = false,
                    heavyPassSkip = false,
                    isFallbackEstimate = false
                )
            }

            // 2. Fallback inteligente para GPUs/aparelhos ainda não testados
            else -> {
                val cores = Runtime.getRuntime().availableProcessors()
                when {
                    totalRamGb >= 7.5f && cores >= 8 -> DeviceProfileResult(
                        deviceName = deviceName,
                        gpuName = gpuName,
                        totalRamGb = totalRamGb,
                        recommendedMode = "PESADO",
                        resolutionScale = 1.00f,
                        targetFps = 95,
                        smartFrameSkip = false,
                        heavyPassSkip = false,
                        isFallbackEstimate = true
                    )
                    totalRamGb >= 5.5f -> DeviceProfileResult(
                        deviceName = deviceName,
                        gpuName = gpuName,
                        totalRamGb = totalRamGb,
                        recommendedMode = "MEDIO",
                        resolutionScale = 0.75f,
                        targetFps = 65,
                        smartFrameSkip = false,
                        heavyPassSkip = true,
                        isFallbackEstimate = true
                    )
                    else -> DeviceProfileResult(
                        deviceName = deviceName,
                        gpuName = gpuName,
                        totalRamGb = totalRamGb,
                        recommendedMode = "LEVE",
                        resolutionScale = 0.50f,
                        targetFps = 65,
                        smartFrameSkip = true,
                        heavyPassSkip = true,
                        isFallbackEstimate = true
                    )
                }
            }
        }
    }

    private fun getTotalRamGb(context: Context): Float {
        return try {
            val actManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val memInfo = ActivityManager.MemoryInfo()
            actManager.getMemoryInfo(memInfo)
            memInfo.totalMem / (1024f * 1024f * 1024f)
        } catch (e: Exception) {
            4.0f
        }
    }

    private fun detectGpuRenderer(): String {
        return try {
            val display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            val version = IntArray(2)
            EGL14.eglInitialize(display, version, 0, version, 1)

            val configAttribs = intArrayOf(
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
                EGL14.EGL_NONE
            )
            val configs = arrayOfNulls<EGLConfig>(1)
            val numConfigs = IntArray(1)
            EGL14.eglChooseConfig(display, configAttribs, 0, configs, 0, 1, numConfigs, 0)

            val contextAttribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE)
            val eglContext = EGL14.eglCreateContext(display, configs[0], EGL14.EGL_NO_CONTEXT, contextAttribs, 0)
            val surfaceAttribs = intArrayOf(EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE)
            val eglSurface = EGL14.eglCreatePbufferSurface(display, configs[0], surfaceAttribs, 0)

            EGL14.eglMakeCurrent(display, eglSurface, eglSurface, eglContext)
            val renderer = GLES20.glGetString(GLES20.GL_RENDERER) ?: "GPU Desconhecida"

            EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            EGL14.eglDestroySurface(display, eglSurface)
            EGL14.eglDestroyContext(display, eglContext)
            EGL14.eglTerminate(display)
            renderer
        } catch (e: Exception) {
            Build.HARDWARE ?: "GPU Desconhecida"
        }
    }
}
