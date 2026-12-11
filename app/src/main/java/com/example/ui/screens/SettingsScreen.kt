package com.example.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.remote.Committee
import com.example.ui.CommitteeUiState
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerRedSoft
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.OnEmeraldContainer
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurfaceElevated
import com.example.ui.utils.PlatformActions

@Composable
fun SettingsScreen(
    state: CommitteeUiState,
    strings: AppStrings,
    userEmail: String?,
    onSaveSettings: (name: String, amount: Long, totalMonths: Int, cycle: String, currency: String) -> Unit,
    onApplyDefault6000: () -> Unit,
    onSelectCommittee: (String) -> Unit,
    onOpenNewCommittee: () -> Unit,
    onDeleteCommittee: (String) -> Unit,
    onChangeLanguage: (String) -> Unit,
    onSignOut: () -> Unit,
    onResetAll: () -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(state.activeCommittee.name) }
    var amount by remember { mutableStateOf(state.activeCommittee.monthlyAmount.toString()) }
    var totalMonths by remember { mutableStateOf(state.activeTotalMonths.toString()) }
    var cycle by remember { mutableStateOf(state.activeCommittee.cycleLabel) }
    var currency by remember { mutableStateOf(state.activeCommittee.currency) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var committeeToDelete by remember { mutableStateOf<Committee?>(null) }

    LaunchedEffect(state.activeCommittee) {
        name = state.activeCommittee.name
        amount = state.activeCommittee.monthlyAmount.toString()
        totalMonths = state.activeCommittee.totalMonths.coerceIn(1, 120).toString()
        cycle = state.activeCommittee.cycleLabel
        currency = state.activeCommittee.currency
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Language Selector Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Language,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.languageSectionTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val isUr = state.language != "en"
                        Button(
                            onClick = { onChangeLanguage("ur") },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isUr) EmeraldPrimary else SlateSurfaceElevated,
                                contentColor = if (isUr) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("lang_ur_button")
                        ) {
                            Text("اردو (RTL)", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { onChangeLanguage("en") },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (!isUr) EmeraldPrimary else SlateSurfaceElevated,
                                contentColor = if (!isUr) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("lang_en_button")
                        ) {
                            Text("English (LTR)", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // All Committees Management Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${strings.committeesListSettingsTitle} (${state.committees.size})",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Button(
                            onClick = onOpenNewCommittee,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("settings_add_committee_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.addCommittee)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.committees.forEach { committee ->
                            val isActive = committee.id == state.activeCommittee.id
                            val committeeMembers = state.allMembers.filter { it.committeeId == committee.id }
                            Surface(
                                onClick = { onSelectCommittee(committee.id) },
                                color = if (isActive) EmeraldContainer else SlateSurfaceElevated,
                                border = BorderStroke(
                                    1.dp,
                                    if (isActive) EmeraldPrimary else SlateBorder
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = committee.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = if (isActive) OnEmeraldContainer else MaterialTheme.colorScheme.onSurface
                                            )
                                            if (isActive) {
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Surface(
                                                    color = EmeraldPrimary,
                                                    shape = RoundedCornerShape(999.dp)
                                                ) {
                                                    Text(
                                                        text = strings.activeTag,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MaterialTheme.colorScheme.onPrimary,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = "${PlatformActions.formatAmount(committee.monthlyAmount, committee.currency)} • ${committee.totalMonths.coerceIn(1, 120)} ${strings.monthsSuffix} • ${committee.cycleLabel} • ${committeeMembers.size}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (isActive) OnEmeraldContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (state.committees.size > 1) {
                                        IconButton(onClick = { committeeToDelete = committee }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Delete,
                                                contentDescription = strings.deleteCommitteeBtn,
                                                tint = DangerRed
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Active Committee Settings Editor
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = strings.editCommitteeTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(strings.committeeNameLabel) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_name_input")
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
                            .testTag("settings_amount_input")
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
                            .testTag("settings_months_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = cycle,
                        onValueChange = { cycle = it },
                        label = { Text(strings.cycleLabel) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_cycle_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = currency,
                        onValueChange = { currency = it },
                        label = { Text(strings.currencyLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = {
                            val parsedAmount = amount.toLongOrNull() ?: 6000L
                            val parsedMonths = totalMonths.toIntOrNull()?.coerceIn(1, 120) ?: 12
                            onSaveSettings(name, parsedAmount, parsedMonths, cycle, currency)
                            Toast.makeText(context, strings.settingsSavedToast, Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("save_settings_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.saveSettingsBtn)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = {
                            onApplyDefault6000()
                            Toast.makeText(context, strings.default6000AppliedToast, Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("apply_default_6000_button")
                    ) {
                        Text(strings.applyDefault6000Btn)
                    }
                }
            }
        }

        // Account & Sign Out Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = strings.accountSectionTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (!userEmail.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${strings.signedInAs} $userEmail",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = EmeraldContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.cloudSyncActiveNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = OnEmeraldContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.signOut)
                    }
                }
            }
        }

        // Web App Export Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = strings.webExportTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.webExportDesc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { PlatformActions.shareWebAppHtml(context, strings) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("export_html_button")
                    ) {
                        Icon(Icons.Rounded.Code, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.webExportBtn)
                    }
                }
            }
        }

        // Reset All Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = strings.resetSectionTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = DangerRed
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.resetSectionDesc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { showResetConfirm = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DangerRedSoft,
                            contentColor = DangerRed
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("reset_all_button")
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.resetAllBtn)
                    }
                }
            }
        }
    }

    committeeToDelete?.let { c ->
        AlertDialog(
            onDismissRequest = { committeeToDelete = null },
            title = { Text(strings.deleteCommitteeConfirmTitle) },
            text = { Text("${strings.deleteCommitteeConfirmBody} (${c.name})") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCommittee(c.id)
                        committeeToDelete = null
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
                TextButton(onClick = { committeeToDelete = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(strings.resetWarningTitle) },
            text = { Text(strings.resetWarningBody) },
            confirmButton = {
                Button(
                    onClick = {
                        onResetAll()
                        showResetConfirm = false
                        Toast.makeText(context, strings.resetDoneToast, Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DangerRedSoft,
                        contentColor = DangerRed
                    )
                ) {
                    Text(strings.resetConfirmBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}
