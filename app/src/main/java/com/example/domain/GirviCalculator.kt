package com.example.domain

import com.example.model.GirviLoan
import com.example.model.InterestType
import com.example.model.LoanStatus
import com.example.model.MetalType
import com.example.model.PledgedItem
import com.example.model.RoundingRule
import com.example.model.ShopProfile
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToLong

data class DurationBreakdown(
    val years: Int,
    val months: Int,
    val days: Int,
    val totalDays: Int
) {
    fun formatted(hinglish: Boolean = false): String {
        val parts = mutableListOf<String>()
        if (years > 0) parts += if (hinglish) "$years Saal" else "${years}y"
        if (months > 0) parts += if (hinglish) "$months Mahine" else "${months}m"
        if (days > 0 || parts.isEmpty()) parts += if (hinglish) "$days Din" else "${days}d"
        return parts.joinToString(" ")
    }
}

data class YearlyCompoundRow(
    val yearIndex: Int,
    val openingPrincipal: Double,
    val interestForPeriod: Double,
    val closingAmount: Double
)

data class InterestCalculationResult(
    val principal: Double,
    val interestAmount: Double,
    val totalAmount: Double,
    val effectiveMonths: Double,
    val duration: DurationBreakdown,
    val yearlySchedule: List<YearlyCompoundRow>
)

data class LoanLiveSummary(
    val duration: DurationBreakdown,
    val totalInterestAccrued: Double,
    val interestRemaining: Double,
    val principalRemaining: Double,
    val netPayableToday: Double,
    val ltvPercent: Double,
    val isOverdue: Boolean,
    val overdueDays: Int
)

object GirviCalculator {

    private const val MILLIS_PER_DAY = 86_400_000L

