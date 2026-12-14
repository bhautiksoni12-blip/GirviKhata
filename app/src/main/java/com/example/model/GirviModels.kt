package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class MetalType(val label: String, val hindiLabel: String) {
    GOLD("Gold", "Sona"),
    SILVER("Silver", "Chandi"),
    MIXED("Mixed", "Mix"),
    OTHER("Other", "Anya");

    companion object {
        fun fromRaw(raw: String?): MetalType =
            entries.firstOrNull { it.name == raw } ?: GOLD
    }
}

enum class InterestType(val label: String, val hindiLabel: String) {
    SIMPLE_MONTHLY("Simple Monthly", "Sadharan Byaj"),
    COMPOUND_YEARLY("Compound Yearly", "Chakravriddhi"),
    DAILY_PRORATA("Daily Pro-Rata", "Rozana Byaj");

    companion object {
        fun fromRaw(raw: String?): InterestType =
            entries.firstOrNull { it.name == raw } ?: SIMPLE_MONTHLY
    }
}

enum class RoundingRule(val label: String, val hindiLabel: String) {
    EXACT_DAYS("Exact Days", "Exact Din"),
    HALF_MONTH("15-Day Slab", "Adha Mahina"),
    FULL_MONTH("Full Month", "Poora Mahina");

    companion object {
        fun fromRaw(raw: String?): RoundingRule =
            entries.firstOrNull { it.name == raw } ?: EXACT_DAYS
    }
}

enum class LoanStatus(val label: String) {
    ACTIVE("ACTIVE"),
    RELEASED("RELEASED");

    companion object {
        fun fromRaw(raw: String?): LoanStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class TransactionType(val label: String, val hindiLabel: String) {
    DISBURSEMENT("Loan Given", "Girvi Diya"),
    PAYMENT_INTEREST("Interest Paid", "Byaj Jama"),
    PAYMENT_PRINCIPAL("Principal Paid", "Mool Jama"),
    PAYMENT_MIXED("Mixed Payment", "Kul Jama"),
    TOP_UP("Top-Up Given", "Aur Udhar"),
    SETTLEMENT("Released / Settled", "Chhudaya");

    companion object {
        fun fromRaw(raw: String?): TransactionType =
            entries.firstOrNull { it.name == raw } ?: PAYMENT_MIXED
    }
}

enum class PaymentMode(val label: String) {
    CASH("Cash"),
    UPI("UPI"),
    BANK("Bank");

    companion object {
        fun fromRaw(raw: String?): PaymentMode =
            entries.firstOrNull { it.name == raw } ?: CASH
    }
}

@Keep
@IgnoreExtraProperties
data class PurityPreset(
    val label: String,
    val metalType: MetalType,
    val factor: Double
)

val DEFAULT_PURITY_PRESETS = listOf(
    PurityPreset("24K (99.9%)", MetalType.GOLD, 0.999),
    PurityPreset("22K (91.6%)", MetalType.GOLD, 0.916),
    PurityPreset("20K (83.3%)", MetalType.GOLD, 0.833),
    PurityPreset("18K (75.0%)", MetalType.GOLD, 0.750),
    PurityPreset("14K (58.5%)", MetalType.GOLD, 0.585),
    PurityPreset("Silver 999", MetalType.SILVER, 0.999),
    PurityPreset("Silver 925", MetalType.SILVER, 0.925),
    PurityPreset("Silver 700 (Tunch)", MetalType.SILVER, 0.700),
    PurityPreset("Silver 500", MetalType.SILVER, 0.500),
    PurityPreset("Other", MetalType.OTHER, 1.0)
)

@Keep
@IgnoreExtraProperties
data class PledgedItem(
    val name: String = "",
    val metalType: String = MetalType.GOLD.name,
    val purityLabel: String = "22K (91.6%)",
    val purityFactor: Double = 0.916,
    val grossWeightGrams: Double = 0.0,
    val deductionGrams: Double = 0.0,
    val netWeightGrams: Double = 0.0,
    val fineWeightGrams: Double = 0.0,
    val packetTag: String = "",
    val photoUri: String = ""
) {
    fun toMap(): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "name" to name.trim().take(80),
            "metalType" to MetalType.fromRaw(metalType).name,
            "purityLabel" to purityLabel.trim().take(32),
            "purityFactor" to purityFactor.coerceIn(0.0, 1.0),
            "grossWeightGrams" to grossWeightGrams.coerceAtLeast(0.0),
            "deductionGrams" to deductionGrams.coerceAtLeast(0.0),
            "netWeightGrams" to netWeightGrams.coerceAtLeast(0.0),
            "fineWeightGrams" to fineWeightGrams.coerceAtLeast(0.0),
            "packetTag" to packetTag.trim().take(32),
            "photoUri" to photoUri.trim().take(300)
        )
        return map
    }

