package com.grannyapp.family

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneNumbersTest {
    @Test fun ukNumbers() {
        assertEquals("447700900123", PhoneNumbers.digits("07700 900123"))
        assertEquals("447700900123", PhoneNumbers.digits("+44 (0)7700 900123".replace("(0)", "")))
        assertEquals("447700900123", PhoneNumbers.digits("0044 7700 900123"))
        assertTrue(PhoneNumbers.sameNumber("07700 900123", "+447700900123"))
        assertFalse(PhoneNumbers.sameNumber("07700 900123", "07700 900124"))
        assertFalse(PhoneNumbers.sameNumber("", ""))
    }
}
