package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.GirviCalculator
import com.example.model.DEFAULT_PURITY_PRESETS
import com.example.model.InterestType
import com.example.model.MetalType
import com.example.model.RoundingRule
import com.example.model.ShopProfile
import com.example.ui.components.GirviDatePickerField
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GoldRoyal
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CalculatorScreen(
    shopProfile: ShopProfile,
    hinglish: Boolean,
    modifier: Modifier = Modifier
) {
    var modeIndex by remember { mutableIntStateOf(0) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (hinglish) "Girvi Byaj & Gold Calculator" else "Girvi Interest & Metal Calculator",
                    style = MaterialTheme.typography.headlineSmall
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = modeIndex == 0,
                        onClick = { modeIndex = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("calc_tab_byaj")
                    ) {
                        Text(if (hinglish) "Byaj Calculator" else "Interest Calc")
                    }
                    SegmentedButton(
                        selected = modeIndex == 1,
                        onClick = { modeIndex = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("calc_tab_metal")
                    ) {
                        Text(if (hinglish) "Sona/Chandi Value" else "Metal & LTV")
                    }
                }
            }
        }

        if (modeIndex == 0) {
            item {
                ByajCalculatorSection(shopProfile = shopProfile, hinglish = hinglish)
            }
        } else {
            item {
                MetalValuationSection(shopProfile = shopProfile)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ByajCalculatorSection(
    shopProfile: ShopProfile,
    hinglish: Boolean
) {
    var principalText by remember { mutableStateOf("50000") }
    var rateText by remember { mutableStateOf(shopProfile.defaultInterestRate.toString()) }
    var startMillis by remember {
        mutableStateOf(
            Calendar.getInstance().apply { add(Calendar.MONTH, -14) }.timeInMillis
        )
    }
    var endMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var interestType by remember { mutableStateOf(InterestType.fromRaw(shopProfile.defaultInterestType)) }
    var roundingRule by remember { mutableStateOf(RoundingRule.EXACT_DAYS) }

    val principal = principalText.toDoubleOrNull() ?: 0.0
    val rate = rateText.toDoubleOrNull() ?: 0.0
    val result = remember(principal, rate, startMillis, endMillis, interestType, roundingRule) {
        GirviCalculator.calculateInterest(
            principal = principal,
            monthlyRatePercent = rate,
            startMillis = startMillis,
            endMillis = endMillis,
            interestType = interestType,
            roundingRule = roundingRule
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = MaterialTheme.shapes.large
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = if (hinglish) "Kul Rashi (Total Payable)" else "Total Amount",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = GirviCalculator.formatInr(result.totalAmount),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = if (hinglish) "Kul Samay" else "Duration",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = result.duration.formatted(hinglish),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Principal", style = MaterialTheme.typography.bodySmall)
                        Text(GirviCalculator.formatInr(result.principal), style = MaterialTheme.typography.titleSmall)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = if (hinglish) "Kul Byaj (Interest)" else "Total Interest",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = GirviCalculator.formatInr(result.interestAmount, includeDecimals = true),
                            style = MaterialTheme.typography.titleMedium,
                            color = GoldRoyal,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = principalText,
                onValueChange = { principalText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                label = { Text("Principal (₹)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .weight(1.2f)
                    .testTag("calc_principal_input")
            )
            OutlinedTextField(
                value = rateText,
                onValueChange = { rateText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                label = { Text("Rate (%/mo)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .weight(0.8f)
                    .testTag("calc_rate_input")
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GirviDatePickerField(
                label = "Start Date",
                dateMillis = startMillis,
                onDateSelected = { startMillis = it },
                modifier = Modifier.weight(1f),
                testTag = "calc_start_date"
            )
            GirviDatePickerField(
                label = "End Date",
                dateMillis = endMillis,
                onDateSelected = { endMillis = it },
                modifier = Modifier.weight(1f),
                testTag = "calc_end_date"
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Calculation Method", style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InterestType.entries.forEach { type ->
                    FilterChip(
                        selected = interestType == type,
                        onClick = { interestType = type },
                        label = { Text(if (hinglish) type.hindiLabel else type.label) }
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Day / Month Rounding", style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RoundingRule.entries.forEach { rule ->
                    FilterChip(
                        selected = roundingRule == rule,
                        onClick = { roundingRule = rule },
                        label = { Text(if (hinglish) rule.hindiLabel else rule.label) }
                    )
                }
            }
        }

        if (result.yearlySchedule.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Yearly Compounding Breakdown",
                        style = MaterialTheme.typography.titleSmall
                    )
                    result.yearlySchedule.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Period ${row.yearIndex}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "+${GirviCalculator.formatInr(row.interestForPeriod)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = GoldRoyal,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = GirviCalculator.formatInr(row.closingAmount),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MetalValuationSection(shopProfile: ShopProfile) {
    var selectedPreset by remember { mutableStateOf(DEFAULT_PURITY_PRESETS[1]) }
    var menuExpanded by remember { mutableStateOf(false) }
    var grossText by remember { mutableStateOf("20.0") }
    var deductionText by remember { mutableStateOf("0.5") }
    var customRateText by remember(selectedPreset, shopProfile) {
        val defaultRate = when (selectedPreset.metalType) {
            MetalType.GOLD -> shopProfile.goldRate24kPerGram
            MetalType.SILVER -> shopProfile.silverRatePerGram
            else -> 0.0
        }
        mutableStateOf(defaultRate.toLong().toString())
    }

    val gross = grossText.toDoubleOrNull() ?: 0.0
    val deduction = (deductionText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, gross)
    val net = (gross - deduction).coerceAtLeast(0.0)
    val fine = net * selectedPreset.factor
    val pureRate = customRateText.toDoubleOrNull() ?: 0.0
    val marketValue = fine * pureRate
    val safeLoan75 = marketValue * 0.75

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            shape = MaterialTheme.shapes.large
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Estimated Market Value", style = MaterialTheme.typography.bodySmall)
                Text(
                    text = GirviCalculator.formatInr(marketValue),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.2f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Net Wt", style = MaterialTheme.typography.bodySmall)
                        Text(GirviCalculator.formatWeight(net), style = MaterialTheme.typography.titleSmall)
                    }
                    Column {
                        Text("Fine Wt", style = MaterialTheme.typography.bodySmall)
                        Text(GirviCalculator.formatWeight(fine), style = MaterialTheme.typography.titleSmall)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Safe 75% Girvi", style = MaterialTheme.typography.bodySmall)
                        Text(
                            GirviCalculator.formatInr(safeLoan75),
                            style = MaterialTheme.typography.titleSmall,
                            color = EmeraldDeep,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        ExposedDropdownMenuBox(
            expanded = menuExpanded,
            onExpandedChange = { menuExpanded = !menuExpanded }
        ) {
            OutlinedTextField(
                value = "${selectedPreset.metalType.label} • ${selectedPreset.label}",
                onValueChange = {},
                readOnly = true,
                label = { Text("Metal & Purity") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuExpanded) },
                modifier = Modifier
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth()
            )
            ExposedDropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false }
            ) {
                DEFAULT_PURITY_PRESETS.filter { it.metalType != MetalType.OTHER }.forEach { preset ->
                    DropdownMenuItem(
                        text = { Text("${preset.metalType.label} • ${preset.label}") },
                        onClick = {
                            selectedPreset = preset
                            menuExpanded = false
                        }
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = grossText,
                onValueChange = { grossText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                label = { Text("Gross Wt (g)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = deductionText,
                onValueChange = { deductionText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                label = { Text("Less / Stone (g)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        OutlinedTextField(
            value = customRateText,
            onValueChange = { customRateText = it.filter { ch -> ch.isDigit() || ch == '.' } },
            label = { Text("24K / Pure Metal Rate (₹ per gram)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
