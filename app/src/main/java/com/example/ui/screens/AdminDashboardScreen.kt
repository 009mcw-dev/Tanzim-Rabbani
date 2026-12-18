package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sos
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.HowToReg
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.model.AlertStatus
import com.example.core.model.ApprovalStatus
import com.example.core.model.EmergencyReport
import com.example.core.model.MemberDirectoryEntry
import com.example.core.model.MemberRole
import com.example.core.model.ReportCategory
import com.example.core.model.ReportStatus
import com.example.core.model.SosAlert
import com.example.core.model.UiState
import com.example.core.model.UserProfile
import com.example.core.util.formatTimestampBengali
import com.example.core.util.toBengaliDigits
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.FirebaseConfigurationStatusCard
import com.example.ui.components.LoadingStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.alertStatusColors
import com.example.ui.components.approvalStatusColors
import com.example.ui.components.categoryIcon
import com.example.ui.components.reportStatusColors
import com.example.ui.theme.ApprovedGreen
import com.example.ui.theme.ApprovedGreenContainer
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.EmergencyRedContainer
import com.example.ui.theme.EmergencyRedDark
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.PendingAmber
import com.example.ui.theme.PendingAmberContainer
import com.example.ui.theme.SnowWhite
import com.example.ui.viewmodel.ActionFeedback

