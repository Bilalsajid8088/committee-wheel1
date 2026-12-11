package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.remote.ActivityLog
import com.example.data.remote.AdminUserDetails
import com.example.data.remote.Committee
import com.example.data.remote.DailyPayment
import com.example.data.remote.DrawHistory
import com.example.data.remote.FirestoreCommitteeRepository
import com.example.data.remote.Member
import com.example.data.remote.Receipt
import com.example.data.remote.StoreAccount
import com.example.data.remote.UserPrefs
import com.example.data.remote.toPayoutReceipt
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class MemberFilter {
    ALL, UNPAID, PAID, NOT_WON, WINNERS
}

data class MemberTermLedger(
    val memberId: String,
    val totalPaidAllTime: Long,
    val fullTermTarget: Long,
    val remainingBalance: Long,
    val monthsPaidCount: Int,
    val totalMonths: Int,
    val totalWonAmount: Long,
    val wonDraw: DrawHistory?
)

data class CommitteeUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val language: String = "ur",
    val isAdmin: Boolean = false,
    val myStore: StoreAccount? = null,
    val isClaimingStore: Boolean = false,
    val userPrefs: UserPrefs = UserPrefs(),
    val committees: List<Committee> = emptyList(),
    val activeCommittee: Committee = Committee(),
    val allMembers: List<Member> = emptyList(),
    val allDraws: List<DrawHistory> = emptyList(),
    val allReceipts: List<Receipt> = emptyList(),
    val allDailyPayments: List<DailyPayment> = emptyList(),
    val optimisticWonMemberIds: Set<String> = emptySet(),
    val filter: MemberFilter = MemberFilter.ALL,
    val lastWinnerDraw: DrawHistory? = null,
    val activeReceipt: Receipt? = null,
    val reminderMember: Member? = null,
    val editingMember: Member? = null,
    val showNewCommitteeDialog: Boolean = false,
    val adminStores: List<StoreAccount> = emptyList(),
    val adminUsers: List<UserPrefs> = emptyList(),
    val adminActivityLogs: List<ActivityLog> = emptyList(),
    val inspectedUserDetails: AdminUserDetails? = null
) {
    val members: List<Member>
        get() = if (activeCommittee.id.isBlank()) emptyList()
        else allMembers.filter { it.committeeId == activeCommittee.id }

    val drawHistory: List<DrawHistory>
        get() = if (activeCommittee.id.isBlank()) emptyList()
        else allDraws.filter { it.committeeId == activeCommittee.id }

    val receipts: List<Receipt>
        get() = if (activeCommittee.id.isBlank()) allReceipts
        else allReceipts.filter { it.committeeId == activeCommittee.id }

    val dailyPayments: List<DailyPayment>
        get() = if (activeCommittee.id.isBlank()) allDailyPayments
        else allDailyPayments.filter { it.committeeId == activeCommittee.id }

    val dailyMembers: List<Member>
        get() = members.filter { it.dailyPlan || it.dailyPaidTotal > 0L }

    val nonDailyMembers: List<Member>
        get() = members.filter { !it.dailyPlan && it.dailyPaidTotal == 0L }

    val todayDateKey: String
        get() = FirestoreCommitteeRepository.todayDateKey()

    val todayDailyCollected: Long
        get() = dailyPayments.filter { it.dateKey == todayDateKey }.sumOf { it.amount }

    val cycleDailyCollected: Long
        get() = dailyMembers.sumOf { it.dailyPaidTotal }

    val eligibleForWheel: List<Member>
        get() = members.filter { !it.won && it.id !in optimisticWonMemberIds }

    val activeWinners: List<Member>
        get() = members.filter { it.won || it.id in optimisticWonMemberIds }

    val winnersDueThisMonthCount: Int
        get() = activeWinners.count { !it.paid }

    val allWinners: List<Member>
        get() = allMembers.filter { it.won }

    val paidCount: Int
        get() = members.count { it.paid }

    val collectedAmount: Long
        get() = members.sumOf { member ->
            if (member.paid) maxOf(activeCommittee.monthlyAmount, member.dailyPaidTotal)
            else member.dailyPaidTotal
        }

    val activeMonthlyPot: Long
        get() = members.size.toLong() * activeCommittee.monthlyAmount.coerceAtLeast(0L)

    val activeAllTimeCollected: Long
        get() = receipts.sumOf { it.amount } + dailyPayments.sumOf { it.amount }

    val activeTotalDisbursed: Long
        get() = drawHistory.sumOf { it.poolAmount }

    val activeNetBalance: Long
        get() = activeAllTimeCollected - activeTotalDisbursed

    val activeCycleDisbursed: Long
        get() = drawHistory.filter { it.cycleLabel == activeCommittee.cycleLabel }.sumOf { it.poolAmount }

    val activeCycleNetBalance: Long
        get() = collectedAmount - activeCycleDisbursed

    val grossCollectedAllCommittees: Long
        get() = allReceipts.sumOf { it.amount } + allDailyPayments.sumOf { it.amount }

    val totalDisbursedAllCommittees: Long
        get() = allDraws.sumOf { it.poolAmount }

    val netBalanceAllCommittees: Long
        get() = grossCollectedAllCommittees - totalDisbursedAllCommittees

    val totalMoneyAllCommittees: Long
        get() = netBalanceAllCommittees

    val activeTotalMonths: Int
        get() = activeCommittee.totalMonths.coerceIn(1, 120)

    fun ledgerFor(member: Member): MemberTermLedger {
        val monthlyTarget = activeCommittee.monthlyAmount.coerceAtLeast(1L)
        val totalMonths = activeTotalMonths
        val fullTermTarget = monthlyTarget * totalMonths.toLong()
        val receiptsSum = receipts.filter { it.memberId == member.id }.sumOf { it.amount }
        val dailySum = dailyPayments.filter { it.memberId == member.id }.sumOf { it.amount }
        val combined = receiptsSum + dailySum
        val totalPaidAllTime = if (combined > 0L) combined else if (member.paid) monthlyTarget else 0L
        val remainingBalance = (fullTermTarget - totalPaidAllTime).coerceAtLeast(0L)
        val monthsPaidCount = (totalPaidAllTime / monthlyTarget).toInt().coerceAtMost(totalMonths)
        val wonDraws = drawHistory.filter { it.memberId == member.id }
        val wonDraw = wonDraws.firstOrNull()
        val totalWonAmount = wonDraws.sumOf { it.poolAmount }
        return MemberTermLedger(
            memberId = member.id,
            totalPaidAllTime = totalPaidAllTime,
            fullTermTarget = fullTermTarget,
            remainingBalance = remainingBalance,
            monthsPaidCount = monthsPaidCount,
            totalMonths = totalMonths,
            totalWonAmount = totalWonAmount,
            wonDraw = wonDraw
        )
    }

    val filteredMembers: List<Member>
        get() = when (filter) {
            MemberFilter.ALL -> members
            MemberFilter.UNPAID -> members.filter { !it.paid }
            MemberFilter.PAID -> members.filter { it.paid }
            MemberFilter.NOT_WON -> members.filter { !it.won && it.id !in optimisticWonMemberIds }
            MemberFilter.WINNERS -> members.filter { it.won || it.id in optimisticWonMemberIds }
        }
}

