package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.model.ApprovalStatus
import com.example.core.model.MemberRole
import com.example.core.model.UiState
import com.example.core.model.UserProfile
import com.example.core.notifications.FcmArchitectureConfig
import com.example.data.repository.MemberRepository
import com.example.data.repository.ReportRepository
import com.example.data.repository.SosRepository
import com.example.data.repository.attemptAutoSignIn
import com.example.data.repository.authStateFlow
import com.example.data.repository.registerWithEmailPassword
import com.example.data.repository.signOutUser
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateCard
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.MemberDashboardScreen
import com.example.ui.screens.MemberOnboardingScreen
import com.example.ui.screens.PendingApprovalScreen
import com.example.ui.theme.PanchbibiSosTheme
import com.example.ui.viewmodel.PanchbibiViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        FcmArchitectureConfig.ensureNotificationChannels(this)
        setContent {
            PanchbibiSosTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    PanchbibiAppRoot()
                }
            }
        }
    }
}

@Composable
fun PanchbibiAppRoot(auth: FirebaseAuth = Firebase.auth) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var isCreatingEmailProfile by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = {},
            onRegisterWithEmail = { fullName, phone, area, blood, email, password, onResult ->
                scope.launch {
                    isCreatingEmailProfile = true
                    val result = try {
                        val db = FirebaseFirestore.getInstance(
                            context.applicationContext.getString(R.string.firestore_database_id)
                        )
                        registerWithEmailPassword(
                            db = db,
                            fullName = fullName,
                            phone = phone,
                            wardOrArea = area,
                            bloodGroup = blood,
                            email = email,
                            password = password,
                            auth = auth
                        )
                    } finally {
                        isCreatingEmailProfile = false
                    }
                    onResult(result)
                }
            }
        )
    } else if (isCreatingEmailProfile) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.Center
        ) {
            LoadingStateCard("অ্যাকাউন্ট ও সদস্য প্রোফাইল তৈরি হচ্ছে...")
        }
    } else {
        key(user.uid) {
            AuthenticatedAppContent(
                user = user,
                onSignOut = {
                    signOutUser(
                        credentialManager = credentialManager,
                        scope = scope
                    )
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedAppContent(
    user: FirebaseUser,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val viewModel: PanchbibiViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val appContext = context.applicationContext
                val databaseId = appContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                PanchbibiViewModel(
                    memberRepository = MemberRepository(db),
                    sosRepository = SosRepository(db),
                    reportRepository = ReportRepository(db),
                    currentUserId = user.uid,
                    currentUserEmail = user.email
                )
            }
        }
    )

    var hasNotificationPermission by remember {
        mutableStateOf(FcmArchitectureConfig.hasNotificationPermission(context))
    }
    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
    }

    val ownProfileState by viewModel.ownProfileState.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()

    when (val state = ownProfileState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
                contentAlignment = Alignment.Center
            ) {
                LoadingStateCard("অ্যাকাউন্ট তথ্য যাচাই করা হচ্ছে...")
            }
        }

        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ErrorStateCard(state.message)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(onClick = onSignOut) {
                        Text("লগআউট করুন")
                    }
                }
            }
        }

        is UiState.Success -> {
            val profile = state.data
            if (profile == null) {
                MemberOnboardingScreen(
                    defaultName = user.displayName.orEmpty(),
                    userEmail = user.email ?: "",
                    isSubmitting = isSubmitting,
                    errorMessage = feedback?.takeIf { it.isError }?.message,
                    onSubmitRegistration = { name, phone, area, blood ->
                        viewModel.registerMemberProfile(name, phone, area, blood)
                    },
                    onSignOut = onSignOut
                )
            } else {
                AuthorizedRoleRouter(
                    profile = profile,
                    viewModel = viewModel,
                    hasNotificationPermission = hasNotificationPermission,
                    onRequestNotificationPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onSignOut = onSignOut
                )
            }
        }
    }
}

@Composable
private fun AuthorizedRoleRouter(
    profile: UserProfile,
    viewModel: PanchbibiViewModel,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onSignOut: () -> Unit
) {
    val isAdmin = profile.parsedRole == MemberRole.ADMIN
    val isApproved = profile.parsedApprovalStatus == ApprovalStatus.APPROVED || isAdmin

    if (!isApproved) {
        PendingApprovalScreen(
            profile = profile,
            onSignOut = onSignOut
        )
        return
    }

    var adminViewActive by rememberSaveable(profile.userId) { mutableStateOf(isAdmin) }

    val approvedMembersState by viewModel.approvedMembersState.collectAsStateWithLifecycle()
    val incomingAlertsState by viewModel.incomingAlertsState.collectAsStateWithLifecycle()
    val sentAlertsState by viewModel.sentAlertsState.collectAsStateWithLifecycle()
    val myReportsState by viewModel.myReportsState.collectAsStateWithLifecycle()
    val acknowledgedAlertIds by viewModel.acknowledgedAlertIds.collectAsStateWithLifecycle()
    val selectedAlertForReceipts by viewModel.selectedAlertForReceipts.collectAsStateWithLifecycle()
    val alertReceiptsState by viewModel.alertReceiptsState.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()

    if (isAdmin && adminViewActive) {
        val adminDirectoryState by viewModel.adminDirectoryState.collectAsStateWithLifecycle()
        val adminAlertsState by viewModel.adminAlertsState.collectAsStateWithLifecycle()
        val adminReportsState by viewModel.adminReportsState.collectAsStateWithLifecycle()

        AdminDashboardScreen(
            adminProfile = profile,
            directoryState = adminDirectoryState,
            alertsState = adminAlertsState,
            reportsState = adminReportsState,
            isSubmitting = isSubmitting,
            feedback = feedback,
            onClearFeedback = viewModel::clearFeedback,
            onUpdateMemberApproval = viewModel::updateMemberApproval,
            onResolveAlert = viewModel::resolveSosAlert,
            onUpdateReportStatus = viewModel::updateReportStatus,
            onSwitchToMemberDashboard = { adminViewActive = false },
            onSignOut = onSignOut
        )
    } else {
        if (isAdmin) {
            BackHandler { adminViewActive = true }
        }
        MemberDashboardScreen(
            profile = profile,
            approvedMembersState = approvedMembersState,
            incomingAlertsState = incomingAlertsState,
            sentAlertsState = sentAlertsState,
            myReportsState = myReportsState,
            acknowledgedAlertIds = acknowledgedAlertIds,
            selectedAlertForReceipts = selectedAlertForReceipts,
            alertReceiptsState = alertReceiptsState,
            isSubmitting = isSubmitting,
            feedback = feedback,
            hasNotificationPermission = hasNotificationPermission,
            onRequestNotificationPermission = onRequestNotificationPermission,
            onClearFeedback = viewModel::clearFeedback,
            onTriggerSos = { message, selectedMembers, onSuccess ->
                viewModel.triggerSosAlert(profile, message, selectedMembers, onSuccess)
            },
            onAcknowledgeAlert = { alert ->
                viewModel.acknowledgeAlert(alert, profile)
            },
            onOpenReceipts = viewModel::openAlertReceipts,
            onResolveAlert = viewModel::resolveSosAlert,
            onSubmitReport = { category, title, description, phone, onSuccess ->
                viewModel.submitEmergencyReport(profile, category, title, description, phone, onSuccess)
            },
            onUpdateProfile = viewModel::updateOwnProfile,
            onSwitchToAdminDashboard = if (isAdmin) {
                { adminViewActive = true }
            } else {
                null
            },
            onSignOut = onSignOut
        )
    }
}