    fun calculateDuration(startMillis: Long, endMillis: Long): DurationBreakdown {
        if (endMillis <= startMillis) {
            return DurationBreakdown(years = 0, months = 0, days = 0, totalDays = 0)
        }
        val totalDays = ((endMillis - startMillis) / MILLIS_PER_DAY).toInt().coerceAtLeast(0)

        val startCal = Calendar.getInstance().apply {
            timeInMillis = startMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val endCal = Calendar.getInstance().apply {
            timeInMillis = endMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        var years = endCal.get(Calendar.YEAR) - startCal.get(Calendar.YEAR)
        var months = endCal.get(Calendar.MONTH) - startCal.get(Calendar.MONTH)
        var days = endCal.get(Calendar.DAY_OF_MONTH) - startCal.get(Calendar.DAY_OF_MONTH)

        if (days < 0) {
            months -= 1
            val prevMonth = (endCal.clone() as Calendar).apply {
                add(Calendar.MONTH, -1)
            }
            days += prevMonth.getActualMaximum(Calendar.DAY_OF_MONTH)
        }
        if (months < 0) {
            years -= 1
            months += 12
        }

        return DurationBreakdown(
            years = max(0, years),
            months = max(0, months),
            days = max(0, days),
            totalDays = totalDays
        )
    }

    fun calculateInterest(
        principal: Double,
        monthlyRatePercent: Double,
        startMillis: Long,
        endMillis: Long,
        interestType: InterestType,
        roundingRule: RoundingRule
    ): InterestCalculationResult {
        val safePrincipal = principal.coerceAtLeast(0.0)
        val safeRate = monthlyRatePercent.coerceAtLeast(0.0)
        val duration = calculateDuration(startMillis, endMillis)

        if (safePrincipal <= 0.0 || endMillis <= startMillis) {
            return InterestCalculationResult(
                principal = safePrincipal,
                interestAmount = 0.0,
                totalAmount = safePrincipal,
                effectiveMonths = 0.0,
                duration = duration,
                yearlySchedule = emptyList()
            )
        }

        val effectiveRemainingDaysFraction = when (roundingRule) {
            RoundingRule.EXACT_DAYS -> duration.days / 30.0
            RoundingRule.HALF_MONTH -> when {
                duration.days == 0 -> 0.0
                duration.days <= 15 -> 0.5
                else -> 1.0
            }
            RoundingRule.FULL_MONTH -> if (duration.days > 0) 1.0 else 0.0
        }

        val calendarMonths = (duration.years * 12) + duration.months + effectiveRemainingDaysFraction
        val exactDayMonths = duration.totalDays / 30.0

        val schedule = mutableListOf<YearlyCompoundRow>()
        val interest: Double
        val effectiveMonths: Double

        when (interestType) {
            InterestType.SIMPLE_MONTHLY -> {
                effectiveMonths = when (roundingRule) {
                    RoundingRule.EXACT_DAYS -> calendarMonths.coerceAtLeast(exactDayMonths.coerceAtLeast(0.0))
                    RoundingRule.HALF_MONTH -> max(0.5, calendarMonths)
                    RoundingRule.FULL_MONTH -> max(1.0, ceil(calendarMonths))
                }
                interest = safePrincipal * (safeRate / 100.0) * effectiveMonths
            }

            InterestType.DAILY_PRORATA -> {
                effectiveMonths = exactDayMonths
                interest = safePrincipal * (safeRate / 100.0) * effectiveMonths
            }

            InterestType.COMPOUND_YEARLY -> {
                effectiveMonths = calendarMonths
                val annualRate = (safeRate * 12.0) / 100.0
                var runningPrincipal = safePrincipal
                for (y in 1..duration.years) {
                    val yearInterest = runningPrincipal * annualRate
                    val closing = runningPrincipal + yearInterest
                    schedule += YearlyCompoundRow(
                        yearIndex = y,
                        openingPrincipal = runningPrincipal,
                        interestForPeriod = yearInterest,
                        closingAmount = closing
                    )
                    runningPrincipal = closing
                }
                val remMonths = duration.months + effectiveRemainingDaysFraction
                val adjustedRemMonths = when (roundingRule) {
                    RoundingRule.EXACT_DAYS -> remMonths
                    RoundingRule.HALF_MONTH -> if (duration.years == 0 && remMonths < 0.5) 0.5 else remMonths
                    RoundingRule.FULL_MONTH -> if (duration.years == 0 && remMonths < 1.0) 1.0 else remMonths
                }
                val remInterest = runningPrincipal * (safeRate / 100.0) * adjustedRemMonths
                if (adjustedRemMonths > 0.0) {
                    schedule += YearlyCompoundRow(
                        yearIndex = duration.years + 1,
                        openingPrincipal = runningPrincipal,
                        interestForPeriod = remInterest,
                        closingAmount = runningPrincipal + remInterest
                    )
                }
                interest = (runningPrincipal + remInterest) - safePrincipal
            }
        }

        val roundedInterest = (interest * 100.0).roundToLong() / 100.0
        return InterestCalculationResult(
            principal = safePrincipal,
            interestAmount = roundedInterest,
            totalAmount = safePrincipal + roundedInterest,
            effectiveMonths = effectiveMonths,
            duration = duration,
            yearlySchedule = schedule
        )
    }

    fun calculateLoanSummary(
        loan: GirviLoan,
        asOfMillis: Long = System.currentTimeMillis()
    ): LoanLiveSummary {
        val effectiveEndMillis = if (LoanStatus.fromRaw(loan.status) == LoanStatus.RELEASED && loan.releasedDateMillis > 0L) {
            loan.releasedDateMillis
        } else {
            asOfMillis
        }

        val principalRemaining = (loan.principalAmount - loan.principalPaidAmount).coerceAtLeast(0.0)
        // Interest accrues on principal; if partial principal was paid, accrue on original vs remaining safely
        // Standard Girvi practice: accrue on active net principal (or original principal if principalPaid == 0)
        val baseForInterest = if (principalRemaining > 0.0) principalRemaining else loan.principalAmount

        val calc = calculateInterest(
            principal = baseForInterest,
            monthlyRatePercent = loan.interestRateMonthly,
            startMillis = loan.pledgeDateMillis,
            endMillis = effectiveEndMillis,
            interestType = InterestType.fromRaw(loan.interestType),
            roundingRule = RoundingRule.fromRaw(loan.roundingRule)
        )

        val interestRemaining = (calc.interestAmount - loan.interestPaidAmount - loan.discountAmount).coerceAtLeast(0.0)
        val netPayable = if (LoanStatus.fromRaw(loan.status) == LoanStatus.RELEASED) {
            0.0
        } else {
            (principalRemaining + interestRemaining).coerceAtLeast(0.0)
        }

        val ltv = if (loan.estimatedCollateralValue > 0.0) {
            ((principalRemaining / loan.estimatedCollateralValue) * 100.0).coerceAtLeast(0.0)
        } else {
            0.0
        }

        val isOverdue = LoanStatus.fromRaw(loan.status) == LoanStatus.ACTIVE &&
            loan.dueDateMillis > 0L &&
            asOfMillis > loan.dueDateMillis
        val overdueDays = if (isOverdue) {
            ((asOfMillis - loan.dueDateMillis) / MILLIS_PER_DAY).toInt().coerceAtLeast(1)
        } else {
            0
        }

        return LoanLiveSummary(
            duration = calc.duration,
            totalInterestAccrued = calc.interestAmount,
            interestRemaining = interestRemaining,
            principalRemaining = principalRemaining,
            netPayableToday = netPayable,
            ltvPercent = ltv,
            isOverdue = isOverdue,
            overdueDays = overdueDays
        )
    }

    fun estimateCollateralValue(items: List<PledgedItem>, profile: ShopProfile): Double {
        return items.sumOf { item ->
            val metal = MetalType.fromRaw(item.metalType)
            when (metal) {
                MetalType.GOLD -> item.fineWeightGrams * profile.goldRate24kPerGram
                MetalType.SILVER -> item.fineWeightGrams * profile.silverRatePerGram
                else -> 0.0
            }
        }
    }

    fun formatInr(amount: Double, includeDecimals: Boolean = false): String {
        val absVal = kotlin.math.abs(amount)
        val sign = if (amount < 0) "-" else ""
        val integerPart = absVal.toLong()
        val formattedInt = formatIndianNumber(integerPart)
        return if (includeDecimals) {
            val decimals = ((absVal - integerPart) * 100).roundToLong().toInt().coerceIn(0, 99)
            if (decimals > 0) "$sign₹$formattedInt.${decimals.toString().padStart(2, '0')}" else "$sign₹$formattedInt"
        } else {
            "$sign₹$formattedInt"
        }
    }

    private fun formatIndianNumber(number: Long): String {
        val str = number.toString()
        if (str.length <= 3) return str
        val lastThree = str.takeLast(3)
        val remaining = str.dropLast(3)
        val grouped = remaining.reversed().chunked(2).joinToString(",").reversed()
        return "$grouped,$lastThree"
    }

    fun formatWeight(grams: Double): String {
        val df = DecimalFormat("#,##0.000")
        return "${df.format(grams)} g"
    }

    fun formatRate(rate: Double): String {
        val df = DecimalFormat("0.##")
        return "${df.format(rate)}%/mo"
    }

    fun formatDate(millis: Long): String {
        if (millis <= 0L) return "--"
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        return sdf.format(Date(millis))
    }

    fun buildReceiptShareText(
        loan: GirviLoan,
        summary: LoanLiveSummary,
        shop: ShopProfile
    ): String {
        val sb = StringBuilder()
        sb.appendLine("*${shop.shopName}*")
        if (shop.phone.isNotBlank()) sb.appendLine("Ph: ${shop.phone}")
        if (shop.address.isNotBlank()) sb.appendLine(shop.address)
        sb.appendLine("------------------------")
        sb.appendLine("GIRVI / PLEDGE RECEIPT")
        sb.appendLine("Khata No: ${loan.khataNumber}")
        sb.appendLine("Customer: ${loan.customerName}")
        if (loan.customerPhone.isNotBlank()) sb.appendLine("Mobile: ${loan.customerPhone}")
        sb.appendLine("Pledge Date: ${formatDate(loan.pledgeDateMillis)}")
        sb.appendLine("Due Date: ${formatDate(loan.dueDateMillis)}")
        sb.appendLine("Status: ${if (LoanStatus.fromRaw(loan.status) == LoanStatus.RELEASED) "RELEASED" else "ACTIVE"}")
        sb.appendLine("------------------------")
        sb.appendLine("Pledged Items:")
        loan.items.forEachIndexed { idx, item ->
            sb.appendLine("${idx + 1}. ${item.name} (${item.purityLabel}) - Net ${formatWeight(item.netWeightGrams)}")
        }
        sb.appendLine("Total Net Wt: ${formatWeight(loan.totalNetWeightGrams)}")
        sb.appendLine("------------------------")
        sb.appendLine("Principal: ${formatInr(loan.principalAmount)}")
        sb.appendLine("Rate: ${formatRate(loan.interestRateMonthly)} (${InterestType.fromRaw(loan.interestType).label})")
        sb.appendLine("Duration: ${summary.duration.formatted()}")
        sb.appendLine("Accrued Interest: ${formatInr(summary.totalInterestAccrued)}")
        sb.appendLine("Total Paid: ${formatInr(loan.totalPaidAmount)}")
        if (LoanStatus.fromRaw(loan.status) == LoanStatus.RELEASED) {
            sb.appendLine("Released On: ${formatDate(loan.releasedDateMillis)}")
            sb.appendLine("Balance Due: ₹0 (Settled)")
        } else {
            sb.appendLine("*Net Payable Today: ${formatInr(summary.netPayableToday)}*")
        }
        sb.appendLine("------------------------")
        sb.appendLine("Thank you for your trust.")
        return sb.toString()
    }
}
