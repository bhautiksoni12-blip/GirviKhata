package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.GirviCalculator
import com.example.model.LoanStatus
import com.example.model.ShopProfile
import com.example.ui.DashboardMetrics
import com.example.ui.LoanWithSummary
import com.example.ui.UiState
import com.example.ui.components.GirviLoanCard
import com.example.ui.theme.EmeraldDarkSurface
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GoldChampagne
import com.example.ui.theme.GoldRoyal
import com.example.ui.theme.OverdueCrimson
import com.example.ui.theme.OverdueSoft

@Composable
fun DashboardScreen(
    shopProfile: ShopProfile,
    metrics: DashboardMetrics,
    loansState: UiState<List<LoanWithSummary>>,
    hinglish: Boolean,
    onAddNewGirvi: () -> Unit,
    onOpenLoanDetail: (String) -> Unit,
    onOpenOverdueList: () -> Unit,
    onOpenAllLoans: () -> Unit,
    onOpenCalculator: () -> Unit,
    onOpenReports: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = shopProfile.shopName,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (hinglish) "Aaj ka Girvi Vault & Hisab" else "Today's Girvi Vault & Portfolio",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .testTag("dashboard_rates_chip")
                        .clickable(onClick = onOpenReports)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                        Text(
                            text = "24K: ${GirviCalculator.formatInr(shopProfile.goldRate24kPerGram)}/g",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Silver: ${GirviCalculator.formatInr(shopProfile.silverRatePerGram)}/g",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }

        item {
            VaultHeroCard(metrics = metrics, hinglish = hinglish)
        }

        if (metrics.overdueCount > 0) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("overdue_alert_banner")
                        .clickable(onClick = onOpenOverdueList),
                    colors = CardDefaults.cardColors(containerColor = OverdueSoft),
                    border = BorderStroke(1.dp, OverdueCrimson.copy(alpha = 0.4f)),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = "Overdue alert",
                            tint = OverdueCrimson
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${metrics.overdueCount} Girvi ${if (metrics.overdueCount == 1) "Account" else "Accounts"} Overdue",
                                style = MaterialTheme.typography.titleSmall,
                                color = OverdueCrimson
                            )
                            Text(
                                text = if (hinglish) "Tap karke due khata dekhein aur reminder bhejein" else "Tap to review due dates & send receipts",
                                style = MaterialTheme.typography.bodySmall,
                                color = OverdueCrimson.copy(alpha = 0.85f)
                            )
                        }
                        Text(
                            text = "View",
                            style = MaterialTheme.typography.labelLarge,
                            color = OverdueCrimson
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Filled.Add,
                    label = if (hinglish) "Naya Girvi" else "New Girvi",
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    onClick = onAddNewGirvi,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_new_girvi")
                )
                QuickActionTile(
                    icon = Icons.Filled.Calculate,
                    label = if (hinglish) "Byaj Calc" else "Calculator",
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    onClick = onOpenCalculator,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_calculator")
                )
                QuickActionTile(
                    icon = Icons.Filled.Warning,
                    label = if (hinglish) "Overdue (${metrics.overdueCount})" else "Overdue (${metrics.overdueCount})",
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    onClick = onOpenOverdueList,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_overdue")
                )
                QuickActionTile(
                    icon = Icons.Filled.Analytics,
                    label = if (hinglish) "Hisab" else "Reports",
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    onClick = onOpenReports,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_reports")
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (hinglish) "Haal ke Girvi Khate" else "Active & Recent Girvi",
                    style = MaterialTheme.typography.titleLarge
                )
                TextButton(onClick = onOpenAllLoans) {
                    Text(if (hinglish) "Sab Dekhein" else "See All")
                }
            }
        }

        when (loansState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                    ) {
                        Text(
                            text = loansState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
            is UiState.Success -> {
                val list = loansState.data
                if (list.isEmpty()) {
                    item {
                        EmptyVaultCard(onAddNewGirvi = onAddNewGirvi, hinglish = hinglish)
                    }
                } else {
                    val prioritized = list
                        .sortedWith(
                            compareByDescending<LoanWithSummary> { LoanStatus.fromRaw(it.loan.status) == LoanStatus.ACTIVE }
                                .thenByDescending { it.summary.isOverdue }
                                .thenByDescending { it.loan.pledgeDateMillis }
                        )
                        .take(5)
                    items(prioritized, key = { it.loan.id }) { item ->
                        GirviLoanCard(
                            item = item,
                            hinglish = hinglish,
                            onClick = { onOpenLoanDetail(item.loan.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultHeroCard(
    metrics: DashboardMetrics,
    hinglish: Boolean
) {
    val ltv = if (metrics.totalCollateralValue > 0.0) {
        (metrics.totalActivePrincipal / metrics.totalCollateralValue) * 100.0
    } else 0.0

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, GoldChampagne.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(EmeraldDeep, EmeraldDarkSurface)
                    )
                )
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (hinglish) "Kul Baki Lena (Active Receivable)" else "Total Active Receivable",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFD0E5DC)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = GirviCalculator.formatInr(metrics.totalPayableToday),
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White
                        )
                    }
                    Surface(
                        color = GoldChampagne.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = "${metrics.activeCount} Active",
                                style = MaterialTheme.typography.labelLarge,
                                color = GoldChampagne
                            )
                            Text(
                                text = "${metrics.releasedCount} Closed",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD0E5DC)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HeroSubMetric(
                        label = if (hinglish) "Mool (Principal)" else "Principal Lent",
                        value = GirviCalculator.formatInr(metrics.totalActivePrincipal),
                        modifier = Modifier.weight(1f)
                    )
                    HeroSubMetric(
                        label = if (hinglish) "Byaj Baki (Interest)" else "Accrued Interest",
                        value = GirviCalculator.formatInr(metrics.totalAccruedInterest),
                        valueColor = GoldChampagne,
                        modifier = Modifier.weight(1f)
                    )
                }

                Surface(
                    color = Color.Black.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Diamond,
                                contentDescription = null,
                                tint = GoldChampagne,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Gold ${GirviCalculator.formatWeight(metrics.totalGoldNetGrams)} • Silver ${GirviCalculator.formatWeight(metrics.totalSilverNetGrams)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                        }
                        if (ltv > 0.0) {
                            Text(
                                text = "LTV ${ltv.toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldChampagne
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroSubMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = Color.White
) {
    Surface(
        modifier = modifier,
        color = Color.White.copy(alpha = 0.09f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFD0E5DC)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = valueColor,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(78.dp)
            .clickable(onClick = onClick),
        color = containerColor,
        contentColor = contentColor,
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun EmptyVaultCard(
    onAddNewGirvi: () -> Unit,
    hinglish: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_khata_1797277887047),
                contentDescription = "Empty Girvi Khata",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(MaterialTheme.shapes.medium),
                contentScale = ContentScale.Crop
            )
            Text(
                text = if (hinglish) "Abhi koi Girvi Khata nahi hai" else "Your Girvi Khata is empty",
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = if (hinglish) "Sona ya Chandi girvi rakhne ka naya khata banayein aur automatic byaj track karein." else "Add your first gold or silver pledge account to track interest, payments, and collateral value automatically.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onAddNewGirvi,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("empty_create_girvi_btn"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldRoyal,
                    contentColor = Color.White
                )
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (hinglish) "Pehla Girvi Khata Banayein" else "Create First Girvi Account")
            }
        }
    }
}
