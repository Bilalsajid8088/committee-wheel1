package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.remote.DailyPayment
import com.example.data.remote.DrawHistory
import com.example.data.remote.Receipt
import com.example.data.remote.effectiveReceiptNumber
import com.example.ui.CommitteeUiState
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.DangerRed
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldOnSecondary
import com.example.ui.theme.GoldSecondary
import com.example.ui.theme.OnEmeraldContainer
import com.example.ui.theme.OnGoldContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenSoft
import com.example.ui.utils.PlatformActions

private enum class ReceiptFilterMode {
    ACTIVE_COMMITTEE, PAYOUT_RECEIPTS, ALL_COMMITTEES, DAILY_PAYMENTS
}

@Composable
fun ReceiptsScreen(
    state: CommitteeUiState,
    strings: AppStrings,
    onOpenReceipt: (Receipt) -> Unit,
    onOpenDailyReceipt: (DailyPayment) -> Unit,
    onOpenPayoutReceipt: (DrawHistory) -> Unit
) {
    var filterMode by remember { mutableStateOf(ReceiptFilterMode.ACTIVE_COMMITTEE) }

    val displayedReceipts = when (filterMode) {
        ReceiptFilterMode.ACTIVE_COMMITTEE -> state.receipts
        ReceiptFilterMode.ALL_COMMITTEES -> state.allReceipts
        ReceiptFilterMode.DAILY_PAYMENTS, ReceiptFilterMode.PAYOUT_RECEIPTS -> emptyList()
    }
    val displayedDailyPayments = if (filterMode == ReceiptFilterMode.DAILY_PAYMENTS) {
        state.dailyPayments
    } else {
        emptyList()
    }
    val displayedPayoutDraws = if (filterMode == ReceiptFilterMode.PAYOUT_RECEIPTS) {
        state.drawHistory
    } else {
        emptyList()
    }

    val heroLabel = when (filterMode) {
        ReceiptFilterMode.ACTIVE_COMMITTEE -> "${state.activeCommittee.name} • ${strings.netBalanceLabel}"
        ReceiptFilterMode.PAYOUT_RECEIPTS -> strings.totalDisbursedMinusLabel
        ReceiptFilterMode.ALL_COMMITTEES -> "${strings.allCommitteesLabel} • ${strings.netBalanceLabel}"
        ReceiptFilterMode.DAILY_PAYMENTS -> strings.dailyCycleTotalLabel
    }
    val heroAmount = when (filterMode) {
        ReceiptFilterMode.ACTIVE_COMMITTEE -> state.activeNetBalance
        ReceiptFilterMode.PAYOUT_RECEIPTS -> -state.activeTotalDisbursed
        ReceiptFilterMode.ALL_COMMITTEES -> state.netBalanceAllCommittees
        ReceiptFilterMode.DAILY_PAYMENTS -> state.dailyPayments.sumOf { it.amount }
    }
    val subCollected = when (filterMode) {
        ReceiptFilterMode.ACTIVE_COMMITTEE -> state.activeAllTimeCollected
        ReceiptFilterMode.ALL_COMMITTEES -> state.grossCollectedAllCommittees
        else -> 0L
    }
    val subDisbursed = when (filterMode) {
        ReceiptFilterMode.ACTIVE_COMMITTEE -> state.activeTotalDisbursed
        ReceiptFilterMode.ALL_COMMITTEES -> state.totalDisbursedAllCommittees
        else -> 0L
    }
    val itemCount = when (filterMode) {
        ReceiptFilterMode.DAILY_PAYMENTS -> displayedDailyPayments.size
        ReceiptFilterMode.PAYOUT_RECEIPTS -> displayedPayoutDraws.size
        else -> displayedReceipts.size
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = EmeraldContainer),
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = heroLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = OnEmeraldContainer.copy(alpha = 0.85f)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = PlatformActions.formatSignedAmount(
                                    amount = heroAmount,
                                    currency = state.activeCommittee.currency
                                ),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (heroAmount < 0L) GoldSecondary else OnEmeraldContainer
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = OnEmeraldContainer
                        )
                    }
                    if (filterMode == ReceiptFilterMode.ACTIVE_COMMITTEE || filterMode == ReceiptFilterMode.ALL_COMMITTEES) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "${strings.grossCollectedLabel}: ${PlatformActions.formatAmount(subCollected, state.activeCommittee.currency)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OnEmeraldContainer,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            Surface(
                                color = GoldContainer.copy(alpha = 0.8f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "${strings.totalDisbursedMinusLabel}: -${PlatformActions.formatAmount(subDisbursed, state.activeCommittee.currency)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (subDisbursed > 0L) DangerRed else OnGoldContainer,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.receiptsTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Surface(
                    color = SuccessGreenSoft,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "$itemCount ${strings.receiptsCountSuffix}",
                        style = MaterialTheme.typography.labelLarge,
                        color = SuccessGreen,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = filterMode == ReceiptFilterMode.ACTIVE_COMMITTEE,
                        onClick = { filterMode = ReceiptFilterMode.ACTIVE_COMMITTEE },
                        label = { Text(state.activeCommittee.name) }
                    )
                }
                item {
                    FilterChip(
                        selected = filterMode == ReceiptFilterMode.PAYOUT_RECEIPTS,
                        onClick = { filterMode = ReceiptFilterMode.PAYOUT_RECEIPTS },
                        label = { Text("🏆 ${strings.payoutReceiptFilterLabel} (${state.drawHistory.size})") }
                    )
                }
                if (state.committees.size > 1) {
                    item {
                        FilterChip(
                            selected = filterMode == ReceiptFilterMode.ALL_COMMITTEES,
                            onClick = { filterMode = ReceiptFilterMode.ALL_COMMITTEES },
                            label = { Text(strings.allCommitteesLabel) }
                        )
                    }
                }
                item {
                    FilterChip(
                        selected = filterMode == ReceiptFilterMode.DAILY_PAYMENTS,
                        onClick = { filterMode = ReceiptFilterMode.DAILY_PAYMENTS },
                        label = { Text("${strings.dailyPaymentsFilterLabel} (${state.dailyPayments.size})") }
                    )
                }
            }
        }

        if (filterMode == ReceiptFilterMode.PAYOUT_RECEIPTS) {
            if (displayedPayoutDraws.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = strings.payoutReceiptsEmpty,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp)
                        )
                    }
                }
            } else {
                items(displayedPayoutDraws, key = { it.id }) { draw ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = GoldContainer.copy(alpha = 0.55f)),
                        border = BorderStroke(1.dp, GoldSecondary.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "🏆 ${draw.memberName} • ${PlatformActions.formatAmount(draw.poolAmount, draw.currency)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = OnGoldContainer
                                )
                                Text(
                                    text = "${draw.committeeName} • ${draw.effectiveReceiptNumber()} • ${strings.drawWord} #${draw.roundNumber} (${draw.cycleLabel})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = OnGoldContainer.copy(alpha = 0.85f)
                                )
                                Text(
                                    text = "${strings.payoutMinusNotePrefix} -${PlatformActions.formatAmount(draw.poolAmount, draw.currency)} • ${PlatformActions.formatDate(draw.createdAt, strings.langCode)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = DangerRed
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { onOpenPayoutReceipt(draw) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = GoldSecondary,
                                    contentColor = GoldOnSecondary
                                )
                            ) {
                                Icon(Icons.Rounded.EmojiEvents, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.receiptBtn)
                            }
                        }
                    }
                }
            }
        } else if (filterMode == ReceiptFilterMode.DAILY_PAYMENTS) {
            if (displayedDailyPayments.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = strings.dailyEmptyHistory,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp)
                        )
                    }
                }
            } else {
                items(displayedDailyPayments, key = { it.id }) { payment ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${payment.memberName} • ${PlatformActions.formatAmount(payment.amount, payment.currency)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${payment.committeeName} • ${payment.receiptNumber} • ${payment.dateKey}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = PlatformActions.formatDate(payment.createdAt, strings.langCode),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(onClick = { onOpenDailyReceipt(payment) }) {
                                Icon(Icons.Rounded.ReceiptLong, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.receiptBtn)
                            }
                        }
                    }
                }
            }
        } else {
            if (displayedReceipts.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = strings.receiptsEmpty,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp)
                        )
                    }
                }
            } else {
                items(displayedReceipts, key = { it.id }) { receipt ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${receipt.memberName} • ${PlatformActions.formatAmount(receipt.amount, receipt.currency)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${receipt.committeeName} • ${receipt.receiptNumber} • ${receipt.cycleLabel}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = PlatformActions.formatDate(receipt.createdAt, strings.langCode),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(onClick = { onOpenReceipt(receipt) }) {
                                Icon(Icons.Rounded.ReceiptLong, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.receiptBtn)
                            }
                        }
                    }
                }
            }
        }
    }
}
