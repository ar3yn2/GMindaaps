package app.gmaaps.core.ui.compose

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.view.Display
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import app.gmaaps.core.interfaces.di.MetroMemberInjector

/**
 * It lives here rather than beside `MetroBroadcastReceiver` and `MetroService` in `:core:objects`,
 * because AppCompat is a `:core:ui` dependency and adding it to `:core:objects` would buy nothing.
 * A missing binding fails loudly here too - see `MetroAndroidEntryPoints` for why.
 */
abstract class MetroAppCompatActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        val application = applicationContext
        check(application is MetroMemberInjector) {
            "Application does not implement MetroMemberInjector, so ${this::class.java.name} cannot be injected"
        }
        check(application.injectMembers(this)) {
            "No Metro binding for ${this::class.java.name}. Add a @Provides @IntoMap @ClassKey entry for it."
        }

        // Set window flags BEFORE super.onCreate to ensure they take effect early
        setupWindowForHighRefreshRate()

        super.onCreate(savedInstanceState)
        requestHighRefreshRate()
    }

    /**
     * Configure window for proper frame pacing and high refresh rate support.
     */
    @Suppress("DEPRECATION")
    private fun setupWindowForHighRefreshRate() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return

        // Remove any OEM-imposed animation scaling by clearing legacy flags
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS)
        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION)
    }

    /**
     * Request the highest available refresh rate display mode (120Hz+).
     * Some OEMs (OPPO/ColorOS, Xiaomi/MiUI) throttle apps to 60fps or lower unless explicitly told otherwise.
     */
    @Suppress("DEPRECATION")
    private fun requestHighRefreshRate() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        
        val displayManager = getSystemService(Context.DISPLAY_SERVICE) as android.hardware.display.DisplayManager
        val defaultDisplay = displayManager.getDisplay(Display.DEFAULT_DISPLAY) ?: return

        try {
            // Get available display modes via reflection (KMP Display wrapper may not expose displayModes)
            val displayClass = defaultDisplay.javaClass
            val getDisplayModesMethod = displayClass.getMethod("getDisplayModes")
            @Suppress("UNCHECKED_CAST")
            val modes: Array<out Display.Mode> = 
                getDisplayModesMethod.invoke(defaultDisplay) as Array<out Display.Mode>

            var preferredMode: Display.Mode? = null
            for (mode in modes) {
                if (preferredMode == null || mode.refreshRate > preferredMode.refreshRate) {
                    preferredMode = mode
                }
            }

            if (preferredMode != null) {
                // Method 1: DisplayManager.setPreferredDisplayMode (Android 9+)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    try {
                        displayManager::class.java.getMethod(
                            "setPreferredDisplayMode",
                            Display.Mode::class.java
                        ).invoke(displayManager, preferredMode)
                    } catch (_: Exception) {}
                }

                // Method 2: Display.setPreferredDisplayMode (Android 8+)
                try {
                    displayClass.getMethod(
                        "setPreferredDisplayMode",
                        Display.Mode::class.java
                    ).invoke(defaultDisplay, preferredMode)
                } catch (_: Exception) {}

                // Method 3: Set via window attributes for maximum OEM compatibility
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    try {
                        val attrs = window.attributes
                        attrs.preferredDisplayModeId = preferredMode.modeId
                        window.attributes = attrs
                    } catch (_: Exception) {}
                }
            }
        } catch (e: Exception) {
            // Reflection failed - display modes not available on this device, that's fine
        }
    }
}
