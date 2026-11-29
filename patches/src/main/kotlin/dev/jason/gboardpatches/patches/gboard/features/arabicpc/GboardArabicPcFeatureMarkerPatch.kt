package dev.jason.gboardpatches.patches.gboard.features.arabicpc

import app.morphe.patcher.patch.ResourcePatchContext
import app.morphe.patcher.patch.resourcePatch
import dev.jason.gboardpatches.patches.gboard.features.featureflags.applyFeatureMarker
import dev.jason.gboardpatches.patches.gboard.shared.childElements
import dev.jason.gboardpatches.patches.shared.Constants.COMPATIBILITY_GBOARD
import org.w3c.dom.Element

internal val gboardArabicPcFeatureMarkerPatch = resourcePatch(
    description = "Marks Arabic PC Layout & Input feature and adds the 'العربية PC' layout variant to all Arabic language IMEs.",
) {
    compatibleWith(COMPATIBILITY_GBOARD)

    finalize {
        applyFeatureMarker(ARABIC_PC_FEATURE_MARKER_NAME)
        addArabicPcVariantString()
        addArabicPcVariantToAllArabicImes()
        addArabicPcVariantToKeymappingConditionXmls()
    }
}

private fun ResourcePatchContext.addArabicPcVariantToKeymappingConditionXmls() {
    for (xmlPath in ARABIC_KEYMAPPING_CONDITION_XML_PATHS) {
        runCatching {
            document(xmlPath).use { doc ->
                val allElements = doc.getElementsByTagName("*")
                for (i in 0 until allElements.length) {
                    val el = allElements.item(i) as? Element ?: continue
                    val variantAttr = el.getAttribute("variant")
                    if (variantAttr.isNullOrEmpty() || variantAttr.contains(ARABIC_PC_VARIANT_ID)) {
                        continue
                    }
                    val tokens = variantAttr.split('|')
                    if ("arabic" in tokens) {
                        el.setAttribute("variant", "$variantAttr|$ARABIC_PC_VARIANT_ID")
                    }
                }
            }
        }
    }
}

private fun ResourcePatchContext.addArabicPcVariantString() {
    document(STRINGS_XML_PATH).use { doc ->
        val resources = doc.documentElement
        val existing = resources.childElements("string").firstOrNull {
            it.getAttribute("name") == ARABIC_PC_VARIANT_STRING_NAME
        }
        if (existing == null) {
            val stringEl = doc.createElement("string")
            stringEl.setAttribute("name", ARABIC_PC_VARIANT_STRING_NAME)
            stringEl.setAttribute("translatable", "false")
            stringEl.setAttribute("formatted", "false")
            stringEl.textContent = "\"العربية PC\""
            resources.appendChild(stringEl)
        }
    }
}

private fun ResourcePatchContext.addArabicPcVariantToAllArabicImes() {
    for (xmlPath in ARABIC_IME_XML_PATHS) {
        runCatching {
            document(xmlPath).use { doc ->
                val imeElements = doc.getElementsByTagName("ime")
                for (i in 0 until imeElements.length) {
                    val ime = imeElements.item(i) as? Element ?: continue
                    val includes = ime.childElements("include").toList()
                    val alreadyAdded = includes.any {
                        it.getAttribute("variant") == ARABIC_PC_VARIANT_ID
                    }
                    if (alreadyAdded) {
                        continue
                    }
                    val baseArabic = includes.firstOrNull {
                        it.getAttribute("variant") == "arabic"
                    } ?: continue

                    val pcInclude = baseArabic.cloneNode(true) as Element
                    pcInclude.setAttribute("variant", ARABIC_PC_VARIANT_ID)
                    pcInclude.setAttribute("variant_label", "@string/$ARABIC_PC_VARIANT_STRING_NAME")
                    pcInclude.setAttribute("variant_name_mandatory", "true")
                    ime.appendChild(pcInclude)
                }
            }
        }
    }
}

private const val ARABIC_PC_FEATURE_MARKER_NAME =
    "dev.jason.gboardpatches.feature.arabic_pc_layout"
private const val STRINGS_XML_PATH = "res/values/strings.xml"
private const val ARABIC_PC_VARIANT_STRING_NAME = "gboard_patches_variant_arabic_pc"
private const val ARABIC_PC_VARIANT_ID = "arabic_pc_custom"

// All Arabic country/regional IME XML definitions in Gboard 18.5.4 (ar, ar-SA, ar-AE, ar-YE,
// ar-SD, ar-OM, ar-TD, ar-MA, ar-DZ, ar-BH, ar-TN, ar-XC/Levant, ar-MR, ar-LY, ar-IQ).
private val ARABIC_IME_XML_PATHS = listOf(
    "res/GWC.xml",
    "res/tVv.xml",
    "res/-z6.xml",
    "res/-PK.xml",
    "res/20p1.xml",
    "res/Cit.xml",
    "res/Tnk.xml",
    "res/VRy.xml",
    "res/acU.xml",
    "res/dz11.xml",
    "res/hrq.xml",
    "res/rid.xml",
    "res/sFu1.xml",
    "res/wpS.xml",
    "res/xKx.xml",
)

// Shared Gboard keymapping/popup condition XMLs that match variant="arabic" or
// variant="arabic|arabic_two..." (punctuation popup on period key, comma key, top number row, etc.)
private val ARABIC_KEYMAPPING_CONDITION_XML_PATHS = listOf(
    "res/KaT.xml",
    "res/-7f.xml",
    "res/-Vg.xml",
    "res/Q1x.xml",
    "res/hds.xml",
)
