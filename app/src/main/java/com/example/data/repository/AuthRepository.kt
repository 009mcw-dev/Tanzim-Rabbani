package com.example.data.repository

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import android.util.Patterns
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.core.model.ApprovalStatus
import com.example.core.model.MemberRole
import com.example.core.model.PanchbibiConstants
import com.example.core.network.OperationType
import com.example.core.network.handleFirestoreError
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val AUTH_TAG = "Auth"

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val activity = context.findActivity() ?: run {
        onAuthError("সাইন-ইন শুরু করার জন্য Activity কনটেক্সট পাওয়া যায়নি।")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Firebase Google সাইন-ইন কনফিগারেশন অনুপস্থিত (default_web_client_id)।")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("অপ্রত্যাশিত ক্রেডেনশিয়াল ধরন পাওয়া গেছে।")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(AUTH_TAG, "Google Sign-In cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AUTH_TAG, "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Google সাইন-ইন ব্যর্থ হয়েছে। আবার চেষ্টা করুন।")
        }
    }
}

suspend fun signInWithEmailPassword(
    email: String,
    password: String,
    auth: FirebaseAuth = Firebase.auth
): Result<Unit> = try {
    val cleanEmail = email.trim()
    require(Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
        "সঠিক ইমেইল ঠিকানা লিখুন।"
    }
    require(password.length >= 6) {
        "পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে।"
    }
    auth.signInWithEmailAndPassword(cleanEmail, password).await()
    Result.success(Unit)
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Log.w(AUTH_TAG, "Email/password sign-in failed", e)
    Result.failure(Exception(mapFirebaseAuthErrorToBengali(e), e))
}

