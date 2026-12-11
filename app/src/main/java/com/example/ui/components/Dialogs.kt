package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.remote.Committee
import com.example.data.remote.FirestoreCommitteeRepository
import com.example.data.remote.Member
import com.example.data.remote.Receipt
import com.example.data.remote.isPayoutReceipt
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.OutlineStone
import com.example.ui.theme.WhatsAppGreen
import com.example.ui.utils.PlatformActions

@Composable
fun ReminderDialog(
    member: Member,
    committee: Committee,
    ledger: com.example.ui.MemberTermLedger?,
    strings: AppStrings,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var message by remember(member.id, committee, ledger, strings.langCode) {
        mutableStateOf(
            if (member.dailyPlan) {
                PlatformActions.buildDailyReminderMessage(
                    memberName = member.name,
                    committeeName = committee.name,
                    cycleLabel = committee.cycleLabel,
                    dailyAmount = member.dailyAmount,
                    dailyPaidTotal = member.dailyPaidTotal,
                    monthlyTarget = committee.monthlyAmount,
                    currency = committee.currency,
                    language = strings.langCode
                )
            } else {
                PlatformActions.buildReminderMessage(
                    memberName = member.name,
                    committeeName = committee.name,
                    cycleLabel = committee.cycleLabel,
                    amount = committee.monthlyAmount,
                    currency = committee.currency,
                    language = strings.langCode,
                    isWinner = member.won,
                    totalMonths = ledger?.totalMonths ?: committee.totalMonths.coerceIn(1, 120),
                    totalPaidAllTime = ledger?.totalPaidAllTime ?: 0L,
                    fullTermTarget = ledger?.fullTermTarget ?: 0L,
                    remainingTermBalance = ledger?.remainingBalance ?: 0L,
                    monthsPaidCount = ledger?.monthsPaidCount ?: 0
                )
            }
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.reminderDialogTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.close)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 4,
                    maxLines = 7,
                    label = { Text(strings.reminderInputLabel) }
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            PlatformActions.copyToClipboard(
                                context = context,
                                label = "Reminder",
                                text = message,
                                toastMessage = strings.reminderCopiedToast
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("copy_reminder_button")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.copyBtn)
                    }

                    Button(
                        onClick = {
                            PlatformActions.openWhatsApp(context, member.phone, message, strings.langCode)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WhatsAppGreen,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("whatsapp_reminder_button")
                    ) {
                        Icon(Icons.Rounded.Send, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.whatsappBtn)
                    }
                }
            }
        }
    }
}

@Composable
fun ReceiptDialog(
    receipt: Receipt,
    strings: AppStrings,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.receiptDialogTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.close)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                val isPayout = receipt.isPayoutReceipt()
                val paperBg = if (isPayout) Color(0xFFFFFBEB) else Color(0xFFFFFDF7)
                val paperBorder = if (isPayout) Color(0xFFD97706) else Color(0xFF059669)
                val headerTint = if (isPayout) Color(0xFF78350F) else Color(0xFF064E3B)
                val stampBg = if (isPayout) Color(0xFFFEF3C7) else Color(0xFFECFDF5)
                val stampFg = if (isPayout) Color(0xFFB45309) else Color(0xFF047857)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(paperBg, RoundedCornerShape(16.dp))
                        .border(1.5.dp, paperBorder, RoundedCornerShape(16.dp))
                        .padding(16.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = receipt.committeeName,
                            style = MaterialTheme.typography.titleLarge,
                            color = headerTint,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = if (isPayout) strings.officialPayoutReceiptSub else strings.officialReceiptSub,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF475569),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = OutlineStone)
                        Spacer(modifier = Modifier.height(10.dp))

                        ReceiptLine(strings.receiptNoLabel, receipt.receiptNumber, ltrValue = true)
                        ReceiptLine(strings.receiptDateLabel, PlatformActions.formatDate(receipt.createdAt, strings.langCode))
                        ReceiptLine(strings.receiptMemberLabel, receipt.memberName)
                        ReceiptLine(strings.receiptCycleLabel, receipt.cycleLabel)
                        ReceiptLine(
                            label = if (isPayout) strings.receiptWonAmountLabel else strings.receiptAmountLabel,
                            value = PlatformActions.formatAmount(receipt.amount, receipt.currency),
                            highlight = true
                        )
                        if (isPayout) {
                            ReceiptLine(
                                label = strings.payoutMinusNotePrefix,
                                value = "-${PlatformActions.formatAmount(receipt.amount, receipt.currency)}",
                                isWarning = true
                            )
                        }
                        ReceiptLine(strings.receiptStatusLabel, receipt.statusText, isSuccess = true)

                        Spacer(modifier = Modifier.height(14.dp))

                        Surface(
                            color = stampBg,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.5.dp, stampFg),
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = stampFg
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isPayout) strings.payoutReceiptStampText else strings.receiptStampText,
                                    color = stampFg,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { PlatformActions.printReceiptPdf(context, receipt, strings) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("print_receipt_button")
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.printPdfBtn)
                    }

                    OutlinedButton(
                        onClick = {
                            val text = PlatformActions.buildReceiptText(receipt, strings.langCode)
                            PlatformActions.copyToClipboard(
                                context,
                                "Receipt",
                                text,
                                strings.receiptCopiedToast
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("copy_receipt_button")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.copyBtn)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = {
                        PlatformActions.sharePlainText(
                            context,
                            strings.receiptDialogTitle,
                            PlatformActions.buildReceiptText(receipt, strings.langCode)
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WhatsAppGreen,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("share_receipt_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.shareWhatsappBtn)
                }
            }
        }
    }
}

