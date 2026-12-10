package com.example.data.remote

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import org.json.JSONObject

enum class OperationType {
    CREATE,
    UPDATE,
    DELETE,
    LIST,
    GET,
    WRITE
}

data class FirestoreErrorInfo(
    val error: String,
    val operationType: OperationType,
    val path: String?,
    val userId: String?,
    val email: String?,
    val providerIds: List<String>
)

fun handleFirestoreError(
    error: Throwable,
    operationType: OperationType,
    path: String?,
    auth: FirebaseAuth
) {
    val user = auth.currentUser
    val info = FirestoreErrorInfo(
        error = error.message ?: error.javaClass.simpleName,
        operationType = operationType,
        path = path,
        userId = user?.uid,
        email = user?.email,
        providerIds = user?.providerData?.map { it.providerId } ?: emptyList()
    )
    val json = JSONObject().apply {
        put("error", info.error)
        put("operationType", info.operationType.name.lowercase())
        put("path", info.path)
        put("authInfo", JSONObject().apply {
            put("userId", info.userId)
            put("email", info.email)
            put("providerIds", info.providerIds)
        })
    }.toString()
    Log.e("FirestoreError", "Firestore Error: $json", error)
}