@OptIn(ExperimentalCoroutinesApi::class)
class CommitteeViewModel(
    private val repository: FirestoreCommitteeRepository,
    private val currentUserId: String,
    initialLanguage: String
) : ViewModel() {

    private val isAdminUser = repository.isCurrentUserAdmin()

    private val filterFlow = MutableStateFlow(MemberFilter.ALL)
    private val lastWinnerFlow = MutableStateFlow<DrawHistory?>(null)
    private val activeReceiptFlow = MutableStateFlow<Receipt?>(null)
    private val reminderMemberFlow = MutableStateFlow<Member?>(null)
    private val editingMemberFlow = MutableStateFlow<Member?>(null)
    private val showNewCommitteeFlow = MutableStateFlow(false)
    private val errorMessageFlow = MutableStateFlow<String?>(null)
    private val initializedFlow = MutableStateFlow(false)
    private val isClaimingStoreFlow = MutableStateFlow(false)
    private val inspectedUserFlow = MutableStateFlow<UserPrefs?>(null)
    private val optimisticWonFlow = MutableStateFlow<Set<String>>(emptySet())

    private fun Throwable.findFirestoreException(): FirebaseFirestoreException? {
        var cur: Throwable? = this
        while (cur != null) {
            if (cur is FirebaseFirestoreException) return cur
            cur = cur.cause
        }
        return null
    }

    private val prefsFlow = repository.observeUserPrefs(currentUserId)
        .catch { e ->
            val fsEx = e.findFirestoreException()
            if (e is CancellationException && fsEx == null) throw e
            errorMessageFlow.value = (fsEx ?: e).localizedMessage
            emit(null)
        }

    private val myStoreFlow = repository.observeMyStore(currentUserId)
        .catch { e ->
            val fsEx = e.findFirestoreException()
            if (e is CancellationException && fsEx == null) throw e
            emit(null)
        }

    private val committeesFlow = repository.observeCommittees(currentUserId)
        .catch { e ->
            val fsEx = e.findFirestoreException()
            if (e is CancellationException && fsEx == null) throw e
            errorMessageFlow.value = (fsEx ?: e).localizedMessage
            emit(emptyList())
        }

    private val membersFlow = repository.observeMembers(currentUserId)
        .catch { e ->
            val fsEx = e.findFirestoreException()
            if (e is CancellationException && fsEx == null) throw e
            errorMessageFlow.value = (fsEx ?: e).localizedMessage
            emit(emptyList())
        }

    private val drawsFlow = repository.observeDraws(currentUserId)
        .catch { e ->
            val fsEx = e.findFirestoreException()
            if (e is CancellationException && fsEx == null) throw e
            errorMessageFlow.value = (fsEx ?: e).localizedMessage
            emit(emptyList())
        }

    private val receiptsFlow = repository.observeReceipts(currentUserId)
        .catch { e ->
            val fsEx = e.findFirestoreException()
            if (e is CancellationException && fsEx == null) throw e
            errorMessageFlow.value = (fsEx ?: e).localizedMessage
            emit(emptyList())
        }

    private val dailyPaymentsFlow = repository.observeDailyPayments(currentUserId)
        .catch { e ->
            val fsEx = e.findFirestoreException()
            if (e is CancellationException && fsEx == null) throw e
            errorMessageFlow.value = (fsEx ?: e).localizedMessage
            emit(emptyList())
        }

    private val adminStoresFlow = if (isAdminUser) {
        repository.observeAllStoresForAdmin().catch { e ->
            val fsEx = e.findFirestoreException()
            if (e is CancellationException && fsEx == null) throw e
            emit(emptyList())
        }
    } else {
        flowOf(emptyList())
    }

    private val adminUsersFlow = if (isAdminUser) {
        repository.observeAllUsersForAdmin().catch { e ->
            val fsEx = e.findFirestoreException()
            if (e is CancellationException && fsEx == null) throw e
            emit(emptyList())
        }
    } else {
        flowOf(emptyList())
    }

    private val adminLogsFlow = if (isAdminUser) {
        repository.observeAllActivityLogsForAdmin().catch { e ->
            val fsEx = e.findFirestoreException()
            if (e is CancellationException && fsEx == null) throw e
            emit(emptyList())
        }
    } else {
        flowOf(emptyList())
    }

    private val inspectedUserDetailsFlow = inspectedUserFlow.flatMapLatest { user ->
        if (!isAdminUser || user == null) {
            flowOf<AdminUserDetails?>(null)
        } else {
            repository.observeUserDetailsForAdmin(user)
                .map<AdminUserDetails, AdminUserDetails?> { it }
                .catch { e ->
                    val fsEx = e.findFirestoreException()
                    if (e is CancellationException && fsEx == null) throw e
                    emit(null)
                }
        }
    }

    private val cloudDataFlow = combine(
        prefsFlow,
        myStoreFlow,
        committeesFlow,
        membersFlow,
        drawsFlow,
        receiptsFlow,
        dailyPaymentsFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        CloudSnapshot(
            prefs = values[0] as UserPrefs?,
            myStore = values[1] as StoreAccount?,
            committees = values[2] as List<Committee>,
            members = values[3] as List<Member>,
            draws = values[4] as List<DrawHistory>,
            receipts = values[5] as List<Receipt>,
            dailyPayments = values[6] as List<DailyPayment>
        )
    }

    private val uiControlsFlow = combine(
        filterFlow,
        lastWinnerFlow,
        activeReceiptFlow,
        reminderMemberFlow,
        editingMemberFlow
    ) { filter, lastWinner, activeReceipt, reminderMember, editingMember ->
        DialogControls(filter, lastWinner, activeReceipt, reminderMember, editingMember)
    }

    private val adminDataFlow = combine(
        adminStoresFlow,
        adminUsersFlow,
        adminLogsFlow,
        inspectedUserDetailsFlow,
        optimisticWonFlow
    ) { stores, users, logs, inspected, optimisticWon ->
        AdminSnapshot(stores, users, logs, inspected, optimisticWon)
    }

    val uiState: StateFlow<CommitteeUiState> = combine(
        cloudDataFlow,
        uiControlsFlow,
        adminDataFlow,
        showNewCommitteeFlow,
        errorMessageFlow,
        initializedFlow,
        isClaimingStoreFlow
    ) { values ->
        val cloud = values[0] as CloudSnapshot
        val controls = values[1] as DialogControls
        val admin = values[2] as AdminSnapshot
        val showNewComm = values[3] as Boolean
        val errorMsg = values[4] as String?
        val initialized = values[5] as Boolean
        val isClaiming = values[6] as Boolean

        val prefs = cloud.prefs ?: UserPrefs(userId = currentUserId, language = initialLanguage)
        val activeCommittee = cloud.committees.firstOrNull { it.id == prefs.activeCommitteeId }
            ?: cloud.committees.firstOrNull()
            ?: Committee()
        val confirmedWonIds = cloud.members.filter { it.won }.map { it.id }.toSet()
        val effectiveOptimisticWon = admin.optimisticWon - confirmedWonIds

        CommitteeUiState(
            isLoading = !initialized,
            errorMessage = errorMsg,
            language = prefs.language.ifBlank { initialLanguage },
            isAdmin = isAdminUser,
            myStore = cloud.myStore,
            isClaimingStore = isClaiming,
            userPrefs = prefs,
            committees = cloud.committees,
            activeCommittee = activeCommittee,
            allMembers = cloud.members,
            allDraws = cloud.draws,
            allReceipts = cloud.receipts,
            allDailyPayments = cloud.dailyPayments,
            optimisticWonMemberIds = effectiveOptimisticWon,
            filter = controls.filter,
            lastWinnerDraw = controls.lastWinner,
            activeReceipt = controls.activeReceipt,
            reminderMember = controls.reminderMember,
            editingMember = controls.editingMember,
            showNewCommitteeDialog = showNewComm,
            adminStores = admin.stores,
            adminUsers = admin.users,
            adminActivityLogs = admin.logs,
            inspectedUserDetails = admin.inspected
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CommitteeUiState(language = initialLanguage, isAdmin = isAdminUser)
    )

    init {
        viewModelScope.launch {
            val res = repository.ensureUserInitialized(initialLanguage)
            if (res.isFailure) {
                errorMessageFlow.value = res.exceptionOrNull()?.localizedMessage
            }
            initializedFlow.value = true
        }
    }

    fun clearError() {
        errorMessageFlow.value = null
    }

    fun setLanguage(language: String) {
        viewModelScope.launch {
            repository.setLanguage(language, uiState.value.myStore).onFailure {
                errorMessageFlow.value = it.localizedMessage
            }
        }
    }

    fun claimStoreByCode(code: String) {
        viewModelScope.launch {
            isClaimingStoreFlow.value = true
            repository.claimStoreByCode(code)
                .onFailure { errorMessageFlow.value = it.localizedMessage }
            isClaimingStoreFlow.value = false
        }
    }

    fun createStoreAccount(
        storeName: String,
        ownerName: String,
        ownerEmail: String,
        ownerPhone: String,
        onCreated: (StoreAccount) -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.createStoreAccount(storeName, ownerName, ownerEmail, ownerPhone)
                .onSuccess(onCreated)
                .onFailure { errorMessageFlow.value = it.localizedMessage }
        }
    }

    fun toggleStoreStatus(store: StoreAccount) {
        viewModelScope.launch {
            repository.toggleStoreStatus(store)
                .onFailure { errorMessageFlow.value = it.localizedMessage }
        }
    }

    fun deleteStoreAccount(store: StoreAccount) {
        viewModelScope.launch {
            repository.deleteStoreAccount(store)
                .onFailure { errorMessageFlow.value = it.localizedMessage }
        }
    }

    fun inspectUserForAdmin(user: UserPrefs?) {
        inspectedUserFlow.value = user
    }

    fun inspectStoreOwnerForAdmin(store: StoreAccount) {
        val claimedUid = store.claimedByUid ?: return
        val matchedUser = uiState.value.adminUsers.firstOrNull { it.userId == claimedUid }
            ?: UserPrefs(
                userId = claimedUid,
                email = store.claimedByEmail ?: store.ownerEmail,
                displayName = store.ownerName.ifBlank { store.storeName },
                assignedStoreId = store.id,
                assignedStoreName = store.storeName
            )
        inspectedUserFlow.value = matchedUser
    }

    fun selectCommittee(committeeId: String) {
        lastWinnerFlow.value = null
        viewModelScope.launch {
            repository.setActiveCommittee(committeeId).onFailure {
                errorMessageFlow.value = it.localizedMessage
            }
        }
    }

    fun openNewCommitteeDialog() {
        showNewCommitteeFlow.value = true
    }

    fun closeNewCommitteeDialog() {
        showNewCommitteeFlow.value = false
    }

    fun addCommittee(name: String, amount: Long, totalMonths: Int, cycle: String, currency: String) {
        val current = uiState.value
        viewModelScope.launch {
            repository.addCommittee(name, amount, totalMonths, cycle, currency, current.language, current.myStore)
                .onSuccess {
                    showNewCommitteeFlow.value = false
                    lastWinnerFlow.value = null
                }
                .onFailure { errorMessageFlow.value = it.localizedMessage }
        }
    }

    fun saveSettings(name: String, amount: Long, totalMonths: Int, cycle: String, currency: String) {
        val current = uiState.value
        if (current.activeCommittee.id.isBlank()) return
        viewModelScope.launch {
            repository.updateCommittee(
                committee = current.activeCommittee,
                name = name,
                monthlyAmount = amount,
                totalMonths = totalMonths,
                cycleLabel = cycle,
                currency = currency,
                activeMembers = current.members,
                language = current.language,
                store = current.myStore
            ).onFailure { errorMessageFlow.value = it.localizedMessage }
        }
    }

    fun applyDefault6000() {
        val current = uiState.value
        if (current.activeCommittee.id.isBlank()) return
        viewModelScope.launch {
            repository.updateCommittee(
                committee = current.activeCommittee,
                name = current.activeCommittee.name,
                monthlyAmount = 6000L,
                totalMonths = current.activeTotalMonths,
                cycleLabel = current.activeCommittee.cycleLabel,
                currency = current.activeCommittee.currency,
                activeMembers = current.members,
                language = current.language,
                store = current.myStore
            ).onFailure { errorMessageFlow.value = it.localizedMessage }
        }
    }

    fun deleteCommittee(committeeId: String) {
        val current = uiState.value
        if (current.committees.size <= 1) return
        viewModelScope.launch {
            repository.deleteCommittee(committeeId, current.committees, current.myStore)
                .onFailure { errorMessageFlow.value = it.localizedMessage }
        }
    }

    fun setFilter(filter: MemberFilter) {
        filterFlow.value = filter
    }

    fun addMember(name: String, phone: String) {
        val current = uiState.value
        val committeeId = current.activeCommittee.id
        if (committeeId.isBlank()) return
        viewModelScope.launch {
            repository.addMember(committeeId, current.activeCommittee.name, name, phone, current.myStore)
                .onFailure { errorMessageFlow.value = it.localizedMessage }
        }
    }

    fun addDailyMember(name: String, phone: String, dailyAmount: Long) {
        val current = uiState.value
        val committeeId = current.activeCommittee.id
        if (committeeId.isBlank()) return
        viewModelScope.launch {
            repository.addMember(
                committeeId = committeeId,
                committeeName = current.activeCommittee.name,
                name = name,
                phone = phone,
                store = current.myStore,
                dailyPlan = true,
                dailyAmount = dailyAmount
            ).onFailure { errorMessageFlow.value = it.localizedMessage }
        }
    }

    fun enrollMemberInDaily(member: Member, dailyAmount: Long) {
        val current = uiState.value
        viewModelScope.launch {
            repository.enrollMemberInDaily(member, dailyAmount, current.myStore)
                .onFailure { errorMessageFlow.value = it.localizedMessage }
        }
    }

    fun updateDailyRate(member: Member, dailyAmount: Long) {
        val current = uiState.value
        viewModelScope.launch {
            repository.updateDailyRate(member, dailyAmount, current.myStore)
                .onFailure { errorMessageFlow.value = it.localizedMessage }
        }
    }

    fun removeMemberFromDaily(member: Member) {
        val current = uiState.value
        viewModelScope.launch {
            repository.removeMemberFromDaily(member, current.myStore)
                .onFailure { errorMessageFlow.value = it.localizedMessage }
        }
    }

    fun recordDailyPayment(member: Member, amount: Long, note: String = "") {
        val current = uiState.value
        if (current.activeCommittee.id.isBlank()) return
        viewModelScope.launch {
            repository.recordDailyPayment(
                member = member,
                committee = current.activeCommittee,
                amount = amount,
                note = note,
                currentReceiptSeq = current.userPrefs.receiptSeq,
                store = current.myStore
            ).onFailure { errorMessageFlow.value = it.localizedMessage }
        }
    }

    fun deleteDailyPayment(payment: DailyPayment) {
        val current = uiState.value
        if (current.activeCommittee.id.isBlank()) return
        val targetMember = current.allMembers.firstOrNull { it.id == payment.memberId }
        viewModelScope.launch {
            repository.deleteDailyPayment(
                payment = payment,
                committee = current.activeCommittee,
                targetMember = targetMember,
                store = current.myStore
            ).onFailure { errorMessageFlow.value = it.localizedMessage }
        }
    }

    fun openDailyReceipt(payment: DailyPayment) {
        val statusText = if (uiState.value.language == "en") "Daily Paid" else "ڈیلی جمع ہو گئی"
        activeReceiptFlow.value = Receipt(
            id = payment.id,
            userId = payment.userId,
            committeeId = payment.committeeId,
            receiptNumber = payment.receiptNumber,
            memberId = payment.memberId,
            memberName = payment.memberName,
            committeeName = payment.committeeName,
            cycleLabel = "${payment.cycleLabel} (${payment.dateKey})",
            amount = payment.amount,
            currency = payment.currency,
            statusText = statusText,
            createdAt = payment.createdAt,
            updatedAt = payment.createdAt
        )
    }

    fun openEditMember(member: Member) {
        editingMemberFlow.value = member
    }

    fun closeEditMember() {
        editingMemberFlow.value = null
    }

    fun updateMemberDetails(member: Member, name: String, phone: String, won: Boolean) {
        val current = uiState.value
        viewModelScope.launch {
            repository.updateMemberDetails(member, name, phone, won, current.myStore)
                .onSuccess { editingMemberFlow.value = null }
                .onFailure { errorMessageFlow.value = it.localizedMessage }
        }
    }

    fun deleteMember(memberId: String) {
        val current = uiState.value
        val member = current.allMembers.firstOrNull { it.id == memberId } ?: return
        viewModelScope.launch {
            repository.deleteMember(member, current.myStore)
                .onFailure { errorMessageFlow.value = it.localizedMessage }
        }
    }

    fun togglePaid(member: Member) {
        val current = uiState.value
        if (current.activeCommittee.id.isBlank()) return
        viewModelScope.launch {
            repository.togglePaidStatus(
                member = member,
                committee = current.activeCommittee,
                language = current.language,
                currentReceiptSeq = current.userPrefs.receiptSeq,
                store = current.myStore
            ).onSuccess { newReceipt ->
                if (newReceipt != null) {
                    activeReceiptFlow.value = newReceipt
                }
            }.onFailure { errorMessageFlow.value = it.localizedMessage }
        }
    }

    fun toggleWonManual(member: Member) {
        val current = uiState.value
        if (member.won) {
            optimisticWonFlow.value = optimisticWonFlow.value - member.id
        }
        viewModelScope.launch {
            repository.toggleWonManual(member, current.myStore)
                .onFailure { errorMessageFlow.value = it.localizedMessage }
        }
    }

    fun openReceiptById(receiptId: String) {
        val found = uiState.value.allReceipts.firstOrNull { it.id == receiptId }
        if (found != null) {
            activeReceiptFlow.value = found
        }
    }

    fun openReceipt(receipt: Receipt) {
        activeReceiptFlow.value = receipt
    }

    fun closeReceipt() {
        activeReceiptFlow.value = null
    }

    fun openReminder(member: Member) {
        reminderMemberFlow.value = member
    }

    fun closeReminder() {
        reminderMemberFlow.value = null
    }

    fun openPayoutReceipt(draw: DrawHistory) {
        activeReceiptFlow.value = draw.toPayoutReceipt(uiState.value.language)
    }

    fun recordWheelWinner(winner: Member) {
        val current = uiState.value
        if (current.activeCommittee.id.isBlank()) return
        val roundPreview = (current.drawHistory.size + 1).coerceAtLeast(1)
        val poolPreview = current.members.size.toLong() * current.activeCommittee.monthlyAmount.coerceAtLeast(0L)
        val seqPreview = current.userPrefs.receiptSeq.coerceAtLeast(1L)
        val receiptNoPreview = "WIN-${seqPreview.toString().padStart(4, '0')}"
        val instantDraw = DrawHistory(
            id = "pending_${winner.id}_${System.currentTimeMillis()}",
            userId = currentUserId,
            committeeId = current.activeCommittee.id,
            roundNumber = roundPreview,
            memberId = winner.id,
            memberName = winner.name,
            committeeName = current.activeCommittee.name,
            cycleLabel = current.activeCommittee.cycleLabel,
            poolAmount = poolPreview,
            currency = current.activeCommittee.currency,
            receiptNumber = receiptNoPreview
        )
        // Immediately remove winner from wheel slices & announce winner synchronously
        optimisticWonFlow.value = optimisticWonFlow.value + winner.id
        lastWinnerFlow.value = instantDraw

        viewModelScope.launch {
            repository.recordWheelWinner(
                winner = winner,
                committee = current.activeCommittee,
                totalMemberCount = current.members.size,
                existingDrawsCount = current.drawHistory.size,
                currentReceiptSeq = current.userPrefs.receiptSeq,
                store = current.myStore
            ).onSuccess { draw ->
                lastWinnerFlow.value = draw
            }.onFailure { err ->
                optimisticWonFlow.value = optimisticWonFlow.value - winner.id
                if (lastWinnerFlow.value?.id == instantDraw.id) {
                    lastWinnerFlow.value = null
                }
                errorMessageFlow.value = err.localizedMessage
            }
        }
    }

    fun dismissWinnerBanner() {
        lastWinnerFlow.value = null
    }

    fun undoDraw(draw: DrawHistory) {
        val current = uiState.value
        val memberExists = current.allMembers.any { it.id == draw.memberId }
        optimisticWonFlow.value = optimisticWonFlow.value - draw.memberId
        viewModelScope.launch {
            repository.undoDraw(draw, memberExists, current.myStore)
                .onSuccess {
                    if (lastWinnerFlow.value?.memberId == draw.memberId) {
                        lastWinnerFlow.value = null
                    }
                }
                .onFailure { errorMessageFlow.value = it.localizedMessage }
        }
    }

    fun startNewMonthCycle(newCycleLabel: String) {
        val current = uiState.value
        if (current.activeCommittee.id.isBlank()) return
        viewModelScope.launch {
            repository.startNewCycle(
                committee = current.activeCommittee,
                newCycleLabel = newCycleLabel,
                committeeMembers = current.members,
                store = current.myStore
            ).onFailure { errorMessageFlow.value = it.localizedMessage }
        }
    }

    fun resetAllData() {
        val current = uiState.value
        viewModelScope.launch {
            optimisticWonFlow.value = emptySet()
            lastWinnerFlow.value = null
            activeReceiptFlow.value = null
            reminderMemberFlow.value = null
            editingMemberFlow.value = null
            repository.resetAllData(current.language, current.myStore)
                .onFailure { errorMessageFlow.value = it.localizedMessage }
        }
    }

    private data class CloudSnapshot(
        val prefs: UserPrefs?,
        val myStore: StoreAccount?,
        val committees: List<Committee>,
        val members: List<Member>,
        val draws: List<DrawHistory>,
        val receipts: List<Receipt>,
        val dailyPayments: List<DailyPayment>
    )

    private data class DialogControls(
        val filter: MemberFilter,
        val lastWinner: DrawHistory?,
        val activeReceipt: Receipt?,
        val reminderMember: Member?,
        val editingMember: Member?
    )

    private data class AdminSnapshot(
        val stores: List<StoreAccount>,
        val users: List<UserPrefs>,
        val logs: List<ActivityLog>,
        val inspected: AdminUserDetails?,
        val optimisticWon: Set<String>
    )
}
