package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.model.ApprovalStatus
import com.example.core.model.MemberDirectoryEntry
import com.example.core.model.MemberRole
import com.example.core.model.PanchbibiConstants
import com.example.core.model.UserProfile
import com.example.core.network.OperationType
import com.example.core.network.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MemberRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Firebase প্রমাণীকরণ প্রয়োজন।")

    fun observeOwnProfile(uid: String): Flow<UserProfile?> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeApprovedDirectory(limitCount: Long = 100L): Flow<List<MemberDirectoryEntry>> = flow {
        val uid = requireUserId()
        val path = "members_directory"
        emitAll(
            db.collection(path)
                .whereEqualTo("approvalStatus", ApprovalStatus.APPROVED.name)
                .limit(limitCount)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MemberDirectoryEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.fullName }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllDirectoryForAdmin(limitCount: Long = 200L): Flow<List<MemberDirectoryEntry>> = flow {
        val uid = requireUserId()
        val path = "members_directory"
        emitAll(
            db.collection(path)
                .limit(limitCount)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MemberDirectoryEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun registerMemberProfile(
        fullName: String,
        phone: String,
        wardOrArea: String,
        bloodGroup: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val userPath = "users/$uid"
        return try {
            val currentUser = auth.currentUser
                ?: throw IllegalStateException("প্রথমে Google অ্যাকাউন্ট দিয়ে সাইন-ইন করুন।")
            val trimmedName = fullName.trim()
            val trimmedPhone = phone.trim()
            val trimmedArea = wardOrArea.trim()
            val trimmedBlood = bloodGroup.trim()
            require(trimmedName.length in 2..60) { "পূর্ণ নাম ২ থেকে ৬০ অক্ষরের মধ্যে হতে হবে।" }
            require(trimmedPhone.length in 6..20) { "সঠিক মোবাইল নম্বর দিন (৬–২০ অক্ষর)।" }
            require(trimmedArea.length in 2..80) { "সঠিক এলাকা বা ওয়ার্ড নির্বাচন করুন।" }
            require(trimmedBlood.length in 1..10) { "রক্তের গ্রুপ নির্বাচন করুন।" }

            val email = currentUser.email ?: "${currentUser.uid}@member.local"
            val isBootstrappedAdmin =
                currentUser.email == PanchbibiConstants.BOOTSTRAPPED_ADMIN_EMAIL &&
                    currentUser.isEmailVerified
            val assignedRole = if (isBootstrappedAdmin) MemberRole.ADMIN.name else MemberRole.MEMBER.name
            val assignedStatus = if (isBootstrappedAdmin) ApprovalStatus.APPROVED.name else ApprovalStatus.PENDING.name

            val batch = db.batch()
            val userRef = db.collection("users").document(currentUser.uid)
            val dirRef = db.collection("members_directory").document(currentUser.uid)

            val userPayload = mapOf(
                "userId" to currentUser.uid,
                "fullName" to trimmedName,
                "email" to email,
                "phone" to trimmedPhone,
                "wardOrArea" to trimmedArea,
                "bloodGroup" to trimmedBlood,
                "role" to assignedRole,
                "approvalStatus" to assignedStatus,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val dirPayload = mapOf(
                "userId" to currentUser.uid,
                "fullName" to trimmedName,
                "wardOrArea" to trimmedArea,
                "bloodGroup" to trimmedBlood,
                "role" to assignedRole,
                "approvalStatus" to assignedStatus,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.set(userRef, userPayload)
            batch.set(dirRef, dirPayload)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, userPath)
            Result.failure(e)
        }
    }

    suspend fun updateOwnProfile(
        fullName: String,
        phone: String,
        wardOrArea: String,
        bloodGroup: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val userPath = "users/$uid"
        return try {
            val currentUid = requireUserId()
            val trimmedName = fullName.trim()
            val trimmedPhone = phone.trim()
            val trimmedArea = wardOrArea.trim()
            val trimmedBlood = bloodGroup.trim()
            require(trimmedName.length in 2..60) { "পূর্ণ নাম ২ থেকে ৬০ অক্ষরের মধ্যে হতে হবে।" }
            require(trimmedPhone.length in 6..20) { "সঠিক মোবাইল নম্বর দিন।" }
            require(trimmedArea.length in 2..80) { "এলাকা বা ওয়ার্ড লিখুন।" }

            val batch = db.batch()
            val userRef = db.collection("users").document(currentUid)
            val dirRef = db.collection("members_directory").document(currentUid)
            batch.update(
                userRef,
                mapOf(
                    "fullName" to trimmedName,
                    "phone" to trimmedPhone,
                    "wardOrArea" to trimmedArea,
                    "bloodGroup" to trimmedBlood,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                dirRef,
                mapOf(
                    "fullName" to trimmedName,
                    "wardOrArea" to trimmedArea,
                    "bloodGroup" to trimmedBlood,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userPath)
            Result.failure(e)
        }
    }

    suspend fun updateMemberApproval(
        targetUid: String,
        newStatus: ApprovalStatus,
        newRole: MemberRole
    ): Result<Unit> {
        val path = "members_directory/$targetUid"
        return try {
            requireUserId()
            require(targetUid.isNotBlank()) { "সদস্যের আইডি খালি হতে পারবে না।" }
            val batch = db.batch()
            val userRef = db.collection("users").document(targetUid)
            val dirRef = db.collection("members_directory").document(targetUid)

            val updates = mapOf(
                "approvalStatus" to newStatus.name,
                "role" to newRole.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.update(userRef, updates)
            batch.update(dirRef, updates)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
