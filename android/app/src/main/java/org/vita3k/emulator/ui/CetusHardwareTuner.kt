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
        val recommendedMode: String,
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

        return when {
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
            fun applyProfileToConfigYml(
        context: Context,
        mode: String,
        resolutionScale: Float,
        targetFps: Int,
        smartFrameSkip: Boolean,
        heavyPassSkip: Boolean
    ) {
        try {
            val extDir = context.getExternalFilesDir(null)
            val candidates = listOfNotNull(
                extDir?.let { java.io.File(it, "vita/config.yml") },
                extDir?.let { java.io.File(it, "config.yml") },
                java.io.File(context.filesDir, "vita/config.yml"),
                java.io.File(context.filesDir, "config.yml")
            )
            val configFile = candidates.firstOrNull { it.exists() }
                ?: extDir?.let { java.io.File(it, "vita/config.yml").apply { parentFile?.mkdirs() } }
                ?: return

            val lines = if (configFile.exists()) configFile.readLines().toMutableList() else mutableListOf()

            fun setYamlKey(key: String, value: String) {
                val idx = lines.indexOfFirst { it.trimStart().startsWith("$key:") }
                if (idx >= 0) {
                    lines[idx] = "$key: $value"
                } else {
                    lines.add("$key: $value")
                }
            }

            setYamlKey("resolution-multiplier", resolutionScale.toString())
            setYamlKey("disable-surface-sync", "true")
            setYamlKey("v-sync", "false")
            setYamlKey("ngs-enable", "true")
            setYamlKey("turbo-mode", if (mode == "LEVE") "false" else "true")
            setYamlKey("cetus-target-fps", targetFps.toString())
            setYamlKey("cetus-smart-frameskip", smartFrameSkip.toString())
            setYamlKey("cetus-heavy-pass-skip", heavyPassSkip.toString())
            setYamlKey("cetus-ram-limit-mb", "1100")

            configFile.writeText(lines.joinToString("\n") + "\n")
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    }
}
