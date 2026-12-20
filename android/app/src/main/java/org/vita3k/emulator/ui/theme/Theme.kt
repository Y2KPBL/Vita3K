package org.vita3k.emulator.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowInsetsControllerCompat

private val AppBackgroundColor = Color(0xFF0A1120)
private val AppTopBarColor = Color(0xFF111C33)

private val AppColorScheme = darkColorScheme(
    primary = Color(0xFF3B82F6),
    onPrimary = Color(0xFF04132C),
    primaryContainer = Color(0xFF1D4ED8),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFF60A5FA),
    onSecondary = Color(0xFF0A1120),
    secondaryContainer = Color(0xFF1E293B),
    onSecondaryContainer = Color(0xFFE2E8F0),
    tertiary = Color(0xFF38BDF8),
    onTertiary = Color(0xFF0A1120),
    background = AppBackgroundColor,
    onBackground = Color(0xFFE8EEF7),
    surface = AppTopBarColor,
    onSurface = Color(0xFFE8EEF7),
    surfaceVariant = Color(0xFF16233E),
    onSurfaceVariant = Color(0xFF94A3B8),
    surfaceContainerHigh = Color(0xFF131F38),
    surfaceContainerHighest = Color(0xFF1B2B4B),
    outline = Color(0xFF334155),
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF1A0000)
)

@Composable
@Suppress("DEPRECATION")
fun Vita3KTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        val transparentSystemBar = Color.Transparent.toArgb()
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = transparentSystemBar
            window.navigationBarColor = transparentSystemBar
            WindowInsetsControllerCompat(window, view).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = false
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isStatusBarContrastEnforced = false
                window.isNavigationBarContrastEnforced = false
            }
        }
    }

    MaterialTheme(
        colorScheme = AppColorScheme,
        content = content
    )
}

/**
 * A fraction in [0, 1] that is used uniformly for all modal scrim / dialog dim effects.
 * Apply it to:
 *   - ModalBottomSheet via `scrimColor = Color.Black.copy(alpha = SCRIM_ALPHA)`
 *   - Dialog / AlertDialog via [ApplyDialogDim]
 */
const val SCRIM_ALPHA = 0.4f

/**
 * Must be called inside a Dialog or AlertDialog composable scope to reduce the system dim amount
 * to the app-wide [SCRIM_ALPHA] value. Place it at the beginning of the dialog's content lambda.
 */
@Composable
fun ApplyDialogDim() {
    val view = LocalView.current
    if (!view.isInEditMode) {
        // Check both the view itself and its parent — Compose's Dialog sets DialogWindowProvider
        // on the DialogLayout (the direct parent of the composable view tree), but the exact
        // position in the hierarchy can vary by API level and Material3 version.
        DisposableEffect(Unit) {
            val provider = (view as? DialogWindowProvider)
                ?: (view.parent as? DialogWindowProvider)
            provider?.window?.setDimAmount(SCRIM_ALPHA)
            onDispose {}
        }
    }
}
