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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.remote.DailyPayment
import com.example.data.remote.Member
import com.example.ui.CommitteeUiState
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerRedSoft
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldSecondary
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.InfoBlueSoft
import com.example.ui.theme.OnEmeraldContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenSoft
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberSoft
import com.example.ui.theme.WhatsAppGreen
import com.example.ui.utils.PlatformActions

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DailyCommitteeScreen(
    state: CommitteeUiState,
    strings: AppStrings,
    onAddDailyMember: (name: String, phone: String, dailyAmount: Long) -> Unit,
    onEnrollMember: (member: Member, dailyAmount: Long) -> Unit,
    onUpdateDailyRate: (member: Member, dailyAmount: Long) -> Unit,
    onRemoveFromDaily: (Member) -> Unit,
    onRecordPayment: (member: Member, amount: Long, note: String) -> Unit,
    onDeletePayment: (DailyPayment) -> Unit,
    onOpenDailyReceipt: (DailyPayment) -> Unit,
    onOpenReminder: (Member) -> Unit
) {
    val currency = state.activeCommittee.currency
    val monthlyTarget = state.activeCommittee.monthlyAmount.coerceAtLeast(1L)

    var nameInput by remember { mutableStateOf("") }
    var phoneInput by remember { mutableStateOf("") }
    var rateInput by remember { mutableStateOf("200") }

    var customPayMember by remember { mutableStateOf<Member?>(null) }
    var editRateMember by remember { mutableStateOf<Member?>(null) }
    var paymentToDelete by remember { mutableStateOf<DailyPayment?>(null) }

    val parsedRate = rateInput.toLongOrNull()?.coerceAtLeast(1L) ?: 200L

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero summary card synced with active monthly committee
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = EmeraldContainer),
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Today, contentDescription = null, tint = GoldSecondary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.dailySectionTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = OnEmeraldContainer
                            )
                        }
                        Surface(
                            color = Color.Black.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "${state.activeCommittee.name} • ${PlatformActions.formatAmount(monthlyTarget, currency)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = OnEmeraldContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = strings.dailySubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = OnEmeraldContainer.copy(alpha = 0.9f)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DailyHeroStat(
                            label = strings.dailyTodayLabel,
                            value = PlatformActions.formatAmount(state.todayDailyCollected, currency),
                            modifier = Modifier.weight(1f)
                        )
                        DailyHeroStat(
                            label = strings.dailyCycleTotalLabel,
                            value = PlatformActions.formatAmount(state.cycleDailyCollected, currency),
                            modifier = Modifier.weight(1f)
                        )
                        DailyHeroStat(
                            label = strings.dailyMembersCountLabel,
                            value = "${state.dailyMembers.size}",
                            modifier = Modifier.weight(0.75f)
                        )
                    }
                }
            }
        }

        // Add Daily Member or Quick-Enroll Existing Member
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = strings.dailyAddMemberTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text(strings.memberNameLabel) },
                        placeholder = { Text(strings.memberNamePlaceholder) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("daily_member_name_input")
                    )

                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { phoneInput = it },
                        label = { Text(strings.memberPhoneLabel) },
                        placeholder = { Text("03001234567") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("daily_member_phone_input")
                    )

                    OutlinedTextField(
                        value = rateInput,
                        onValueChange = { rateInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text(strings.dailyRateLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        leadingIcon = { Icon(Icons.Rounded.Payments, contentDescription = null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("daily_rate_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(100L, 200L, 300L, 500L).forEach { preset ->
                            FilterChip(
                                selected = rateInput == preset.toString(),
                                onClick = { rateInput = preset.toString() },
                                label = { Text("$preset") }
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (nameInput.isNotBlank()) {
                                onAddDailyMember(nameInput.trim(), phoneInput.trim(), parsedRate)
                                nameInput = ""
                                phoneInput = ""
                            }
                        },
                        enabled = nameInput.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("add_daily_member_button")
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.addMemberBtn)
                    }

                    if (state.nonDailyMembers.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = strings.dailyQuickEnrollTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(state.nonDailyMembers, key = { it.id }) { member ->
                                OutlinedButton(
                                    onClick = { onEnrollMember(member, parsedRate) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("enroll_daily_${member.id}")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("${member.name} ($parsedRate)")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Daily Members List
        item {
            Text(
                text = "${strings.dailyMembersCountLabel} (${state.dailyMembers.size})",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (state.dailyMembers.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = strings.dailyEmptyMembers,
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
            items(state.dailyMembers, key = { it.id }) { member ->
                val effectiveRate = member.dailyAmount.coerceAtLeast(1L)
                val paidToday = state.dailyPayments.any {
                    it.memberId == member.id && it.dateKey == state.todayDateKey
                }
                val progress = (member.dailyPaidTotal.toFloat() / monthlyTarget.toFloat()).coerceIn(0f, 1f)
                val remaining = (monthlyTarget - member.dailyPaidTotal).coerceAtLeast(0L)

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = member.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (member.phone.isNotBlank()) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = member.phone,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                } else {
                                    Text(
                                        text = strings.noPhone,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Surface(
                                    color = if (paidToday) SuccessGreenSoft else WarningAmberSoft,
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = if (paidToday) strings.dailyPaidTodayBadge else strings.dailyPendingTodayBadge,
                                        color = if (paidToday) SuccessGreen else WarningAmber,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }

                                Surface(
                                    onClick = { editRateMember = member },
                                    color = InfoBlueSoft,
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier.testTag("edit_daily_rate_${member.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${PlatformActions.formatAmount(effectiveRate, currency)} / ${strings.tabDaily}",
                                            color = InfoBlue,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = strings.dailyEditRateTitle,
                                            tint = InfoBlue,
                                            modifier = Modifier.height(14.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Synced Monthly Progress Box
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${strings.dailyProgressLabel} ${PlatformActions.formatAmount(member.dailyPaidTotal, currency)} / ${PlatformActions.formatAmount(monthlyTarget, currency)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (member.paid) {
                                            strings.statusPaidBadge
                                        } else {
                                            "${strings.dailyRemainingLabel} ${PlatformActions.formatAmount(remaining, currency)}"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (member.paid) SuccessGreen else WarningAmber
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                    color = if (member.paid) SuccessGreen else EmeraldPrimary,
                                    trackColor = MaterialTheme.colorScheme.surface
                                )
                                val ledger = state.ledgerFor(member)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${strings.monthsCompletedLabel} ${ledger.monthsPaidCount}/${ledger.totalMonths} ${strings.monthsSuffix} • ${PlatformActions.formatAmount(ledger.totalPaidAllTime, currency)} / ${PlatformActions.formatAmount(ledger.fullTermTarget, currency)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (member.won) {
                                        Text(
                                            text = strings.statusWonBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = WarningAmber
                                        )
                                    }
                                }
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onRecordPayment(member, effectiveRate, "") },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SuccessGreenSoft,
                                    contentColor = SuccessGreen
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier.testTag("daily_collect_${member.id}")
                            ) {
                                Icon(Icons.Rounded.Payments, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("${strings.dailyCollectBtnPrefix} ${PlatformActions.formatAmount(effectiveRate, currency)}")
                            }

                            OutlinedButton(
                                onClick = { customPayMember = member },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier.testTag("daily_custom_${member.id}")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.dailyCustomCollectBtn)
                            }

                            Button(
                                onClick = { onOpenReminder(member) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = WhatsAppGreen,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier.testTag("daily_reminder_${member.id}")
                            ) {
                                Icon(Icons.Rounded.Send, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.reminderBtn)
                            }

                            if (member.dailyPlan) {
                                OutlinedButton(
                                    onClick = { onRemoveFromDaily(member) },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier.testTag("daily_remove_${member.id}")
                                ) {
                                    Text(strings.dailyRemovePlanBtn)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Daily Payment History
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.dailyHistoryTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Surface(
                    color = SuccessGreenSoft,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "${state.dailyPayments.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = SuccessGreen,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
        }

        if (state.dailyPayments.isEmpty()) {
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
            items(state.dailyPayments, key = { it.id }) { payment ->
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
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${payment.memberName} • +${PlatformActions.formatAmount(payment.amount, payment.currency)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = SuccessGreen
                            )
                            Text(
                                text = "${payment.receiptNumber} • ${payment.dateKey} • ${PlatformActions.formatDate(payment.createdAt, strings.langCode)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (payment.note.isNotBlank()) {
                                Text(
                                    text = payment.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onOpenDailyReceipt(payment) },
                                modifier = Modifier.testTag("daily_receipt_${payment.id}")
                            ) {
                                Icon(
                                    Icons.Rounded.ReceiptLong,
                                    contentDescription = strings.receiptBtn,
                                    tint = EmeraldPrimary
                                )
                            }
                            IconButton(
                                onClick = { paymentToDelete = payment },
                                modifier = Modifier.testTag("daily_delete_payment_${payment.id}")
                            ) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = strings.deleteConfirm,
                                    tint = DangerRed
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    customPayMember?.let { member ->
        var amountText by remember(member.id) {
            mutableStateOf(member.dailyAmount.coerceAtLeast(1L).toString())
        }
        var noteText by remember(member.id) { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { customPayMember = null },
            title = { Text("${strings.dailyCustomAmountTitle} (${member.name})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                        label = { Text(strings.dailyAmountInputLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("daily_custom_amount_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(100L, 200L, 500L, 1000L).forEach { preset ->
                            FilterChip(
                                selected = amountText == preset.toString(),
                                onClick = { amountText = preset.toString() },
                                label = { Text("$preset") }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text(strings.dailyNoteInputLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                val parsed = amountText.toLongOrNull() ?: 0L
                Button(
                    onClick = {
                        if (parsed > 0L) {
                            onRecordPayment(member, parsed, noteText.trim())
                            customPayMember = null
                        }
                    },
                    enabled = parsed > 0L,
                    modifier = Modifier.testTag("daily_custom_confirm_button")
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { customPayMember = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    editRateMember?.let { member ->
        var newRateText by remember(member.id) {
            mutableStateOf(member.dailyAmount.coerceAtLeast(1L).toString())
        }

        AlertDialog(
            onDismissRequest = { editRateMember = null },
            title = { Text("${strings.dailyEditRateTitle} (${member.name})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newRateText,
                        onValueChange = { newRateText = it.filter { ch -> ch.isDigit() } },
                        label = { Text(strings.dailyRateLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(100L, 200L, 300L, 500L).forEach { preset ->
                            FilterChip(
                                selected = newRateText == preset.toString(),
                                onClick = { newRateText = preset.toString() },
                                label = { Text("$preset") }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                val parsed = newRateText.toLongOrNull() ?: 0L
                Button(
                    onClick = {
                        if (parsed > 0L) {
                            onUpdateDailyRate(member, parsed)
                            editRateMember = null
                        }
                    },
                    enabled = parsed > 0L
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { editRateMember = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    paymentToDelete?.let { payment ->
        AlertDialog(
            onDismissRequest = { paymentToDelete = null },
            title = { Text(strings.dailyDeletePaymentTitle) },
            text = {
                Text(
                    "${strings.dailyDeletePaymentBody}\n\n${payment.memberName} • ${PlatformActions.formatAmount(payment.amount, payment.currency)} (${payment.dateKey})"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletePayment(payment)
                        paymentToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DangerRedSoft,
                        contentColor = DangerRed
                    )
                ) {
                    Text(strings.deleteConfirm)
                }
            },
            dismissButton = {
                TextButton(onClick = { paymentToDelete = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@Composable
private fun DailyHeroStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.Black.copy(alpha = 0.22f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = OnEmeraldContainer.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
