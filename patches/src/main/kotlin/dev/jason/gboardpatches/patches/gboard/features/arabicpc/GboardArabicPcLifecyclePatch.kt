package dev.jason.gboardpatches.patches.gboard.features.arabicpc

import app.morphe.patcher.patch.bytecodePatch
import dev.jason.gboardpatches.patches.gboard.shared.GboardMethodTarget
import dev.jason.gboardpatches.patches.gboard.shared.applyVoidExitLifecycleDelegate
import dev.jason.gboardpatches.patches.gboard.shared.findMutableMethodOrThrow
import dev.jason.gboardpatches.patches.gboard.shared.gboardPatchesExtensionCarrierPatch
import dev.jason.gboardpatches.patches.gboard.shared.runtimeabi.RuntimeCallId
import dev.jason.gboardpatches.patches.shared.Constants.COMPATIBILITY_GBOARD

private val ARABIC_PC_ON_START_INPUT_VIEW = GboardMethodTarget(
    classType = "Lphr;",
    name = "onStartInputView",
    parameterTypes = listOf("Landroid/view/inputmethod/EditorInfo;", "Z"),
    returnType = "V",
)

private val ARABIC_PC_ON_WINDOW_HIDDEN = GboardMethodTarget(
    classType = "Lphr;",
    name = "onWindowHidden",
    parameterTypes = emptyList(),
    returnType = "V",
)

internal val gboardArabicPcLifecyclePatch = bytecodePatch(
    description = "Hooks Gboard InputMethodService lifecycle so Arabic PC injected keys can commit text directly.",
) {
    compatibleWith(COMPATIBILITY_GBOARD)
    dependsOn(gboardPatchesExtensionCarrierPatch)

    execute {
        findMutableMethodOrThrow(ARABIC_PC_ON_START_INPUT_VIEW)
            .applyVoidExitLifecycleDelegate(
                RuntimeCallId.ARABIC_PC_RUNTIME_ON_INPUT_VIEW_STARTED,
                "p0 .. p0",
            )
        findMutableMethodOrThrow(ARABIC_PC_ON_WINDOW_HIDDEN)
            .applyVoidExitLifecycleDelegate(
                RuntimeCallId.ARABIC_PC_RUNTIME_ON_INPUT_VIEW_ENDED,
                "",
            )
    }
}
