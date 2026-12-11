package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Send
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
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.remote.DrawHistory
import com.example.data.remote.Member
import com.example.ui.CommitteeUiState
import com.example.ui.MemberFilter
import com.example.ui.components.MemberTermProgressStrip
import com.example.ui.components.NewCycleDialog
import com.example.ui.components.PostWinSummaryCard
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerRedSoft
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.InfoBlueSoft
import com.example.ui.theme.OnEmeraldContainer
import com.example.ui.theme.OnGoldContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenSoft
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberSoft
import com.example.ui.theme.WhatsAppGreen
import com.example.ui.utils.PlatformActions

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MembersScreen(
    state: CommitteeUiState,
    strings: AppStrings,
    onAddMember: (name: String, phone: String) -> Unit,
    onEditMember: (Member) -> Unit,
    onDeleteMember: (String) -> Unit,
    onTogglePaid: (Member) -> Unit,
    onToggleWonManual: (Member) -> Unit,
    onOpenReceipt: (String) -> Unit,
    onOpenPayoutReceipt: (DrawHistory) -> Unit,
    onOpenReminder: (Member) -> Unit,
    onSetFilter: (MemberFilter) -> Unit,
    onStartNewCycle: (String) -> Unit
) {
    var nameInput by remember { mutableStateOf("") }
    var phoneInput by remember { mutableStateOf("") }
    var memberToDelete by remember { mutableStateOf<Member?>(null) }
    var showNewCycleDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = strings.addMemberTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text(strings.memberNameLabel) },
                        placeholder = { Text(strings.memberNamePlaceholder) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("member_name_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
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
                            .testTag("member_phone_input")
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            if (nameInput.isNotBlank()) {
                                onAddMember(nameInput, phoneInput)
                                nameInput = ""
                                phoneInput = ""
                            }
                        },
                        enabled = nameInput.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("add_member_button")
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.addMemberBtn)
                    }
                }
            }
        }

        if (state.activeWinners.isNotEmpty()) {
            item {
                PostWinSummaryCard(
                    state = state,
                    strings = strings,
                    onFilterWinners = { onSetFilter(MemberFilter.WINNERS) }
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
                    text = "${strings.membersListTitle} (${state.filteredMembers.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                OutlinedButton(
                    onClick = { showNewCycleDialog = true },
                    modifier = Modifier.testTag("new_cycle_button")
                ) {
                    Icon(Icons.Rounded.Autorenew, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.newMonthBtn)
                }
            }
        }

        item {
            val filters = listOf(
                MemberFilter.ALL to strings.filterAll,
                MemberFilter.UNPAID to strings.filterUnpaid,
                MemberFilter.PAID to strings.filterPaid,
                MemberFilter.NOT_WON to strings.filterNotWon,
                MemberFilter.WINNERS to "${strings.filterWinnersLedger} (${state.activeWinners.size})"
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filters) { (filter, label) ->
                    FilterChip(
                        selected = state.filter == filter,
                        onClick = { onSetFilter(filter) },
                        label = { Text(label) }
                    )
                }
            }
        }

        if (state.filteredMembers.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = strings.emptyMembersList,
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
            items(state.filteredMembers, key = { it.id }) { member ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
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
                                StatusPill(
                                    text = if (member.paid) strings.statusPaidBadge else strings.statusUnpaidBadge,
                                    bg = if (member.paid) SuccessGreenSoft else WarningAmberSoft,
                                    fg = if (member.paid) SuccessGreen else WarningAmber
                                )
                                StatusPill(
                                    text = if (member.won) strings.statusWonBadge else strings.statusWaitingBadge,
                                    bg = if (member.won) GoldContainer else EmeraldContainer,
                                    fg = if (member.won) OnGoldContainer else OnEmeraldContainer
                                )
                            }
                        }

                        if (member.dailyPlan || member.dailyPaidTotal > 0L) {
                            Spacer(modifier = Modifier.height(8.dp))
                            val monthlyTarget = state.activeCommittee.monthlyAmount.coerceAtLeast(1L)
                            val currency = state.activeCommittee.currency
                            val remaining = (monthlyTarget - member.dailyPaidTotal).coerceAtLeast(0L)
                            val progress = (member.dailyPaidTotal.toFloat() / monthlyTarget.toFloat()).coerceIn(0f, 1f)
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
                                            text = "📅 ${strings.dailyProgressLabel} ${PlatformActions.formatAmount(member.dailyPaidTotal, currency)} / ${PlatformActions.formatAmount(monthlyTarget, currency)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (member.paid) {
                                                strings.dailySyncedBadge
                                            } else {
                                                "${strings.dailyRemainingLabel} ${PlatformActions.formatAmount(remaining, currency)}"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (member.paid) SuccessGreen else InfoBlue
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(999.dp)),
                                        color = if (member.paid) SuccessGreen else EmeraldPrimary,
                                        trackColor = MaterialTheme.colorScheme.surface
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        MemberTermProgressStrip(
                            member = member,
                            ledger = state.ledgerFor(member),
                            currency = state.activeCommittee.currency,
                            strings = strings,
                            onOpenPayoutReceipt = onOpenPayoutReceipt
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onTogglePaid(member) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (member.paid) WarningAmberSoft else SuccessGreenSoft,
                                    contentColor = if (member.paid) WarningAmber else SuccessGreen
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("toggle_paid_${member.id}")
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (member.paid) strings.markUnpaid else strings.markPaid)
                            }

                            val receiptId = member.lastReceiptId
                            if (member.paid && !receiptId.isNullOrBlank()) {
                                Button(
                                    onClick = { onOpenReceipt(receiptId) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.testTag("view_receipt_${member.id}")
                                ) {
                                    Icon(Icons.Rounded.ReceiptLong, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.receiptBtn)
                                }
                            }

                            Button(
                                onClick = { onOpenReminder(member) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = WhatsAppGreen,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("reminder_${member.id}")
                            ) {
                                Icon(Icons.Rounded.Send, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.reminderBtn)
                            }

                            OutlinedButton(
                                onClick = { onEditMember(member) },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = InfoBlueSoft.copy(alpha = 0.45f),
                                    contentColor = InfoBlue
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("edit_member_${member.id}")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.editBtn)
                            }

                            OutlinedButton(
                                onClick = { onToggleWonManual(member) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(if (member.won) strings.backToWheelBtn else strings.markWonBtn)
                            }

                            IconButton(
                                onClick = { memberToDelete = member },
                                modifier = Modifier.testTag("delete_member_${member.id}")
                            ) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = strings.deleteMemberDesc,
                                    tint = DangerRed
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    memberToDelete?.let { m ->
        AlertDialog(
            onDismissRequest = { memberToDelete = null },
            title = { Text(strings.deleteMemberTitle) },
            text = { Text("${strings.deleteMemberBodyPrefix} (${m.name})") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteMember(m.id)
                        memberToDelete = null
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
                TextButton(onClick = { memberToDelete = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    if (showNewCycleDialog) {
        NewCycleDialog(
            currentCycle = state.activeCommittee.cycleLabel,
            strings = strings,
            onConfirm = { label ->
                onStartNewCycle(label)
                showNewCycleDialog = false
            },
            onDismiss = { showNewCycleDialog = false }
        )
    }
}

@Composable
private fun StatusPill(text: String, bg: Color, fg: Color) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(
            text = text,
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
