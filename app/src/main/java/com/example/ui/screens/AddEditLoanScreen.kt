package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.GirviCalculator
import com.example.model.DEFAULT_PURITY_PRESETS
import com.example.model.GirviLoan
import com.example.model.InterestType
import com.example.model.MetalType
import com.example.model.PaymentMode
import com.example.model.PledgedItem
import com.example.model.RoundingRule
import com.example.model.ShopProfile
import com.example.ui.components.GirviDatePickerField
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GoldRoyal
import com.example.ui.theme.OverdueCrimson
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditLoanScreen(
    existingLoan: GirviLoan?,
    suggestedKhataNumber: String,
    shopProfile: ShopProfile,
    isBusy: Boolean,
    hinglish: Boolean,
    onBack: () -> Unit,
    onSaveNew: (GirviLoan, PaymentMode) -> Unit,
    onSaveEdit: (GirviLoan) -> Unit
) {
    val isEditing = existingLoan != null

    var khataNumber by remember(existingLoan) {
        mutableStateOf(existingLoan?.khataNumber ?: suggestedKhataNumber)
    }
    var customerName by remember(existingLoan) { mutableStateOf(existingLoan?.customerName ?: "") }
    var customerPhone by remember(existingLoan) { mutableStateOf(existingLoan?.customerPhone ?: "") }
    var customerAddress by remember(existingLoan) { mutableStateOf(existingLoan?.customerAddress ?: "") }
    var customerIdNote by remember(existingLoan) { mutableStateOf(existingLoan?.customerIdNote ?: "") }

    val itemsList = remember(existingLoan) {
        mutableStateListOf<PledgedItem>().apply {
            if (existingLoan != null) addAll(existingLoan.items)
        }
    }

    var principalText by remember(existingLoan) {
        mutableStateOf(existingLoan?.principalAmount?.let { if (it > 0) it.toLong().toString() else "" } ?: "")
    }
    var rateText by remember(existingLoan) {
        mutableStateOf((existingLoan?.interestRateMonthly ?: shopProfile.defaultInterestRate).toString())
    }
    var interestType by remember(existingLoan) {
        mutableStateOf(
            InterestType.fromRaw(existingLoan?.interestType ?: shopProfile.defaultInterestType)
        )
    }
    var roundingRule by remember(existingLoan) {
        mutableStateOf(RoundingRule.fromRaw(existingLoan?.roundingRule))
    }
    var pledgeDateMillis by remember(existingLoan) {
        mutableStateOf(existingLoan?.pledgeDateMillis ?: System.currentTimeMillis())
    }
    var dueDateMillis by remember(existingLoan) {
        mutableStateOf(
            existingLoan?.dueDateMillis ?: Calendar.getInstance().apply {
                add(Calendar.MONTH, 6)
            }.timeInMillis
        )
    }
    var lockerNumber by remember(existingLoan) { mutableStateOf(existingLoan?.lockerNumber ?: "") }
    var notes by remember(existingLoan) { mutableStateOf(existingLoan?.notes ?: "") }
    var paymentMode by remember { mutableStateOf(PaymentMode.CASH) }

    var showItemDialog by remember { mutableStateOf(false) }
    var editingItemIndex by remember { mutableStateOf<Int?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val totalNetWeight = itemsList.sumOf { it.netWeightGrams }
    val totalFineWeight = itemsList.sumOf { it.fineWeightGrams }
    val estimatedCollateralValue = GirviCalculator.estimateCollateralValue(itemsList, shopProfile)
    val parsedPrincipal = principalText.toDoubleOrNull() ?: 0.0
    val ltvPercent = if (estimatedCollateralValue > 0.0) {
        (parsedPrincipal / estimatedCollateralValue) * 100.0
    } else 0.0

    val derivedCategory = remember(itemsList.toList()) {
        val metals = itemsList.map { MetalType.fromRaw(it.metalType) }.toSet()
        when {
            metals.isEmpty() -> MetalType.GOLD
            metals.size == 1 -> metals.first()
            else -> MetalType.MIXED
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (isEditing) "Edit Girvi Khata"
                        else if (hinglish) "Naya Girvi Khata"
                        else "New Girvi Pledge"
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (validationError != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Text(
                        text = validationError!!,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Section 1: Customer Details
            Text(
                text = if (hinglish) "Grahak ki Jankari (Customer)" else "Customer Details",
                style = MaterialTheme.typography.titleMedium
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = khataNumber,
                    onValueChange = { if (it.length <= 32) khataNumber = it },
                    label = { Text("Khata / Receipt # *") },
                    modifier = Modifier
                        .weight(0.45f)
                        .testTag("input_khata_number"),
                    singleLine = true
                )
                OutlinedTextField(
                    value = lockerNumber,
                    onValueChange = { if (it.length <= 40) lockerNumber = it },
                    label = { Text("Locker / Packet #") },
                    modifier = Modifier
                        .weight(0.55f)
                        .testTag("input_locker_number"),
                    singleLine = true
                )
            }

            OutlinedTextField(
                value = customerName,
                onValueChange = { if (it.length <= 80) customerName = it },
                label = { Text(if (hinglish) "Grahak ka Naam *" else "Customer Full Name *") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_customer_name"),
                singleLine = true
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = customerPhone,
                    onValueChange = { if (it.length <= 15) customerPhone = it },
                    label = { Text("Mobile Number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_customer_phone"),
                    singleLine = true
                )
                OutlinedTextField(
                    value = customerIdNote,
                    onValueChange = { if (it.length <= 60) customerIdNote = it },
                    label = { Text("ID / Reference") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_customer_id_note"),
                    singleLine = true
                )
            }

            OutlinedTextField(
                value = customerAddress,
                onValueChange = { if (it.length <= 160) customerAddress = it },
                label = { Text("Village / Address") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_customer_address"),
                singleLine = true
            )

            // Section 2: Pledged Jewellery Items
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (hinglish) "Girvi Rakha Saman (Items)" else "Pledged Jewellery Items *",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${itemsList.size}/15 items • Net ${GirviCalculator.formatWeight(totalNetWeight)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = {
                        editingItemIndex = null
                        showItemDialog = true
                    },
                    enabled = itemsList.size < 15,
                    modifier = Modifier.testTag("add_pledged_item_btn")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Item")
                }
            }

            if (itemsList.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Tap 'Add Item' to record Gold or Silver jewellery with purity, gross/net weight, and photo.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                itemsList.forEachIndexed { index, pledged ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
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
                                Text(
                                    text = "${pledged.name} (${pledged.purityLabel})",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Gross ${GirviCalculator.formatWeight(pledged.grossWeightGrams)} • Net ${GirviCalculator.formatWeight(pledged.netWeightGrams)} • Fine ${GirviCalculator.formatWeight(pledged.fineWeightGrams)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = {
                                    editingItemIndex = index
                                    showItemDialog = true
                                }
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit item")
                            }
                            IconButton(
                                onClick = { itemsList.removeAt(index) }
                            ) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = "Remove item",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            if (estimatedCollateralValue > 0.0) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Estimated Metal Value",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = GirviCalculator.formatInr(estimatedCollateralValue),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (parsedPrincipal > 0.0) {
                            val progress = (ltvPercent / 100.0).toFloat().coerceIn(0f, 1f)
                            val ltvColor = when {
                                ltvPercent > 90.0 -> OverdueCrimson
                                ltvPercent > 75.0 -> GoldRoyal
                                else -> EmeraldDeep
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = ltvColor
                            )
                            Text(
                                text = "Loan-to-Value (LTV): ${ltvPercent.toInt()}% (Safe Girvi range: <= 75%)",
                                style = MaterialTheme.typography.bodySmall,
                                color = ltvColor
                            )
                        }
                    }
                }
            }

            // Section 3: Loan & Interest Terms
            Text(
                text = if (hinglish) "Byaj aur Loan ki Shartein" else "Loan & Interest Terms",
                style = MaterialTheme.typography.titleMedium
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = principalText,
                    onValueChange = { principalText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text(if (hinglish) "Mool Rashi (₹) *" else "Principal (₹) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("input_principal"),
                    singleLine = true
                )
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Rate (%/mo) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(0.8f)
                        .testTag("input_interest_rate"),
                    singleLine = true
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Interest Formula", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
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
                Text("Duration Rounding", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RoundingRule.entries.forEach { rule ->
                        FilterChip(
                            selected = roundingRule == rule,
                            onClick = { roundingRule = rule },
                            label = { Text(if (hinglish) rule.hindiLabel else rule.label) }
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GirviDatePickerField(
                    label = if (hinglish) "Girvi Date" else "Pledge Date",
                    dateMillis = pledgeDateMillis,
                    onDateSelected = {
                        pledgeDateMillis = it
                        if (dueDateMillis < it) dueDateMillis = it + 86_400_000L * 180L
                    },
                    modifier = Modifier.weight(1f),
                    testTag = "pledge_date_picker"
                )
                GirviDatePickerField(
                    label = if (hinglish) "Antim Tarikh (Due)" else "Due Date",
                    dateMillis = dueDateMillis,
                    onDateSelected = { dueDateMillis = maxOf(it, pledgeDateMillis) },
                    modifier = Modifier.weight(1f),
                    testTag = "due_date_picker"
                )
            }

            if (!isEditing) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Disbursement Mode", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PaymentMode.entries.forEach { mode ->
                            FilterChip(
                                selected = paymentMode == mode,
                                onClick = { paymentMode = mode },
                                label = { Text(mode.label) }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { if (it.length <= 300) notes = it },
                label = { Text("Notes / Remarks") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_loan_notes"),
                minLines = 2,
                maxLines = 4
            )

            Button(
                onClick = {
                    val principalVal = principalText.toDoubleOrNull() ?: 0.0
                    val rateVal = rateText.toDoubleOrNull() ?: -1.0
                    when {
                        khataNumber.isBlank() -> validationError = "Khata / Receipt number is required."
                        customerName.isBlank() -> validationError = "Customer name is required."
                        itemsList.isEmpty() -> validationError = "Please add at least one pledged jewellery item."
                        principalVal <= 0.0 -> validationError = "Principal amount must be greater than zero."
                        rateVal < 0.0 || rateVal > 50.0 -> validationError = "Monthly interest rate must be between 0% and 50%."
                        else -> {
                            validationError = null
                            val loan = (existingLoan ?: GirviLoan()).copy(
                                khataNumber = khataNumber.trim(),
                                customerName = customerName.trim(),
                                customerPhone = customerPhone.trim(),
                                customerAddress = customerAddress.trim(),
                                customerIdNote = customerIdNote.trim(),
                                metalCategory = derivedCategory.name,
                                items = itemsList.toList(),
                                totalNetWeightGrams = totalNetWeight,
                                totalFineWeightGrams = totalFineWeight,
                                estimatedCollateralValue = estimatedCollateralValue,
                                principalAmount = principalVal,
                                interestRateMonthly = rateVal,
                                interestType = interestType.name,
                                roundingRule = roundingRule.name,
                                pledgeDateMillis = pledgeDateMillis,
                                dueDateMillis = maxOf(dueDateMillis, pledgeDateMillis),
                                lockerNumber = lockerNumber.trim(),
                                notes = notes.trim()
                            )
                            if (isEditing) onSaveEdit(loan) else onSaveNew(loan, paymentMode)
                        }
                    }
                },
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_girvi_btn")
            ) {
                Text(
                    text = if (isBusy) "Saving..."
                    else if (isEditing) "Update Girvi Account"
                    else if (hinglish) "Girvi Khata Save Karein"
                    else "Save Girvi Pledge",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    if (showItemDialog) {
        val currentItem = editingItemIndex?.let { itemsList.getOrNull(it) }
        PledgedItemEditorDialog(
            initialItem = currentItem,
            onDismiss = { showItemDialog = false },
            onSave = { savedItem ->
                val idx = editingItemIndex
                if (idx != null && idx in itemsList.indices) {
                    itemsList[idx] = savedItem
                } else {
                    itemsList.add(savedItem)
                }
                showItemDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PledgedItemEditorDialog(
    initialItem: PledgedItem?,
    onDismiss: () -> Unit,
    onSave: (PledgedItem) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(initialItem?.name ?: "") }
    var selectedPreset by remember {
        mutableStateOf(
            DEFAULT_PURITY_PRESETS.firstOrNull { it.label == initialItem?.purityLabel }
                ?: DEFAULT_PURITY_PRESETS[1]
        )
    }
    var purityMenuExpanded by remember { mutableStateOf(false) }
    var grossText by remember {
        mutableStateOf(initialItem?.grossWeightGrams?.let { if (it > 0) it.toString() else "" } ?: "")
    }
    var deductionText by remember {
        mutableStateOf(initialItem?.deductionGrams?.let { if (it > 0) it.toString() else "0" } ?: "0")
    }
    var packetTag by remember { mutableStateOf(initialItem?.packetTag ?: "") }
    var photoUri by remember { mutableStateOf(initialItem?.photoUri ?: "") }
    var itemError by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
            photoUri = uri.toString()
        }
    }

    val gross = grossText.toDoubleOrNull() ?: 0.0
    val deduction = (deductionText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, gross)
    val net = (gross - deduction).coerceAtLeast(0.0)
    val fine = net * selectedPreset.factor

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialItem == null) "Add Pledged Item" else "Edit Pledged Item") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (itemError != null) {
                    Text(itemError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 80) name = it },
                    label = { Text("Item Name (e.g. Gold Chain) *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_item_name")
                )

                ExposedDropdownMenuBox(
                    expanded = purityMenuExpanded,
                    onExpandedChange = { purityMenuExpanded = !purityMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = "${selectedPreset.metalType.label} • ${selectedPreset.label}",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Metal & Purity") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = purityMenuExpanded)
                        },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = purityMenuExpanded,
                        onDismissRequest = { purityMenuExpanded = false }
                    ) {
                        DEFAULT_PURITY_PRESETS.forEach { preset ->
                            DropdownMenuItem(
                                text = { Text("${preset.metalType.label} • ${preset.label}") },
                                onClick = {
                                    selectedPreset = preset
                                    purityMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = grossText,
                        onValueChange = { grossText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Gross Wt (g) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dialog_item_gross")
                    )
                    OutlinedTextField(
                        value = deductionText,
                        onValueChange = { deductionText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Stone / Less (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dialog_item_deduction")
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Net: ${GirviCalculator.formatWeight(net)}", style = MaterialTheme.typography.labelMedium)
                        Text("Fine: ${GirviCalculator.formatWeight(fine)}", style = MaterialTheme.typography.labelMedium)
                    }
                }

                OutlinedTextField(
                    value = packetTag,
                    onValueChange = { if (it.length <= 32) packetTag = it },
                    label = { Text("Packet / Seal Tag (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (photoUri.isBlank()) "Attach Photo" else "Change Photo")
                    }
                    if (photoUri.isNotBlank()) {
                        AsyncImage(
                            model = photoUri,
                            contentDescription = "Selected item photo",
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        itemError = "Item name is required"
                    } else if (gross <= 0.0) {
                        itemError = "Gross weight must be greater than 0"
                    } else {
                        onSave(
                            PledgedItem(
                                name = name.trim(),
                                metalType = selectedPreset.metalType.name,
                                purityLabel = selectedPreset.label,
                                purityFactor = selectedPreset.factor,
                                grossWeightGrams = gross,
                                deductionGrams = deduction,
                                netWeightGrams = net,
                                fineWeightGrams = fine,
                                packetTag = packetTag.trim(),
                                photoUri = photoUri
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("dialog_item_save_btn")
            ) {
                Text("Save Item")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
