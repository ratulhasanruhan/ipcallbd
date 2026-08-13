package com.appibrium.ipcallbd.core

import org.junit.Assert.assertEquals
import org.junit.Test

/** Initials drive every avatar, including for contacts with odd or empty names. */
class ContactTest {

    private fun named(name: String) = Contact(name = name, number = "99992").initials

    @Test
    fun `two words give two initials`() {
        assertEquals("RH", named("Ratul Hasan"))
    }

    @Test
    fun `initials are uppercased`() {
        assertEquals("RH", named("ratul hasan"))
    }

    @Test
    fun `a single word gives one initial`() {
        assertEquals("R", named("Ratul"))
    }

    @Test
    fun `only the first two words are used`() {
        assertEquals("RH", named("Ratul Hasan Ruhan"))
    }

    @Test
    fun `surrounding and repeated whitespace is ignored`() {
        assertEquals("RH", named("   Ratul    Hasan   "))
    }

    @Test
    fun `an empty name falls back to a placeholder rather than crashing`() {
        assertEquals("#", named(""))
        assertEquals("#", named("   "))
    }

    @Test
    fun `a numeric name still yields something printable`() {
        assertEquals("99", named("9 9"))
    }
}
