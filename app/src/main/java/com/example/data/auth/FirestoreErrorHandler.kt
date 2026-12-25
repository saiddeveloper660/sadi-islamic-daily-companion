package com.example.data.auth

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?,
    auth: FirebaseAuth? = runCatching { FirebaseAuth.getInstance() }.getOrNull()
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = auth?.currentUser

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

fun mapFirestoreExceptionToBangla(error: Throwable): String {
    val firestoreError = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()

    return when (firestoreError?.code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "প্রোফাইল অ্যাক্সেসের অনুমতি নেই। অনুগ্রহ করে আবার সাইন ইন করে চেষ্টা করুন।"
        FirebaseFirestoreException.Code.UNAVAILABLE ->
            "ইন্টারনেট সংযোগ বা সার্ভার পাওয়া যাচ্ছে না। পরে আবার চেষ্টা করুন।"
        FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED ->
            "দৈনিক ফায়ারস্টোর কোটা পূর্ণ হয়েছে। আগামীকাল আবার চেষ্টা করুন।"
        FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
            "সার্ভার থেকে উত্তর আসতে সময় বেশি লাগছে। আবার চেষ্টা করুন।"
        else -> error.localizedMessage?.takeIf { it.isNotBlank() }
            ?: "সার্ভারের সাথে সংযোগে সমস্যা হয়েছে। আবার চেষ্টা করুন।"
    }
}
