package com.grannyapp.family

/** Comparing phone numbers written different ways. Pure, so it can be tested. */
object PhoneNumbers {
    /** International digits for a UK-style number: "07700 900123" becomes "447700900123". */
    fun digits(phone: String): String {
        val d = phone.filter { it.isDigit() }
        return when {
            phone.trim().startsWith("+") -> d
            d.startsWith("00") -> d.drop(2)
            d.startsWith("0") -> "44" + d.drop(1)
            else -> d
        }
    }

    /** Same number, written either way ("07700 900123" and "+44 7700 900123"). */
    fun sameNumber(a: String, b: String): Boolean {
        val x = digits(a)
        val y = digits(b)
        return x.length >= 9 && y.length >= 9 && x.takeLast(10) == y.takeLast(10)
    }
}
