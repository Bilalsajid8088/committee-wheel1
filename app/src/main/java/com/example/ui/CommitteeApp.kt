package com.example.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.remote.FirestoreCommitteeRepository
import com.example.ui.auth.AuthHelpers
import com.example.ui.auth.AuthScreen
import com.example.ui.components.EditMemberDialog
import com.example.ui.components.NewCommitteeDialog
import com.example.ui.components.ReceiptDialog
import com.example.ui.components.ReminderDialog
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.DailyCommitteeScreen
import com.example.ui.screens.MembersScreen
import com.example.ui.screens.ReceiptsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SpinWheelScreen
import com.example.ui.screens.StoreActivationGateScreen
import com.example.ui.screens.StoreSuspendedScreen
import com.example.ui.theme.CommitteeManagerTheme
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldSecondary
import com.example.ui.utils.PlatformActions
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

enum class AppTab(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    WHEEL(Icons.Rounded.Casino, Icons.Outlined.Casino, "nav_wheel"),
    MEMBERS(Icons.Rounded.Group, Icons.Outlined.Group, "nav_members"),
    DAILY(Icons.Rounded.Today, Icons.Outlined.Today, "nav_daily"),
    RECEIPTS(Icons.AutoMirrored.Rounded.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong, "nav_receipts"),
    SETTINGS(Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings"),
    ADMIN(Icons.Rounded.AdminPanelSettings, Icons.Outlined.AdminPanelSettings, "nav_admin");

    fun label(strings: AppStrings): String = when (this) {
        WHEEL -> strings.tabWheel
        MEMBERS -> strings.tabMembers
        DAILY -> strings.tabDaily
        RECEIPTS -> strings.tabReceipts
        SETTINGS -> strings.tabSettings
        ADMIN -> strings.tabAdmin
    }
}

@Composable
fun AppNavigation() {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences("committee_ui_prefs", Context.MODE_PRIVATE)
    }
    var localLanguage by remember {
        mutableStateOf(prefs.getString("language", "ur") ?: "ur")
    }
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        val strings = stringsFor(localLanguage)
        CommitteeManagerTheme(language = localLanguage) {
            AuthScreen(
                strings = strings,
                onToggleLanguage = {
                    val next = if (localLanguage == "en") "ur" else "en"
                    localLanguage = next
                    prefs.edit().putString("language", next).apply()
                }
            )
        }
    } else {
        key(user.uid) {
            val repository = remember(context) { FirestoreCommitteeRepository.create(context) }
            val vm: CommitteeViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        CommitteeViewModel(
                            repository = repository,
                            currentUserId = user.uid,
                            initialLanguage = localLanguage
                        )
                    }
                }
            )
            val uiState by vm.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(uiState.language) {
                if (uiState.language != localLanguage) {
                    localLanguage = uiState.language
                    prefs.edit().putString("language", uiState.language).apply()
                }
            }

            CommitteeManagerTheme(language = uiState.language) {
                CommitteeApp(
                    viewModel = vm,
                    uiState = uiState,
                    userEmail = user.email ?: user.displayName,
                    onSignOut = {
                        AuthHelpers.signOut(context)
                    }
                )
            }
        }
    }
}

