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

/**
 * Root cause of "period key / English symbols on العربية PC":
 *
 * Gboard chooses many keyboard pieces with conditions such as
 * `<if language="ar" variant="arabic|arabic_two|handwriting">` (bottom-row keys, the layout used when
 * the native period-key setting hides the period, punctuation popups, symbol pages...). Our cloned
 * variant `arabic_pc_custom` is not listed in those conditions, so whenever Gboard takes such a
 * branch the PC layout falls through to the generic (Latin) branch: the period key stays visible
 * and Latin punctuation appears. With the setting off, the default branch happens to look right,
 * which is why the bug only shows when the period key is hidden.
 *
 * The file names of these conditions are obfuscated and change between builds, so a fixed list of
 * paths is not reliable (that was the v4.8.2 bug). Instead, decode every framework XML, and append
 * `arabic_pc_custom` to every condition variant list that contains the stock `arabic` variant, so the
 * PC layout always follows exactly the same branches as stock Arabic. IME declarations
 * (`<keyboard_group variant=...>` and `<ime><include variant=...>`) are never touched, otherwise the
 * stock Arabic layout would be declared twice.
 */
private fun ResourcePatchContext.addArabicPcVariantToKeymappingConditionXmls() {
    val candidatePaths = runCatching {
        // Obfuscated builds keep framework XMLs directly under res/ (res/KaT.xml); non-obfuscated
        // builds keep them under res/xml/. Values files are never conditions.
        decode("res/*.xml", "res/xml*/*.xml")
    }.getOrDefault(emptyList())
        .filter { it.endsWith(".xml") && !it.startsWith("res/values") }
        .ifEmpty { ARABIC_KEYMAPPING_CONDITION_XML_PATHS }

    var patchedFiles = 0
    var patchedConditions = 0
    for (xmlPath in candidatePaths) {
        runCatching {
            val file = this[xmlPath]
            if (!file.isFile) return@runCatching
            if (!ARABIC_VARIANT_TOKEN_REGEX.containsMatchIn(file.readText(Charsets.UTF_8))) {
                return@runCatching
            }

            var changedHere = 0
            document(xmlPath).use { doc ->
                val allElements = doc.getElementsByTagName("*")
                for (i in 0 until allElements.length) {
                    val el = allElements.item(i) as? Element ?: continue
                    if (el.isImeVariantDeclaration()) continue
                    if (!el.hasAttribute("variant")) continue
                    val updated = appendArabicPcVariant(el.getAttribute("variant")) ?: continue
                    el.setAttribute("variant", updated)
                    changedHere++
                }
            }
            if (changedHere > 0) {
                patchedFiles++
                patchedConditions += changedHere
            }
        }
    }
    LOGGER.info(
        "Arabic PC: added $ARABIC_PC_VARIANT_ID to $patchedConditions variant conditions " +
            "in $patchedFiles of ${candidatePaths.size} XML files",
    )
}

/** `<keyboard_group variant=...>`, `<ime><include variant=...>` or any element with a variant label. */
private fun Element.isImeVariantDeclaration(): Boolean {
    if (hasAttribute("variant_label") || hasAttribute("variant_name_mandatory")) return true
    val ownName = localName ?: tagName
    if (ownName == "keyboard_group") return true
    val parentName = (parentNode as? Element)?.let { it.localName ?: it.tagName }
    return ownName == "include" && parentName == "ime"
}

/** Returns the new value, or null when nothing needs to change. */
internal fun appendArabicPcVariant(value: String?): String? {
    if (value.isNullOrBlank()) return null
    val tokens = value.split('|').map { it.trim() }
    if (ARABIC_PC_VARIANT_ID in tokens) return null
    if ("arabic" !in tokens) return null
    return "$value|$ARABIC_PC_VARIANT_ID"
}

private val ARABIC_VARIANT_TOKEN_REGEX = Regex("""variant="(?:[^"]*\|)?arabic(?:\|[^"]*)?"""")

private val LOGGER = java.util.logging.Logger.getLogger("GboardArabicPc")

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

// Fallback only, used when the res/ scan above cannot list files.
private val ARABIC_KEYMAPPING_CONDITION_XML_PATHS = listOf(
    "res/KaT.xml",
    "res/-7f.xml",
    "res/-Vg.xml",
    "res/Q1x.xml",
    "res/hds.xml",
)
