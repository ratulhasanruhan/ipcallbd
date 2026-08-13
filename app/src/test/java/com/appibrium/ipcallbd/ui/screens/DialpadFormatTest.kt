package com.appibrium.ipcallbd.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The dialpad reformats what you type. Short internal extensions and anything
 * carrying dial characters must survive untouched — a SIP extension is not a
 * phone number and must not be dressed up as one.
 */
class DialpadFormatTest {

    @Test
    fun `a short extension is left alone`() {
        assertEquals("99992", formatNumber("99992"))
        assertEquals("991", formatNumber("991"))
    }

    @Test
    fun `six digits are still too short to group`() {
        assertEquals("123456", formatNumber("123456"))
    }

    @Test
    fun `seven digits are grouped`() {
        assertEquals("(123) 456 7", formatNumber("1234567"))
    }

    @Test
    fun `a full msisdn is grouped`() {
        assertEquals("(880) 171 2345678", formatNumber("8801712345678"))
    }

    @Test
    fun `dial characters suppress formatting`() {
        assertEquals("*1234567", formatNumber("*1234567"))
        assertEquals("1234567#", formatNumber("1234567#"))
        assertEquals("+8801712345678", formatNumber("+8801712345678"))
    }

    @Test
    fun `empty input is returned unchanged`() {
        assertEquals("", formatNumber(""))
    }

    @Test
    fun `initials helper mirrors the contact rule`() {
        assertEquals("RH", initialsOf("Ratul Hasan"))
        assertEquals("R", initialsOf("Ratul"))
        assertEquals("#", initialsOf(""))
        assertEquals("#", initialsOf("   "))
    }
}