@Composable
private fun ReceiptLine(
    label: String,
    value: String,
    ltrValue: Boolean = false,
    highlight: Boolean = false,
    isSuccess: Boolean = false,
    isWarning: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFF5A6860)
        )
        val valueColor = when {
            isWarning -> Color(0xFFB91C1C)
            isSuccess -> Color(0xFF047857)
            highlight -> Color(0xFF064E3B)
            else -> Color(0xFF0F172A)
        }
        if (ltrValue) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = valueColor
                )
            }
        } else {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = valueColor
            )
        }
    }
}

@Composable
fun NewCycleDialog(
    currentCycle: String,
    strings: AppStrings,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var nextCycle by remember { mutableStateOf(currentCycle) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.newCycleTitle) },
        text = {
            Column {
                Text(strings.newCycleDesc)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = nextCycle,
                    onValueChange = { nextCycle = it },
                    label = { Text(strings.cycleLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(nextCycle) }) {
                Text(strings.startBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}

@Composable
fun EditMemberDialog(
    member: Member,
    strings: AppStrings,
    onSave: (name: String, phone: String, won: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(member.id) { mutableStateOf(member.name) }
    var phone by remember(member.id) { mutableStateOf(member.phone) }
    var won by remember(member.id) { mutableStateOf(member.won) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.editMemberTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.close)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.memberNameLabel) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_member_name_input")
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(strings.memberPhoneLabel) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_member_phone_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = strings.committeeStatusLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { won = false },
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (!won) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(strings.statusWaitingOption)
                    }
                    OutlinedButton(
                        onClick = { won = true },
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (won) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(strings.statusWonOption)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
                                onSave(name, phone, won)
                            }
                        },
                        enabled = name.isNotBlank(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_edit_member_button")
                    ) {
                        Text(strings.save)
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(0.7f)
                    ) {
                        Text(strings.cancel)
                    }
                }
            }
        }
    }
}

@Composable
fun NewCommitteeDialog(
    strings: AppStrings,
    onCreate: (name: String, amount: Long, totalMonths: Int, cycle: String, currency: String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("6000") }
    var totalMonths by remember { mutableStateOf("12") }
    var cycle by remember { mutableStateOf(FirestoreCommitteeRepository.defaultCycleLabel(strings.langCode)) }
    var currency by remember { mutableStateOf(if (strings.langCode == "en") "PKR" else "روپے") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.newCommitteeTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.close)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.committeeNameLabel) },
                    placeholder = { Text(strings.committeeNamePlaceholder) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_committee_name_input")
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it.filter { ch -> ch.isDigit() } },
                    label = { Text(strings.monthlyAmountLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_committee_amount_input")
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = totalMonths,
                    onValueChange = { totalMonths = it.filter { ch -> ch.isDigit() } },
                    label = { Text(strings.totalMonthsLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_committee_months_input")
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = cycle,
                    onValueChange = { cycle = it },
                    label = { Text(strings.cycleLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = currency,
                    onValueChange = { currency = it },
                    label = { Text(strings.currencyLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
                                val parsedAmount = amount.toLongOrNull()?.coerceAtLeast(1L) ?: 6000L
                                val parsedMonths = totalMonths.toIntOrNull()?.coerceIn(1, 120) ?: 12
                                onCreate(name, parsedAmount, parsedMonths, cycle, currency)
                            }
                        },
                        enabled = name.isNotBlank(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("confirm_create_committee_button")
                    ) {
                        Text(strings.createCommitteeBtn)
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(0.7f)
                    ) {
                        Text(strings.cancel)
                    }
                }
            }
        }
    }
}
