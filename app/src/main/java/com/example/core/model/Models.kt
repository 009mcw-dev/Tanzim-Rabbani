package com.example.core.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val wardOrArea: String = "",
    val bloodGroup: String = "",
    val role: String = MemberRole.MEMBER.name,
    val approvalStatus: String = ApprovalStatus.PENDING.name,
    val fcmToken: String? = null,
    val fcmConfigured: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedRole: MemberRole get() = MemberRole.fromRaw(role)
    val parsedApprovalStatus: ApprovalStatus get() = ApprovalStatus.fromRaw(approvalStatus)
}

@Keep
@IgnoreExtraProperties
data class MemberDirectoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val wardOrArea: String = "",
    val bloodGroup: String = "",
    val role: String = MemberRole.MEMBER.name,
    val approvalStatus: String = ApprovalStatus.PENDING.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedRole: MemberRole get() = MemberRole.fromRaw(role)
    val parsedApprovalStatus: ApprovalStatus get() = ApprovalStatus.fromRaw(approvalStatus)
}

@Keep
@IgnoreExtraProperties
data class SosAlert(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderArea: String = "",
    val message: String = "",
    val status: String = AlertStatus.ACTIVE.name,
    val targetMemberIds: List<String> = emptyList(),
    val targetMemberNames: List<String> = emptyList(),
    val recipientCount: Long = 0L,
    val acknowledgedCount: Long = 0L,
    val pushDispatchStatus: String = "FIRESTORE_ACTIVE_FCM_REQUIRES_SETUP",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: AlertStatus get() = AlertStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class AlertAcknowledgment(
    @DocumentId val id: String = "",
    val alertId: String = "",
    val senderId: String = "",
    val memberId: String = "",
    val memberName: String = "",
    val memberArea: String = "",
    @ServerTimestamp val acknowledgedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EmergencyReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val reporterName: String = "",
    val reporterArea: String = "",
    val category: String = ReportCategory.OTHER.name,
    val title: String = "",
    val description: String = "",
    val contactPhone: String? = null,
    val status: String = ReportStatus.PENDING.name,
    val adminNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedCategory: ReportCategory get() = ReportCategory.fromRaw(category)
    val parsedStatus: ReportStatus get() = ReportStatus.fromRaw(status)
}

data class FirebaseModuleStatus(
    val title: String,
    val isConfigured: Boolean,
    val statusLabel: String,
    val detail: String
)

object PanchbibiConstants {
    val AREAS = listOf(
        "পাঁচবিবি পৌরসভা",
        "বালিঘাটা ইউনিয়ন",
        "আয়মা রসুলপুর ইউনিয়ন",
        "বাগজানা ইউনিয়ন",
        "ধরঞ্জী ইউনিয়ন",
        "কুসুম্বা ইউনিয়ন",
        "মোহাম্মদপুর ইউনিয়ন",
        "আটাপুর ইউনিয়ন",
        "আওলাই ইউনিয়ন"
    )

    val BLOOD_GROUPS = listOf("A+", "A-", "B+", "B-", "O+", "O-", "AB+", "AB-")

    const val BOOTSTRAPPED_ADMIN_EMAIL = "74njimrabbany@gmail.com"
    const val MAX_SOS_RECIPIENTS_BATCH = 50
}
