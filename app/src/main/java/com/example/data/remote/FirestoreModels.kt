package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserPrefs(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val language: String = "ur",
    val activeCommitteeId: String = "",
    val assignedStoreId: String? = null,
    val assignedStoreName: String? = null,
    val receiptSeq: Long = 1L,
    @ServerTimestamp val lastLoginAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StoreAccount(
    @DocumentId val id: String = "",
    val storeName: String = "",
    val storeCode: String = "",
    val ownerName: String = "",
    val ownerEmail: String = "",
    val ownerPhone: String = "",
    val status: String = "active",
    val createdByUid: String = "",
    val claimedByUid: String? = null,
    val claimedByEmail: String? = null,
    @ServerTimestamp val lastActiveAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Committee(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "ماہانہ فیملی کمیٹی",
    val monthlyAmount: Long = 6000L,
    val cycleLabel: String = "",
    val currency: String = "روپے",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Member(
    @DocumentId val id: String = "",
    val userId: String = "",
    val committeeId: String = "",
    val name: String = "",
    val phone: String = "",
    val paid: Boolean = false,
    val won: Boolean = false,
    val lastReceiptId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DrawHistory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val committeeId: String = "",
    val roundNumber: Int = 1,
    val memberId: String = "",
    val memberName: String = "",
    val committeeName: String = "",
    val cycleLabel: String = "",
    val poolAmount: Long = 0L,
    val currency: String = "روپے",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Receipt(
    @DocumentId val id: String = "",
    val userId: String = "",
    val committeeId: String = "",
    val receiptNumber: String = "",
    val memberId: String = "",
    val memberName: String = "",
    val committeeName: String = "",
    val cycleLabel: String = "",
    val amount: Long = 6000L,
    val currency: String = "روپے",
    val statusText: String = "جمع ہو گئی",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ActivityLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val userName: String = "",
    val storeId: String? = null,
    val storeName: String? = null,
    val actionType: String = "",
    val summary: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class AdminUserDetails(
    val user: UserPrefs,
    val committees: List<Committee> = emptyList(),
    val members: List<Member> = emptyList(),
    val draws: List<DrawHistory> = emptyList(),
    val receipts: List<Receipt> = emptyList()
)