suspend fun registerWithEmailPassword(
    db: FirebaseFirestore,
    fullName: String,
    phone: String,
    wardOrArea: String,
    bloodGroup: String,
    email: String,
    password: String,
    auth: FirebaseAuth = Firebase.auth
): Result<Unit> = try {
    val trimmedName = fullName.trim()
    val trimmedPhone = phone.trim()
    val trimmedArea = wardOrArea.trim()
    val trimmedBlood = bloodGroup.trim()
    val cleanEmail = email.trim()

    require(trimmedName.length in 2..60) { "পূর্ণ নাম ২ থেকে ৬০ অক্ষরের মধ্যে হতে হবে।" }
    require(trimmedPhone.length in 6..20) { "সঠিক মোবাইল নম্বর দিন (৬–২০ অক্ষর)।" }
    require(trimmedArea.length in 2..80) { "সঠিক এলাকা বা ইউনিয়ন নির্বাচন করুন।" }
    require(trimmedBlood.length in 1..10) { "রক্তের গ্রুপ নির্বাচন করুন।" }
    require(Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) { "সঠিক ইমেইল ঠিকানা লিখুন।" }
    require(password.length >= 6) { "পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে।" }

    val authResult = auth.createUserWithEmailAndPassword(cleanEmail, password).await()
    val createdUser = authResult.user
        ?: throw IllegalStateException("ব্যবহারকারীর অ্যাকাউন্ট তৈরি করা যায়নি।")

    // Complete profile metadata and Firestore member record even if AuthScreen leaves composition.
    withContext(NonCancellable) {
        try {
            val profileUpdates = userProfileChangeRequest {
                displayName = trimmedName
            }
            createdUser.updateProfile(profileUpdates).await()
        } catch (e: Exception) {
            Log.w(AUTH_TAG, "Display name update failed after registration: ${e.message}")
        }

        val isBootstrappedAdmin =
            createdUser.email == PanchbibiConstants.BOOTSTRAPPED_ADMIN_EMAIL &&
                createdUser.isEmailVerified
        val assignedRole = if (isBootstrappedAdmin) MemberRole.ADMIN.name else MemberRole.MEMBER.name
        val assignedStatus = if (isBootstrappedAdmin) ApprovalStatus.APPROVED.name else ApprovalStatus.PENDING.name

        val batch = db.batch()
        val userRef = db.collection("users").document(createdUser.uid)
        val dirRef = db.collection("members_directory").document(createdUser.uid)

        val userPayload = mapOf(
            "userId" to createdUser.uid,
            "fullName" to trimmedName,
            "email" to (createdUser.email ?: cleanEmail),
            "phone" to trimmedPhone,
            "wardOrArea" to trimmedArea,
            "bloodGroup" to trimmedBlood,
            "role" to assignedRole,
            "approvalStatus" to assignedStatus,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        val dirPayload = mapOf(
            "userId" to createdUser.uid,
            "fullName" to trimmedName,
            "wardOrArea" to trimmedArea,
            "bloodGroup" to trimmedBlood,
            "role" to assignedRole,
            "approvalStatus" to assignedStatus,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        try {
            batch.set(userRef, userPayload)
            batch.set(dirRef, dirPayload)
            batch.commit().await()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/${createdUser.uid}")
            throw e
        }
    }
    Result.success(Unit)
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Log.w(AUTH_TAG, "Email/password registration failed", e)
    Result.failure(Exception(mapFirebaseAuthErrorToBengali(e), e))
}

suspend fun sendPasswordReset(
    email: String,
    auth: FirebaseAuth = Firebase.auth
): Result<Unit> = try {
    val cleanEmail = email.trim()
    require(Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
        "পাসওয়ার্ড রিসেট করতে সঠিক ইমেইল ঠিকানা লিখুন।"
    }
    auth.sendPasswordResetEmail(cleanEmail).await()
    Result.success(Unit)
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Log.w(AUTH_TAG, "Password reset failed", e)
    Result.failure(Exception(mapFirebaseAuthErrorToBengali(e), e))
}

fun mapFirebaseAuthErrorToBengali(error: Throwable): String {
    if (error is IllegalArgumentException) {
        return error.message ?: "প্রদত্ত তথ্য সঠিক নয়।"
    }
    return when (error) {
        is FirebaseAuthWeakPasswordException ->
            "পাসওয়ার্ডটি খুব দুর্বল। কমপক্ষে ৬ অক্ষরের শক্তিশালী পাসওয়ার্ড দিন।"

        is FirebaseAuthUserCollisionException ->
            "এই ইমেইল ঠিকানা দিয়ে ইতিমধ্যেই একটি অ্যাকাউন্ট রয়েছে। অনুগ্রহ করে লগইন করুন।"

        is FirebaseAuthInvalidUserException -> when (error.errorCode) {
            "ERROR_USER_DISABLED" ->
                "এই অ্যাকাউন্টটি সাময়িকভাবে নিষ্ক্রিয় করা হয়েছে। অ্যাডমিনের সাথে যোগাযোগ করুন।"
            else ->
                "এই ইমেইলে কোনো নিবন্ধিত অ্যাকাউন্ট পাওয়া যায়নি। অনুগ্রহ করে নতুন সদস্য নিবন্ধন করুন।"
        }

        is FirebaseAuthInvalidCredentialsException -> when (error.errorCode) {
            "ERROR_INVALID_EMAIL" ->
                "ইমেইল ঠিকানার ফরম্যাট সঠিক নয়। সঠিক ইমেইল লিখুন।"
            "ERROR_WRONG_PASSWORD" ->
                "ভুল পাসওয়ার্ড দিয়েছেন। সঠিক পাসওয়ার্ড দিন অথবা 'পাসওয়ার্ড ভুলে গেছেন?' থেকে রিসেট করুন।"
            else ->
                "ভুল ইমেইল বা পাসওয়ার্ড দিয়েছেন। আবার চেষ্টা করুন অথবা প্রয়োজনে পাসওয়ার্ড রিসেট করুন।"
        }

        is FirebaseAuthException -> when (error.errorCode) {
            "ERROR_OPERATION_NOT_ALLOWED" ->
                "Firebase Console-এ এখনও Email/Password লগইন চালু করা হয়নি। Firebase Console → Authentication → Sign-in method থেকে Email/Password Provider সক্রিয় করুন।"
            "ERROR_TOO_MANY_REQUESTS" ->
                "অতিরিক্ত ব্যর্থ চেষ্টার কারণে সাময়িকভাবে অনুরোধ বন্ধ রাখা হয়েছে। কিছুক্ষণ পর আবার চেষ্টা করুন।"
            "ERROR_NETWORK_REQUEST_FAILED" ->
                "ইন্টারনেট সংযোগে সমস্যা হচ্ছে। নেটওয়ার্ক যাচাই করে আবার চেষ্টা করুন।"
            else ->
                error.localizedMessage ?: "প্রমাণীকরণে সমস্যা হয়েছে। আবার চেষ্টা করুন।"
        }

        is FirebaseTooManyRequestsException ->
            "অতিরিক্ত চেষ্টার কারণে অনুরোধ সাময়িকভাবে সীমাবদ্ধ করা হয়েছে। কিছুক্ষণ পর আবার চেষ্টা করুন।"

        is FirebaseNetworkException ->
            "ইন্টারনেট সংযোগ পাওয়া যাচ্ছে না। নেটওয়ার্ক পরীক্ষা করে আবার চেষ্টা করুন।"

        else -> error.localizedMessage ?: "অ্যাকাউন্ট যাচাই করতে সমস্যা হয়েছে। আবার চেষ্টা করুন।"
    }
}

fun signOutUser(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(AUTH_TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}
