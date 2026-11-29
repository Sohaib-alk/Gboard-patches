package dev.jason.gboardpatches.patches.gboard.features.arabicpc

import app.morphe.patcher.patch.resourcePatch
import dev.jason.gboardpatches.patches.gboard.features.featureflags.applyFeatureMarker
import dev.jason.gboardpatches.patches.shared.Constants.COMPATIBILITY_GBOARD

internal val gboardArabicPcFeatureMarkerPatch = resourcePatch(
    description = "Marks Arabic PC Layout & Input feature as patched into the target APK for settings UI availability.",
) {
    compatibleWith(COMPATIBILITY_GBOARD)

    finalize {
        applyFeatureMarker(ARABIC_PC_FEATURE_MARKER_NAME)
    }
}

private const val ARABIC_PC_FEATURE_MARKER_NAME =
    "dev.jason.gboardpatches.feature.arabic_pc_layout"
