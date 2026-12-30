package com.example.firebase

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import org.json.JSONObject

enum class OperationType {
    CREATE,
    UPDATE,
    DELETE,
    LIST,
    GET,
    WRITE,
}

fun handleFirestoreError(
    error: Throwable,
    operationType: OperationType,
    path: String?,
) {
    val authUser = runCatching { Firebase.auth.currentUser }.getOrNull()
    val payload = JSONObject().apply {
        put("error", error.message ?: error.javaClass.simpleName)
        put("operationType", operationType.name)
        put("path", path ?: "")
        if (error is FirebaseFirestoreException) {
            put("code", error.code.name)
        }
        put(
            "authInfo",
            JSONObject().apply {
                put("userId", authUser?.uid ?: JSONObject.NULL)
                put("email", authUser?.email ?: JSONObject.NULL)
                put("isAuthenticated", authUser != null)
            },
        )
    }
    Log.e("FirestoreError", payload.toString(), error)
}
