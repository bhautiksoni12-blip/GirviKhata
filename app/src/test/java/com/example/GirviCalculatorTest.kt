package com.example

import com.example.domain.GirviCalculator
import com.example.model.InterestType
import com.example.model.RoundingRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class GirviCalculatorTest {

    @Test
    fun simpleMonthlyInterest_calculatesExactMonthsCorrectly() {
        val start = Calendar.getInstance().apply { set(2026, Calendar.JANUARY, 1, 0, 0, 0) }.timeInMillis
        val end = Calendar.getInstance().apply { set(2026, Calendar.APRIL, 1, 0, 0, 0) }.timeInMillis

        val result = GirviCalculator.calculateInterest(
            principal = 10000.0,
            monthlyRatePercent = 2.0,
            startMillis = start,
            endMillis = end,
            interestType = InterestType.SIMPLE_MONTHLY,
            roundingRule = RoundingRule.EXACT_DAYS
        )

        assertEquals(3, result.duration.months)
        assertEquals(600.0, result.interestAmount, 0.5)
        assertEquals(10600.0, result.totalAmount, 0.5)
    }

    @Test
    fun compoundYearlyInterest_compoundsAfterOneYear() {
        val start = Calendar.getInstance().apply { set(2025, Calendar.JANUARY, 1, 0, 0, 0) }.timeInMillis
        val end = Calendar.getInstance().apply { set(2026, Calendar.JULY, 1, 0, 0, 0) }.timeInMillis

        val result = GirviCalculator.calculateInterest(
            principal = 10000.0,
            monthlyRatePercent = 2.0,
            startMillis = start,
            endMillis = end,
            interestType = InterestType.COMPOUND_YEARLY,
            roundingRule = RoundingRule.EXACT_DAYS
        )

        // Year 1: 10000 * 24% = 2400 -> 12400. Remaining 6m at 2%/mo = 12400 * 12% = 1488. Total interest = 3888
        assertEquals(3888.0, result.interestAmount, 1.0)
        assertTrue(result.yearlySchedule.size == 2)
    }

    @Test
    fun indianInrFormatting_formatsLakhsProperly() {
        assertEquals("₹1,25,000", GirviCalculator.formatInr(125000.0))
        assertEquals("₹9,500", GirviCalculator.formatInr(9500.0))
    }
}
