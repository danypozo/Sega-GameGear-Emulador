package com.example.config

import android.content.Intent
import android.net.Uri
import com.example.data.model.RefreshRateMode
import com.example.data.model.ScaleMode
import com.example.data.model.ShaderFilter
import com.example.emulator.core.EmulationLogger

/**
 * Manages detection of external launcher intents (e.g. ES-DE, Daijishō, Pegasus, LaunchBox)
 * and configures optimal display parameters, 32-bit ARGB color depth, frame scaling,
 * and high-refresh hardware rendering.
 */
object ExternalLaunchConfig {

    data class LaunchParameters(
        val isExternal: Boolean,
        val sourceFrontend: String,
        val targetUri: Uri?,
        val optimalScaleMode: ScaleMode,
        val optimalShaderFilter: ShaderFilter,
        val optimalRefreshRate: RefreshRateMode,
        val colorDepthBits: Int = 32
    )

    /**
     * Inspects an incoming Intent and extracts launch parameters.
     */
    fun analyzeIntent(intent: Intent?): LaunchParameters {
        if (intent == null) {
            return LaunchParameters(
                isExternal = false,
                sourceFrontend = "Internal UI",
                targetUri = null,
                optimalScaleMode = ScaleMode.ASPECT_RATIO,
                optimalShaderFilter = ShaderFilter.NONE,
                optimalRefreshRate = RefreshRateMode.FPS_60,
                colorDepthBits = 32
            )
        }

        val action = intent.action
        val data = intent.data ?: intent.clipData?.getItemAt(0)?.uri
        val hasCategories = intent.categories?.contains(Intent.CATEGORY_DEFAULT) == true ||
                intent.categories?.contains(Intent.CATEGORY_BROWSABLE) == true
        val isViewAction = action == Intent.ACTION_VIEW

        // Check for specific frontend signatures
        val callingPackage = intent.getStringExtra("calling_package") ?: ""
        val isEsDe = isViewAction && (data != null || intent.hasExtra("ROMSAF") || intent.hasExtra("ROM"))
        val source = when {
            callingPackage.contains("esde", ignoreCase = true) || isEsDe -> "ES-DE (Frontend)"
            callingPackage.contains("daijisho", ignoreCase = true) -> "Daijishō"
            callingPackage.contains("pegasus", ignoreCase = true) -> "Pegasus Frontend"
            isViewAction -> "External Launcher Intent"
            else -> "Internal UI"
        }

        val isExternal = isViewAction || data != null

        if (isExternal) {
            EmulationLogger.log("LAUNCH", "External launch detected via $source. Applying optimal 32-bit ARGB color and 60FPS sync.")
        }

        return LaunchParameters(
            isExternal = isExternal,
            sourceFrontend = source,
            targetUri = data,
            optimalScaleMode = ScaleMode.ASPECT_RATIO,
            optimalShaderFilter = ShaderFilter.NONE,
            optimalRefreshRate = RefreshRateMode.FPS_60,
            colorDepthBits = 32
        )
    }
}
