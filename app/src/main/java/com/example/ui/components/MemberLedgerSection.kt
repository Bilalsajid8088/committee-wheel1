package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.remote.DrawHistory
import com.example.data.remote.Member
import com.example.data.remote.effectiveReceiptNumber
import com.example.ui.CommitteeUiState
import com.example.ui.MemberTermLedger
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldOnSecondary
import com.example.ui.theme.GoldSecondary
import com.example.ui.theme.OnGoldContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenSoft
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberSoft
import com.example.ui.utils.PlatformActions

@Composable
fun PostWinSummaryCard(
    state: CommitteeUiState,
    strings: AppStrings,
    onFilterWinners: () -> Unit
) {
    val winners = state.activeWinners
    if (winners.isEmpty()) return

    val currency = state.activeCommittee.currency
    val dueWinners = winners.count { !it.paid }
    val paidWinners = winners.count { it.paid }
    val ledgers = winners.map { state.ledgerFor(it) }
    val totalPaidByWinners = ledgers.sumOf { it.totalPaidAllTime }
    val totalRemainingByWinners = ledgers.sumOf { it.remainingBalance }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.2.dp, GoldSecondary.copy(alpha = 0.65f)),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("post_win_summary_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = GoldSecondary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.postWinSectionTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    color = if (dueWinners > 0) WarningAmberSoft else SuccessGreenSoft,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = if (dueWinners > 0) {
                            "${strings.postWinSummaryDue} $dueWinners"
                        } else {
                            "${strings.postWinSummaryPaid} $paidWinners/${winners.size}"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (dueWinners > 0) WarningAmber else SuccessGreen,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = strings.postWinRuleNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = SuccessGreenSoft.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                        Text(
                            text = strings.fullTermPaidLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = PlatformActions.formatAmount(totalPaidByWinners, currency),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = SuccessGreen
                        )
                    }
                }
                Surface(
                    color = WarningAmberSoft.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                        Text(
                            text = strings.fullTermRemainingLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = PlatformActions.formatAmount(totalRemainingByWinners, currency),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = WarningAmber
                        )
                    }
                }
            }

            Button(
                onClick = onFilterWinners,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldSecondary,
                    contentColor = GoldOnSecondary
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .testTag("filter_post_win_button")
            ) {
                Text(
                    text = if (dueWinners > 0) {
                        "${strings.filterWinnersLedger} (${winners.size}) • $dueWinners ${strings.statusUnpaidBadge}"
                    } else {
                        "${strings.filterWinnersLedger} (${winners.size}) — ${strings.postWinAllClear}"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun MemberTermProgressStrip(
    member: Member,
    ledger: MemberTermLedger,
    currency: String,
    strings: AppStrings,
    onOpenPayoutReceipt: ((DrawHistory) -> Unit)? = null
) {
    val progress = (ledger.totalPaidAllTime.toFloat() / ledger.fullTermTarget.coerceAtLeast(1L).toFloat())
        .coerceIn(0f, 1f)
    val bgColor = if (member.won) {
        GoldContainer.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    }

    Surface(
        color = bgColor,
        border = if (member.won) BorderStroke(1.dp, GoldSecondary.copy(alpha = 0.45f)) else null,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (member.won) {
                val drawTag = ledger.wonDraw?.let {
                    "${strings.wonDrawBadgePrefix} #${it.roundNumber} (${it.cycleLabel})"
                } ?: strings.statusWonBadge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🏆 $drawTag",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = OnGoldContainer
                    )
                    Text(
                        text = if (member.paid) strings.thisMonthPaidShort else strings.thisMonthDueShort,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (member.paid) SuccessGreen else WarningAmber
                    )
                }
                ledger.wonDraw?.let { draw ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${strings.totalWonPrefix} ${PlatformActions.formatAmount(ledger.totalWonAmount, currency)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = GoldSecondary
                        )
                        if (onOpenPayoutReceipt != null) {
                            OutlinedButton(
                                onClick = { onOpenPayoutReceipt(draw) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                border = BorderStroke(1.dp, GoldSecondary.copy(alpha = 0.7f)),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = OnGoldContainer)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${strings.payoutReceiptBtn} (${draw.effectiveReceiptNumber()})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OnGoldContainer,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${strings.fullTermPaidLabel} ${PlatformActions.formatAmount(ledger.totalPaidAllTime, currency)} / ${PlatformActions.formatAmount(ledger.fullTermTarget, currency)}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${ledger.monthsPaidCount}/${ledger.totalMonths} ${strings.monthsSuffix}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldPrimary
                )
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = if (ledger.remainingBalance == 0L) SuccessGreen else if (member.won) GoldSecondary else EmeraldPrimary,
                trackColor = MaterialTheme.colorScheme.surface
            )

            Text(
                text = "${strings.fullTermRemainingLabel} ${PlatformActions.formatAmount(ledger.remainingBalance, currency)}",
                style = MaterialTheme.typography.labelSmall,
                color = if (ledger.remainingBalance == 0L) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
