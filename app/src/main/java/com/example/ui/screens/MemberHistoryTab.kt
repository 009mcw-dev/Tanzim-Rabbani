package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.model.AlertAcknowledgment
import com.example.core.model.AlertStatus
import com.example.core.model.EmergencyReport
import com.example.core.model.SosAlert
import com.example.core.model.UiState
import com.example.core.util.formatTimestampBengali
import com.example.core.util.toBengaliDigits
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.alertStatusColors
import com.example.ui.components.categoryIcon
import com.example.ui.components.reportStatusColors
import com.example.ui.theme.EmergencyRedContainer
import com.example.ui.theme.EmergencyRedDark

@Composable
fun MemberHistoryTab(
    sentAlertsState: UiState<List<SosAlert>>,
    incomingAlertsState: UiState<List<SosAlert>>,
    myReportsState: UiState<List<EmergencyReport>>,
    selectedAlertForReceipts: SosAlert?,
    alertReceiptsState: UiState<List<AlertAcknowledgment>>,
    isSubmitting: Boolean,
    onOpenReceipts: (SosAlert?) -> Unit,
    onResolveAlert: (String) -> Unit
) {
    var sectionIndex by remember { mutableIntStateOf(0) } // 0 = SOS ইতিহাস, 1 = রিপোর্ট স্ট্যাটাস

    if (selectedAlertForReceipts != null) {
        AlertDialog(
            onDismissRequest = { onOpenReceipts(null) },
            title = { Text("নিশ্চিতকরণ তালিকা") },
            text = {
                when (alertReceiptsState) {
                    is UiState.Loading -> LoadingStateCard("নিশ্চিতকরণ তালিকা লোড হচ্ছে...")
                    is UiState.Error -> ErrorStateCard(alertReceiptsState.message)
                    is UiState.Success -> {
                        if (alertReceiptsState.data.isEmpty()) {
                            Text("এখনো কেউ সতর্কতাটি দেখে নিশ্চিত করেননি।")
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                alertReceiptsState.data.forEach { ack ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.background,
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp)
                                        ) {
                                            Text(
                                                text = ack.memberName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "${ack.memberArea} • ${formatTimestampBengali(ack.acknowledgedAt)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { onOpenReceipts(null) },
                    modifier = Modifier.testTag("close_receipts_dialog_button")
                ) {
                    Text("বন্ধ করুন")
                }
            }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = sectionIndex == 0,
                onClick = { sectionIndex = 0 },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                modifier = Modifier.testTag("history_sos_tab_button")
            ) {
                Text("SOS ইতিহাস")
            }
            SegmentedButton(
                selected = sectionIndex == 1,
                onClick = { sectionIndex = 1 },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                modifier = Modifier.testTag("history_reports_tab_button")
            ) {
                Text("রিপোর্টের অবস্থা")
            }
        }

        if (sectionIndex == 0) {
            Text(
                text = "আমার পাঠানো SOS সতর্কতা",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            when (sentAlertsState) {
                is UiState.Loading -> LoadingStateCard("প্রেরিত সতর্কতা লোড হচ্ছে...")
                is UiState.Error -> ErrorStateCard(sentAlertsState.message)
                is UiState.Success -> {
                    if (sentAlertsState.data.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Filled.History,
                            title = "এখনো কোনো SOS সতর্কতা পাঠানো হয়নি",
                            subtitle = "আপনি কোনো SOS সংকেত পাঠালে তার নিশ্চিতকরণ ও অবস্থা এখানে দেখা যাবে।"
                        )
                    } else {
                        sentAlertsState.data.forEach { alert ->
                            SentAlertHistoryCard(
                                alert = alert,
                                isSubmitting = isSubmitting,
                                onViewReceipts = { onOpenReceipts(alert) },
                                onResolve = { onResolveAlert(alert.id) }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "আমাকে পাঠানো সকল SOS সতর্কতা",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            when (incomingAlertsState) {
                is UiState.Loading -> LoadingStateCard("প্রাপ্ত সতর্কতা লোড হচ্ছে...")
                is UiState.Error -> ErrorStateCard(incomingAlertsState.message)
                is UiState.Success -> {
                    if (incomingAlertsState.data.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Filled.History,
                            title = "প্রাপ্ত সতর্কতার ইতিহাস খালি",
                            subtitle = "অন্য সদস্যদের পাঠানো জরুরি সংকেতের ইতিহাস এখানে সংরক্ষিত থাকবে।"
                        )
                    } else {
                        incomingAlertsState.data.forEach { alert ->
                            val (bg, fg) = alertStatusColors(alert.parsedStatus)
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${alert.senderName} (${alert.senderArea})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        StatusBadge(alert.parsedStatus.bengaliLabel, bg, fg)
                                    }
                                    Text(alert.message, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        text = formatTimestampBengali(alert.createdAt),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            when (myReportsState) {
                is UiState.Loading -> LoadingStateCard("রিপোর্টের অবস্থা লোড হচ্ছে...")
                is UiState.Error -> ErrorStateCard(myReportsState.message)
                is UiState.Success -> {
                    if (myReportsState.data.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Filled.Assignment,
                            title = "কোনো জরুরি রিপোর্ট জমা দেওয়া হয়নি",
                            subtitle = "‘তথ্য জানান’ ট্যাব থেকে জরুরি রিপোর্ট জমা দিলে তার অবস্থা এখানে দেখা যাবে।"
                        )
                    } else {
                        myReportsState.data.forEach { report ->
                            MemberReportStatusCard(report = report)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SentAlertHistoryCard(
    alert: SosAlert,
    isSubmitting: Boolean,
    onViewReceipts: () -> Unit,
    onResolve: () -> Unit
) {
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
                    text = formatTimestampBengali(alert.createdAt),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                StatusBadge(alert.parsedStatus.bengaliLabel, bg, fg)
            }
            Text(
                text = alert.message,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "প্রাপক: ${alert.recipientCount.toBengaliDigits()} জন • নিশ্চিত করেছেন: ${alert.acknowledgedCount.toBengaliDigits()} জন",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onViewReceipts,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("view_receipts_button_${alert.id}")
                ) {
                    Icon(Icons.Filled.Visibility, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("কে দেখেছেন")
                }
                if (alert.parsedStatus == AlertStatus.ACTIVE) {
                    OutlinedButton(
                        onClick = onResolve,
                        enabled = !isSubmitting,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("resolve_my_alert_button_${alert.id}")
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("সমাধান হয়েছে")
                    }
                }
            }
        }
    }
}

@Composable
private fun MemberReportStatusCard(report: EmergencyReport) {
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
            if (!report.adminNote.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "অ্যাডমিন মন্তব্য: ${report.adminNote}",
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
        }
    }
}
