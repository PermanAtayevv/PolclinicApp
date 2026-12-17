package com.perman.polyclinicapp.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiResponseParserTest {

    private val clinicSpecialties = listOf(
        "Терапевт",
        "Стоматолог",
        "Кардиолог",
        "Невролог",
        "Офтальмолог"
    )

    @Test
    fun `parse extracts matching specialty and cleans service tags`() {
        val raw = "Рекомендую обратиться к врачу.\n[[SPECIALTY:Стоматолог]]"
        val result = AiResponseParser.parse(raw, clinicSpecialties)

        assertEquals("Рекомендую обратиться к врачу.", result.cleanText)
        assertEquals("Стоматолог", result.recommendedSpecialty)
        assertFalse(result.isUrgent)
    }

    @Test
    fun `parse matches specialty case-insensitively and handles urgent flag`() {
        val raw = "Острая боль в груди — немедленно вызовите 103! [[URGENT]] [[SPECIALTY:кардиолог]]"
        val result = AiResponseParser.parse(raw, clinicSpecialties)

        assertEquals("Острая боль в груди — немедленно вызовите 103!", result.cleanText)
        assertEquals("Кардиолог", result.recommendedSpecialty)
        assertTrue(result.isUrgent)
    }

    @Test
    fun `parse returns null specialty when doctor profile is absent in clinic`() {
        val raw = "Вам требуется консультация профильного врача. [[SPECIALTY:Дерматолог]]"
        val result = AiResponseParser.parse(raw, clinicSpecialties)

        assertEquals("Вам требуется консультация профильного врача.", result.cleanText)
        assertNull(result.recommendedSpecialty)
        assertFalse(result.isUrgent)
    }

    @Test
    fun `parse leaves plain text intact when no tags are present`() {
        val raw = "Уточните, пожалуйста, как давно вас беспокоит температура?"
        val result = AiResponseParser.parse(raw, clinicSpecialties)

        assertEquals(raw, result.cleanText)
        assertNull(result.recommendedSpecialty)
        assertFalse(result.isUrgent)
    }
}