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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddBusiness
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.remote.ActivityLog
import com.example.data.remote.AdminUserDetails
import com.example.data.remote.StoreAccount
import com.example.data.remote.UserPrefs
import com.example.ui.CommitteeUiState
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldSecondary
import com.example.ui.utils.PlatformActions

private enum class AdminSubTab {
    STORES, USERS, ACTIVITY
}

private const val SHARED_APP_URL = "https://ais-pre-vmnlgfyuvbnxd2gcfbsxww-690152421150.asia-southeast1.run.app"

@Composable
fun AdminScreen(
    state: CommitteeUiState,
    strings: AppStrings,
    onCreateStore: (storeName: String, ownerName: String, ownerEmail: String, ownerPhone: String) -> Unit,
    onToggleStoreStatus: (StoreAccount) -> Unit,
    onDeleteStore: (StoreAccount) -> Unit,
    onInspectStore: (StoreAccount) -> Unit,
    onInspectUser: (UserPrefs?) -> Unit
) {
    val inspected = state.inspectedUserDetails
    if (inspected != null) {
        AdminUserInspector(
            details = inspected,
            logs = state.adminActivityLogs.filter { it.userId == inspected.user.userId },
            strings = strings,
            onBack = { onInspectUser(null) }
        )
        return
    }

    var subTab by remember { mutableStateOf(AdminSubTab.STORES) }
    var showCreateStoreDialog by remember { mutableStateOf(false) }
    var storeToDelete by remember { mutableStateOf<StoreAccount?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.AdminPanelSettings,
                        contentDescription = null,
                        tint = GoldSecondary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.adminPanelTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AdminStatCard(
                    label = strings.adminStoresCount,
                    value = "${state.adminStores.size}",
                    accent = GoldSecondary,
                    modifier = Modifier.weight(1f)
                )
                AdminStatCard(
                    label = strings.adminUsersCount,
                    value = "${state.adminUsers.size}",
                    accent = EmeraldPrimary,
                    modifier = Modifier.weight(1f)
                )
                AdminStatCard(
                    label = strings.adminEventsCount,
                    value = "${state.adminActivityLogs.size}",
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = subTab == AdminSubTab.STORES,
                    onClick = { subTab = AdminSubTab.STORES },
                    label = { Text(strings.adminStoresTab, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("admin_tab_stores")
                )
                FilterChip(
                    selected = subTab == AdminSubTab.USERS,
                    onClick = { subTab = AdminSubTab.USERS },
                    label = { Text(strings.adminUsersTab, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("admin_tab_users")
                )
                FilterChip(
                    selected = subTab == AdminSubTab.ACTIVITY,
                    onClick = { subTab = AdminSubTab.ACTIVITY },
                    label = { Text(strings.adminActivityTab, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("admin_tab_activity")
                )
            }
        }

        when (subTab) {
            AdminSubTab.STORES -> {
                item {
                    Button(
                        onClick = { showCreateStoreDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_create_store_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(imageVector = Icons.Rounded.AddBusiness, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.createStoreBtn, fontWeight = FontWeight.Bold)
                    }
                }

                if (state.adminStores.isEmpty()) {
                    item {
                        EmptyAdminCard(text = strings.adminNoStores)
                    }
                } else {
                    items(state.adminStores, key = { it.id }) { store ->
                        StoreAccountCard(
                            store = store,
                            strings = strings,
                            onToggleStatus = { onToggleStoreStatus(store) },
                            onInspect = { onInspectStore(store) },
                            onRequestDelete = { storeToDelete = store }
                        )
                    }
                }
            }

            AdminSubTab.USERS -> {
                if (state.adminUsers.isEmpty()) {
                    item { EmptyAdminCard(text = strings.adminNoUsers) }
                } else {
                    items(state.adminUsers, key = { it.userId }) { user ->
                        AdminUserCard(
                            user = user,
                            strings = strings,
                            onInspect = { onInspectUser(user) }
                        )
                    }
                }
            }

            AdminSubTab.ACTIVITY -> {
                if (state.adminActivityLogs.isEmpty()) {
                    item { EmptyAdminCard(text = strings.adminNoActivity) }
                } else {
                    items(state.adminActivityLogs, key = { it.id }) { log ->
                        ActivityLogCard(log = log, language = strings.langCode, showUser = true)
                    }
                }
            }
        }
    }

    if (showCreateStoreDialog) {
        CreateStoreAccountDialog(
            strings = strings,
            onCreate = { storeName, ownerName, ownerEmail, ownerPhone ->
                onCreateStore(storeName, ownerName, ownerEmail, ownerPhone)
                showCreateStoreDialog = false
            },
            onDismiss = { showCreateStoreDialog = false }
        )
    }

    storeToDelete?.let { store ->
        AlertDialog(
            onDismissRequest = { storeToDelete = null },
            title = { Text(strings.deleteStoreConfirmTitle) },
            text = { Text("${strings.deleteStoreConfirmBody}\n\n${store.storeName} (${store.storeCode})") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteStore(store)
                        storeToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(strings.deleteConfirm)
                }
            },
            dismissButton = {
                TextButton(onClick = { storeToDelete = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@Composable
private fun StoreAccountCard(
    store: StoreAccount,
    strings: AppStrings,
    onToggleStatus: () -> Unit,
    onInspect: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val context = LocalContext.current
    val isActive = store.status == "active"

    val inviteMessage = remember(store, strings.langCode) {
        if (strings.langCode == "en") {
            buildString {
                appendLine("🏪 Your Store Panel is Ready!")
                appendLine("Store: ${store.storeName}")
                appendLine("Store Code: ${store.storeCode}")
                if (store.ownerEmail.isNotBlank()) appendLine("Assigned Email: ${store.ownerEmail}")
                appendLine("Open App Link: $SHARED_APP_URL")
                append("Sign in with Google and enter your Store Code to activate your Store Panel.")
            }
        } else {
            buildString {
                appendLine("🏪 آپ کا سٹور پینل تیار ہے!")
                appendLine("سٹور کا نام: ${store.storeName}")
                appendLine("سٹور ایکسیس کوڈ: ${store.storeCode}")
                if (store.ownerEmail.isNotBlank()) appendLine("مختص ای میل: ${store.ownerEmail}")
                appendLine("ایپ لنک: $SHARED_APP_URL")
                append("گوگل اکاؤنٹ سے لاگ ان کریں اور یہ کوڈ درج کر کے اپنا سٹور پینل کھولیں۔")
            }
        }
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (isActive) EmeraldPrimary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.error.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Storefront, contentDescription = null, tint = GoldSecondary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = store.storeName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    color = if (isActive) EmeraldPrimary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = if (isActive) strings.storeStatusActive else strings.storeStatusSuspended,
                        color = if (isActive) EmeraldPrimary else MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(strings.storeCodeLabel, style = MaterialTheme.typography.labelSmall)
                        Text(
                            text = store.storeCode,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = GoldSecondary
                        )
                    }
                    IconButton(onClick = {
                        PlatformActions.copyToClipboard(
                            context = context,
                            label = "Store Code",
                            text = store.storeCode,
                            toastMessage = store.storeCode
                        )
                    }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = strings.copyBtn)
                    }
                }
            }

            if (store.ownerName.isNotBlank() || store.ownerEmail.isNotBlank()) {
                Text(
                    text = listOf(store.ownerName, store.ownerEmail, store.ownerPhone)
                        .filter { it.isNotBlank() }
                        .joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = if (!store.claimedByUid.isNullOrBlank()) {
                    "${strings.storeClaimedBy} ${store.claimedByEmail ?: store.claimedByUid}"
                } else {
                    strings.storeUnclaimedLabel
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (!store.claimedByUid.isNullOrBlank()) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        if (store.ownerPhone.isNotBlank()) {
                            PlatformActions.openWhatsApp(context, store.ownerPhone, inviteMessage, strings.langCode)
                        } else {
                            PlatformActions.sharePlainText(context, store.storeName, inviteMessage)
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.shareStoreInviteBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                if (!store.claimedByUid.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = onInspect,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.adminInspectBtn)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onToggleStatus,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(
                        imageVector = if (isActive) Icons.Rounded.Block else Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isActive) strings.suspendStoreBtn else strings.activateStoreBtn)
                }

                OutlinedButton(
                    onClick = onRequestDelete,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.deleteStoreBtn)
                }
            }
        }
    }
}

@Composable
private fun CreateStoreAccountDialog(
    strings: AppStrings,
    onCreate: (storeName: String, ownerName: String, ownerEmail: String, ownerPhone: String) -> Unit,
    onDismiss: () -> Unit
) {
    var storeName by remember { mutableStateOf("") }
    var ownerName by remember { mutableStateOf("") }
    var ownerEmail by remember { mutableStateOf("") }
    var ownerPhone by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.createStoreTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = storeName,
                    onValueChange = { storeName = it },
                    label = { Text(strings.storeNameLabel) },
                    placeholder = { Text(strings.storeNamePlaceholder) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_store_name_input")
                )
                OutlinedTextField(
                    value = ownerName,
                    onValueChange = { ownerName = it },
                    label = { Text(strings.ownerNameLabel) },
                    placeholder = { Text(strings.ownerNamePlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = ownerEmail,
                    onValueChange = { ownerEmail = it },
                    label = { Text(strings.ownerEmailLabel) },
                    placeholder = { Text(strings.ownerEmailPlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = ownerPhone,
                    onValueChange = { ownerPhone = it },
                    label = { Text(strings.ownerPhoneLabel) },
                    placeholder = { Text("03001234567") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(storeName, ownerName, ownerEmail, ownerPhone) },
                enabled = storeName.isNotBlank(),
                modifier = Modifier.testTag("create_store_confirm_button")
            ) {
                Text(strings.createStoreBtn)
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
private fun AdminUserCard(
    user: UserPrefs,
    strings: AppStrings,
    onInspect: () -> Unit
) {
    Card(shape = RoundedCornerShape(16.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.Person, contentDescription = null, tint = EmeraldPrimary)
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = user.displayName.ifBlank { user.email.ifBlank { user.userId } },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (user.email.isNotBlank()) {
                        Text(
                            text = user.email,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!user.assignedStoreName.isNullOrBlank()) {
                        Text(
                            text = "🏪 ${user.assignedStoreName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = GoldSecondary
                        )
                    }
                    Text(
                        text = "${strings.adminLastLogin} ${PlatformActions.formatDate(user.lastLoginAt ?: user.updatedAt, strings.langCode)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            OutlinedButton(onClick = onInspect) {
                Text(strings.adminInspectBtn)
            }
        }
    }
}

@Composable
private fun AdminUserInspector(
    details: AdminUserDetails,
    logs: List<ActivityLog>,
    strings: AppStrings,
    onBack: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.adminBackToUsers)
            }
        }

        item {
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = details.user.displayName.ifBlank { details.user.email },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (details.user.email.isNotBlank()) {
                        Text(details.user.email, style = MaterialTheme.typography.bodyMedium)
                    }
                    if (!details.user.assignedStoreName.isNullOrBlank()) {
                        Text("🏪 ${details.user.assignedStoreName}", color = GoldSecondary, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = "${strings.committeesCountLabel}: ${details.committees.size} • ${strings.tabMembers}: ${details.members.size} • ${strings.tabReceipts}: ${details.receipts.size} • ${strings.tabDaily}: ${details.dailyPayments.size}",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }

        items(details.committees, key = { it.id }) { committee ->
            val commMembers = details.members.filter { it.committeeId == committee.id }
            val commReceipts = details.receipts.filter { it.committeeId == committee.id }
            val commDaily = details.dailyPayments.filter { it.committeeId == committee.id }
            val commDraws = details.draws.filter { it.committeeId == committee.id }
            val totalMoney = commReceipts.sumOf { it.amount } + commDaily.sumOf { it.amount }
            val totalDisbursed = commDraws.sumOf { it.poolAmount }
            val netBalance = totalMoney - totalDisbursed
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(committee.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${PlatformActions.formatAmount(committee.monthlyAmount, committee.currency)} • ${committee.cycleLabel} • ${commMembers.size} ${strings.tabMembers}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "${strings.grossCollectedLabel}: ${PlatformActions.formatAmount(totalMoney, committee.currency)} • ${strings.totalDisbursedMinusLabel}: -${PlatformActions.formatAmount(totalDisbursed, committee.currency)}",
                        color = EmeraldPrimary,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${strings.netBalanceLabel}: ${PlatformActions.formatSignedAmount(netBalance, committee.currency)}",
                        color = GoldSecondary,
                        fontWeight = FontWeight.Bold
                    )
                    if (commDaily.isNotEmpty()) {
                        Text(
                            text = "${strings.dailySectionTitle}: ${commDaily.size} (${PlatformActions.formatAmount(commDaily.sumOf { it.amount }, committee.currency)})",
                            style = MaterialTheme.typography.labelMedium,
                            color = GoldSecondary
                        )
                    }
                    commMembers.forEach { m ->
                        val dailyNote = if (m.dailyPlan || m.dailyPaidTotal > 0L) {
                            " • ${strings.tabDaily}: ${PlatformActions.formatAmount(m.dailyPaidTotal, committee.currency)}"
                        } else ""
                        Text(
                            text = "• ${m.name} ${if (m.paid) "✅" else "⏳"} ${if (m.won) "🏆" else ""}$dailyNote",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "${strings.adminUserActivityTitle} (${logs.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (logs.isEmpty()) {
            item { EmptyAdminCard(text = strings.adminNoActivity) }
        } else {
            items(logs, key = { it.id }) { log ->
                ActivityLogCard(log = log, language = strings.langCode, showUser = false)
            }
        }
    }
}

@Composable
private fun ActivityLogCard(
    log: ActivityLog,
    language: String,
    showUser: Boolean
) {
    Card(shape = RoundedCornerShape(14.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Rounded.History,
                contentDescription = null,
                tint = EmeraldPrimary,
                modifier = Modifier.padding(top = 2.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (showUser) {
                    Text(
                        text = "${log.userName.ifBlank { log.userEmail }}${if (!log.storeName.isNullOrBlank()) " • 🏪 ${log.storeName}" else ""}",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(log.summary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                if (log.details.isNotBlank()) {
                    Text(log.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    text = PlatformActions.formatDate(log.createdAt, language),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AdminStatCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = accent)
        }
    }
}

@Composable
private fun EmptyAdminCard(text: String) {
    Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(20.dp)
        )
    }
}
