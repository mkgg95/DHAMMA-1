package com.dhammaaudiopro

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DhammaSanityTest {
    @Test
    fun canonicalCategoriesCountIsEight() {
        val categories = listOf(
            "တရားထိုင်ခြင်း",
            "ဝိပဿနာတရား",
            "မဂ်ဖိုလ်တရား",
            "သတိပဋ္ဌာန်တရား",
            "အဘိဓမ္မာတရား",
            "နေ့စဉ်တရားတော်များ",
            "တရားစခန်းတရားတော်များ",
            "တရားပွဲအသံဖိုင်များ"
        )
        assertEquals(8, categories.size)
        assertTrue(categories.all { it.isNotBlank() })
    }
}
