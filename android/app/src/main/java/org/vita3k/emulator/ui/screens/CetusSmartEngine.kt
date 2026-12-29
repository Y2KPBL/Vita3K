package org.vita3k.emulator

import android.app.ActivityManager
import android.content.Context
import android.opengl.GLES20
import android.os.Build
import java.io.File

object CetusSmartEngine {

    enum class DeviceTier {
        TIJOLAO_ULTRA_LEVE, // 2-3 GB RAM, Mali-G52/G57 MP1, PowerVR, Helio G35/G81, Unisoc T606
        ENTRADA_2025,       // 4 GB RAM, Helio G85/G91, Snapdragon 680/685
        INTERMEDIARIO,      // 6-8 GB RAM, Helio G99, Dimensity 6100+/7020, Snapdragon 695/7s
        TOPO_DE_LINHA       // 8-16 GB RAM, Snapdragon 7+/8 Gen, Dimensity 8000/9000, Adreno 7xx
    }

    enum class GameWeight {
        LEVE,          // Alvo: 60 - 80 FPS
        MEDIO,         // Alvo: 50 - 67 FPS
        PESADO,        // Alvo: 39 - 48 FPS (Sem câmera lenta)
        SUPER_PESADO   // Alvo: 39 - 45 FPS (Escudo máximo anti-crash e anti-calor)
    }

    data class SmartProfile(
        val backend: String,             // "OpenGL" ou "Vulkan"
        val resolutionMultiplier: Float, // 0.40f até 1.25f
        val memoryMapping: String,       // "disabled" ou "native-buffer"
        val disableSurfaceSync: Boolean, // false em jogos sensíveis para evitar bugs gráficos
        val turboMode: Boolean,
        val vblankRate: Int,
        val screenFilter: String,        // "Linear" para não pixelar cenários
        val anisotropicFiltering: Int,
        val fxaa: Boolean,
        val shaderThreads: Int,
        val ramCleanupThresholdMb: Int,
        val enableCetusFlow: Boolean     // Desacopla física/tempo para zero câmera lenta
    )

    // Banco de Title IDs conhecidos (Expansível)
    private val gameWeightCatalog = mapOf(
        // SUPER PESADOS
        "PCSE00608" to GameWeight.SUPER_PESADO, // Resident Evil: Revelations 2 (USA)
        "PCSB00693" to GameWeight.SUPER_PESADO, // Resident Evil: Revelations 2 (EUR)
        "PCSE00383" to GameWeight.SUPER_PESADO, // Borderlands 2 (USA)
        "PCSB00534" to GameWeight.SUPER_PESADO, // Borderlands 2 (EUR)
        "PCSA00126" to GameWeight.SUPER_PESADO, // God of War Collection

        // PESADOS
        "PCSE00023" to GameWeight.PESADO,       // Mortal Kombat (USA)
        "PCSB00106" to GameWeight.PESADO,       // Mortal Kombat (EUR)
        "PCSA00029" to GameWeight.PESADO,       // Uncharted: Golden Abyss
        "PCSF00007" to GameWeight.PESADO,       // WipEout 2048

        // MÉDIOS
        "PCSE00277" to GameWeight.MEDIO,        // Rayman Legends (USA)
        "PCSB00360" to GameWeight.MEDIO,        // Rayman Legends (EUR)
        "PCSE00120" to GameWeight.MEDIO,        // Persona 4 Golden
        "PCSA00011" to GameWeight.MEDIO,        // Gravity Rush

        // LEVES
        "PCSE00268" to GameWeight.LEVE,         // Limbo
        "PCSE00757" to GameWeight.LEVE,         // Super Meat Boy
        "PCSE01116" to GameWeight.LEVE          // Undertale
    )

    // Jogos que dão bugs de cenário/luz se disable-surface-sync for ligado
    private val strictSurfaceSyncGames = setOf(
        "PCSE00023", "PCSB00106", // Mortal Kombat (evita arena piscando)
        "PCSE00608", "PCSB00693", // RE Revelations 2 (evita bug na lanterna e sombras)
        "PCSA00029"               // Uncharted
    )

    fun detectDeviceTier(context: Context): DeviceTier {
        val actManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        actManager.getMemoryInfo(memInfo)
        val totalRamGb = memInfo.totalMem / (1024.0 * 1024.0 * 1024.0)

        val gpu = try {
            (GLES20.glGetString(GLES20.GL_RENDERER) ?: Build.HARDWARE).lowercase()
        } catch (e: Exception) {
            Build.HARDWARE.lowercase()
        }

        val isWeakGpu = gpu.contains("powervr") ||
                gpu.contains("mali-g52") ||
                gpu.contains("mali-g57") ||
                gpu.contains("mali-t") ||
                gpu.contains("adreno (tm) 610")

        return when {
            totalRamGb <= 3.3 || (totalRamGb <= 4.3 && gpu.contains("powervr")) -> DeviceTier.TIJOLAO_ULTRA_LEVE
            totalRamGb <= 4.5 || isWeakGpu -> DeviceTier.ENTRADA_2025
            totalRamGb <= 8.2 && !gpu.contains("adreno (tm) 7") && !gpu.contains("immortalis") -> DeviceTier.INTERMEDIARIO
            else -> DeviceTier.TOPO_DE_LINHA
        }
    }

