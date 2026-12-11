package com.example.ui.screens

import android.graphics.Paint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.remote.DrawHistory
import com.example.data.remote.Member
import com.example.data.remote.effectiveReceiptNumber
import com.example.data.remote.toPayoutReceipt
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
import com.example.ui.theme.OutlineStone
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurfaceAlt
import com.example.ui.theme.SlateSurfaceElevated
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextLight
import com.example.ui.theme.TextSoft
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WhatsAppGreen
import com.example.ui.utils.PlatformActions
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val SlicePalette = listOf(
    Color(0xFF059669),
    Color(0xFFD97706),
    Color(0xFF0284C7),
    Color(0xFF7C3AED),
    Color(0xFFDB2777),
    Color(0xFF0D9488),
    Color(0xFFDC2626),
    Color(0xFF4F46E5),
    Color(0xFFEA580C),
    Color(0xFF16A34A)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpinWheelScreen(
    state: CommitteeUiState,
    strings: AppStrings,
    onWinnerSelected: (Member) -> Unit,
    onUndoDraw: (DrawHistory) -> Unit,
    onOpenPayoutReceipt: (DrawHistory) -> Unit
) {
    val context = LocalContext.current
    val eligible = state.eligibleForWheel
    val rotationAnim = remember { Animatable(0f) }
    var isSpinning by remember { mutableStateOf(false) }
    var drawToUndo by remember { mutableStateOf<DrawHistory?>(null) }
    val scope = rememberCoroutineScope()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            val currency = state.activeCommittee.currency
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, SlateBorder),
                shape = RoundedCornerShape(18.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PotStatBox(
                        label = strings.monthlyPotLabel,
                        value = PlatformActions.formatAmount(state.activeMonthlyPot, currency),
                        sub = "${state.members.size} × ${PlatformActions.formatAmount(state.activeCommittee.monthlyAmount, currency)}",
                        accent = EmeraldPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    PotStatBox(
                        label = strings.totalDisbursedMinusLabel,
                        value = "-${PlatformActions.formatAmount(state.activeTotalDisbursed, currency)}",
                        sub = "${state.drawHistory.size} ${strings.drawsCountSuffix}",
                        accent = if (state.activeTotalDisbursed > 0L) DangerRed else GoldSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    PotStatBox(
                        label = strings.netBalanceLabel,
                        value = PlatformActions.formatSignedAmount(state.activeNetBalance, currency),
                        sub = "${strings.grossCollectedLabel}: ${PlatformActions.formatAmount(state.activeAllTimeCollected, currency)}",
                        accent = if (state.activeNetBalance < 0L) WarningAmber else SuccessGreen,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(22.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.spinWheelTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Surface(
                            color = EmeraldContainer,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "${eligible.size} ${strings.remainingBadgeSuffix}",
                                style = MaterialTheme.typography.labelLarge,
                                color = OnEmeraldContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    SpinWheelCanvas(
                        eligible = eligible,
                        hasAnyMembers = state.members.isNotEmpty(),
                        emptyNoMembersText = strings.noMembersWheel,
                        allWonText = strings.allMembersWonWheel,
                        rotationDegrees = rotationAnim.value,
                        modifier = Modifier
                            .widthIn(max = 340.dp)
                            .fillMaxWidth(0.9f)
                            .aspectRatio(1f)
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Button(
                        onClick = {
                            val spinPool = eligible.toList()
                            if (isSpinning || spinPool.isEmpty()) return@Button
                            isSpinning = true
                            scope.launch {
                                try {
                                    val winnerIdx = Random.nextInt(spinPool.size)
                                    val sweep = 360f / spinPool.size
                                    val jitter = (Random.nextFloat() - 0.5f) * sweep * 0.55f
                                    val targetMod = ((270f - (winnerIdx * sweep + sweep / 2f + jitter)) % 360f + 360f) % 360f
                                    val currentMod = ((rotationAnim.value % 360f) + 360f) % 360f
                                    val delta = ((targetMod - currentMod) % 360f + 360f) % 360f
                                    val extraTurns = (5 + Random.nextInt(3)) * 360f
                                    val target = rotationAnim.value + extraTurns + delta

                                    rotationAnim.animateTo(
                                        targetValue = target,
                                        animationSpec = tween(
                                            durationMillis = 4500,
                                            easing = CubicBezierEasing(0.12f, 0.88f, 0.16f, 1f)
                                        )
                                    )
                                    onWinnerSelected(spinPool[winnerIdx])
                                } finally {
                                    isSpinning = false
                                }
                            }
                        },
                        enabled = !isSpinning && eligible.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldSecondary,
                            contentColor = GoldOnSecondary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("spin_wheel_button")
                    ) {
                        Icon(Icons.Rounded.Casino, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isSpinning) strings.spinning else strings.spinNow,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    AnimatedVisibility(
                        visible = state.lastWinnerDraw != null,
                        enter = fadeIn() + expandVertically() + scaleIn(initialScale = 0.92f)
                    ) {
                        state.lastWinnerDraw?.let { draw ->
                            val payoutReceipt = remember(draw, strings.langCode) {
                                draw.toPayoutReceipt(strings.langCode)
                            }
                            Surface(
                                color = GoldContainer,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.5.dp, GoldSecondary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 16.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Rounded.EmojiEvents,
                                            contentDescription = null,
                                            tint = GoldSecondary
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = strings.winnerCongrats,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = OnGoldContainer
                                        )
                                    }
                                    Text(
                                        text = draw.memberName,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = OnGoldContainer,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "${strings.totalWonPrefix} ${PlatformActions.formatAmount(draw.poolAmount, draw.currency)} (${strings.drawWord} #${draw.roundNumber})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = GoldSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "${strings.payoutMinusNotePrefix} -${PlatformActions.formatAmount(draw.poolAmount, draw.currency)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = DangerRed,
                                        textAlign = TextAlign.Center
                                    )

                                    // Embedded Winner Payout Receipt shown immediately alongside announcement
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(Color(0xFFFFFBEB), RoundedCornerShape(14.dp))
                                            .border(1.5.dp, Color(0xFFD97706), RoundedCornerShape(14.dp))
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "🧾 ${strings.officialPayoutReceiptSub}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF78350F),
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        HorizontalDivider(color = OutlineStone)
                                        InlineReceiptRow(strings.receiptNoLabel, payoutReceipt.receiptNumber)
                                        InlineReceiptRow(strings.receiptMemberLabel, payoutReceipt.memberName)
                                        InlineReceiptRow(strings.receiptCommitteeLabel, payoutReceipt.committeeName)
                                        InlineReceiptRow(strings.receiptCycleLabel, payoutReceipt.cycleLabel)
                                        InlineReceiptRow(
                                            label = strings.receiptWonAmountLabel,
                                            value = PlatformActions.formatAmount(payoutReceipt.amount, payoutReceipt.currency),
                                            valueColor = Color(0xFFB45309)
                                        )
                                        InlineReceiptRow(
                                            label = strings.receiptStatusLabel,
                                            value = payoutReceipt.statusText,
                                            valueColor = Color(0xFF047857)
                                        )
                                    }

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Button(
                                            onClick = { onOpenPayoutReceipt(draw) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = GoldSecondary,
                                                contentColor = GoldOnSecondary
                                            ),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(strings.payoutReceiptBtn)
                                        }
                                        OutlinedButton(
                                            onClick = { PlatformActions.printReceiptPdf(context, payoutReceipt, strings) },
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(strings.printPdfBtn)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                PlatformActions.copyToClipboard(
                                                    context = context,
                                                    label = "Payout Receipt",
                                                    text = PlatformActions.buildReceiptText(payoutReceipt, strings.langCode),
                                                    toastMessage = strings.receiptCopiedToast
                                                )
                                            },
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(strings.copyBtn)
                                        }
                                        Button(
                                            onClick = {
                                                PlatformActions.sharePlainText(
                                                    context,
                                                    strings.officialPayoutReceiptSub,
                                                    PlatformActions.buildReceiptText(payoutReceipt, strings.langCode)
                                                )
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = WhatsAppGreen,
                                                contentColor = Color.White
                                            ),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(strings.whatsappBtn)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Dedicated Winners Summary Card ("کس کس کی کمیٹی نکل چکی ہے")
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, SlateBorder),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = GoldSecondary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.winnersSummaryTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Surface(
                            color = GoldContainer,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "${state.activeWinners.size}/${state.members.size}",
                                style = MaterialTheme.typography.labelLarge,
                                color = OnGoldContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.wheelRemovedNotice,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    if (state.activeWinners.isEmpty()) {
                        Text(
                            text = strings.winnersSummaryEmpty,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            state.activeWinners.forEachIndexed { idx, winner ->
                                val ledger = state.ledgerFor(winner)
                                val currency = state.activeCommittee.currency
                                Surface(
                                    color = GoldContainer,
                                    border = BorderStroke(1.dp, GoldSecondary.copy(alpha = 0.6f)),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${idx + 1}. 🏆 ${winner.name}",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = OnGoldContainer,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = if (winner.paid) strings.thisMonthPaidShort else strings.thisMonthDueShort,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (winner.paid) SuccessGreen else WarningAmber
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
                                                OutlinedButton(
                                                    onClick = { onOpenPayoutReceipt(draw) },
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                                    border = BorderStroke(1.dp, GoldSecondary.copy(alpha = 0.7f)),
                                                    modifier = Modifier.height(30.dp)
                                                ) {
                                                    Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = OnGoldContainer, modifier = Modifier.size(14.dp))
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
                                        Text(
                                            text = "${strings.fullTermPaidLabel} ${PlatformActions.formatAmount(ledger.totalPaidAllTime, currency)} / ${PlatformActions.formatAmount(ledger.fullTermTarget, currency)} (${ledger.monthsPaidCount}/${ledger.totalMonths} ${strings.monthsSuffix}) • ${strings.fullTermRemainingLabel} ${PlatformActions.formatAmount(ledger.remainingBalance, currency)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = OnGoldContainer.copy(alpha = 0.85f)
                                        )
                                    }
                                }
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.drawHistoryTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                Text(
                    text = "${state.drawHistory.size} ${strings.drawsCountSuffix}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }

        if (state.drawHistory.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = strings.drawHistoryEmpty,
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
            items(state.drawHistory, key = { it.id }) { draw ->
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
                                text = "🏆 ${draw.memberName} • ${PlatformActions.formatAmount(draw.poolAmount, draw.currency)}",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${draw.effectiveReceiptNumber()} • ${strings.drawWord} #${draw.roundNumber} • ${draw.cycleLabel} • ${PlatformActions.formatDate(draw.createdAt, strings.langCode)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onOpenPayoutReceipt(draw) }) {
                            Icon(
                                Icons.Rounded.ReceiptLong,
                                contentDescription = strings.payoutReceiptBtn,
                                tint = GoldSecondary
                            )
                        }
                        IconButton(onClick = { drawToUndo = draw }) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = strings.undoDrawDesc
                            )
                        }
                    }
                }
            }
        }
    }

    drawToUndo?.let { item ->
        AlertDialog(
            onDismissRequest = { drawToUndo = null },
            title = { Text(strings.undoDrawTitle) },
            text = { Text("${strings.undoDrawBodyPrefix} \"${item.memberName}\"") },
            confirmButton = {
                Button(onClick = {
                    onUndoDraw(item)
                    drawToUndo = null
                }) {
                    Text(strings.undoDrawConfirm)
                }
            },
            dismissButton = {
                TextButton(onClick = { drawToUndo = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@Composable
private fun PotStatBox(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun InlineReceiptRow(
    label: String,
    value: String,
    valueColor: Color = Color(0xFF0F172A)
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF5A6860)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
    }
}

@Composable
private fun SpinWheelCanvas(
    eligible: List<Member>,
    hasAnyMembers: Boolean,
    emptyNoMembersText: String,
    allWonText: String,
    rotationDegrees: Float,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val customTypeface = remember(context) {
        ResourcesCompat.getFont(context, R.font.ibm_plex_sans_arabic)
    }

    Box(modifier = modifier, contentAlignment = Alignment.TopCenter) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 14.dp)
        ) {
            val radius = size.minDimension / 2f - 6f
            val center = Offset(size.width / 2f, size.height / 2f)

            if (eligible.isEmpty()) {
                drawCircle(
                    color = SlateSurfaceElevated,
                    radius = radius,
                    center = center
                )
                drawCircle(
                    color = EmeraldPrimary,
                    radius = radius,
                    center = center,
                    style = Stroke(width = 8f)
                )
                drawIntoCanvas { canvas ->
                    val paint = Paint().apply {
                        color = TextLight.toArgb()
                        textSize = size.minDimension * 0.065f
                        textAlign = Paint.Align.CENTER
                        isAntiAlias = true
                        isFakeBoldText = true
                        typeface = customTypeface
                    }
                    val msg = if (!hasAnyMembers) emptyNoMembersText else allWonText
                    canvas.nativeCanvas.drawText(msg, center.x, center.y + 12f, paint)
                }
                return@Canvas
            }

            val sweep = 360f / eligible.size
            val topLeft = Offset(center.x - radius, center.y - radius)
            val arcSize = Size(radius * 2f, radius * 2f)

            eligible.forEachIndexed { index, member ->
                val startAngle = rotationDegrees + index * sweep
                drawArc(
                    color = SlicePalette[index % SlicePalette.size],
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = true,
                    topLeft = topLeft,
                    size = arcSize
                )
                drawArc(
                    color = TextLight,
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = true,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 4f)
                )

                val midRad = Math.toRadians((startAngle + sweep / 2f).toDouble())
                val textRadius = radius * 0.62f
                val tx = center.x + (textRadius * cos(midRad)).toFloat()
                val ty = center.y + (textRadius * sin(midRad)).toFloat()

                drawIntoCanvas { canvas ->
                    val native = canvas.nativeCanvas
                    native.save()
                    native.translate(tx, ty)
                    native.rotate(startAngle + sweep / 2f)
                    val paint = Paint().apply {
                        color = Color.White.toArgb()
                        textSize = when {
                            eligible.size > 12 -> size.minDimension * 0.042f
                            eligible.size > 7 -> size.minDimension * 0.052f
                            else -> size.minDimension * 0.062f
                        }
                        textAlign = Paint.Align.CENTER
                        isAntiAlias = true
                        isFakeBoldText = true
                        typeface = customTypeface
                        setShadowLayer(4f, 0f, 2f, android.graphics.Color.argb(130, 0, 0, 0))
                    }
                    val label = if (member.name.length > 13) member.name.take(12) + "…" else member.name
                    native.drawText(label, 0f, paint.textSize / 3f, paint)
                    native.restore()
                }
            }

            drawCircle(
                color = TextLight,
                radius = radius,
                center = center,
                style = Stroke(width = 10f)
            )

            drawCircle(color = SlateSurfaceAlt, radius = radius * 0.17f, center = center)
            drawCircle(
                color = GoldSecondary,
                radius = radius * 0.17f,
                center = center,
                style = Stroke(width = 8f)
            )
            drawCircle(color = EmeraldPrimary, radius = radius * 0.08f, center = center)
        }

        Canvas(modifier = Modifier.size(30.dp)) {
            val path = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width / 2f, size.height)
                close()
            }
            drawPath(path = path, color = GoldSecondary)
            drawPath(path = path, color = TextLight, style = Stroke(width = 3f))
        }
    }
}
