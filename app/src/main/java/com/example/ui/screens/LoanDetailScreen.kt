package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.GirviCalculator
import com.example.model.GirviLoan
import com.example.model.GirviTransaction
import com.example.model.InterestType
import com.example.model.LoanStatus
import com.example.model.MetalType
import com.example.model.PaymentMode
import com.example.model.ShopProfile
import com.example.model.TransactionType
import com.example.ui.LoanWithSummary
import com.example.ui.UiState
import com.example.ui.components.GirviDatePickerField
import com.example.ui.components.MetalBadge
import com.example.ui.components.StatusBadge
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GoldRoyal
import com.example.ui.theme.OverdueCrimson
import com.example.ui.theme.ReleasedTeal
import kotlin.math.min

private enum class ActiveActionSheet {
    NONE, PAYMENT, TOP_UP, RELEASE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoanDetailScreen(
    loanState: UiState<LoanWithSummary?>,
    transactionsState: UiState<List<GirviTransaction>>,
    shopProfile: ShopProfile,
    isBusy: Boolean,
    hinglish: Boolean,
    onBack: () -> Unit,
    onEditLoan: (GirviLoan) -> Unit,
    onRecordPaymentOrTopUp: (
        loan: GirviLoan,
        txType: TransactionType,
        amount: Double,
        interestComponent: Double,
        principalComponent: Double,
        paymentMode: PaymentMode,
        txDateMillis: Long,
        remarks: String
    ) -> Unit,
    onSettleAndRelease: (
        loan: GirviLoan,
        finalCashReceived: Double,
        interestSettled: Double,
        principalSettled: Double,
        discountAmount: Double,
        paymentMode: PaymentMode,
        releaseDateMillis: Long,
        remarks: String
    ) -> Unit,
    onDeleteLoan: (String) -> Unit
) {
    val context = LocalContext.current
    var activeSheet by remember { mutableStateOf(ActiveActionSheet.NONE) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var asOfDateMillis by remember { mutableStateOf(System.currentTimeMillis()) }

    val loadedLoan = (loanState as? UiState.Success)?.data?.loan
    val isActive = loadedLoan != null && LoanStatus.fromRaw(loadedLoan.status) == LoanStatus.ACTIVE

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(loadedLoan?.khataNumber ?: "Girvi Detail") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (loadedLoan != null) {
                        IconButton(
                            onClick = {
                                val summary = GirviCalculator.calculateLoanSummary(loadedLoan, asOfDateMillis)
                                val receiptText = GirviCalculator.buildReceiptShareText(
                                    loan = loadedLoan,
                                    summary = summary,
                                    shop = shopProfile
                                )
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Girvi Receipt ${loadedLoan.khataNumber}")
                                    putExtra(Intent.EXTRA_TEXT, receiptText)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share Girvi Receipt"))
                            },
                            modifier = Modifier.testTag("share_receipt_btn")
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = "Share Receipt")
                        }
                        if (isActive) {
                            IconButton(
                                onClick = { onEditLoan(loadedLoan) },
                                modifier = Modifier.testTag("edit_loan_btn")
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit Girvi")
                            }
                        }
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.testTag("delete_loan_btn")
                        ) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = "Delete Girvi",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        when (loanState) {
            is UiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(innerPadding).padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(loanState.message, color = MaterialTheme.colorScheme.error)
                }
            }
            is UiState.Success -> {
                val item = loanState.data
                if (item == null) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(innerPadding).padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Girvi account not found.")
                    }
                } else {
                    val loan = item.loan
                    val liveSummary = remember(loan, asOfDateMillis) {
                        GirviCalculator.calculateLoanSummary(loan, asOfDateMillis)
                    }
                    val status = LoanStatus.fromRaw(loan.status)

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Customer & Contact Header
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            MetalBadge(MetalType.fromRaw(loan.metalCategory), hinglish)
                                            StatusBadge(
                                                status = status,
                                                isOverdue = liveSummary.isOverdue,
                                                overdueDays = liveSummary.overdueDays,
                                                hinglish = hinglish
                                            )
                                        }
                                        if (loan.lockerNumber.isNotBlank()) {
                                            Text(
                                                text = "Locker: ${loan.lockerNumber}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Text(loan.customerName, style = MaterialTheme.typography.headlineSmall)
                                    if (loan.customerAddress.isNotBlank()) {
                                        Text(
                                            text = loan.customerAddress,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (loan.customerIdNote.isNotBlank()) {
                                        Text(
                                            text = "ID/Ref: ${loan.customerIdNote}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    if (loan.customerPhone.isNotBlank()) {
                                        OutlinedButton(
                                            onClick = {
                                                val dialIntent = Intent(
                                                    Intent.ACTION_DIAL,
                                                    Uri.parse("tel:${loan.customerPhone}")
                                                )
                                                context.startActivity(dialIntent)
                                            },
                                            modifier = Modifier.testTag("call_customer_btn")
                                        ) {
                                            Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Call ${loan.customerPhone}")
                                        }
                                    }
                                }
                            }
                        }

                        // Live Interest & Balance Card
                        item {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (status == LoanStatus.RELEASED) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer
                                    }
                                ),
                                shape = MaterialTheme.shapes.large
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = if (status == LoanStatus.RELEASED) {
                                                    "Released on ${GirviCalculator.formatDate(loan.releasedDateMillis)}"
                                                } else if (hinglish) {
                                                    "Kul Baki Rashi (Net Payable)"
                                                } else {
                                                    "Net Payable Balance"
                                                },
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                            Text(
                                                text = if (status == LoanStatus.RELEASED) "₹0 (Settled)"
                                                else GirviCalculator.formatInr(liveSummary.netPayableToday),
                                                style = MaterialTheme.typography.headlineMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text("Elapsed", style = MaterialTheme.typography.bodySmall)
                                            Text(
                                                text = liveSummary.duration.formatted(hinglish),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        MetricMiniCol("Principal", GirviCalculator.formatInr(loan.principalAmount))
                                        MetricMiniCol("Accrued Int.", GirviCalculator.formatInr(liveSummary.totalInterestAccrued))
                                        MetricMiniCol("Paid", GirviCalculator.formatInr(loan.totalPaidAmount))
                                    }

                                    Text(
                                        text = "Pledged: ${GirviCalculator.formatDate(loan.pledgeDateMillis)} • Due: ${GirviCalculator.formatDate(loan.dueDateMillis)} • ${GirviCalculator.formatRate(loan.interestRateMonthly)} (${InterestType.fromRaw(loan.interestType).label})",
                                        style = MaterialTheme.typography.bodySmall
                                    )

                                    if (isActive) {
                                        GirviDatePickerField(
                                            label = "Preview Interest As Of Date",
                                            dateMillis = asOfDateMillis,
                                            onDateSelected = { asOfDateMillis = maxOf(it, loan.pledgeDateMillis) },
                                            testTag = "detail_as_of_date"
                                        )
                                    }
                                }
                            }
                        }

                        // Action Buttons (Active Only)
                        if (isActive) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { activeSheet = ActiveActionSheet.PAYMENT },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("action_payment_btn"),
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                                    ) {
                                        Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (hinglish) "Jama" else "Payment")
                                    }
                                    OutlinedButton(
                                        onClick = { activeSheet = ActiveActionSheet.TOP_UP },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("action_topup_btn")
                                    ) {
                                        Icon(Icons.Filled.AddCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Top-Up")
                                    }
                                    Button(
                                        onClick = { activeSheet = ActiveActionSheet.RELEASE },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("action_release_btn"),
                                        colors = ButtonDefaults.buttonColors(containerColor = GoldRoyal, contentColor = Color.White)
                                    ) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (hinglish) "Chhudana" else "Release")
                                    }
                                }
                            }
                        }

                        // Pledged Jewellery Items
                        item {
                            Text(
                                text = "Pledged Jewellery (${loan.items.size}) • Net ${GirviCalculator.formatWeight(loan.totalNetWeightGrams)}",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        items(loan.items) { pledged ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    if (pledged.photoUri.isNotBlank()) {
                                        AsyncImage(
                                            model = pledged.photoUri,
                                            contentDescription = pledged.name,
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(RoundedCornerShape(10.dp)),
                                            contentScale = ContentScale.Crop
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(pledged.name, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "${pledged.purityLabel} • Gross ${GirviCalculator.formatWeight(pledged.grossWeightGrams)} • Net ${GirviCalculator.formatWeight(pledged.netWeightGrams)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (pledged.packetTag.isNotBlank()) {
                                            Text(
                                                text = "Tag: ${pledged.packetTag}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (loan.notes.isNotBlank()) {
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Notes: ${loan.notes}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }

                        // Transaction Ledger History
                        item {
                            Text(
                                text = if (hinglish) "Len-Den Hisab (Ledger)" else "Transaction Ledger",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        when (transactionsState) {
                            is UiState.Loading -> {
                                item { CircularProgressIndicator(modifier = Modifier.padding(16.dp)) }
                            }
                            is UiState.Error -> {
                                item {
                                    Text(
                                        transactionsState.message,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                            is UiState.Success -> {
                                val txs = transactionsState.data
                                if (txs.isEmpty()) {
                                    item {
                                        Text(
                                            "No transactions recorded yet.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                } else {
                                    items(txs, key = { it.id }) { tx ->
                                        TransactionRowCard(tx = tx, hinglish = hinglish)
                                    }
                                }
                            }
                        }
                    }

                    // Action Modal Bottom Sheets
                    when (activeSheet) {
                        ActiveActionSheet.PAYMENT -> {
                            PaymentBottomSheet(
                                summaryInterestDue = liveSummary.interestRemaining,
                                summaryPrincipalDue = liveSummary.principalRemaining,
                                isBusy = isBusy,
                                onDismiss = { activeSheet = ActiveActionSheet.NONE },
                                onConfirm = { txType, amount, intComp, prinComp, mode, dateMillis, remarks ->
                                    onRecordPaymentOrTopUp(
                                        loan, txType, amount, intComp, prinComp, mode, dateMillis, remarks
                                    )
                                    activeSheet = ActiveActionSheet.NONE
                                }
                            )
                        }
                        ActiveActionSheet.TOP_UP -> {
                            TopUpBottomSheet(
                                isBusy = isBusy,
                                onDismiss = { activeSheet = ActiveActionSheet.NONE },
                                onConfirm = { amount, mode, dateMillis, remarks ->
                                    onRecordPaymentOrTopUp(
                                        loan,
                                        TransactionType.TOP_UP,
                                        amount,
                                        0.0,
                                        amount,
                                        mode,
                                        dateMillis,
                                        remarks
                                    )
                                    activeSheet = ActiveActionSheet.NONE
                                }
                            )
                        }
                        ActiveActionSheet.RELEASE -> {
                            ReleaseBottomSheet(
                                principalDue = liveSummary.principalRemaining,
                                interestDue = liveSummary.interestRemaining,
                                isBusy = isBusy,
                                onDismiss = { activeSheet = ActiveActionSheet.NONE },
                                onConfirm = { cashReceived, intSettled, prinSettled, discount, mode, dateMillis, remarks ->
                                    onSettleAndRelease(
                                        loan, cashReceived, intSettled, prinSettled, discount, mode, dateMillis, remarks
                                    )
                                    activeSheet = ActiveActionSheet.NONE
                                }
                            )
                        }
                        ActiveActionSheet.NONE -> {}
                    }
                }
            }
        }
    }

    if (showDeleteConfirm && loadedLoan != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Girvi Khata?") },
            text = {
                Text("This will permanently remove ${loadedLoan.khataNumber} (${loadedLoan.customerName}) and all its ledger transactions.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteLoan(loadedLoan.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MetricMiniCol(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.bodySmall)
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun TransactionRowCard(tx: GirviTransaction, hinglish: Boolean) {
    val type = TransactionType.fromRaw(tx.txType)
    val isOutflow = type == TransactionType.DISBURSEMENT || type == TransactionType.TOP_UP
    val amountColor = when {
        type == TransactionType.SETTLEMENT -> ReleasedTeal
        isOutflow -> OverdueCrimson
        else -> EmeraldDeep
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (hinglish) type.hindiLabel else type.label,
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "${GirviCalculator.formatDate(tx.txDateMillis)} • ${PaymentMode.fromRaw(tx.paymentMode).label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (tx.remarks.isNotBlank()) {
                    Text(
                        text = tx.remarks,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${if (isOutflow) "-" else "+"}${GirviCalculator.formatInr(tx.amount)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = amountColor,
                    fontWeight = FontWeight.Bold
                )
                if (tx.discountComponent > 0.0) {
                    Text(
                        text = "Disc: ${GirviCalculator.formatInr(tx.discountComponent)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = GoldRoyal
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PaymentBottomSheet(
    summaryInterestDue: Double,
    summaryPrincipalDue: Double,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (TransactionType, Double, Double, Double, PaymentMode, Long, String) -> Unit
) {
    var amountText by remember { mutableStateOf(summaryInterestDue.toLong().coerceAtLeast(0L).let { if (it > 0) it.toString() else "" }) }
    var allocationType by remember { mutableStateOf(TransactionType.PAYMENT_INTEREST) }
    var mode by remember { mutableStateOf(PaymentMode.CASH) }
    var dateMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var remarks by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Receive Payment (Jama)", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "Due Interest: ${GirviCalculator.formatInr(summaryInterestDue)} • Principal: ${GirviCalculator.formatInr(summaryPrincipalDue)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                label = { Text("Amount Received (₹)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("sheet_payment_amount")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    TransactionType.PAYMENT_INTEREST to "Interest",
                    TransactionType.PAYMENT_PRINCIPAL to "Principal",
                    TransactionType.PAYMENT_MIXED to "Auto Split"
                ).forEach { (type, label) ->
                    FilterChip(
                        selected = allocationType == type,
                        onClick = { allocationType = type },
                        label = { Text(label) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PaymentMode.entries.forEach { m ->
                    FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m.label) })
                }
            }

            GirviDatePickerField(
                label = "Payment Date",
                dateMillis = dateMillis,
                onDateSelected = { dateMillis = it }
            )

            OutlinedTextField(
                value = remarks,
                onValueChange = { if (it.length <= 200) remarks = it },
                label = { Text("Remarks (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            val amount = amountText.toDoubleOrNull() ?: 0.0
            Button(
                onClick = {
                    val (intComp, prinComp) = when (allocationType) {
                        TransactionType.PAYMENT_INTEREST -> amount to 0.0
                        TransactionType.PAYMENT_PRINCIPAL -> 0.0 to amount
                        else -> {
                            val towardInterest = min(amount, summaryInterestDue)
                            val towardPrincipal = (amount - towardInterest).coerceAtLeast(0.0)
                            towardInterest to towardPrincipal
                        }
                    }
                    onConfirm(allocationType, amount, intComp, prinComp, mode, dateMillis, remarks)
                },
                enabled = !isBusy && amount > 0.0,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sheet_payment_confirm")
            ) {
                Text("Save Payment")
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TopUpBottomSheet(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Double, PaymentMode, Long, String) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf(PaymentMode.CASH) }
    var dateMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var remarks by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Give Additional Top-Up", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                label = { Text("Extra Loan Amount (₹)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("sheet_topup_amount")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PaymentMode.entries.forEach { m ->
                    FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m.label) })
                }
            }
            GirviDatePickerField(
                label = "Top-Up Date",
                dateMillis = dateMillis,
                onDateSelected = { dateMillis = it }
            )
            OutlinedTextField(
                value = remarks,
                onValueChange = { if (it.length <= 200) remarks = it },
                label = { Text("Remarks (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            val amount = amountText.toDoubleOrNull() ?: 0.0
            Button(
                onClick = { onConfirm(amount, mode, dateMillis, remarks) },
                enabled = !isBusy && amount > 0.0,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sheet_topup_confirm")
            ) {
                Text("Add Top-Up to Girvi")
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReleaseBottomSheet(
    principalDue: Double,
    interestDue: Double,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Double, Double, Double, Double, PaymentMode, Long, String) -> Unit
) {
    var discountText by remember { mutableStateOf("0") }
    var mode by remember { mutableStateOf(PaymentMode.CASH) }
    var dateMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var remarks by remember { mutableStateOf("") }

    val totalGrossDue = (principalDue + interestDue).coerceAtLeast(0.0)
    val discount = (discountText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, totalGrossDue)
    val finalPayable = (totalGrossDue - discount).coerceAtLeast(0.0)

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Settle & Release Girvi", style = MaterialTheme.typography.titleLarge)
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Principal Due", style = MaterialTheme.typography.bodySmall)
                        Text(GirviCalculator.formatInr(principalDue), style = MaterialTheme.typography.bodySmall)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Interest Due", style = MaterialTheme.typography.bodySmall)
                        Text(GirviCalculator.formatInr(interestDue), style = MaterialTheme.typography.bodySmall)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Discount / Waiver", style = MaterialTheme.typography.bodySmall)
                        Text("-${GirviCalculator.formatInr(discount)}", style = MaterialTheme.typography.bodySmall)
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Final Settlement", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            GirviCalculator.formatInr(finalPayable),
                            style = MaterialTheme.typography.titleLarge,
                            color = EmeraldDeep,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            OutlinedTextField(
                value = discountText,
                onValueChange = { discountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                label = { Text("Interest Discount / Rebate (₹)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PaymentMode.entries.forEach { m ->
                    FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m.label) })
                }
            }

            GirviDatePickerField(
                label = "Release Date",
                dateMillis = dateMillis,
                onDateSelected = { dateMillis = it }
            )

            OutlinedTextField(
                value = remarks,
                onValueChange = { if (it.length <= 200) remarks = it },
                label = { Text("Settlement Note (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val settledInt = (interestDue - discount).coerceAtLeast(0.0)
                    val settledPrin = (finalPayable - settledInt).coerceAtLeast(0.0)
                    onConfirm(finalPayable, settledInt, settledPrin, discount, mode, dateMillis, remarks)
                },
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("sheet_release_confirm"),
                colors = ButtonDefaults.buttonColors(containerColor = GoldRoyal, contentColor = Color.White)
            ) {
                Text("Confirm Settlement & Release")
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
