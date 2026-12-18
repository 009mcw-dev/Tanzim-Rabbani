package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.model.AlertAcknowledgment
import com.example.core.model.ApprovalStatus
import com.example.core.model.EmergencyReport
import com.example.core.model.MemberDirectoryEntry
import com.example.core.model.MemberRole
import com.example.core.model.ReportCategory
import com.example.core.model.ReportStatus
import com.example.core.model.SosAlert
import com.example.core.model.UiState
import com.example.core.model.UserProfile
import com.example.core.network.toBengaliErrorMessage
import com.example.data.repository.MemberRepository
import com.example.data.repository.ReportRepository
import com.example.data.repository.SosRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ActionFeedback(
    val message: String,
    val isError: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class PanchbibiViewModel(
    private val memberRepository: MemberRepository,
    private val sosRepository: SosRepository,
    private val reportRepository: ReportRepository,
    private val currentUserId: String,
    private val currentUserEmail: String?
) : ViewModel() {

    val ownProfileState: StateFlow<UiState<UserProfile?>> =
        memberRepository.observeOwnProfile(currentUserId)
            .toUiState("প্রোফাইল লোড করতে সমস্যা হয়েছে।")
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private val isApprovedFlow: Flow<Boolean> = ownProfileState.map { state ->
        val profile = (state as? UiState.Success)?.data
        profile != null && (
            profile.parsedApprovalStatus == ApprovalStatus.APPROVED ||
                profile.parsedRole == MemberRole.ADMIN
            )
    }

    private val isAdminFlow: Flow<Boolean> = ownProfileState.map { state ->
        val profile = (state as? UiState.Success)?.data
        profile != null && profile.parsedRole == MemberRole.ADMIN
    }

    val approvedMembersState: StateFlow<UiState<List<MemberDirectoryEntry>>> =
        isApprovedFlow.flatMapLatest { approved ->
            if (!approved) {
                flowOf(UiState.Success(emptyList()))
            } else {
                memberRepository.observeApprovedDirectory()
                    .map { list -> list.filter { it.userId != currentUserId } }
                    .toUiState("অনুমোদিত সদস্যদের তালিকা লোড করা যায়নি।")
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val incomingAlertsState: StateFlow<UiState<List<SosAlert>>> =
        isApprovedFlow.flatMapLatest { approved ->
            if (!approved) {
                flowOf(UiState.Success(emptyList()))
            } else {
                sosRepository.observeIncomingAlerts(currentUserId)
                    .toUiState("প্রাপ্ত জরুরি সতর্কতা লোড করা যায়নি।")
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val sentAlertsState: StateFlow<UiState<List<SosAlert>>> =
        isApprovedFlow.flatMapLatest { approved ->
            if (!approved) {
                flowOf(UiState.Success(emptyList()))
            } else {
                sosRepository.observeSentAlerts(currentUserId)
                    .toUiState("প্রেরিত SOS ইতিহাস লোড করা যায়নি।")
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val myReportsState: StateFlow<UiState<List<EmergencyReport>>> =
        isApprovedFlow.flatMapLatest { approved ->
            if (!approved) {
                flowOf(UiState.Success(emptyList()))
            } else {
                reportRepository.observeMyReports(currentUserId)
                    .toUiState("আপনার রিপোর্ট তালিকা লোড করা যায়নি।")
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val adminDirectoryState: StateFlow<UiState<List<MemberDirectoryEntry>>> =
        isAdminFlow.flatMapLatest { admin ->
            if (!admin) {
                flowOf(UiState.Success(emptyList()))
            } else {
                memberRepository.observeAllDirectoryForAdmin()
                    .toUiState("সদস্য অনুমোদন তালিকা লোড করা যায়নি।")
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val adminAlertsState: StateFlow<UiState<List<SosAlert>>> =
        isAdminFlow.flatMapLatest { admin ->
            if (!admin) {
                flowOf(UiState.Success(emptyList()))
            } else {
                sosRepository.observeAllAlertsForAdmin()
                    .toUiState("সকল SOS সতর্কতা লোড করা যায়নি।")
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val adminReportsState: StateFlow<UiState<List<EmergencyReport>>> =
        isAdminFlow.flatMapLatest { admin ->
            if (!admin) {
                flowOf(UiState.Success(emptyList()))
            } else {
                reportRepository.observeAllReportsForAdmin()
                    .toUiState("সকল জরুরি রিপোর্ট লোড করা যায়নি।")
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private val ackRefreshTrigger = MutableStateFlow(0)

    val acknowledgedAlertIds: StateFlow<Set<String>> =
        combine(incomingAlertsState, ackRefreshTrigger) { state, _ ->
            (state as? UiState.Success)?.data ?: emptyList()
        }.flatMapLatest { alerts ->
            if (alerts.isEmpty()) {
                flowOf(emptySet())
            } else {
                sosRepository.observeMyAcknowledgedAlertIds(currentUserId, alerts)
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptySet()
        )

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _feedback = MutableStateFlow<ActionFeedback?>(null)
    val feedback: StateFlow<ActionFeedback?> = _feedback.asStateFlow()

    private val _selectedAlertForReceipts = MutableStateFlow<SosAlert?>(null)
    val selectedAlertForReceipts: StateFlow<SosAlert?> = _selectedAlertForReceipts.asStateFlow()

    val alertReceiptsState: StateFlow<UiState<List<AlertAcknowledgment>>> =
        _selectedAlertForReceipts.flatMapLatest { alert ->
            if (alert == null || alert.id.isBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                sosRepository.observeAlertAcknowledgments(alert.id, alert.senderId)
                    .toUiState("নিশ্চিতকরণ তালিকা লোড করা যায়নি।")
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Success(emptyList())
        )

    fun clearFeedback() {
        _feedback.value = null
    }

    fun showFeedback(message: String, isError: Boolean = false) {
        _feedback.value = ActionFeedback(message = message, isError = isError)
    }

    fun openAlertReceipts(alert: SosAlert?) {
        _selectedAlertForReceipts.value = alert
    }

    fun registerMemberProfile(
        fullName: String,
        phone: String,
        wardOrArea: String,
        bloodGroup: String
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = memberRepository.registerMemberProfile(fullName, phone, wardOrArea, bloodGroup)
            _isSubmitting.value = false
            result.fold(
                onSuccess = {
                    _feedback.value = ActionFeedback("নিবন্ধন তথ্য সফলভাবে সংরক্ষিত হয়েছে।")
                },
                onFailure = { error ->
                    _feedback.value = ActionFeedback(toBengaliErrorMessage(error), isError = true)
                }
            )
        }
    }

    fun updateOwnProfile(
        fullName: String,
        phone: String,
        wardOrArea: String,
        bloodGroup: String
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = memberRepository.updateOwnProfile(fullName, phone, wardOrArea, bloodGroup)
            _isSubmitting.value = false
            result.fold(
                onSuccess = {
                    _feedback.value = ActionFeedback("প্রোফাইল তথ্য হালনাগাদ করা হয়েছে।")
                },
                onFailure = { error ->
                    _feedback.value = ActionFeedback(toBengaliErrorMessage(error), isError = true)
                }
            )
        }
    }

    fun triggerSosAlert(
        sender: UserProfile,
        message: String,
        selectedMembers: List<MemberDirectoryEntry>,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = sosRepository.createSosAlert(sender, message, selectedMembers)
            _isSubmitting.value = false
            result.fold(
                onSuccess = {
                    _feedback.value = ActionFeedback(
                        "SOS জরুরি সতর্কতা পাঠানো হয়েছে! নির্বাচিত সদস্যরা রিয়েল-টাইমে দেখতে পাবেন।"
                    )
                    onSuccess()
                },
                onFailure = { error ->
                    _feedback.value = ActionFeedback(toBengaliErrorMessage(error), isError = true)
                }
            )
        }
    }

    fun acknowledgeAlert(alert: SosAlert, member: UserProfile) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = sosRepository.acknowledgeAlert(alert, member)
            _isSubmitting.value = false
            result.fold(
                onSuccess = {
                    ackRefreshTrigger.value += 1
                    _feedback.value = ActionFeedback("সতর্কতা দেখার নিশ্চিতকরণ পাঠানো হয়েছে।")
                },
                onFailure = { error ->
                    _feedback.value = ActionFeedback(toBengaliErrorMessage(error), isError = true)
                }
            )
        }
    }

    fun resolveSosAlert(alertId: String) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = sosRepository.resolveAlert(alertId)
            _isSubmitting.value = false
            result.fold(
                onSuccess = {
                    _feedback.value = ActionFeedback("সতর্কতাটি সমাধান হিসেবে চিহ্নিত করা হয়েছে।")
                },
                onFailure = { error ->
                    _feedback.value = ActionFeedback(toBengaliErrorMessage(error), isError = true)
                }
            )
        }
    }

    fun submitEmergencyReport(
        reporter: UserProfile,
        category: ReportCategory,
        title: String,
        description: String,
        contactPhone: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = reportRepository.submitReport(
                reporter = reporter,
                category = category,
                title = title,
                description = description,
                contactPhone = contactPhone
            )
            _isSubmitting.value = false
            result.fold(
                onSuccess = {
                    _feedback.value = ActionFeedback("জরুরি তথ্য রিপোর্ট সফলভাবে অ্যাডমিন ড্যাশবোর্ডে পাঠানো হয়েছে।")
                    onSuccess()
                },
                onFailure = { error ->
                    _feedback.value = ActionFeedback(toBengaliErrorMessage(error), isError = true)
                }
            )
        }
    }

    fun updateMemberApproval(
        targetUid: String,
        status: ApprovalStatus,
        role: MemberRole
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = memberRepository.updateMemberApproval(targetUid, status, role)
            _isSubmitting.value = false
            result.fold(
                onSuccess = {
                    _feedback.value = ActionFeedback("সদস্যের অবস্থা (${status.bengaliLabel}) আপডেট হয়েছে।")
                },
                onFailure = { error ->
                    _feedback.value = ActionFeedback(toBengaliErrorMessage(error), isError = true)
                }
            )
        }
    }

    fun updateReportStatus(
        reportId: String,
        status: ReportStatus,
        adminNote: String
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = reportRepository.updateReportStatus(reportId, status, adminNote)
            _isSubmitting.value = false
            result.fold(
                onSuccess = {
                    _feedback.value = ActionFeedback("রিপোর্টের অবস্থা (${status.bengaliLabel}) আপডেট হয়েছে।")
                },
                onFailure = { error ->
                    _feedback.value = ActionFeedback(toBengaliErrorMessage(error), isError = true)
                }
            )
        }
    }

    private fun <T> Flow<T>.toUiState(fallbackError: String): Flow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(UiState.Error(toBengaliErrorMessage(rootError).ifBlank { fallbackError }))
            }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