    companion object {
        fun fromMap(map: Map<String, Any?>): PledgedItem {
            return PledgedItem(
                name = (map["name"] as? String).orEmpty(),
                metalType = (map["metalType"] as? String) ?: MetalType.GOLD.name,
                purityLabel = (map["purityLabel"] as? String) ?: "22K (91.6%)",
                purityFactor = (map["purityFactor"] as? Number)?.toDouble() ?: 0.916,
                grossWeightGrams = (map["grossWeightGrams"] as? Number)?.toDouble() ?: 0.0,
                deductionGrams = (map["deductionGrams"] as? Number)?.toDouble() ?: 0.0,
                netWeightGrams = (map["netWeightGrams"] as? Number)?.toDouble() ?: 0.0,
                fineWeightGrams = (map["fineWeightGrams"] as? Number)?.toDouble() ?: 0.0,
                packetTag = (map["packetTag"] as? String).orEmpty(),
                photoUri = (map["photoUri"] as? String).orEmpty()
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class ShopProfile(
    val userId: String = "",
    val shopName: String = "My Girvi & Jewellers",
    val ownerName: String = "",
    val phone: String = "",
    val address: String = "",
    val defaultInterestRate: Double = 2.0,
    val defaultInterestType: String = InterestType.SIMPLE_MONTHLY.name,
    val goldRate24kPerGram: Double = 8200.0,
    val silverRatePerGram: Double = 98.0,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toWriteMap(uid: String): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "userId" to uid,
            "shopName" to shopName.trim().ifBlank { "My Girvi & Jewellers" }.take(80),
            "ownerName" to ownerName.trim().take(60),
            "phone" to phone.trim().take(20),
            "address" to address.trim().take(160),
            "defaultInterestRate" to defaultInterestRate.coerceIn(0.0, 50.0),
            "defaultInterestType" to InterestType.fromRaw(defaultInterestType).name,
            "goldRate24kPerGram" to goldRate24kPerGram.coerceIn(0.0, 200000.0),
            "silverRatePerGram" to silverRatePerGram.coerceIn(0.0, 50000.0),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class GirviLoan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val khataNumber: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val customerAddress: String = "",
    val customerIdNote: String = "",
    val metalCategory: String = MetalType.GOLD.name,
    val items: List<PledgedItem> = emptyList(),
    val totalNetWeightGrams: Double = 0.0,
    val totalFineWeightGrams: Double = 0.0,
    val estimatedCollateralValue: Double = 0.0,
    val principalAmount: Double = 0.0,
    val topUpAmount: Double = 0.0,
    val interestRateMonthly: Double = 2.0,
    val interestType: String = InterestType.SIMPLE_MONTHLY.name,
    val roundingRule: String = RoundingRule.EXACT_DAYS.name,
    val pledgeDateMillis: Long = 0L,
    val dueDateMillis: Long = 0L,
    val releasedDateMillis: Long = 0L,
    val totalPaidAmount: Double = 0.0,
    val interestPaidAmount: Double = 0.0,
    val principalPaidAmount: Double = 0.0,
    val discountAmount: Double = 0.0,
    val status: String = LoanStatus.ACTIVE.name,
    val lockerNumber: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "userId" to uid,
            "khataNumber" to khataNumber.trim().take(32),
            "customerName" to customerName.trim().take(80),
            "customerPhone" to customerPhone.trim().take(20),
            "customerAddress" to customerAddress.trim().take(160),
            "customerIdNote" to customerIdNote.trim().take(60),
            "metalCategory" to MetalType.fromRaw(metalCategory).name,
            "items" to items.take(15).map { it.toMap() },
            "totalNetWeightGrams" to totalNetWeightGrams.coerceIn(0.0, 100000.0),
            "totalFineWeightGrams" to totalFineWeightGrams.coerceIn(0.0, 100000.0),
            "estimatedCollateralValue" to estimatedCollateralValue.coerceIn(0.0, 1_000_000_000.0),
            "principalAmount" to principalAmount.coerceIn(1.0, 1_000_000_000.0),
            "topUpAmount" to topUpAmount.coerceIn(0.0, 1_000_000_000.0),
            "interestRateMonthly" to interestRateMonthly.coerceIn(0.0, 50.0),
            "interestType" to InterestType.fromRaw(interestType).name,
            "roundingRule" to RoundingRule.fromRaw(roundingRule).name,
            "pledgeDateMillis" to pledgeDateMillis,
            "dueDateMillis" to maxOf(dueDateMillis, pledgeDateMillis),
            "releasedDateMillis" to 0L,
            "totalPaidAmount" to totalPaidAmount.coerceIn(0.0, 1_000_000_000.0),
            "interestPaidAmount" to interestPaidAmount.coerceIn(0.0, 1_000_000_000.0),
            "principalPaidAmount" to principalPaidAmount.coerceIn(0.0, 1_000_000_000.0),
            "discountAmount" to discountAmount.coerceIn(0.0, 1_000_000_000.0),
            "status" to LoanStatus.ACTIVE.name,
            "lockerNumber" to lockerNumber.trim().take(40),
            "notes" to notes.trim().take(300),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    fun toEditUpdateMap(): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "khataNumber" to khataNumber.trim().take(32),
            "customerName" to customerName.trim().take(80),
            "customerPhone" to customerPhone.trim().take(20),
            "customerAddress" to customerAddress.trim().take(160),
            "customerIdNote" to customerIdNote.trim().take(60),
            "metalCategory" to MetalType.fromRaw(metalCategory).name,
            "items" to items.take(15).map { it.toMap() },
            "totalNetWeightGrams" to totalNetWeightGrams.coerceIn(0.0, 100000.0),
            "totalFineWeightGrams" to totalFineWeightGrams.coerceIn(0.0, 100000.0),
            "estimatedCollateralValue" to estimatedCollateralValue.coerceIn(0.0, 1_000_000_000.0),
            "principalAmount" to principalAmount.coerceIn(1.0, 1_000_000_000.0),
            "interestRateMonthly" to interestRateMonthly.coerceIn(0.0, 50.0),
            "interestType" to InterestType.fromRaw(interestType).name,
            "roundingRule" to RoundingRule.fromRaw(roundingRule).name,
            "pledgeDateMillis" to pledgeDateMillis,
            "dueDateMillis" to maxOf(dueDateMillis, pledgeDateMillis),
            "lockerNumber" to lockerNumber.trim().take(40),
            "notes" to notes.trim().take(300),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class GirviTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val loanId: String = "",
    val txType: String = TransactionType.DISBURSEMENT.name,
    val amount: Double = 0.0,
    val interestComponent: Double = 0.0,
    val principalComponent: Double = 0.0,
    val discountComponent: Double = 0.0,
    val paymentMode: String = PaymentMode.CASH.name,
    val txDateMillis: Long = 0L,
    val remarks: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCreateMap(uid: String, targetLoanId: String): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "userId" to uid,
            "loanId" to targetLoanId,
            "txType" to TransactionType.fromRaw(txType).name,
            "amount" to amount.coerceIn(0.0, 1_000_000_000.0),
            "interestComponent" to interestComponent.coerceIn(0.0, 1_000_000_000.0),
            "principalComponent" to principalComponent.coerceIn(0.0, 1_000_000_000.0),
            "discountComponent" to discountComponent.coerceIn(0.0, 1_000_000_000.0),
            "paymentMode" to PaymentMode.fromRaw(paymentMode).name,
            "txDateMillis" to txDateMillis,
            "remarks" to remarks.trim().take(200),
            "createdAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}
