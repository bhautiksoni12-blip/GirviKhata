package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.GirviCalculator
import com.example.model.ShopProfile
import com.example.ui.DashboardMetrics
import com.example.ui.LoanWithSummary
import com.example.ui.UiState
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GoldRoyal
import com.example.ui.theme.OverdueCrimson
import com.example.ui.theme.ReleasedTeal

@Composable
fun ReportsSettingsScreen(
    shopProfile: ShopProfile,
    metrics: DashboardMetrics,
    loansState: UiState<List<LoanWithSummary>>,
    userEmail: String?,
    hinglish: Boolean,
    isBusy: Boolean,
    onToggleHinglish: (Boolean) -> Unit,
    onSaveProfile: (ShopProfile) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var shopName by remember(shopProfile) { mutableStateOf(shopProfile.shopName) }
    var ownerName by remember(shopProfile) { mutableStateOf(shopProfile.ownerName) }
    var phone by remember(shopProfile) { mutableStateOf(shopProfile.phone) }
    var address by remember(shopProfile) { mutableStateOf(shopProfile.address) }
    var defaultRateText by remember(shopProfile) { mutableStateOf(shopProfile.defaultInterestRate.toString()) }
    var goldRateText by remember(shopProfile) { mutableStateOf(shopProfile.goldRate24kPerGram.toLong().toString()) }
    var silverRateText by remember(shopProfile) { mutableStateOf(shopProfile.silverRatePerGram.toLong().toString()) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = if (hinglish) "Hisab Report & Shop Settings" else "Portfolio Reports & Settings",
                style = MaterialTheme.typography.headlineSmall
            )
        }

        // Portfolio Donut & Analytics Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("Capital & Interest Distribution", style = MaterialTheme.typography.titleMedium)

                    val activePrincipal = metrics.totalActivePrincipal.toFloat()
                    val accruedInterest = metrics.totalAccruedInterest.toFloat()
                    val collectedInterest = metrics.totalInterestCollected.toFloat()
                    val releasedPrincipal = metrics.totalReleasedPrincipal.toFloat()
                    val totalSum = (activePrincipal + accruedInterest + collectedInterest + releasedPrincipal).coerceAtLeast(1f)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(124.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                                val stroke = Stroke(width = 24f, cap = StrokeCap.Butt)
                                if (activePrincipal + accruedInterest + collectedInterest + releasedPrincipal <= 0f) {
                                    drawArc(
                                        color = Color.LightGray.copy(alpha = 0.4f),
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = stroke
                                    )
                                } else {
                                    val slices = listOf(
                                        EmeraldDeep to activePrincipal,
                                        GoldRoyal to accruedInterest,
                                        ReleasedTeal to collectedInterest,
                                        OverdueCrimson.copy(alpha = 0.7f) to releasedPrincipal
                                    )
                                    var start = -90f
                                    slices.forEach { (color, value) ->
                                        val sweep = (value / totalSum) * 360f
                                        if (sweep > 0f) {
                                            drawArc(
                                                color = color,
                                                startAngle = start,
                                                sweepAngle = sweep,
                                                useCenter = false,
                                                style = stroke
                                            )
                                            start += sweep
                                        }
                                    }
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${metrics.activeCount + metrics.releasedCount}", style = MaterialTheme.typography.titleLarge)
                                Text("Total", style = MaterialTheme.typography.bodySmall)
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LegendRow("Active Principal", GirviCalculator.formatInr(metrics.totalActivePrincipal), EmeraldDeep)
                            LegendRow("Accrued Interest", GirviCalculator.formatInr(metrics.totalAccruedInterest), GoldRoyal)
                            LegendRow("Interest Earned", GirviCalculator.formatInr(metrics.totalInterestCollected), ReleasedTeal)
                            LegendRow("Released Principal", GirviCalculator.formatInr(metrics.totalReleasedPrincipal), OverdueCrimson.copy(alpha = 0.7f))
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

                    OutlinedButton(
                        onClick = {
                            val list = (loansState as? UiState.Success)?.data ?: emptyList()
                            val csv = buildCsvReport(shopProfile, list)
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "${shopProfile.shopName} Girvi Ledger Report")
                                putExtra(Intent.EXTRA_TEXT, csv)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Export Girvi Ledger"))
                        },
                        modifier = Modifier.fillMaxWidth().testTag("export_ledger_btn")
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Export / Share Full Ledger CSV")
                    }
                }
            }
        }

        // Language Toggle Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Hinglish Sarafa Labels", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Show familiar terms like Mool, Byaj, Jama, Chhudana",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = hinglish,
                        onCheckedChange = onToggleHinglish,
                        modifier = Modifier.testTag("hinglish_toggle")
                    )
                }
            }
        }

        // Shop Profile & Metal Rates Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Shop Profile & Live Metal Rates", style = MaterialTheme.typography.titleMedium)

                    OutlinedTextField(
                        value = shopName,
                        onValueChange = { if (it.length <= 80) shopName = it },
                        label = { Text("Shop Name *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("settings_shop_name")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = ownerName,
                            onValueChange = { if (it.length <= 60) ownerName = it },
                            label = { Text("Owner Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { if (it.length <= 20) phone = it },
                            label = { Text("Phone") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = address,
                        onValueChange = { if (it.length <= 160) address = it },
                        label = { Text("Shop Address") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = goldRateText,
                            onValueChange = { goldRateText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Gold 24K (₹/g)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("settings_gold_rate")
                        )
                        OutlinedTextField(
                            value = silverRateText,
                            onValueChange = { silverRateText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Silver (₹/g)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("settings_silver_rate")
                        )
                    }

                    OutlinedTextField(
                        value = defaultRateText,
                        onValueChange = { defaultRateText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Default Monthly Rate (%/mo)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            onSaveProfile(
                                shopProfile.copy(
                                    shopName = shopName.trim().ifBlank { "My Girvi & Jewellers" },
                                    ownerName = ownerName.trim(),
                                    phone = phone.trim(),
                                    address = address.trim(),
                                    defaultInterestRate = (defaultRateText.toDoubleOrNull() ?: 2.0).coerceIn(0.0, 50.0),
                                    goldRate24kPerGram = (goldRateText.toDoubleOrNull() ?: 8200.0).coerceIn(0.0, 200000.0),
                                    silverRatePerGram = (silverRateText.toDoubleOrNull() ?: 98.0).coerceIn(0.0, 50000.0)
                                )
                            )
                        },
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_settings_btn")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isBusy) "Saving..." else "Save Shop Settings & Rates")
                    }
                }
            }
        }

        // Account & Sign Out
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Cloud Sync Account", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = userEmail ?: "Signed in with Google",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("sign_out_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sign Out")
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendRow(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Canvas(modifier = Modifier.size(10.dp)) {
                drawCircle(color = color)
            }
            Text(label, style = MaterialTheme.typography.bodySmall)
        }
        Text(value, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
    }
}

private fun buildCsvReport(shop: ShopProfile, list: List<LoanWithSummary>): String {
    val sb = StringBuilder()
    sb.appendLine("${shop.shopName} - Girvi Khata Export")
    sb.appendLine("KhataNo,Customer,Phone,Metal,NetWt(g),Principal,InterestDue,Paid,PayableToday,Status,PledgeDate,DueDate")
    list.forEach { entry ->
        val l = entry.loan
        val s = entry.summary
        sb.appendLine(
            "\"${l.khataNumber}\",\"${l.customerName}\",\"${l.customerPhone}\",${l.metalCategory},${l.totalNetWeightGrams},${l.principalAmount},${s.interestRemaining},${l.totalPaidAmount},${s.netPayableToday},${l.status},${GirviCalculator.formatDate(l.pledgeDateMillis)},${GirviCalculator.formatDate(l.dueDateMillis)}"
        )
    }
    return sb.toString()
}
