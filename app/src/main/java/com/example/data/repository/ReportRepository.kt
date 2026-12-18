package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.model.EmergencyReport
import com.example.core.model.ReportCategory
import com.example.core.model.ReportStatus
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
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ReportRepository(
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

    fun observeMyReports(uid: String): Flow<List<EmergencyReport>> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank" }
        val path = "emergency_reports"
        emitAll(
            db.collection(path)
                .whereEqualTo("reporterId", uid)
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        EmergencyReport::class.java,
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

    fun observeAllReportsForAdmin(): Flow<List<EmergencyReport>> = flow {
        val uid = requireUserId()
        val path = "emergency_reports"
        emitAll(
            db.collection(path)
                .limit(150)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        EmergencyReport::class.java,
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

    suspend fun submitReport(
        reporter: UserProfile,
        category: ReportCategory,
        title: String,
        description: String,
        contactPhone: String
    ): Result<String> {
        var docPath = "emergency_reports"
        return try {
            val uid = requireUserId()
            check(uid == reporter.userId) { "সক্রিয় ব্যবহারকারীর আইডি মিলছে না।" }
            val trimmedTitle = title.trim()
            val trimmedDescription = description.trim()
            val trimmedPhone = contactPhone.trim()
            require(trimmedTitle.length in 3..100) { "শিরোনাম ৩ থেকে ১০০ অক্ষরের মধ্যে হতে হবে।" }
            require(trimmedDescription.length in 5..1000) { "বিস্তারিত বিবরণ ৫ থেকে ১০০০ অক্ষরের মধ্যে হতে হবে।" }
            require(trimmedPhone.length <= 20) { "যোগাযোগ নম্বর ২০ অক্ষরের বেশি হতে পারবে না।" }

            val docRef = db.collection("emergency_reports").document()
            docPath = docRef.path
            val payload = mapOf(
                "reporterId" to uid,
                "reporterName" to reporter.fullName.take(60),
                "reporterArea" to reporter.wardOrArea.take(80),
                "category" to category.name,
                "title" to trimmedTitle,
                "description" to trimmedDescription,
                "contactPhone" to trimmedPhone.takeIf { it.isNotBlank() },
                "status" to ReportStatus.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateReportStatus(
        reportId: String,
        status: ReportStatus,
        adminNote: String
    ): Result<Unit> {
        val path = "emergency_reports/$reportId"
        return try {
            requireUserId()
            require(reportId.isNotBlank()) { "রিপোর্ট আইডি খালি।" }
            val trimmedNote = adminNote.trim()
            require(trimmedNote.length <= 300) { "মন্তব্য ৩০০ অক্ষরের মধ্যে হতে হবে।" }
            val updates = mapOf(
                "status" to status.name,
                "adminNote" to trimmedNote.takeIf { it.isNotBlank() },
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            db.collection("emergency_reports").document(reportId)
                .update(updates)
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
