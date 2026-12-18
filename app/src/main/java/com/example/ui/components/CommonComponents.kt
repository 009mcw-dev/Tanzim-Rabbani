package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.model.AlertStatus
import com.example.core.model.ApprovalStatus
import com.example.core.model.ReportCategory
import com.example.core.model.ReportStatus
import com.example.core.notifications.FcmArchitectureConfig
import com.example.ui.theme.ApprovedGreen
import com.example.ui.theme.ApprovedGreenContainer
import com.example.ui.theme.CriticalRed
import com.example.ui.theme.CriticalRedContainer
import com.example.ui.theme.PendingAmber
import com.example.ui.theme.PendingAmberContainer

@Composable
fun StatusBadge(
    label: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun approvalStatusColors(status: ApprovalStatus): Pair<Color, Color> = when (status) {
    ApprovalStatus.APPROVED -> ApprovedGreenContainer to ApprovedGreen
    ApprovalStatus.PENDING -> PendingAmberContainer to PendingAmber
    ApprovalStatus.REJECTED -> CriticalRedContainer to CriticalRed
}

@Composable
fun reportStatusColors(status: ReportStatus): Pair<Color, Color> = when (status) {
    ReportStatus.RESOLVED -> ApprovedGreenContainer to ApprovedGreen
    ReportStatus.IN_REVIEW -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
    ReportStatus.PENDING -> PendingAmberContainer to PendingAmber
}

@Composable
fun alertStatusColors(status: AlertStatus): Pair<Color, Color> = when (status) {
    AlertStatus.ACTIVE -> CriticalRedContainer to CriticalRed
    AlertStatus.RESOLVED -> ApprovedGreenContainer to ApprovedGreen
}

fun categoryIcon(category: ReportCategory): ImageVector = when (category) {
    ReportCategory.ACCIDENT -> Icons.Filled.WarningAmber
    ReportCategory.BLOOD_NEED -> Icons.Filled.WaterDrop
    ReportCategory.FIRE -> Icons.Filled.LocalFireDepartment
    ReportCategory.ILLNESS -> Icons.Filled.LocalHospital
    ReportCategory.MISSING_PERSON -> Icons.Filled.PersonSearch
    ReportCategory.OTHER -> Icons.Filled.ReportProblem
}

@Composable
fun LoadingStateCard(
    message: String = "তথ্য লোড হচ্ছে...",
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(12.dp)
                        .size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun ErrorStateCard(
    message: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = "ত্রুটি",
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
        }
    }
}

@Composable
fun FirebaseConfigurationStatusCard(
    modifier: Modifier = Modifier
) {
    val statuses = FcmArchitectureConfig.getFirebaseModuleStatuses()
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Security,
                    contentDescription = "Firebase অবস্থা",
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Firebase কনফিগারেশন অবস্থা",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "এই অ্যাপে কোনো ভুয়া ব্যাকএন্ড ব্যবহার করা হয়নি। নিচে প্রতিটি Firebase সেবার বর্তমান অবস্থা দেখানো হলো:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            statuses.forEachIndexed { index, item ->
                if (index > 0) Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (item.isConfigured) Icons.Filled.CheckCircle else Icons.Filled.Info,
                                    contentDescription = item.statusLabel,
                                    tint = if (item.isConfigured) ApprovedGreen else PendingAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            StatusBadge(
                                label = item.statusLabel,
                                containerColor = if (item.isConfigured) ApprovedGreenContainer else PendingAmberContainer,
                                contentColor = if (item.isConfigured) ApprovedGreen else PendingAmber
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = item.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FirebaseSetupGuideDialog(
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.NotificationsActive,
                contentDescription = "Firebase সেটআপ নির্দেশিকা",
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Firebase সেটআপ নির্দেশিকা",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_firebase_guide_button")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "বন্ধ করুন")
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "১. Cloud Firestore ও Google সাইন-ইন ইতিমধ্যেই সংযুক্ত করা হয়েছে।",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "২. Email/Password লগইন, নিবন্ধন ও পাসওয়ার্ড রিসেট কোড অ্যাপে যুক্ত করা হয়েছে। প্রোডাকশনে ব্যবহারের আগে Firebase Console → Authentication → Sign-in method → Email/Password চালু আছে কিনা নিশ্চিত করুন।",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "৩. ব্যাকগ্রাউন্ড পুশ নোটিফিকেশন (FCM) চালু করতে: Firebase Console-এ Cloud Messaging সক্রিয় করুন, app/build.gradle.kts-এ firebase-messaging যুক্ত করুন এবং sos_alerts ডকুমেন্ট তৈরির সময় Cloud Function ট্রিগার কনফিগার করুন।",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "৪. নিরাপত্তা ও গোপনীয়তা: এই অ্যাপে কোনো লাইভ লোকেশন ট্র্যাকিং বা জিপিএস শেয়ারিং নেই।",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("confirm_firebase_guide_button")
            ) {
                Text("বুঝেছি")
            }
        }
    )
}
