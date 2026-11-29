package dev.jason.gboardpatches.patches.gboard.features.arabicpc

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod.Companion.toMutable
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod
import dev.jason.gboardpatches.patches.gboard.shared.GboardMethodTarget
import dev.jason.gboardpatches.patches.gboard.shared.addHelperMethodIfMissing
import dev.jason.gboardpatches.patches.gboard.shared.applyVoidExitLifecycleDelegate
import dev.jason.gboardpatches.patches.gboard.shared.findMutableMethodOrThrow
import dev.jason.gboardpatches.patches.gboard.shared.gboardPatchesExtensionCarrierPatch
import dev.jason.gboardpatches.patches.gboard.shared.generated.GboardVersionBindings
import dev.jason.gboardpatches.patches.gboard.shared.runtimeabi.RuntimeCallEmitter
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

private const val TOUCH_HELPER_NAME = "sohaibArabicPcStockTouch"

internal val gboardArabicPcLifecyclePatch = bytecodePatch(
    description = "Hooks Gboard InputMethodService lifecycle and SoftKeyboardView touch dispatch for Arabic PC injected keys and spacebar language swipe.",
) {
    compatibleWith(COMPATIBILITY_GBOARD)
    dependsOn(gboardPatchesExtensionCarrierPatch)

    execute {
        val startInputView = findMutableMethodOrThrow(ARABIC_PC_ON_START_INPUT_VIEW)
        // Add exit delegate first so applyVoidExitLifecycleDelegate sees clean return sites,
        // then add entry hook at index 0 so activeImeRef is set before SoftKeyViews bind.
        startInputView.applyVoidExitLifecycleDelegate(
            RuntimeCallId.ARABIC_PC_RUNTIME_ON_INPUT_VIEW_STARTED,
            "p0 .. p0",
        )
        startInputView.addInstructions(
            0,
            RuntimeCallEmitter.invoke(
                RuntimeCallId.ARABIC_PC_RUNTIME_ON_INPUT_VIEW_STARTED,
                "p0 .. p0",
            ),
        )
        findMutableMethodOrThrow(ARABIC_PC_ON_WINDOW_HIDDEN)
            .applyVoidExitLifecycleDelegate(
                RuntimeCallId.ARABIC_PC_RUNTIME_ON_INPUT_VIEW_ENDED,
                "",
            )
    }

    finalize {
        val binding = GboardVersionBindings.clipboardSelectAllTouch
        val clazz = binding.ownerClass(this)
        val target = binding.resolve(clazz)
        val stock = checkNotNull(target.implementation) {
            "Missing SoftKeyboardView.dispatchTouchEvent implementation"
        }
        if (clazz.methods.any { it.name == TOUCH_HELPER_NAME }) {
            return@finalize
        }

        val owner = binding.ownerDescriptor
        val parameters = binding.parameterTypes
        clazz.methods.add(
            ImmutableMethod(
                owner,
                TOUCH_HELPER_NAME,
                target.parameters,
                binding.returnType,
                AccessFlags.PRIVATE.value or AccessFlags.FINAL.value,
                target.annotations,
                target.hiddenApiRestrictions,
                stock,
            ).toMutable(),
        )
        clazz.methods.remove(target)
        val interceptCall = RuntimeCallEmitter.invoke(
            RuntimeCallId.ARABIC_PC_RUNTIME_INTERCEPT_KEYBOARD_TOUCH,
            "p0 .. p1",
        )
        clazz.addHelperMethodIfMissing(
            name = binding.name,
            parameterTypes = parameters,
            returnType = binding.returnType,
            accessFlags = target.accessFlags,
            registerCount = parameters.size + 2,
            body = """
                $interceptCall
                move-result v0
                if-eqz v0, :arabic_pc_stock
                return v0
                :arabic_pc_stock
                invoke-direct/range {p0 .. p1}, $owner->$TOUCH_HELPER_NAME${binding.descriptor}
                move-result v0
                return v0
            """.trimIndent(),
        )
    }
}
