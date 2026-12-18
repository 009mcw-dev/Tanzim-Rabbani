package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.Sos
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Report
import androidx.compose.material.icons.outlined.Sos
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.model.AlertAcknowledgment
import com.example.core.model.EmergencyReport
import com.example.core.model.MemberDirectoryEntry
import com.example.core.model.MemberRole
import com.example.core.model.PanchbibiConstants
import com.example.core.model.ReportCategory
import com.example.core.model.SosAlert
import com.example.core.model.UiState
import com.example.core.model.UserProfile
import com.example.ui.components.FirebaseConfigurationStatusCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.ApprovedGreen
import com.example.ui.theme.ApprovedGreenContainer
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.SnowWhite
import com.example.ui.viewmodel.ActionFeedback

private data class MemberTabItem(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val memberTabs = listOf(
    MemberTabItem("জরুরি SOS", Icons.Filled.Sos, Icons.Outlined.Sos, "member_tab_sos"),
    MemberTabItem("তথ্য জানান", Icons.Filled.Report, Icons.Outlined.Report, "member_tab_report"),
    MemberTabItem("ইতিহাস", Icons.Filled.History, Icons.Outlined.History, "member_tab_history"),
    MemberTabItem("প্রোফাইল", Icons.Filled.Person, Icons.Outlined.Person, "member_tab_profile")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberDashboardScreen(
    profile: UserProfile,
    approvedMembersState: UiState<List<MemberDirectoryEntry>>,
    incomingAlertsState: UiState<List<SosAlert>>,
    sentAlertsState: UiState<List<SosAlert>>,
    myReportsState: UiState<List<EmergencyReport>>,
    acknowledgedAlertIds: Set<String>,
    selectedAlertForReceipts: SosAlert?,
    alertReceiptsState: UiState<List<AlertAcknowledgment>>,
    isSubmitting: Boolean,
    feedback: ActionFeedback?,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onClearFeedback: () -> Unit,
    onTriggerSos: (message: String, selectedMembers: List<MemberDirectoryEntry>, onSuccess: () -> Unit) -> Unit,
    onAcknowledgeAlert: (SosAlert) -> Unit,
    onOpenReceipts: (SosAlert?) -> Unit,
    onResolveAlert: (String) -> Unit,
    onSubmitReport: (ReportCategory, String, String, String, () -> Unit) -> Unit,
    onUpdateProfile: (String, String, String, String) -> Unit,
    onSwitchToAdminDashboard: (() -> Unit)?,
    onSignOut: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(feedback) {
        if (feedback != null) {
            snackbarHostState.showSnackbar(feedback.message)
            onClearFeedback()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "পাঁচবিবি SOS সদস্য",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${profile.fullName} • ${profile.wardOrArea}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SnowWhite.copy(alpha = 0.85f)
                            )
                        }
                    },
                    actions = {
                        if (profile.parsedRole == MemberRole.ADMIN && onSwitchToAdminDashboard != null) {
                            IconButton(
                                onClick = onSwitchToAdminDashboard,
                                modifier = Modifier.testTag("switch_to_admin_dashboard_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AdminPanelSettings,
                                    contentDescription = "অ্যাডমিন ড্যাশবোর্ড"
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = NavyDeep,
                        titleContentColor = SnowWhite,
                        actionIconContentColor = SnowWhite
                    )
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        memberTabs.forEachIndexed { index, item ->
                            NavigationBarItem(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                icon = {
                                    Icon(
                                        imageVector = if (selectedTab == index) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label, maxLines = 1) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail {
                        memberTabs.forEachIndexed { index, item ->
                            NavigationRailItem(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                icon = {
                                    Icon(
                                        imageVector = if (selectedTab == index) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 680.dp)
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        when (selectedTab) {
                            0 -> MemberSosTab(
                                profile = profile,
                                approvedMembersState = approvedMembersState,
                                incomingAlertsState = incomingAlertsState,
                                acknowledgedAlertIds = acknowledgedAlertIds,
                                isSubmitting = isSubmitting,
                                hasNotificationPermission = hasNotificationPermission,
                                onRequestNotificationPermission = onRequestNotificationPermission,
                                onTriggerSos = onTriggerSos,
                                onAcknowledgeAlert = onAcknowledgeAlert
                            )
                            1 -> MemberReportTab(
                                profile = profile,
                                isSubmitting = isSubmitting,
                                onSubmitReport = onSubmitReport
                            )
                            2 -> MemberHistoryTab(
                                sentAlertsState = sentAlertsState,
                                incomingAlertsState = incomingAlertsState,
                                myReportsState = myReportsState,
                                selectedAlertForReceipts = selectedAlertForReceipts,
                                alertReceiptsState = alertReceiptsState,
                                isSubmitting = isSubmitting,
                                onOpenReceipts = onOpenReceipts,
                                onResolveAlert = onResolveAlert
                            )
                            3 -> MemberProfileTab(
                                profile = profile,
                                isSubmitting = isSubmitting,
                                onUpdateProfile = onUpdateProfile,
                                onSwitchToAdminDashboard = onSwitchToAdminDashboard,
                                onSignOut = onSignOut
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MemberProfileTab(
    profile: UserProfile,
    isSubmitting: Boolean,
    onUpdateProfile: (String, String, String, String) -> Unit,
    onSwitchToAdminDashboard: (() -> Unit)?,
    onSignOut: () -> Unit
) {
    var fullName by remember(profile.fullName) { mutableStateOf(profile.fullName) }
    var phone by remember(profile.phone) { mutableStateOf(profile.phone) }
    var selectedArea by remember(profile.wardOrArea) { mutableStateOf(profile.wardOrArea) }
    var selectedBlood by remember(profile.bloodGroup) { mutableStateOf(profile.bloodGroup) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "সদস্য প্রোফাইল",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    StatusBadge(
                        label = profile.parsedApprovalStatus.bengaliLabel,
                        containerColor = ApprovedGreenContainer,
                        contentColor = ApprovedGreen
                    )
                }

                Text(
                    text = "ইমেইল: ${profile.email} • ভূমিকা: ${profile.parsedRole.bengaliLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("পূর্ণ নাম") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_name_input")
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("মোবাইল নম্বর") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_phone_input")
                )

                Text(text = "এলাকা / ইউনিয়ন", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PanchbibiConstants.AREAS.forEach { area ->
                        FilterChip(
                            selected = selectedArea == area,
                            onClick = { selectedArea = area },
                            label = { Text(area, style = MaterialTheme.typography.bodySmall) }
                        )
                    }
                }

                Text(text = "রক্তের গ্রুপ", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PanchbibiConstants.BLOOD_GROUPS.forEach { blood ->
                        FilterChip(
                            selected = selectedBlood == blood,
                            onClick = { selectedBlood = blood },
                            label = { Text(blood) }
                        )
                    }
                }

                Button(
                    onClick = { onUpdateProfile(fullName, phone, selectedArea, selectedBlood) },
                    enabled = !isSubmitting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NavyDeep,
                        contentColor = SnowWhite
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("profile_save_button")
                ) {
                    Text("প্রোফাইল সংরক্ষণ করুন")
                }

                if (profile.parsedRole == MemberRole.ADMIN && onSwitchToAdminDashboard != null) {
                    OutlinedButton(
                        onClick = onSwitchToAdminDashboard,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("profile_open_admin_button")
                    ) {
                        Icon(Icons.Filled.AdminPanelSettings, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("অ্যাডমিন ড্যাশবোর্ডে যান")
                    }
                }

                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("member_signout_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("লগআউট করুন")
                }
            }
        }

        FirebaseConfigurationStatusCard()
    }
}
