package com.example.expensetracker.domain

import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle

enum class Field { CATEGORY, AMOUNT, DATE, DESCRIPTION }

data class ValidExpense(val categoryId: Long, val amount: Double, val date: LocalDate, val description: String?)

sealed interface Validation {
    data class Valid(val value: ValidExpense) : Validation
    data class Invalid(val errors: Map<Field, String>) : Validation
}

/** Pure Kotlin (no Android imports) so it can be unit-tested on the JVM. */
object ExpenseValidator {
    const val MAX_AMOUNT = 1_000_000.0
    const val MAX_DESCRIPTION = 100
    private val NUMBER = Regex("^-?\\d+(\\.\\d+)?$")
    private val DATE_FMT = DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT)

    fun validate(
        categoryId: Long?, amountText: String, dateText: String, descriptionText: String,
        today: LocalDate = LocalDate.now()
    ): Validation {
        val errors = linkedMapOf<Field, String>()

        if (categoryId == null) errors[Field.CATEGORY] = "Select a category"

        var amount = 0.0
        val a = amountText.trim()
        if (a.isEmpty()) errors[Field.AMOUNT] = "Amount is required"
        else if (!NUMBER.matches(a)) errors[Field.AMOUNT] = "Enter a number like 12.50"
        else {
            val bd = BigDecimal(a)
            when {
                bd.signum() <= 0 -> errors[Field.AMOUNT] = "Amount must be greater than 0"
                bd.stripTrailingZeros().scale() > 2 -> errors[Field.AMOUNT] = "Use at most 2 decimal places"
                bd > BigDecimal.valueOf(MAX_AMOUNT) -> errors[Field.AMOUNT] = "Amount cannot exceed 1,000,000"
                else -> amount = bd.toDouble()
            }
        }

        var date: LocalDate = today
        val d = dateText.trim()
        if (d.isEmpty()) errors[Field.DATE] = "Date is required"
        else try {
            date = LocalDate.parse(d, DATE_FMT)
            if (date.isAfter(today)) errors[Field.DATE] = "Date cannot be in the future"
        } catch (e: DateTimeParseException) {
            errors[Field.DATE] = "Use a real date in YYYY-MM-DD format"
        }

        val desc = descriptionText.trim()
        if (desc.length > MAX_DESCRIPTION) errors[Field.DESCRIPTION] = "Max $MAX_DESCRIPTION characters"

        return if (errors.isNotEmpty()) Validation.Invalid(errors)
        else Validation.Valid(ValidExpense(categoryId!!, amount, date, desc.ifEmpty { null }))
    }
}