    fun detectGameWeight(titleId: String, gameFolder: File? = null): GameWeight {
        val cleanId = titleId.trim().uppercase()
        gameWeightCatalog[cleanId]?.let { return it }

        val sizeMb = gameFolder?.walkTopDown()?.filter { it.isFile }?.sumOf { it.length() }?.div(1024 * 1024) ?: 0L
        return when {
            sizeMb >= 2600 -> GameWeight.SUPER_PESADO
            sizeMb >= 1400 -> GameWeight.PESADO
            sizeMb >= 550  -> GameWeight.MEDIO
            else           -> GameWeight.LEVE
        }
    }
    
    @JvmStatic
    fun buildOptimalProfile(context: Context, titleId: String, gameFolder: File? = null): SmartProfile {
        val tier = detectDeviceTier(context)
        val weight = detectGameWeight(titleId, gameFolder)
        val gpu = try { (GLES20.glGetString(GLES20.GL_RENDERER) ?: "").lowercase() } catch (e: Exception) { "" }
        val isMaliOrPowerVr = gpu.contains("mali") || gpu.contains("powervr")

        val useOpenGlFallback = isMaliOrPowerVr &&
                (tier == DeviceTier.TIJOLAO_ULTRA_LEVE || tier == DeviceTier.ENTRADA_2025) &&
                (weight == GameWeight.PESADO || weight == GameWeight.SUPER_PESADO)

        val backend = if (useOpenGlFallback) "OpenGL" else "Vulkan"

        val safeDisableSurfaceSync = !strictSurfaceSyncGames.contains(titleId.uppercase()) &&
                (weight == GameWeight.LEVE || weight == GameWeight.MEDIO)

        val resolution = when (tier) {
            DeviceTier.TIJOLAO_ULTRA_LEVE -> when (weight) {
                GameWeight.LEVE -> 0.75f
                GameWeight.MEDIO -> 0.55f
                GameWeight.PESADO -> 0.45f
                GameWeight.SUPER_PESADO -> 0.40f
            }
            DeviceTier.ENTRADA_2025 -> when (weight) {
                GameWeight.LEVE -> 0.85f
                GameWeight.MEDIO -> 0.65f
                GameWeight.PESADO -> 0.50f
                GameWeight.SUPER_PESADO -> 0.45f
            }
            DeviceTier.INTERMEDIARIO -> when (weight) {
                GameWeight.LEVE -> 1.0f
                GameWeight.MEDIO -> 0.85f
                GameWeight.PESADO -> 0.70f
                GameWeight.SUPER_PESADO -> 0.60f
            }
            DeviceTier.TOPO_DE_LINHA -> when (weight) {
                GameWeight.LEVE -> 1.25f
                GameWeight.MEDIO -> 1.0f
                GameWeight.PESADO -> 1.0f
                GameWeight.SUPER_PESADO -> 0.85f
            }
        }

        val targetVblank = when (weight) {
            GameWeight.LEVE -> 80
            GameWeight.MEDIO -> 67
            GameWeight.PESADO -> 60
            GameWeight.SUPER_PESADO -> 60
        }

        val ramLimitMb = when (tier) {
            DeviceTier.TIJOLAO_ULTRA_LEVE -> 1150
            DeviceTier.ENTRADA_2025 -> 1350
            DeviceTier.INTERMEDIARIO -> 1700
            DeviceTier.TOPO_DE_LINHA -> 2400
        }

        return SmartProfile(
            backend = backend,
            resolutionMultiplier = resolution,
            memoryMapping = if (tier == DeviceTier.TIJOLAO_ULTRA_LEVE || tier == DeviceTier.ENTRADA_2025) "disabled" else "native-buffer",
            disableSurfaceSync = safeDisableSurfaceSync,
            turboMode = true,
            vblankRate = targetVblank,
            screenFilter = "Linear",
            anisotropicFiltering = 1,
            fxaa = false,
            shaderThreads = if (tier == DeviceTier.TIJOLAO_ULTRA_LEVE) 2 else 4,
            ramCleanupThresholdMb = ramLimitMb,
            enableCetusFlow = (weight == GameWeight.PESADO || weight == GameWeight.SUPER_PESADO)
        )
    }

    @JvmStatic
        fun applyToNativeEngine(context: Context, titleId: String, gameFolder: File? = null) {
        val profile = buildOptimalProfile(context, titleId, gameFolder)
        val baseConfig = NativeLib.getCustomConfig(titleId) ?: NativeLib.getDefaultConfig()

        val tunedConfig = baseConfig.copy().apply {
            backendRenderer = profile.backend
            resolutionMultiplier = profile.resolutionMultiplier
            memoryMapping = profile.memoryMapping
            disableSurfaceSync = profile.disableSurfaceSync
            turboMode = profile.turboMode
            vblankRate = profile.vblankRate
            screenFilter = "Bilinear"
            anisotropicFiltering = profile.anisotropicFiltering
            asyncPipelineCompilation = true
            shaderCache = true
            textureCache = true
            vSync = false
        }

        NativeLib.saveSettings(titleId, tunedConfig)
        NativeLib.setTargetFps(profile.vblankRate)
        NativeLib.setSmartFrameSkip(profile.enableCetusFlow)
        NativeLib.setVulkanHeavyPassSkip(profile.backend == "Vulkan" && profile.enableCetusFlow)
    }
}
