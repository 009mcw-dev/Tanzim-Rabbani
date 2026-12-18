package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.model.AlertAcknowledgment
import com.example.core.model.AlertStatus
import com.example.core.model.MemberDirectoryEntry
import com.example.core.model.PanchbibiConstants
import com.example.core.model.SosAlert
import com.example.core.model.UserProfile
import com.example.core.network.OperationType
import com.example.core.network.handleFirestoreError
import com.example.core.notifications.FcmArchitectureConfig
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
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SosRepository(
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

    fun observeIncomingAlerts(uid: String): Flow<List<SosAlert>> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank" }
        val path = "sos_alerts"
        emitAll(
            db.collection(path)
                .whereArrayContains("targetMemberIds", uid)
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SosAlert::class.java,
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

    fun observeSentAlerts(uid: String): Flow<List<SosAlert>> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank" }
        val path = "sos_alerts"
        emitAll(
            db.collection(path)
                .whereEqualTo("senderId", uid)
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SosAlert::class.java,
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

    fun observeAllAlertsForAdmin(): Flow<List<SosAlert>> = flow {
        val uid = requireUserId()
        val path = "sos_alerts"
        emitAll(
            db.collection(path)
                .limit(100)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SosAlert::class.java,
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

    fun observeMyAcknowledgedAlertIds(uid: String, alerts: List<SosAlert>): Flow<Set<String>> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank" }
        val acked = mutableSetOf<String>()
        for (alert in alerts) {
            if (alert.id.isBlank()) continue
            val docPath = "sos_alerts/${alert.id}/acknowledgments/$uid"
            try {
                val snap = db.collection("sos_alerts").document(alert.id)
                    .collection("acknowledgments").document(uid)
                    .get()
                    .await()
                if (snap.exists()) {
                    acked.add(alert.id)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.GET, docPath)
            }
        }
        emit(acked.toSet())
    }

    fun observeAlertAcknowledgments(alertId: String, senderId: String): Flow<List<AlertAcknowledgment>> = flow {
        val uid = requireUserId()
        require(alertId.isNotBlank()) { "Alert ID must not be blank" }
        val path = "sos_alerts/$alertId/acknowledgments"
        emitAll(
            db.collection("sos_alerts").document(alertId)
                .collection("acknowledgments")
                .whereEqualTo("senderId", senderId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AlertAcknowledgment::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.acknowledgedAt }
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

    suspend fun createSosAlert(
        sender: UserProfile,
        message: String,
        selectedMembers: List<MemberDirectoryEntry>
    ): Result<String> {
        var docPath = "sos_alerts"
        return try {
            val uid = requireUserId()
            check(uid == sender.userId) { "সক্রিয় ব্যবহারকারীর আইডি মিলছে না।" }
            val trimmedMessage = message.trim().ifBlank { "জরুরি SOS সাহায্য প্রয়োজন! অনুগ্রহ করে দ্রুত যোগাযোগ করুন।" }
            require(trimmedMessage.length in 1..300) { "বার্তা ১ থেকে ৩০০ অক্ষরের মধ্যে হতে হবে।" }
            val distinctTargets = selectedMembers
                .distinctBy { it.userId }
                .take(PanchbibiConstants.MAX_SOS_RECIPIENTS_BATCH)
            require(distinctTargets.isNotEmpty()) { "অন্তত ১ জন অনুমোদিত সদস্য নির্বাচন করুন।" }

            val docRef = db.collection("sos_alerts").document()
            docPath = docRef.path
            val payload = mapOf(
                "senderId" to uid,
                "senderName" to sender.fullName.take(60),
                "senderArea" to sender.wardOrArea.take(80),
                "message" to trimmedMessage,
                "status" to AlertStatus.ACTIVE.name,
                "targetMemberIds" to distinctTargets.map { it.userId },
                "targetMemberNames" to distinctTargets.map { it.fullName.take(60) },
                "recipientCount" to distinctTargets.size,
                "acknowledgedCount" to 0,
                "pushDispatchStatus" to FcmArchitectureConfig.PUSH_STATUS_FIRESTORE_QUEUED,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun acknowledgeAlert(
        alert: SosAlert,
        member: UserProfile
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val ackPath = "sos_alerts/${alert.id}/acknowledgments/$uid"
        return try {
            val currentUid = requireUserId()
            check(currentUid == member.userId) { "সক্রিয় ব্যবহারকারীর আইডি মিলছে না।" }
            require(alert.id.isNotBlank()) { "সতর্কতা আইডি খালি।" }

            val alertRef = db.collection("sos_alerts").document(alert.id)
            val ackRef = alertRef.collection("acknowledgments").document(currentUid)

            val batch = db.batch()
            batch.set(
                ackRef,
                mapOf(
                    "alertId" to alert.id,
                    "senderId" to alert.senderId,
                    "memberId" to currentUid,
                    "memberName" to member.fullName.take(60),
                    "memberArea" to member.wardOrArea.take(80),
                    "acknowledgedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                alertRef,
                mapOf(
                    "acknowledgedCount" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ackPath)
            Result.failure(e)
        }
    }

    suspend fun resolveAlert(alertId: String): Result<Unit> {
        val path = "sos_alerts/$alertId"
        return try {
            requireUserId()
            require(alertId.isNotBlank()) { "সতর্কতা আইডি খালি।" }
            db.collection("sos_alerts").document(alertId)
                .update(
                    mapOf(
                        "status" to AlertStatus.RESOLVED.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
