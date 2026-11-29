package dev.jason.gboardpatches.patches.gboard.features.arabicpc

import dev.jason.gboardpatches.patches.gboard.shared.GboardSoftKeyFamilyFeature
import dev.jason.gboardpatches.patches.gboard.shared.gboardSoftKeyFamilyFeaturePatch

internal val gboardArabicPcSoftKeyPatch = gboardSoftKeyFamilyFeaturePatch(
    description = "Hooks SoftKeyView bind for Arabic PC layout, spacebar language swipe, globe hiding, direct numpad, and Arabic/English numerals.",
    feature = GboardSoftKeyFamilyFeature.ARABIC_PC,
)
