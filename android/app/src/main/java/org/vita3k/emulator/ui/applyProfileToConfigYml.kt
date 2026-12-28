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