@Composable
fun CommitteeApp(
    viewModel: CommitteeViewModel,
    uiState: CommitteeUiState,
    userEmail: String?,
    onSignOut: suspend () -> Unit
) {
    val strings = stringsFor(uiState.language)
    var currentTab by rememberSaveable { mutableStateOf(AppTab.WHEEL) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(uiState.errorMessage) {
        val msg = uiState.errorMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearError()
        }
    }

    val visibleTabs = remember(uiState.isAdmin) {
        if (uiState.isAdmin) AppTab.entries else AppTab.entries.filter { it != AppTab.ADMIN }
    }

    LaunchedEffect(uiState.isAdmin) {
        if (!uiState.isAdmin && currentTab == AppTab.ADMIN) {
            currentTab = AppTab.WHEEL
        }
    }

    BackHandler(enabled = currentTab != AppTab.WHEEL) {
        currentTab = AppTab.WHEEL
    }

    if (!uiState.isLoading && !uiState.isAdmin) {
        val myStore = uiState.myStore
        if (myStore == null) {
            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
            ) { padding ->
                Box(modifier = Modifier.padding(padding)) {
                    StoreActivationGateScreen(
                        strings = strings,
                        userEmail = userEmail,
                        isClaiming = uiState.isClaimingStore,
                        onClaimStoreCode = viewModel::claimStoreByCode,
                        onToggleLanguage = {
                            val nextLang = if (uiState.language == "en") "ur" else "en"
                            viewModel.setLanguage(nextLang)
                        },
                        onSignOut = { scope.launch { onSignOut() } }
                    )
                }
            }
            return
        } else if (myStore.status != "active") {
            StoreSuspendedScreen(
                strings = strings,
                storeName = myStore.storeName,
                onSignOut = { scope.launch { onSignOut() } }
            )
            return
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        visibleTabs.forEach { tab ->
                            val selected = currentTab == tab
                            val tabLabel = tab.label(strings)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tabLabel
                                    )
                                },
                                label = { Text(tabLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding())
            ) {
                if (useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        visibleTabs.forEach { tab ->
                            val selected = currentTab == tab
                            val tabLabel = tab.label(strings)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tabLabel
                                    )
                                },
                                label = { Text(tabLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    CommitteeHeader(
                        uiState = uiState,
                        strings = strings,
                        onSelectCommittee = viewModel::selectCommittee,
                        onOpenNewCommittee = viewModel::openNewCommitteeDialog,
                        onToggleLanguage = {
                            val nextLang = if (uiState.language == "en") "ur" else "en"
                            viewModel.setLanguage(nextLang)
                        },
                        onSignOut = {
                            scope.launch { onSignOut() }
                        }
                    )

                    if (uiState.isLoading) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator()
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(strings.loadingText)
                            }
                        }
                    } else {
                        Box(modifier = Modifier.weight(1f)) {
                            when (currentTab) {
                                AppTab.WHEEL -> SpinWheelScreen(
                                    state = uiState,
                                    strings = strings,
                                    onWinnerSelected = { viewModel.recordWheelWinner(it) },
                                    onUndoDraw = { viewModel.undoDraw(it) },
                                    onOpenPayoutReceipt = viewModel::openPayoutReceipt
                                )

                                AppTab.MEMBERS -> MembersScreen(
                                    state = uiState,
                                    strings = strings,
                                    onAddMember = viewModel::addMember,
                                    onEditMember = viewModel::openEditMember,
                                    onDeleteMember = viewModel::deleteMember,
                                    onTogglePaid = viewModel::togglePaid,
                                    onToggleWonManual = viewModel::toggleWonManual,
                                    onOpenReceipt = viewModel::openReceiptById,
                                    onOpenPayoutReceipt = viewModel::openPayoutReceipt,
                                    onOpenReminder = viewModel::openReminder,
                                    onSetFilter = viewModel::setFilter,
                                    onStartNewCycle = viewModel::startNewMonthCycle
                                )

                                AppTab.DAILY -> DailyCommitteeScreen(
                                    state = uiState,
                                    strings = strings,
                                    onAddDailyMember = viewModel::addDailyMember,
                                    onEnrollMember = viewModel::enrollMemberInDaily,
                                    onUpdateDailyRate = viewModel::updateDailyRate,
                                    onRemoveFromDaily = viewModel::removeMemberFromDaily,
                                    onRecordPayment = viewModel::recordDailyPayment,
                                    onDeletePayment = viewModel::deleteDailyPayment,
                                    onOpenDailyReceipt = viewModel::openDailyReceipt,
                                    onOpenReminder = viewModel::openReminder
                                )

                                AppTab.RECEIPTS -> ReceiptsScreen(
                                    state = uiState,
                                    strings = strings,
                                    onOpenReceipt = viewModel::openReceipt,
                                    onOpenDailyReceipt = viewModel::openDailyReceipt,
                                    onOpenPayoutReceipt = viewModel::openPayoutReceipt
                                )

                                AppTab.SETTINGS -> SettingsScreen(
                                    state = uiState,
                                    strings = strings,
                                    userEmail = userEmail,
                                    onSaveSettings = viewModel::saveSettings,
                                    onApplyDefault6000 = viewModel::applyDefault6000,
                                    onSelectCommittee = viewModel::selectCommittee,
                                    onOpenNewCommittee = viewModel::openNewCommitteeDialog,
                                    onDeleteCommittee = viewModel::deleteCommittee,
                                    onChangeLanguage = viewModel::setLanguage,
                                    onSignOut = { scope.launch { onSignOut() } },
                                    onResetAll = viewModel::resetAllData
                                )

                                AppTab.ADMIN -> AdminScreen(
                                    state = uiState,
                                    strings = strings,
                                    onCreateStore = { storeName, ownerName, ownerEmail, ownerPhone ->
                                        viewModel.createStoreAccount(storeName, ownerName, ownerEmail, ownerPhone)
                                    },
                                    onToggleStoreStatus = viewModel::toggleStoreStatus,
                                    onDeleteStore = viewModel::deleteStoreAccount,
                                    onInspectStore = viewModel::inspectStoreOwnerForAdmin,
                                    onInspectUser = viewModel::inspectUserForAdmin
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    uiState.reminderMember?.let { member ->
        ReminderDialog(
            member = member,
            committee = uiState.activeCommittee,
            ledger = uiState.ledgerFor(member),
            strings = strings,
            onDismiss = viewModel::closeReminder
        )
    }

    uiState.activeReceipt?.let { receipt ->
        ReceiptDialog(
            receipt = receipt,
            strings = strings,
            onDismiss = viewModel::closeReceipt
        )
    }

    uiState.editingMember?.let { member ->
        EditMemberDialog(
            member = member,
            strings = strings,
            onSave = { newName, newPhone, won ->
                viewModel.updateMemberDetails(member, newName, newPhone, won)
            },
            onDismiss = viewModel::closeEditMember
        )
    }

    if (uiState.showNewCommitteeDialog) {
        NewCommitteeDialog(
            strings = strings,
            onCreate = { name, amount, totalMonths, cycle, currency ->
                viewModel.addCommittee(name, amount, totalMonths, cycle, currency)
            },
            onDismiss = viewModel::closeNewCommitteeDialog
        )
    }
}

@Composable
private fun CommitteeHeader(
    uiState: CommitteeUiState,
    strings: AppStrings,
    onSelectCommittee: (String) -> Unit,
    onOpenNewCommittee: () -> Unit,
    onToggleLanguage: () -> Unit,
    onSignOut: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF0F172A), Color(0xFF064E3B))
                )
            )
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = uiState.activeCommittee.name,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (uiState.isAdmin) {
                        Surface(
                            color = GoldSecondary,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "👑 ${strings.adminBadgeText}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF1E1300),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    } else if (uiState.myStore != null) {
                        Surface(
                            color = GoldSecondary,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "🏪 ${uiState.myStore.storeName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF1E1300),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "${uiState.activeCommittee.cycleLabel} • ${PlatformActions.formatAmount(uiState.activeCommittee.monthlyAmount, uiState.activeCommittee.currency)} • ${uiState.activeTotalMonths} ${strings.monthsSuffix}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFA7F3D0),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    onClick = onToggleLanguage,
                    color = Color.White.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.testTag("header_language_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = strings.languageToggleLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("header_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = strings.signOut,
                        tint = Color.White.copy(alpha = 0.9f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Multi-committee switcher strip + Add Committee button
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(uiState.committees, key = { it.id }) { committee ->
                val isSelected = committee.id == uiState.activeCommittee.id
                Surface(
                    onClick = { onSelectCommittee(committee.id) },
                    color = if (isSelected) EmeraldPrimary else Color.White.copy(alpha = 0.12f),
                    border = if (isSelected) null else BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = committee.name,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isSelected) Color(0xFF032219) else Color.White,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            item {
                Surface(
                    onClick = onOpenNewCommittee,
                    color = GoldSecondary,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.testTag("header_add_committee_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = Color(0xFF1E1300),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = strings.addCommittee,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFF1E1300),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 4 KPI pills: Total Committees, Net Balance (All), This Cycle Collected, Remaining on Wheel
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            KpiPill(
                label = strings.committeesCountLabel,
                value = "${uiState.committees.size}",
                modifier = Modifier.weight(0.8f)
            )
            KpiPill(
                label = strings.netBalanceLabel,
                value = PlatformActions.formatSignedAmount(
                    uiState.netBalanceAllCommittees,
                    uiState.activeCommittee.currency
                ),
                subValue = if (uiState.totalDisbursedAllCommittees > 0L) {
                    "-${PlatformActions.formatAmount(uiState.totalDisbursedAllCommittees, uiState.activeCommittee.currency)}"
                } else null,
                modifier = Modifier.weight(1.35f)
            )
            KpiPill(
                label = strings.activeCollectedLabel,
                value = PlatformActions.formatAmount(
                    uiState.collectedAmount,
                    uiState.activeCommittee.currency
                ),
                subValue = if (uiState.activeCycleDisbursed > 0L) {
                    "${strings.totalDisbursedMinusLabel}: -${PlatformActions.formatAmount(uiState.activeCycleDisbursed, uiState.activeCommittee.currency)}"
                } else null,
                modifier = Modifier.weight(1.2f)
            )
            KpiPill(
                label = strings.remainingWheelLabel,
                value = "${uiState.eligibleForWheel.size}/${uiState.members.size}",
                modifier = Modifier.weight(0.8f)
            )
        }
    }
}

@Composable
private fun KpiPill(
    label: String,
    value: String,
    subValue: String? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.White.copy(alpha = 0.14f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.82f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subValue.isNullOrBlank()) {
                Text(
                    text = subValue,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFFCD34D),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
