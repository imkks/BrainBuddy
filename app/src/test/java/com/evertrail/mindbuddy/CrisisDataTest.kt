package com.evertrail.mindbuddy

import com.evertrail.mindbuddy.data.CrisisContactKind
import com.evertrail.mindbuddy.data.CrisisData
import com.evertrail.mindbuddy.data.crisisSupportText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class CrisisDataTest {

    @Test
    fun `table has 24 countries plus international, all with contacts`() {
        assertEquals(24, CrisisData.COUNTRIES.size)
        assertEquals(25, CrisisData.ALL.size)
        assertEquals(24, CrisisData.COUNTRIES.map { it.code }.distinct().size)
        CrisisData.ALL.forEach { country ->
            assertTrue(country.name, country.contacts.isNotEmpty())
            country.contacts.forEach { contact ->
                assertTrue(contact.name, contact.display.isNotBlank())
                if (contact.kind != CrisisContactKind.WEB) {
                    assertTrue(contact.name, contact.dial.isNotBlank())
                    assertTrue(contact.name, contact.dial.all { it.isDigit() || it == '+' })
                }
            }
        }
    }

    @Test
    fun `locale country wins, language hints, unknown falls back`() {
        assertEquals("IN", CrisisData.forLocale(Locale.Builder().setLanguage("en").setRegion("IN").build()).code)
        assertEquals("GB", CrisisData.forLocale(Locale.Builder().setLanguage("en").setRegion("GB").build()).code)
        assertEquals("TR", CrisisData.forLocale(Locale.Builder().setLanguage("tr").build()).code)
        assertEquals("JP", CrisisData.forLocale(Locale.Builder().setLanguage("ja").build()).code)
        assertEquals("INTL", CrisisData.forLocale(Locale.Builder().setLanguage("en").setRegion("ZZ").build()).code)
        assertEquals("INTL", CrisisData.forCountry(null).code)
        assertEquals("US", CrisisData.forCountry("us").code)
    }

    @Test
    fun `support text carries locale numbers and honest limits`() {
        val text = crisisSupportText(CrisisData.forCountry("IN"))
        assertTrue(text.contains("14416"))
        assertTrue(text.contains("not a therapist"))
        val us = crisisSupportText(CrisisData.forCountry("US"))
        assertTrue(us.contains("988"))
        assertTrue(us.contains("text HOME"))
    }
}
