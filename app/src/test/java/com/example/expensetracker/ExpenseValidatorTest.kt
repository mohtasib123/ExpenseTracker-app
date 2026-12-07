package com.example.expensetracker

import com.example.expensetracker.domain.ExpenseValidator
import com.example.expensetracker.domain.Field
import com.example.expensetracker.domain.Validation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ExpenseValidatorTest {
    private val today = LocalDate.of(2026, 11, 26)
    private fun v(cat: Long? = 1, amt: String = "8.75", date: String = "2026-11-26", desc: String = "Bagel") =
        ExpenseValidator.validate(cat, amt, date, desc, today)

    private fun assertError(r: Validation, f: Field) {
        assertTrue("expected Invalid but was $r", r is Validation.Invalid)
        assertTrue("expected error on $f", f in (r as Validation.Invalid).errors)
    }

    @Test fun validInput_passes() {
        val r = v() as Validation.Valid
        assertEquals(8.75, r.value.amount, 0.0)
        assertEquals("Bagel", r.value.description)
    }
    @Test fun blankDescription_becomesNull() = assertEquals(null, (v(desc = "  ") as Validation.Valid).value.description)
    @Test fun missingCategory() = assertError(v(cat = null), Field.CATEGORY)
    @Test fun blankAmount() = assertError(v(amt = ""), Field.AMOUNT)
    @Test fun textAmount() = assertError(v(amt = "abc"), Field.AMOUNT)
    @Test fun scientificNotation() = assertError(v(amt = "1e3"), Field.AMOUNT)
    @Test fun zeroAmount() = assertError(v(amt = "0"), Field.AMOUNT)
    @Test fun negativeAmount() = assertError(v(amt = "-5"), Field.AMOUNT)
    @Test fun threeDecimals() = assertError(v(amt = "12.345"), Field.AMOUNT)
    @Test fun trailingZerosOk() = assertTrue(v(amt = "12.500") is Validation.Valid)
    @Test fun tooLarge() = assertError(v(amt = "2000000"), Field.AMOUNT)
    @Test fun impossibleDate() = assertError(v(date = "2026-02-30"), Field.DATE)
    @Test fun wrongDateFormat() = assertError(v(date = "10/04/2026"), Field.DATE)
    @Test fun futureDate() = assertError(v(date = "2027-01-01"), Field.DATE)
    @Test fun todayIsAllowed() = assertTrue(v(date = "2026-11-26") is Validation.Valid)
    @Test fun longDescription() = assertError(v(desc = "x".repeat(101)), Field.DESCRIPTION)
    @Test fun multipleErrorsReportedTogether() {
        val r = v(cat = null, amt = "", date = "bad") as Validation.Invalid
        assertEquals(setOf(Field.CATEGORY, Field.AMOUNT, Field.DATE), r.errors.keys)
    }
}
