package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.model.AlertStatus
import com.example.core.model.MemberDirectoryEntry
import com.example.core.model.PanchbibiConstants
import com.example.core.model.SosAlert
import com.example.core.model.UiState
import com.example.core.model.UserProfile
import com.example.core.util.formatTimestampBengali
import com.example.core.util.toBengaliDigits
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.alertStatusColors
import com.example.ui.theme.ApprovedGreen
import com.example.ui.theme.ApprovedGreenContainer
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.EmergencyRedBright
import com.example.ui.theme.EmergencyRedContainer
import com.example.ui.theme.EmergencyRedDark
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.SnowWhite

@Composable
fun MemberSosTab(
    profile: UserProfile,
    approvedMembersState: UiState<List<MemberDirectoryEntry>>,
    incomingAlertsState: UiState<List<SosAlert>>,
    acknowledgedAlertIds: Set<String>,
    isSubmitting: Boolean,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onTriggerSos: (message: String, selectedMembers: List<MemberDirectoryEntry>, onSuccess: () -> Unit) -> Unit,
    onAcknowledgeAlert: (SosAlert) -> Unit
) {
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var searchQuery by remember { mutableStateOf("") }
    var sosMessage by remember { mutableStateOf("") }
    var showConfirmDialog by remember { mutableStateOf(false) }
    var selectionError by remember { mutableStateOf<String?>(null) }

    val approvedMembers = (approvedMembersState as? UiState.Success)?.data ?: emptyList()
    val filteredMembers = remember(approvedMembers, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) approvedMembers
        else approvedMembers.filter {
            it.fullName.contains(q, ignoreCase = true) ||
                it.wardOrArea.contains(q, ignoreCase = true) ||
                it.bloodGroup.contains(q, ignoreCase = true)
        }
    }
    val selectedMembers = remember(approvedMembers, selectedIds) {
        approvedMembers.filter { it.userId in selectedIds }
            .take(PanchbibiConstants.MAX_SOS_RECIPIENTS_BATCH)
    }

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = "SOS নিশ্চিতকরণ",
                    tint = EmergencyRed
                )
            },
            title = { Text("জরুরি SOS সতর্কতা পাঠাবেন?") },
            text = {
                Text(
                    "আপনার জরুরি সংকেত নির্বাচিত ${selectedMembers.size.toBengaliDigits()} জন অনুমোদিত সদস্যের কাছে রিয়েল-টাইমে পাঠানো হবে। লাইভ লোকেশন শেয়ার করা হবে না।"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDialog = false
                        onTriggerSos(sosMessage, selectedMembers) {
                            sosMessage = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmergencyRed),
                    modifier = Modifier.testTag("confirm_sos_send_button")
                ) {
                    Text("হ্যাঁ, এখনই পাঠান")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showConfirmDialog = false },
                    modifier = Modifier.testTag("cancel_sos_send_button")
                ) {
                    Text("বাতিল করুন")
                }
            }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (!hasNotificationPermission) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "জরুরি সতর্কবার্তা পেতে নোটিফিকেশন অনুমতি চালু করুন।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        onClick = onRequestNotificationPermission,
                        modifier = Modifier.testTag("enable_notifications_button")
                    ) {
                        Text("অনুমতি দিন")
                    }
                }
            }
        }

        // Large Red SOS Button Card (Requirement 5)
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "জরুরি সহায়তা সংকেত",
                    style = MaterialTheme.typography.titleLarge,
                    color = NavyDeep,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "নিচ থেকে অনুমোদিত সদস্য নির্বাচন করে লাল SOS বোতামে চাপ দিন। কোনো লাইভ লোকেশন শেয়ার করা হয় না।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                LargeRedSosButton(
                    isSubmitting = isSubmitting,
                    onClick = {
                        selectionError = null
                        if (selectedMembers.isEmpty()) {
                            selectionError = "প্রথমে নিচের তালিকা থেকে অন্তত ১ জন অনুমোদিত সদস্য নির্বাচন করুন।"
                        } else {
                            showConfirmDialog = true
                        }
                    }
                )

                Surface(
                    color = EmergencyRedContainer,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "নির্বাচিত প্রাপক: ${selectedMembers.size.toBengaliDigits()} জন (সর্বোচ্চ ${PanchbibiConstants.MAX_SOS_RECIPIENTS_BATCH.toBengaliDigits()})",
                        style = MaterialTheme.typography.labelLarge,
                        color = EmergencyRedDark,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                if (selectionError != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = selectionError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = sosMessage,
                    onValueChange = { if (it.length <= 300) sosMessage = it },
                    label = { Text("জরুরি বার্তা (ঐচ্ছিক)") },
                    placeholder = { Text("যেমন: ${profile.wardOrArea}-এ জরুরি সাহায্য প্রয়োজন") },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sos_message_input")
                )
            }
        }

        // Active Incoming SOS Alerts with Acknowledgment Button (Requirement 7)
        Text(
            text = "প্রাপ্ত জরুরি SOS সতর্কতা",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold
        )

        when (incomingAlertsState) {
            is UiState.Loading -> LoadingStateCard("সতর্কতা লোড হচ্ছে...")
            is UiState.Error -> ErrorStateCard(incomingAlertsState.message)
            is UiState.Success -> {
                val activeIncoming = incomingAlertsState.data.filter {
                    it.parsedStatus == AlertStatus.ACTIVE
                }
                if (activeIncoming.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Filled.Campaign,
                        title = "কোনো সক্রিয় SOS সতর্কতা নেই",
                        subtitle = "অন্য কোনো সদস্য আপনাকে জরুরি SOS পাঠালে এখানে দেখা যাবে।"
                    )
                } else {
                    activeIncoming.forEach { alert ->
                        val isAcked = alert.id in acknowledgedAlertIds
                        IncomingSosAlertCard(
                            alert = alert,
                            isAcknowledged = isAcked,
                            isSubmitting = isSubmitting,
                            onAcknowledge = { onAcknowledgeAlert(alert) }
                        )
                    }
                }
            }
        }

        // Approved Member Selector (Requirement 6 & 16 - Searchable for 2,000-3,000 users)
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Group,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "অনুমোদিত সদস্য নির্বাচন",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (approvedMembers.isNotEmpty()) {
                        OutlinedButton(
                            onClick = {
                                selectionError = null
                                selectedIds = if (selectedIds.size == filteredMembers.take(PanchbibiConstants.MAX_SOS_RECIPIENTS_BATCH).size && selectedIds.isNotEmpty()) {
                                    emptySet()
                                } else {
                                    filteredMembers
                                        .take(PanchbibiConstants.MAX_SOS_RECIPIENTS_BATCH)
                                        .map { it.userId }
                                        .toSet()
                                }
                            },
                            modifier = Modifier.testTag("select_all_members_button")
                        ) {
                            Text(
                                if (selectedIds.isNotEmpty()) "সব বাদ দিন" else "সব নির্বাচন"
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("নাম, এলাকা বা রক্তের গ্রুপ দিয়ে খুঁজুন...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "খুঁজুন") },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "মুছুন")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("member_search_input")
                )

                when (approvedMembersState) {
                    is UiState.Loading -> LoadingStateCard("সদস্য তালিকা লোড হচ্ছে...")
                    is UiState.Error -> ErrorStateCard(approvedMembersState.message)
                    is UiState.Success -> {
                        if (filteredMembers.isEmpty()) {
                            EmptyStateCard(
                                icon = Icons.Filled.Group,
                                title = "কোনো অনুমোদিত সদস্য পাওয়া যায়নি",
                                subtitle = "অ্যাডমিন নতুন সদস্য অনুমোদন করলে এখানে তালিকা দেখা যাবে।"
                            )
                        } else {
                            filteredMembers.forEach { member ->
                                val isSelected = member.userId in selectedIds
                                Surface(
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                    } else {
                                        MaterialTheme.colorScheme.background
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            selectionError = null
                                            selectedIds = if (isSelected) {
                                                selectedIds - member.userId
                                            } else if (selectedIds.size < PanchbibiConstants.MAX_SOS_RECIPIENTS_BATCH) {
                                                selectedIds + member.userId
                                            } else {
                                                selectedIds
                                            }
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = isSelected,
                                            onCheckedChange = null
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = member.fullName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = member.wardOrArea,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        StatusBadge(
                                            label = member.bloodGroup,
                                            containerColor = EmergencyRedContainer,
                                            contentColor = EmergencyRedDark
                                        )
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
private fun LargeRedSosButton(
    isSubmitting: Boolean,
    onClick: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "sosPulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(204.dp)
    ) {
        Box(
            modifier = Modifier
                .size(190.dp)
                .scale(pulseScale)
                .clip(CircleShape)
                .background(EmergencyRed.copy(alpha = 0.16f))
        )
        Box(
            modifier = Modifier
                .size(166.dp)
                .clip(CircleShape)
                .background(EmergencyRed.copy(alpha = 0.28f))
        )
        Surface(
            onClick = onClick,
            enabled = !isSubmitting,
            shape = CircleShape,
            shadowElevation = 10.dp,
            color = EmergencyRed,
            modifier = Modifier
                .size(144.dp)
                .testTag("sos_trigger_button")
        ) {
            Box(
                modifier = Modifier.background(
                    Brush.radialGradient(
                        colors = listOf(EmergencyRedBright, EmergencyRedDark)
                    )
                ),
                contentAlignment = Alignment.Center
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(color = SnowWhite, strokeWidth = 3.dp)
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "SOS",
                            color = SnowWhite,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "জরুরি সংকেত",
                            color = SnowWhite.copy(alpha = 0.95f),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IncomingSosAlertCard(
    alert: SosAlert,
    isAcknowledged: Boolean,
    isSubmitting: Boolean,
    onAcknowledge: () -> Unit
) {
    val (statusBg, statusFg) = alertStatusColors(alert.parsedStatus)
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, EmergencyRed.copy(alpha = 0.65f))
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
                    text = alert.senderName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = EmergencyRedDark
                )
                StatusBadge(
                    label = alert.parsedStatus.bengaliLabel,
                    containerColor = statusBg,
                    contentColor = statusFg
                )
            }
            Text(
                text = "এলাকা: ${alert.senderArea}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = alert.message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "সময়: ${formatTimestampBengali(alert.createdAt)} • নিশ্চিত করেছেন: ${alert.acknowledgedCount.toBengaliDigits()}/${alert.recipientCount.toBengaliDigits()} জন",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (isAcknowledged) {
                Surface(
                    color = ApprovedGreenContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DoneAll,
                            contentDescription = "নিশ্চিত করা হয়েছে",
                            tint = ApprovedGreen
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "আপনি সতর্কতাটি দেখেছেন (নিশ্চিত করা হয়েছে)",
                            style = MaterialTheme.typography.labelLarge,
                            color = ApprovedGreen
                        )
                    }
                }
            } else {
                Button(
                    onClick = onAcknowledge,
                    enabled = !isSubmitting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NavyDeep,
                        contentColor = SnowWhite
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("acknowledge_alert_button_${alert.id}")
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("দেখেছি / নিশ্চিত করুন")
                }
            }
        }
    }
}
