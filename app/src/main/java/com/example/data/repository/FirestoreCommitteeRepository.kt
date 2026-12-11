package com.example.data.remote

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.WriteBatch
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FirestoreCommitteeRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    companion object {
        const val ADMIN_EMAIL = "drbilalsajidbhutta@gmail.com"
        private val CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        private val SECURE_RANDOM = SecureRandom()

        fun create(context: Context): FirestoreCommitteeRepository {
            val databaseId = context.getString(R.string.firestore_database_id)
            val firestore = FirebaseFirestore.getInstance(databaseId)
            try {
                firestore.firestoreSettings = firestoreSettings {
                    setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                }
            } catch (_: IllegalStateException) {
                // Settings already applied on this Firestore instance
            }
            return FirestoreCommitteeRepository(firestore, Firebase.auth)
        }

        fun defaultCycleLabel(language: String): String {
            val locale = if (language == "en") Locale.ENGLISH else Locale("ur", "PK")
            return SimpleDateFormat("MMMM yyyy", locale).format(Date())
        }

        fun todayDateKey(): String {
            return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        }

        fun generateStoreCode(): String {
            val suffix = (1..5).map { CODE_CHARS[SECURE_RANDOM.nextInt(CODE_CHARS.length)] }.joinToString("")
            return "STR-$suffix"
        }
    }

    fun isCurrentUserAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email?.trim()?.lowercase(Locale.ROOT) == ADMIN_EMAIL
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid ?: throw IllegalStateException("User not signed in")
    }

    private fun currentEmail(): String = auth.currentUser?.email?.trim().orEmpty().take(160)
    private fun currentName(): String = auth.currentUser?.displayName?.trim().orEmpty().take(120)

    private fun userDoc(userId: String) = db.collection("users").document(userId)
    private fun committeesCol(userId: String) = userDoc(userId).collection("committees")
    private fun membersCol(userId: String) = userDoc(userId).collection("members")
    private fun drawsCol(userId: String) = userDoc(userId).collection("draws")
    private fun receiptsCol(userId: String) = userDoc(userId).collection("receipts")
    private fun dailyPaymentsCol(userId: String) = userDoc(userId).collection("dailyPayments")
    private fun storesCol() = db.collection("stores")
    private fun storeCodesCol() = db.collection("storeCodes")
    private fun activityLogsCol() = db.collection("activityLogs")

    private fun buildActivityPayload(
        actionType: String,
        summary: String,
        details: String = "",
        storeId: String? = null,
        storeName: String? = null
    ): Map<String, Any>? {
        val uid = auth.currentUser?.uid ?: return null
        val email = currentEmail()
        val displayName = currentName().ifBlank { email.substringBefore("@").ifBlank { "User" } }
        return buildMap {
            put("userId", uid)
            put("userEmail", email)
            put("userName", displayName)
            if (!storeId.isNullOrBlank()) put("storeId", storeId.take(128))
            if (!storeName.isNullOrBlank()) put("storeName", storeName.take(100))
            put("actionType", actionType.take(50))
            put("summary", summary.take(240).ifBlank { actionType })
            put("details", details.take(300))
            put("createdAt", FieldValue.serverTimestamp())
        }
    }

    private fun addActivityToBatch(
        batch: WriteBatch,
        actionType: String,
        summary: String,
        details: String = "",
        storeId: String? = null,
        storeName: String? = null
    ) {
        val payload = buildActivityPayload(actionType, summary, details, storeId, storeName) ?: return
        batch.set(activityLogsCol().document(), payload)
    }

    fun observeUserPrefs(userId: String): Flow<UserPrefs?> {
        return userDoc(userId)
            .snapshots(MetadataChanges.INCLUDE)
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(UserPrefs::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else {
                    null
                }
            }
    }

    fun observeMyStore(userId: String): Flow<StoreAccount?> {
        return storesCol()
            .whereEqualTo("claimedByUid", userId)
            .limit(1)
            .snapshots(MetadataChanges.INCLUDE)
            .map { snapshot ->
                snapshot.documents.firstOrNull()
                    ?.toObject(StoreAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
    }

    fun observeCommittees(userId: String): Flow<List<Committee>> {
        return committeesCol(userId)
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .snapshots(MetadataChanges.INCLUDE)
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(Committee::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
    }

    fun observeMembers(userId: String): Flow<List<Member>> {
        return membersCol(userId)
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .snapshots(MetadataChanges.INCLUDE)
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(Member::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
    }

    fun observeDraws(userId: String): Flow<List<DrawHistory>> {
        return drawsCol(userId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots(MetadataChanges.INCLUDE)
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(DrawHistory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
    }

    fun observeReceipts(userId: String): Flow<List<Receipt>> {
        return receiptsCol(userId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots(MetadataChanges.INCLUDE)
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(Receipt::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
    }

    fun observeDailyPayments(userId: String): Flow<List<DailyPayment>> {
        return dailyPaymentsCol(userId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots(MetadataChanges.INCLUDE)
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(DailyPayment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
    }

    fun observeAllUsersForAdmin(): Flow<List<UserPrefs>> {
        return db.collection("users")
            .snapshots(MetadataChanges.INCLUDE)
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(UserPrefs::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedByDescending { it.lastLoginAt?.seconds ?: it.updatedAt?.seconds ?: 0L }
            }
    }

    fun observeAllStoresForAdmin(): Flow<List<StoreAccount>> {
        return storesCol()
            .snapshots(MetadataChanges.INCLUDE)
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(StoreAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
    }

    fun observeAllActivityLogsForAdmin(): Flow<List<ActivityLog>> {
        return activityLogsCol()
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(200)
            .snapshots(MetadataChanges.INCLUDE)
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(ActivityLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
    }

    fun observeUserDetailsForAdmin(user: UserPrefs): Flow<AdminUserDetails> {
        return combine(
            observeCommittees(user.userId),
            observeMembers(user.userId),
            observeDraws(user.userId),
            observeReceipts(user.userId),
            observeDailyPayments(user.userId)
        ) { committees, members, draws, receipts, dailyPayments ->
            AdminUserDetails(
                user = user,
                committees = committees,
                members = members,
                draws = draws,
                receipts = receipts,
                dailyPayments = dailyPayments
            )
        }
    }

    suspend fun ensureUserInitialized(defaultLanguage: String): Result<StoreAccount?> {
        val currentUser = auth.currentUser ?: return Result.failure(IllegalStateException("User not signed in"))
        val uid = currentUser.uid
        val email = currentEmail()
        val normalizedEmail = email.lowercase(Locale.ROOT)
        val displayName = currentName()

        return try {
            val prefsRef = userDoc(uid)
            var serverConfirmed = false
            val prefsSnap = try {
                val snap = prefsRef.get(Source.SERVER).await()
                serverConfirmed = true
                snap
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                prefsRef.get(Source.CACHE).await()
            }

            // If offline and server could not confirm existence, read cached store read-only
            // so a second device never overwrites existing UserPrefs or creates a duplicate committee.
            if (!serverConfirmed) {
                val cachedStore = try {
                    storesCol()
                        .whereEqualTo("claimedByUid", uid)
                        .limit(1)
                        .get(Source.CACHE)
                        .await()
                        .documents
                        .firstOrNull()
                        ?.toObject(StoreAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } catch (_: Exception) {
                    null
                }
                return Result.success(cachedStore)
            }

            val committeesSnap = committeesCol(uid).limit(1).get(Source.SERVER).await()

            // Auto-match assigned store by claimedByUid or verified ownerEmail
            var matchedStore: StoreAccount? = storesCol()
                .whereEqualTo("claimedByUid", uid)
                .limit(1)
                .get(Source.SERVER)
                .await()
                .documents
                .firstOrNull()
                ?.toObject(StoreAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

            if (matchedStore == null && currentUser.isEmailVerified && normalizedEmail.isNotBlank()) {
                val emailMatchedDoc = storesCol()
                    .whereEqualTo("ownerEmail", normalizedEmail)
                    .limit(1)
                    .get(Source.SERVER)
                    .await()
                    .documents
                    .firstOrNull()
                if (emailMatchedDoc != null) {
                    val candidate = emailMatchedDoc.toObject(StoreAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    if (candidate != null) {
                        if (candidate.claimedByUid.isNullOrBlank() && candidate.status == "active") {
                            val claimBatch = db.batch()
                            claimBatch.update(
                                emailMatchedDoc.reference,
                                mapOf(
                                    "claimedByUid" to uid,
                                    "claimedByEmail" to normalizedEmail,
                                    "lastActiveAt" to FieldValue.serverTimestamp(),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                            claimBatch.update(
                                storeCodesCol().document(candidate.storeCode),
                                mapOf(
                                    "claimedByUid" to uid,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                            addActivityToBatch(
                                batch = claimBatch,
                                actionType = "STORE_CLAIMED",
                                summary = "Activated store panel: ${candidate.storeName}",
                                details = "Code: ${candidate.storeCode} • Email: $normalizedEmail",
                                storeId = candidate.id,
                                storeName = candidate.storeName
                            )
                            claimBatch.commit().await()
                            matchedStore = candidate.copy(claimedByUid = uid, claimedByEmail = normalizedEmail)
                        } else {
                            matchedStore = candidate
                        }
                    }
                }
            }

            val batch = db.batch()
            var firstCommitteeId: String? = null

            if (committeesSnap.isEmpty) {
                val newCommitteeRef = committeesCol(uid).document()
                firstCommitteeId = newCommitteeRef.id
                val lang = if (prefsSnap.exists()) {
                    prefsSnap.getString("language") ?: defaultLanguage
                } else {
                    defaultLanguage
                }
                val defaultName = if (lang == "en") "Monthly Family Committee" else "ماہانہ فیملی کمیٹی"
                val defaultCurrency = if (lang == "en") "PKR" else "روپے"
                batch.set(
                    newCommitteeRef,
                    mapOf(
                        "userId" to uid,
                        "name" to defaultName,
                        "monthlyAmount" to 6000L,
                        "totalMonths" to 12,
                        "cycleLabel" to defaultCycleLabel(lang),
                        "currency" to defaultCurrency,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                firstCommitteeId = committeesSnap.documents.first().id
            }

            if (!prefsSnap.exists()) {
                val safeLang = if (defaultLanguage == "en") "en" else "ur"
                val prefsData = buildMap<String, Any> {
                    put("userId", uid)
                    put("email", email)
                    put("displayName", displayName)
                    put("language", safeLang)
                    put("activeCommitteeId", firstCommitteeId ?: "")
                    if (matchedStore != null) {
                        put("assignedStoreId", matchedStore.id)
                        put("assignedStoreName", matchedStore.storeName)
                    }
                    put("receiptSeq", 1L)
                    put("lastLoginAt", FieldValue.serverTimestamp())
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.set(prefsRef, prefsData)
            } else {
                val updateMap = mutableMapOf<String, Any>(
                    "email" to email,
                    "displayName" to displayName,
                    "lastLoginAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (firstCommitteeId != null && prefsSnap.getString("activeCommitteeId").isNullOrBlank()) {
                    updateMap["activeCommitteeId"] = firstCommitteeId
                }
                if (matchedStore != null) {
                    updateMap["assignedStoreId"] = matchedStore.id
                    updateMap["assignedStoreName"] = matchedStore.storeName
                }
                batch.update(prefsRef, updateMap)
            }

            if (matchedStore != null && matchedStore.claimedByUid == uid) {
                batch.update(
                    storesCol().document(matchedStore.id),
                    mapOf(
                        "lastActiveAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            addActivityToBatch(
                batch = batch,
                actionType = "USER_LOGIN",
                summary = "${displayName.ifBlank { email }} signed in",
                details = matchedStore?.let { "Store: ${it.storeName} (${it.storeCode})" } ?: email,
                storeId = matchedStore?.id,
                storeName = matchedStore?.storeName
            )

            batch.commit().await()
            Result.success(matchedStore)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid", auth)
            Result.failure(e)
        }
    }

    suspend fun claimStoreByCode(rawCode: String): Result<StoreAccount> {
        val uid = requireUserId()
        val email = currentEmail()
        val cleanCode = rawCode.trim().uppercase(Locale.ROOT)
        if (!cleanCode.matches(Regex("^[a-zA-Z0-9_\\-]{4,32}$"))) {
            return Result.failure(IllegalArgumentException("Invalid store code format"))
        }

        return try {
            val codeSnap = storeCodesCol().document(cleanCode).get().await()
            if (!codeSnap.exists()) {
                return Result.failure(IllegalStateException("Store code not found"))
            }
            val status = codeSnap.getString("status") ?: "suspended"
            if (status != "active") {
                return Result.failure(IllegalStateException("This store account is currently suspended"))
            }
            val existingClaimer = codeSnap.getString("claimedByUid")
            if (!existingClaimer.isNullOrBlank() && existingClaimer != uid) {
                return Result.failure(IllegalStateException("This store code is already claimed by another user"))
            }
            val storeId = codeSnap.getString("storeId")
                ?: return Result.failure(IllegalStateException("Store reference missing"))
            val storeName = codeSnap.getString("storeName") ?: "Store"

            if (existingClaimer != uid) {
                val batch = db.batch()
                batch.update(
                    storeCodesCol().document(cleanCode),
                    mapOf(
                        "claimedByUid" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    storesCol().document(storeId),
                    mapOf(
                        "claimedByUid" to uid,
                        "claimedByEmail" to email.lowercase(Locale.ROOT),
                        "lastActiveAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    userDoc(uid),
                    mapOf(
                        "assignedStoreId" to storeId,
                        "assignedStoreName" to storeName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                addActivityToBatch(
                    batch = batch,
                    actionType = "STORE_CLAIMED",
                    summary = "Claimed store panel: $storeName",
                    details = "Code: $cleanCode • Email: $email",
                    storeId = storeId,
                    storeName = storeName
                )
                batch.commit().await()
            }

            val storeSnap = storesCol().document(storeId).get().await()
            val store = storeSnap.toObject(StoreAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Unable to load store details"))
            Result.success(store)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "storeCodes/$cleanCode", auth)
            Result.failure(e)
        }
    }

    suspend fun createStoreAccount(
        storeName: String,
        ownerName: String,
        ownerEmail: String,
        ownerPhone: String
    ): Result<StoreAccount> {
        val uid = requireUserId()
        if (!isCurrentUserAdmin()) {
            return Result.failure(IllegalStateException("Admin access required"))
        }
        val cleanStoreName = storeName.trim().take(100)
        if (cleanStoreName.isBlank()) {
            return Result.failure(IllegalArgumentException("Store name is required"))
        }
        val cleanOwnerName = ownerName.trim().take(100)
        val cleanOwnerEmail = ownerEmail.trim().lowercase(Locale.ROOT).take(160)
        val cleanOwnerPhone = ownerPhone.trim().take(30)
        val storeCode = generateStoreCode()

        return try {
            val storeRef = storesCol().document()
            val codeRef = storeCodesCol().document(storeCode)
            val batch = db.batch()
            batch.set(
                storeRef,
                mapOf(
                    "storeName" to cleanStoreName,
                    "storeCode" to storeCode,
                    "ownerName" to cleanOwnerName,
                    "ownerEmail" to cleanOwnerEmail,
                    "ownerPhone" to cleanOwnerPhone,
                    "status" to "active",
                    "createdByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                codeRef,
                mapOf(
                    "storeId" to storeRef.id,
                    "storeName" to cleanStoreName,
                    "status" to "active",
                    "createdByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            addActivityToBatch(
                batch = batch,
                actionType = "STORE_CREATED",
                summary = "Created store panel: $cleanStoreName",
                details = "Code: $storeCode${if (cleanOwnerEmail.isNotBlank()) " • $cleanOwnerEmail" else ""}",
                storeId = storeRef.id,
                storeName = cleanStoreName
            )
            batch.commit().await()
            Result.success(
                StoreAccount(
                    id = storeRef.id,
                    storeName = cleanStoreName,
                    storeCode = storeCode,
                    ownerName = cleanOwnerName,
                    ownerEmail = cleanOwnerEmail,
                    ownerPhone = cleanOwnerPhone,
                    status = "active",
                    createdByUid = uid,
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "stores", auth)
            Result.failure(e)
        }
    }

    suspend fun toggleStoreStatus(store: StoreAccount): Result<Unit> {
        if (!isCurrentUserAdmin()) return Result.failure(IllegalStateException("Admin access required"))
        val nextStatus = if (store.status == "active") "suspended" else "active"
        return try {
            val batch = db.batch()
            batch.update(
                storesCol().document(store.id),
                mapOf(
                    "status" to nextStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                storeCodesCol().document(store.storeCode),
                mapOf(
                    "status" to nextStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            addActivityToBatch(
                batch = batch,
                actionType = "STORE_UPDATED",
                summary = "Store ${store.storeName} -> $nextStatus",
                details = "Code: ${store.storeCode}",
                storeId = store.id,
                storeName = store.storeName
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "stores/${store.id}", auth)
            Result.failure(e)
        }
    }

    suspend fun deleteStoreAccount(store: StoreAccount): Result<Unit> {
        if (!isCurrentUserAdmin()) return Result.failure(IllegalStateException("Admin access required"))
        return try {
            val batch = db.batch()
            batch.delete(storesCol().document(store.id))
            if (store.storeCode.isNotBlank()) {
                batch.delete(storeCodesCol().document(store.storeCode))
            }
            addActivityToBatch(
                batch = batch,
                actionType = "STORE_DELETED",
                summary = "Deleted store: ${store.storeName}",
                details = "Code: ${store.storeCode}",
                storeId = store.id,
                storeName = store.storeName
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "stores/${store.id}", auth)
            Result.failure(e)
        }
    }

    suspend fun setLanguage(language: String, store: StoreAccount? = null): Result<Unit> {
        val safeLang = if (language == "en") "en" else "ur"
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            batch.update(
                userDoc(uid),
                mapOf(
                    "language" to safeLang,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            addActivityToBatch(
                batch = batch,
                actionType = "LANGUAGE_CHANGED",
                summary = "Language switched to ${safeLang.uppercase(Locale.ROOT)}",
                storeId = store?.id,
                storeName = store?.storeName
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}", auth)
            Result.failure(e)
        }
    }

    suspend fun setActiveCommittee(committeeId: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            userDoc(uid).update(
                mapOf(
                    "activeCommitteeId" to committeeId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}", auth)
            Result.failure(e)
        }
    }

    suspend fun addCommittee(
        name: String,
        monthlyAmount: Long,
        totalMonths: Int = 12,
        cycleLabel: String,
        currency: String,
        language: String,
        store: StoreAccount? = null
    ): Result<String> {
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(100).ifBlank {
                if (language == "en") "New Committee" else "نئی کمیٹی"
            }
            val cleanAmount = monthlyAmount.coerceAtLeast(1L)
            val cleanMonths = totalMonths.coerceIn(1, 120)
            val cleanCycle = cycleLabel.trim().take(80).ifBlank { defaultCycleLabel(language) }
            val cleanCurrency = currency.trim().take(20).ifBlank {
                if (language == "en") "PKR" else "روپے"
            }

            val ref = committeesCol(uid).document()
            val batch = db.batch()
            batch.set(
                ref,
                mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "monthlyAmount" to cleanAmount,
                    "totalMonths" to cleanMonths,
                    "cycleLabel" to cleanCycle,
                    "currency" to cleanCurrency,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                userDoc(uid),
                mapOf(
                    "activeCommitteeId" to ref.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            addActivityToBatch(
                batch = batch,
                actionType = "COMMITTEE_CREATED",
                summary = "Created committee: $cleanName",
                details = "$cleanAmount $cleanCurrency • $cleanMonths mo • $cleanCycle",
                storeId = store?.id,
                storeName = store?.storeName
            )
            batch.commit().await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/${auth.currentUser?.uid}/committees", auth)
            Result.failure(e)
        }
    }

    suspend fun updateCommittee(
        committee: Committee,
        name: String,
        monthlyAmount: Long,
        totalMonths: Int,
        cycleLabel: String,
        currency: String,
        activeMembers: List<Member>,
        language: String,
        store: StoreAccount? = null
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(100).ifBlank { committee.name }
            val cleanAmount = monthlyAmount.coerceAtLeast(1L)
            val cleanMonths = totalMonths.coerceIn(1, 120)
            val cleanCycle = cycleLabel.trim().take(80).ifBlank { defaultCycleLabel(language) }
            val cleanCurrency = currency.trim().take(20).ifBlank { committee.currency }

            val batch = db.batch()
            batch.update(
                committeesCol(uid).document(committee.id),
                mapOf(
                    "name" to cleanName,
                    "monthlyAmount" to cleanAmount,
                    "totalMonths" to cleanMonths,
                    "cycleLabel" to cleanCycle,
                    "currency" to cleanCurrency,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            activeMembers.filter { it.paid && !it.lastReceiptId.isNullOrBlank() }.forEach { member ->
                val receiptId = member.lastReceiptId ?: return@forEach
                batch.update(
                    receiptsCol(uid).document(receiptId),
                    mapOf(
                        "committeeName" to cleanName,
                        "amount" to cleanAmount,
                        "cycleLabel" to cleanCycle,
                        "currency" to cleanCurrency,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            addActivityToBatch(
                batch = batch,
                actionType = "COMMITTEE_UPDATED",
                summary = "Updated committee: $cleanName",
                details = "$cleanAmount $cleanCurrency • $cleanMonths mo • $cleanCycle",
                storeId = store?.id,
                storeName = store?.storeName
            )

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}/committees/${committee.id}", auth)
            Result.failure(e)
        }
    }

    suspend fun deleteCommittee(
        committeeId: String,
        remainingCommittees: List<Committee>,
        store: StoreAccount? = null
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            val deletedName = remainingCommittees.firstOrNull { it.id == committeeId }?.name ?: committeeId
            val batch = db.batch()
            val membersSnap = membersCol(uid).whereEqualTo("committeeId", committeeId).get().await()
            val drawsSnap = drawsCol(uid).whereEqualTo("committeeId", committeeId).get().await()
            val receiptsSnap = receiptsCol(uid).whereEqualTo("committeeId", committeeId).get().await()
            val dailySnap = dailyPaymentsCol(uid).whereEqualTo("committeeId", committeeId).get().await()

            membersSnap.documents.forEach { batch.delete(it.reference) }
            drawsSnap.documents.forEach { batch.delete(it.reference) }
            receiptsSnap.documents.forEach { batch.delete(it.reference) }
            dailySnap.documents.forEach { batch.delete(it.reference) }
            batch.delete(committeesCol(uid).document(committeeId))

            val nextCommitteeId = remainingCommittees.firstOrNull { it.id != committeeId }?.id ?: ""
            batch.update(
                userDoc(uid),
                mapOf(
                    "activeCommitteeId" to nextCommitteeId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            addActivityToBatch(
                batch = batch,
                actionType = "COMMITTEE_DELETED",
                summary = "Deleted committee: $deletedName",
                storeId = store?.id,
                storeName = store?.storeName
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/${auth.currentUser?.uid}/committees/$committeeId", auth)
            Result.failure(e)
        }
    }

    suspend fun addMember(
        committeeId: String,
        committeeName: String,
        name: String,
        phone: String,
        store: StoreAccount? = null,
        dailyPlan: Boolean = false,
        dailyAmount: Long = 200L
    ): Result<Unit> {
        val cleanName = name.trim().take(100)
        val cleanPhone = phone.trim().take(30)
        val cleanDailyRate = dailyAmount.coerceIn(1L, 10_000_000L)
        if (cleanName.isEmpty()) return Result.success(Unit)
        return try {
            val uid = requireUserId()
            val ref = membersCol(uid).document()
            val batch = db.batch()
            batch.set(
                ref,
                mapOf(
                    "userId" to uid,
                    "committeeId" to committeeId,
                    "name" to cleanName,
                    "phone" to cleanPhone,
                    "paid" to false,
                    "won" to false,
                    "dailyPlan" to dailyPlan,
                    "dailyAmount" to cleanDailyRate,
                    "dailyPaidTotal" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            addActivityToBatch(
                batch = batch,
                actionType = if (dailyPlan) "DAILY_MEMBER_ADDED" else "MEMBER_ADDED",
                summary = if (dailyPlan) "Added daily member: $cleanName ($cleanDailyRate/day)" else "Added member: $cleanName",
                details = "$committeeName${if (cleanPhone.isNotBlank()) " • $cleanPhone" else ""}",
                storeId = store?.id,
                storeName = store?.storeName
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/${auth.currentUser?.uid}/members", auth)
            Result.failure(e)
        }
    }

    suspend fun enrollMemberInDaily(
        member: Member,
        dailyAmount: Long,
        store: StoreAccount? = null
    ): Result<Unit> {
        val cleanRate = dailyAmount.coerceIn(1L, 10_000_000L)
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            batch.update(
                membersCol(uid).document(member.id),
                mapOf(
                    "dailyPlan" to true,
                    "dailyAmount" to cleanRate,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            addActivityToBatch(
                batch = batch,
                actionType = "DAILY_MEMBER_ENROLLED",
                summary = "Enrolled ${member.name} in Daily ($cleanRate/day)",
                storeId = store?.id,
                storeName = store?.storeName
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}/members/${member.id}", auth)
            Result.failure(e)
        }
    }

    suspend fun updateDailyRate(
        member: Member,
        dailyAmount: Long,
        store: StoreAccount? = null
    ): Result<Unit> {
        val cleanRate = dailyAmount.coerceIn(1L, 10_000_000L)
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            batch.update(
                membersCol(uid).document(member.id),
                mapOf(
                    "dailyPlan" to true,
                    "dailyAmount" to cleanRate,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            addActivityToBatch(
                batch = batch,
                actionType = "DAILY_RATE_UPDATED",
                summary = "Updated ${member.name} daily rate to $cleanRate",
                storeId = store?.id,
                storeName = store?.storeName
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}/members/${member.id}", auth)
            Result.failure(e)
        }
    }

    suspend fun removeMemberFromDaily(member: Member, store: StoreAccount? = null): Result<Unit> {
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            batch.update(
                membersCol(uid).document(member.id),
                mapOf(
                    "dailyPlan" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            addActivityToBatch(
                batch = batch,
                actionType = "DAILY_MEMBER_REMOVED",
                summary = "Removed ${member.name} from Daily plan",
                storeId = store?.id,
                storeName = store?.storeName
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}/members/${member.id}", auth)
            Result.failure(e)
        }
    }

    suspend fun recordDailyPayment(
        member: Member,
        committee: Committee,
        amount: Long,
        note: String,
        currentReceiptSeq: Long,
        store: StoreAccount? = null
    ): Result<DailyPayment> {
        val cleanAmount = amount.coerceIn(1L, 10_000_000L)
        val cleanNote = note.trim().take(160)
        val dateKey = todayDateKey()
        return try {
            val uid = requireUserId()
            val paymentRef = dailyPaymentsCol(uid).document()
            val memberRef = membersCol(uid).document(member.id)
            val uRef = userDoc(uid)
            val receiptNumber = "DLY-${currentReceiptSeq.coerceAtLeast(1L).toString().padStart(4, '0')}"

            val projectedTotal = (member.dailyPaidTotal + cleanAmount).coerceAtMost(100_000_000L)
            val isNowPaid = member.paid || projectedTotal >= committee.monthlyAmount.coerceAtLeast(1L)
            val safeRate = member.dailyAmount.coerceAtLeast(1L)

            val batch = db.batch()
            batch.set(
                paymentRef,
                mapOf(
                    "userId" to uid,
                    "committeeId" to committee.id,
                    "memberId" to member.id,
                    "memberName" to member.name,
                    "committeeName" to committee.name,
                    "cycleLabel" to committee.cycleLabel,
                    "amount" to cleanAmount,
                    "currency" to committee.currency,
                    "dateKey" to dateKey,
                    "receiptNumber" to receiptNumber,
                    "note" to cleanNote,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                memberRef,
                mapOf(
                    "dailyPlan" to true,
                    "dailyAmount" to safeRate,
                    "dailyPaidTotal" to FieldValue.increment(cleanAmount),
                    "paid" to isNowPaid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                uRef,
                mapOf(
                    "receiptSeq" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            addActivityToBatch(
                batch = batch,
                actionType = "DAILY_PAYMENT_ADDED",
                summary = "${member.name} paid $cleanAmount ${committee.currency} (Daily)",
                details = "${committee.name} • Cycle daily total: $projectedTotal/${committee.monthlyAmount}",
                storeId = store?.id,
                storeName = store?.storeName
            )
            batch.commit().await()

            Result.success(
                DailyPayment(
                    id = paymentRef.id,
                    userId = uid,
                    committeeId = committee.id,
                    memberId = member.id,
                    memberName = member.name,
                    committeeName = committee.name,
                    cycleLabel = committee.cycleLabel,
                    amount = cleanAmount,
                    currency = committee.currency,
                    dateKey = dateKey,
                    receiptNumber = receiptNumber,
                    note = cleanNote,
                    createdAt = Timestamp.now()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}/dailyPayments", auth)
            Result.failure(e)
        }
    }

    suspend fun deleteDailyPayment(
        payment: DailyPayment,
        committee: Committee,
        targetMember: Member?,
        store: StoreAccount? = null
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            val paymentRef = dailyPaymentsCol(uid).document(payment.id)
            val memberRef = membersCol(uid).document(payment.memberId)

            val batch = db.batch()
            batch.delete(paymentRef)

            if (targetMember != null) {
                val decrementAmount = minOf(payment.amount, targetMember.dailyPaidTotal).coerceAtLeast(0L)
                val nextTotal = (targetMember.dailyPaidTotal - decrementAmount).coerceAtLeast(0L)
                val hasManualReceipt = !targetMember.lastReceiptId.isNullOrBlank()
                val nextPaid = hasManualReceipt || nextTotal >= committee.monthlyAmount.coerceAtLeast(1L)
                batch.update(
                    memberRef,
                    mapOf(
                        "dailyPaidTotal" to FieldValue.increment(-decrementAmount),
                        "paid" to nextPaid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            addActivityToBatch(
                batch = batch,
                actionType = "DAILY_PAYMENT_DELETED",
                summary = "Removed daily payment ${payment.amount} for ${payment.memberName}",
                details = "${payment.committeeName} • ${payment.receiptNumber}",
                storeId = store?.id,
                storeName = store?.storeName
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/${auth.currentUser?.uid}/dailyPayments/${payment.id}", auth)
            Result.failure(e)
        }
    }

    suspend fun updateMemberDetails(
        member: Member,
        name: String,
        phone: String,
        won: Boolean,
        store: StoreAccount? = null
    ): Result<Unit> {
        val cleanName = name.trim().take(100)
        if (cleanName.isEmpty()) return Result.success(Unit)
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            batch.update(
                membersCol(uid).document(member.id),
                mapOf(
                    "name" to cleanName,
                    "phone" to phone.trim().take(30),
                    "won" to won,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val receiptId = member.lastReceiptId
            if (member.paid && !receiptId.isNullOrBlank()) {
                batch.update(
                    receiptsCol(uid).document(receiptId),
                    mapOf(
                        "memberName" to cleanName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            addActivityToBatch(
                batch = batch,
                actionType = "MEMBER_EDITED",
                summary = "Edited member: $cleanName",
                details = if (won) "Status: Won" else "Status: Waiting",
                storeId = store?.id,
                storeName = store?.storeName
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}/members/${member.id}", auth)
            Result.failure(e)
        }
    }

    suspend fun toggleWonManual(member: Member, store: StoreAccount? = null): Result<Unit> {
        val nextWon = !member.won
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            batch.update(
                membersCol(uid).document(member.id),
                mapOf(
                    "won" to nextWon,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            addActivityToBatch(
                batch = batch,
                actionType = "MEMBER_EDITED",
                summary = "${member.name} marked ${if (nextWon) "Won" else "Waiting"}",
                storeId = store?.id,
                storeName = store?.storeName
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}/members/${member.id}", auth)
            Result.failure(e)
        }
    }

    suspend fun deleteMember(member: Member, store: StoreAccount? = null): Result<Unit> {
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            batch.delete(membersCol(uid).document(member.id))
            addActivityToBatch(
                batch = batch,
                actionType = "MEMBER_DELETED",
                summary = "Deleted member: ${member.name}",
                storeId = store?.id,
                storeName = store?.storeName
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/${auth.currentUser?.uid}/members/${member.id}", auth)
            Result.failure(e)
        }
    }

    suspend fun togglePaidStatus(
        member: Member,
        committee: Committee,
        language: String,
        currentReceiptSeq: Long,
        store: StoreAccount? = null
    ): Result<Receipt?> {
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            if (!member.paid) {
                val monthlyTarget = committee.monthlyAmount.coerceAtLeast(1L)
                val remainingBalance = (monthlyTarget - member.dailyPaidTotal).coerceAtLeast(0L)
                if (member.dailyPaidTotal > 0L && remainingBalance == 0L) {
                    batch.update(
                        membersCol(uid).document(member.id),
                        mapOf(
                            "paid" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    addActivityToBatch(
                        batch = batch,
                        actionType = "PAYMENT_PAID",
                        summary = "${member.name} paid via Daily totals",
                        details = "${committee.name}${if (member.won) " • Post-win installment" else ""}",
                        storeId = store?.id,
                        storeName = store?.storeName
                    )
                    batch.commit().await()
                    return Result.success(null)
                }

                val receiptAmount = if (member.dailyPaidTotal > 0L && remainingBalance > 0L) {
                    remainingBalance
                } else {
                    monthlyTarget
                }
                val safeSeq = currentReceiptSeq.coerceAtLeast(1L)
                val receiptNumber = "RCP-${safeSeq.toString().padStart(4, '0')}"
                val statusText = if (language == "en") "Paid" else "جمع ہو گئی"
                val receiptRef = receiptsCol(uid).document()
                val receiptData = mapOf(
                    "userId" to uid,
                    "committeeId" to committee.id,
                    "receiptNumber" to receiptNumber,
                    "memberId" to member.id,
                    "memberName" to member.name,
                    "committeeName" to committee.name,
                    "cycleLabel" to committee.cycleLabel,
                    "amount" to receiptAmount,
                    "currency" to committee.currency,
                    "statusText" to statusText,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(receiptRef, receiptData)
                batch.update(
                    membersCol(uid).document(member.id),
                    mapOf(
                        "paid" to true,
                        "lastReceiptId" to receiptRef.id,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    userDoc(uid),
                    mapOf(
                        "receiptSeq" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                addActivityToBatch(
                    batch = batch,
                    actionType = "PAYMENT_PAID",
                    summary = "${member.name} paid ($receiptNumber)",
                    details = "${committee.name} • $receiptAmount ${committee.currency}${if (member.won) " • Post-win" else ""}",
                    storeId = store?.id,
                    storeName = store?.storeName
                )
                batch.commit().await()
                val createdReceipt = Receipt(
                    id = receiptRef.id,
                    userId = uid,
                    committeeId = committee.id,
                    receiptNumber = receiptNumber,
                    memberId = member.id,
                    memberName = member.name,
                    committeeName = committee.name,
                    cycleLabel = committee.cycleLabel,
                    amount = receiptAmount,
                    currency = committee.currency,
                    statusText = statusText,
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
                Result.success(createdReceipt)
            } else {
                val receiptId = member.lastReceiptId
                if (!receiptId.isNullOrBlank()) {
                    batch.delete(receiptsCol(uid).document(receiptId))
                }
                batch.update(
                    membersCol(uid).document(member.id),
                    mapOf(
                        "paid" to false,
                        "lastReceiptId" to FieldValue.delete(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                addActivityToBatch(
                    batch = batch,
                    actionType = "PAYMENT_UNPAID",
                    summary = "${member.name} marked unpaid",
                    details = committee.name,
                    storeId = store?.id,
                    storeName = store?.storeName
                )
                batch.commit().await()
                Result.success(null)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}/receipts", auth)
            Result.failure(e)
        }
    }

    suspend fun recordWheelWinner(
        winner: Member,
        committee: Committee,
        totalMemberCount: Int,
        existingDrawsCount: Int,
        currentReceiptSeq: Long = 1L,
        store: StoreAccount? = null
    ): Result<DrawHistory> {
        return try {
            val uid = requireUserId()
            val round = (existingDrawsCount + 1).coerceAtLeast(1)
            val pool = totalMemberCount.toLong() * committee.monthlyAmount.coerceAtLeast(0L)
            val safeSeq = currentReceiptSeq.coerceAtLeast(1L)
            val receiptNumber = "WIN-${safeSeq.toString().padStart(4, '0')}"
            val drawRef = drawsCol(uid).document()
            val batch = db.batch()
            batch.set(
                drawRef,
                mapOf(
                    "userId" to uid,
                    "committeeId" to committee.id,
                    "roundNumber" to round,
                    "memberId" to winner.id,
                    "memberName" to winner.name,
                    "committeeName" to committee.name,
                    "cycleLabel" to committee.cycleLabel,
                    "poolAmount" to pool,
                    "currency" to committee.currency,
                    "receiptNumber" to receiptNumber,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                membersCol(uid).document(winner.id),
                mapOf(
                    "won" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                userDoc(uid),
                mapOf(
                    "receiptSeq" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            addActivityToBatch(
                batch = batch,
                actionType = "WHEEL_DRAW",
                summary = "Wheel winner: ${winner.name} (#$round • $receiptNumber)",
                details = "${committee.name} • Won $pool ${committee.currency}",
                storeId = store?.id,
                storeName = store?.storeName
            )
            batch.commit().await()
            val draw = DrawHistory(
                id = drawRef.id,
                userId = uid,
                committeeId = committee.id,
                roundNumber = round,
                memberId = winner.id,
                memberName = winner.name,
                committeeName = committee.name,
                cycleLabel = committee.cycleLabel,
                poolAmount = pool,
                currency = committee.currency,
                receiptNumber = receiptNumber,
                createdAt = Timestamp.now()
            )
            Result.success(draw)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}/draws", auth)
            Result.failure(e)
        }
    }

    suspend fun undoDraw(draw: DrawHistory, memberExists: Boolean, store: StoreAccount? = null): Result<Unit> {
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            batch.delete(drawsCol(uid).document(draw.id))
            if (memberExists) {
                batch.update(
                    membersCol(uid).document(draw.memberId),
                    mapOf(
                        "won" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            addActivityToBatch(
                batch = batch,
                actionType = "DRAW_UNDONE",
                summary = "Undid draw for ${draw.memberName}",
                details = draw.committeeName,
                storeId = store?.id,
                storeName = store?.storeName
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/${auth.currentUser?.uid}/draws/${draw.id}", auth)
            Result.failure(e)
        }
    }

    suspend fun startNewCycle(
        committee: Committee,
        newCycleLabel: String,
        committeeMembers: List<Member>,
        store: StoreAccount? = null
    ): Result<Unit> {
        val cleanCycle = newCycleLabel.trim().take(80)
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            if (cleanCycle.isNotEmpty()) {
                batch.update(
                    committeesCol(uid).document(committee.id),
                    mapOf(
                        "cycleLabel" to cleanCycle,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            committeeMembers.forEach { member ->
                batch.update(
                    membersCol(uid).document(member.id),
                    mapOf(
                        "paid" to false,
                        "dailyPaidTotal" to 0L,
                        "lastReceiptId" to FieldValue.delete(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            addActivityToBatch(
                batch = batch,
                actionType = "NEW_CYCLE",
                summary = "Started cycle: ${cleanCycle.ifBlank { committee.cycleLabel }}",
                details = committee.name,
                storeId = store?.id,
                storeName = store?.storeName
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}/committees/${committee.id}", auth)
            Result.failure(e)
        }
    }

    suspend fun resetAllData(language: String, store: StoreAccount? = null): Result<Unit> {
        return try {
            val uid = requireUserId()
            val committeesSnap = committeesCol(uid).get().await()
            val membersSnap = membersCol(uid).get().await()
            val drawsSnap = drawsCol(uid).get().await()
            val receiptsSnap = receiptsCol(uid).get().await()
            val dailySnap = dailyPaymentsCol(uid).get().await()

            val batch = db.batch()
            committeesSnap.documents.forEach { batch.delete(it.reference) }
            membersSnap.documents.forEach { batch.delete(it.reference) }
            drawsSnap.documents.forEach { batch.delete(it.reference) }
            receiptsSnap.documents.forEach { batch.delete(it.reference) }
            dailySnap.documents.forEach { batch.delete(it.reference) }

            val newCommRef = committeesCol(uid).document()
            val defaultName = if (language == "en") "Monthly Family Committee" else "ماہانہ فیملی کمیٹی"
            val defaultCurrency = if (language == "en") "PKR" else "روپے"
            batch.set(
                newCommRef,
                mapOf(
                    "userId" to uid,
                    "name" to defaultName,
                    "monthlyAmount" to 6000L,
                    "totalMonths" to 12,
                    "cycleLabel" to defaultCycleLabel(language),
                    "currency" to defaultCurrency,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                userDoc(uid),
                mapOf(
                    "activeCommitteeId" to newCommRef.id,
                    "receiptSeq" to 1L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            addActivityToBatch(
                batch = batch,
                actionType = "DATA_RESET",
                summary = "Reset all committee data",
                storeId = store?.id,
                storeName = store?.storeName
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/${auth.currentUser?.uid}", auth)
            Result.failure(e)
        }
    }
}
