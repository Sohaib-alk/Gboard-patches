package dev.jason.gboardpatches.patches.gboard.features.arabicpc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GboardArabicPcVariantConditionTest {
    @Test
    fun appendsPcVariantToListsContainingStockArabic() {
        assertEquals("arabic|arabic_pc_custom", appendArabicPcVariant("arabic"))
        assertEquals(
            "arabic|arabic_two|handwriting|arabic_pc_custom",
            appendArabicPcVariant("arabic|arabic_two|handwriting"),
        )
        assertEquals(
            "amdo_tibetan|arabic|bamum|arabic_pc_custom",
            appendArabicPcVariant("amdo_tibetan|arabic|bamum"),
        )
    }

    @Test
    fun leavesOtherVariantListsAlone() {
        assertNull(appendArabicPcVariant("arabic_two"))
        assertNull(appendArabicPcVariant("arabic_qwerty"))
        assertNull(appendArabicPcVariant("bagri_arabic|sindhi_arabic"))
        assertNull(appendArabicPcVariant("qwerty"))
        assertNull(appendArabicPcVariant(""))
        assertNull(appendArabicPcVariant(null))
    }

    @Test
    fun isIdempotent() {
        assertNull(appendArabicPcVariant("arabic|arabic_pc_custom"))
    }
}
