package org.vita3k.emulator.ui

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File

object CetusProfileManager {
    val avatarRevision = mutableStateOf(0)

    fun getAvatarFile(context: Context): File {
        return File(context.filesDir, "cetus_user_avatar.jpg")
    }

    fun saveAvatarFromUri(context: Context, uri: Uri): Boolean {
        return try {
            val destFile = getAvatarFile(context)
            context.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            avatarRevision.value++
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun loadAvatarBitmap(context: Context): ImageBitmap? {
        val file = getAvatarFile(context)
        return if (file.exists()) {
            try {
                BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
            } catch (e: Exception) {
                null
            }
        } else {
            null
        }
    }

    data class LevelProgress(
        val level: Int,
        val totalXp: Int,
        val progressFraction: Float
    )

    fun calculateLevelFromTrophies(
        bronze: Int,
        silver: Int,
        gold: Int,
        platinum: Int
    ): LevelProgress {
        val totalXp = (bronze * 15) + (silver * 30) + (gold * 90) + (platinum * 180)
        val rawLevel = (totalXp / 250) + 1
        val level = rawLevel.coerceIn(1, 100)
        val xpInCurrentLevel = totalXp % 250
        val fraction = if (level >= 100) 1.0f else (xpInCurrentLevel / 250f).coerceIn(0.05f, 1.0f)

        return LevelProgress(
            level = level,
            totalXp = totalXp,
            progressFraction = fraction
        )
    }
}