private data class AdminTabItem(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val adminTabs = listOf(
    AdminTabItem("সারসংক্ষেপ", Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "admin_tab_overview"),
    AdminTabItem("সদস্য অনুমোদন", Icons.Filled.HowToReg, Icons.Outlined.HowToReg, "admin_tab_approvals"),
    AdminTabItem("জরুরি রিপোর্ট", Icons.Filled.Assignment, Icons.Outlined.Assignment, "admin_tab_reports"),
    AdminTabItem("সেটিংস", Icons.Filled.Settings, Icons.Outlined.Settings, "admin_tab_settings")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    adminProfile: UserProfile,
    directoryState: UiState<List<MemberDirectoryEntry>>,
    alertsState: UiState<List<SosAlert>>,
    reportsState: UiState<List<EmergencyReport>>,
    isSubmitting: Boolean,
    feedback: ActionFeedback?,
    onClearFeedback: () -> Unit,
    onUpdateMemberApproval: (targetUid: String, status: ApprovalStatus, role: MemberRole) -> Unit,
    onResolveAlert: (String) -> Unit,
    onUpdateReportStatus: (reportId: String, status: ReportStatus, adminNote: String) -> Unit,
    onSwitchToMemberDashboard: () -> Unit,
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
                                text = "পাঁচবিবি SOS অ্যাডমিন প্যানেল",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = adminProfile.fullName,
                                style = MaterialTheme.typography.bodySmall,
                                color = SnowWhite.copy(alpha = 0.85f)
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = onSwitchToMemberDashboard,
                            modifier = Modifier.testTag("switch_to_member_dashboard_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Sos,
                                contentDescription = "সদস্য ড্যাশবোর্ডে যান"
                            )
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
                        adminTabs.forEachIndexed { index, item ->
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
                        adminTabs.forEachIndexed { index, item ->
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
                            .widthIn(max = 720.dp)
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        when (selectedTab) {
                            0 -> AdminOverviewTab(
                                directoryState = directoryState,
                                alertsState = alertsState,
                                reportsState = reportsState,
                                isSubmitting = isSubmitting,
                                onResolveAlert = onResolveAlert,
                                onNavigateToApprovals = { selectedTab = 1 },
                                onNavigateToReports = { selectedTab = 2 }
                            )
                            1 -> AdminApprovalsTab(
                                adminUid = adminProfile.userId,
                                directoryState = directoryState,
                                isSubmitting = isSubmitting,
                                onUpdateMemberApproval = onUpdateMemberApproval
                            )
                            2 -> AdminReportsTab(
                                reportsState = reportsState,
                                isSubmitting = isSubmitting,
                                onUpdateReportStatus = onUpdateReportStatus
                            )
                            3 -> AdminSettingsTab(
                                adminProfile = adminProfile,
                                onSwitchToMemberDashboard = onSwitchToMemberDashboard,
                                onSignOut = onSignOut
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminOverviewTab(
    directoryState: UiState<List<MemberDirectoryEntry>>,
    alertsState: UiState<List<SosAlert>>,
    reportsState: UiState<List<EmergencyReport>>,
    isSubmitting: Boolean,
    onResolveAlert: (String) -> Unit,
    onNavigateToApprovals: () -> Unit,
    onNavigateToReports: () -> Unit
) {
    val members = (directoryState as? UiState.Success)?.data ?: emptyList()
    val alerts = (alertsState as? UiState.Success)?.data ?: emptyList()
    val reports = (reportsState as? UiState.Success)?.data ?: emptyList()

    val pendingMembers = members.count { it.parsedApprovalStatus == ApprovalStatus.PENDING }
    val approvedMembers = members.count { it.parsedApprovalStatus == ApprovalStatus.APPROVED }
    val activeAlerts = alerts.count { it.parsedStatus == AlertStatus.ACTIVE }
    val pendingReports = reports.count { it.parsedStatus != ReportStatus.RESOLVED }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        KpiCard(
            title = "অপেক্ষমাণ সদস্য",
            value = pendingMembers.toBengaliDigits(),
            containerColor = PendingAmberContainer,
            accentColor = PendingAmber,
            onClick = onNavigateToApprovals,
            modifier = Modifier
                .weight(1f)
                .testTag("kpi_pending_members")
        )
        KpiCard(
            title = "অনুমোদিত সদস্য",
            value = approvedMembers.toBengaliDigits(),
            containerColor = ApprovedGreenContainer,
            accentColor = ApprovedGreen,
            onClick = onNavigateToApprovals,
            modifier = Modifier
                .weight(1f)
                .testTag("kpi_approved_members")
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        KpiCard(
            title = "সক্রিয় SOS",
            value = activeAlerts.toBengaliDigits(),
            containerColor = EmergencyRedContainer,
            accentColor = EmergencyRedDark,
            onClick = {},
            modifier = Modifier
                .weight(1f)
                .testTag("kpi_active_sos")
        )
        KpiCard(
            title = "চলমান রিপোর্ট",
            value = pendingReports.toBengaliDigits(),
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            accentColor = NavyDeep,
            onClick = onNavigateToReports,
            modifier = Modifier
                .weight(1f)
                .testTag("kpi_pending_reports")
        )
    }

    Text(
        text = "সকল SOS সতর্কতা",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
    )

    when (alertsState) {
        is UiState.Loading -> LoadingStateCard("SOS সতর্কতা লোড হচ্ছে...")
        is UiState.Error -> ErrorStateCard(alertsState.message)
        is UiState.Success -> {
            if (alertsState.data.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Filled.NotificationsActive,
                    title = "কোনো SOS সতর্কতা নেই",
                    subtitle = "সদস্যরা SOS সংকেত পাঠালে এখানে তাৎক্ষণিক দেখা যাবে।"
                )
            } else {
                alertsState.data.forEach { alert ->
                    val (bg, fg) = alertStatusColors(alert.parsedStatus)
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${alert.senderName} (${alert.senderArea})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusBadge(alert.parsedStatus.bengaliLabel, bg, fg)
                            }
                            Text(alert.message, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "প্রাপক: ${alert.recipientCount.toBengaliDigits()} জন • নিশ্চিত করেছেন: ${alert.acknowledgedCount.toBengaliDigits()} জন",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "সময়: ${formatTimestampBengali(alert.createdAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (alert.parsedStatus == AlertStatus.ACTIVE) {
                                Button(
                                    onClick = { onResolveAlert(alert.id) },
                                    enabled = !isSubmitting,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = NavyDeep,
                                        contentColor = SnowWhite
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("admin_resolve_alert_button_${alert.id}")
                                ) {
                                    Text("সমাধান হিসেবে চিহ্নিত করুন")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    containerColor: Color,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = accentColor
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = accentColor
            )
        }
    }
}

@Composable
private fun AdminApprovalsTab(
    adminUid: String,
    directoryState: UiState<List<MemberDirectoryEntry>>,
    isSubmitting: Boolean,
    onUpdateMemberApproval: (targetUid: String, status: ApprovalStatus, role: MemberRole) -> Unit
) {
    var selectedFilter by remember { mutableStateOf<ApprovalStatus?>(ApprovalStatus.PENDING) }
    var searchQuery by remember { mutableStateOf("") }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = selectedFilter == ApprovalStatus.PENDING,
            onClick = { selectedFilter = ApprovalStatus.PENDING },
            label = { Text("অপেক্ষমাণ") }
        )
        FilterChip(
            selected = selectedFilter == ApprovalStatus.APPROVED,
            onClick = { selectedFilter = ApprovalStatus.APPROVED },
            label = { Text("অনুমোদিত") }
        )
        FilterChip(
            selected = selectedFilter == ApprovalStatus.REJECTED,
            onClick = { selectedFilter = ApprovalStatus.REJECTED },
            label = { Text("প্রত্যাখ্যাত") }
        )
        FilterChip(
            selected = selectedFilter == null,
            onClick = { selectedFilter = null },
            label = { Text("সকল") }
        )
    }

    OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = { Text("নাম বা এলাকা দিয়ে খুঁজুন...") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_member_search_input")
    )

    when (directoryState) {
        is UiState.Loading -> LoadingStateCard("সদস্য তালিকা লোড হচ্ছে...")
        is UiState.Error -> ErrorStateCard(directoryState.message)
        is UiState.Success -> {
            val filtered = directoryState.data.filter { member ->
                val matchesStatus = selectedFilter == null || member.parsedApprovalStatus == selectedFilter
                val q = searchQuery.trim()
                val matchesSearch = q.isEmpty() ||
                    member.fullName.contains(q, ignoreCase = true) ||
                    member.wardOrArea.contains(q, ignoreCase = true)
                matchesStatus && matchesSearch
            }
            if (filtered.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Filled.Group,
                    title = "এই বিভাগে কোনো সদস্য নেই",
                    subtitle = "নতুন সদস্য নিবন্ধন করলে অনুমোদনের জন্য এখানে দেখা যাবে।"
                )
            } else {
                filtered.forEach { member ->
                    val (bg, fg) = approvalStatusColors(member.parsedApprovalStatus)
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = member.fullName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${member.wardOrArea} • রক্ত: ${member.bloodGroup} • ${member.parsedRole.bengaliLabel}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusBadge(member.parsedApprovalStatus.bengaliLabel, bg, fg)
                            }

                            if (member.userId != adminUid) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (member.parsedApprovalStatus != ApprovalStatus.APPROVED) {
                                        Button(
                                            onClick = {
                                                onUpdateMemberApproval(
                                                    member.userId,
                                                    ApprovalStatus.APPROVED,
                                                    member.parsedRole
                                                )
                                            },
                                            enabled = !isSubmitting,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = ApprovedGreen,
                                                contentColor = SnowWhite
                                            ),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("approve_member_button_${member.userId}")
                                        ) {
                                            Icon(Icons.Filled.Check, contentDescription = null)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("অনুমোদন করুন")
                                        }
                                    }
                                    if (member.parsedApprovalStatus != ApprovalStatus.REJECTED) {
                                        OutlinedButton(
                                            onClick = {
                                                onUpdateMemberApproval(
                                                    member.userId,
                                                    ApprovalStatus.REJECTED,
                                                    MemberRole.MEMBER
                                                )
                                            },
                                            enabled = !isSubmitting,
                                            border = BorderStroke(1.dp, EmergencyRed),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("reject_member_button_${member.userId}")
                                        ) {
                                            Icon(
                                                Icons.Filled.Close,
                                                contentDescription = null,
                                                tint = EmergencyRed
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("বাতিল করুন", color = EmergencyRed)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminReportsTab(
    reportsState: UiState<List<EmergencyReport>>,
    isSubmitting: Boolean,
    onUpdateReportStatus: (reportId: String, status: ReportStatus, adminNote: String) -> Unit
) {
    var selectedCategory by remember { mutableStateOf<ReportCategory?>(null) }
    var editingReport by remember { mutableStateOf<EmergencyReport?>(null) }

    if (editingReport != null) {
        val target = editingReport!!
        var selectedStatus by remember(target.id) { mutableStateOf(target.parsedStatus) }
        var adminNote by remember(target.id) { mutableStateOf(target.adminNote ?: "") }

        AlertDialog(
            onDismissRequest = { editingReport = null },
            title = { Text("রিপোর্টের অবস্থা আপডেট") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = target.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    ReportStatus.entries.forEach { st ->
                        FilterChip(
                            selected = selectedStatus == st,
                            onClick = { selectedStatus = st },
                            label = { Text(st.bengaliLabel) }
                        )
                    }
                    OutlinedTextField(
                        value = adminNote,
                        onValueChange = { if (it.length <= 300) adminNote = it },
                        label = { Text("অ্যাডমিন মন্তব্য (ঐচ্ছিক)") },
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_report_note_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateReportStatus(target.id, selectedStatus, adminNote)
                        editingReport = null
                    },
                    enabled = !isSubmitting,
                    colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                    modifier = Modifier.testTag("save_report_status_button")
                ) {
                    Text("সংরক্ষণ করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingReport = null }) {
                    Text("বাতিল")
                }
            }
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = selectedCategory == null,
            onClick = { selectedCategory = null },
            label = { Text("সকল বিভাগ") }
        )
        ReportCategory.entries.forEach { category ->
            FilterChip(
                selected = selectedCategory == category,
                onClick = { selectedCategory = category },
                label = { Text(category.bengaliLabel) }
            )
        }
    }

    when (reportsState) {
        is UiState.Loading -> LoadingStateCard("সকল রিপোর্ট লোড হচ্ছে...")
        is UiState.Error -> ErrorStateCard(reportsState.message)
        is UiState.Success -> {
            val filtered = reportsState.data.filter {
                selectedCategory == null || it.parsedCategory == selectedCategory
            }
            if (filtered.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Filled.Assignment,
                    title = "কোনো জরুরি রিপোর্ট পাওয়া যায়নি",
                    subtitle = "সদস্যরা জরুরি তথ্য জমা দিলে এখানে তালিকাভুক্ত হবে।"
                )
            } else {
                filtered.forEach { report ->
                    val (bg, fg) = reportStatusColors(report.parsedStatus)
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = categoryIcon(report.parsedCategory),
                                        contentDescription = null,
                                        tint = EmergencyRedDark
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    StatusBadge(
                                        label = report.parsedCategory.bengaliLabel,
                                        containerColor = EmergencyRedContainer,
                                        contentColor = EmergencyRedDark
                                    )
                                }
                                StatusBadge(report.parsedStatus.bengaliLabel, bg, fg)
                            }
                            Text(
                                text = report.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = report.description,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "প্রেরক: ${report.reporterName} (${report.reporterArea})" +
                                    if (!report.contactPhone.isNullOrBlank()) " • ফোন: ${report.contactPhone}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!report.adminNote.isNullOrBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = "মন্তব্য: ${report.adminNote}",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                            Text(
                                text = "জমা: ${formatTimestampBengali(report.createdAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = { editingReport = report },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("update_report_status_button_${report.id}")
                            ) {
                                Icon(Icons.Filled.EditNote, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("অবস্থা ও মন্তব্য আপডেট করুন")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminSettingsTab(
    adminProfile: UserProfile,
    onSwitchToMemberDashboard: () -> Unit,
    onSignOut: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "অ্যাডমিন অ্যাকাউন্ট",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${adminProfile.fullName} • ${adminProfile.email}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onSwitchToMemberDashboard,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NavyDeep,
                    contentColor = SnowWhite
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_settings_member_view_button")
            ) {
                Icon(Icons.Filled.Sos, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("সদস্য SOS ও রিপোর্ট ড্যাশবোর্ড খুলুন")
            }
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_signout_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("লগআউট করুন")
            }
        }
    }

    FirebaseConfigurationStatusCard()
}
