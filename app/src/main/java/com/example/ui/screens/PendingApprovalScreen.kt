package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.model.ApprovalStatus
import com.example.core.model.UserProfile
import com.example.ui.components.FirebaseConfigurationStatusCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.approvalStatusColors
import com.example.ui.theme.CriticalRed
import com.example.ui.theme.CriticalRedContainer
import com.example.ui.theme.PendingAmber
import com.example.ui.theme.PendingAmberContainer

@Composable
fun PendingApprovalScreen(
    profile: UserProfile,
    onSignOut: () -> Unit
) {
    val status = profile.parsedApprovalStatus
    val isRejected = status == ApprovalStatus.REJECTED
    val (bgColor, fgColor) = approvalStatusColors(status)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = if (isRejected) CriticalRedContainer else PendingAmberContainer,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isRejected) Icons.Filled.Block else Icons.Filled.HourglassTop,
                                contentDescription = status.bengaliLabel,
                                tint = if (isRejected) CriticalRed else PendingAmber,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }

                    StatusBadge(
                        label = status.bengaliLabel,
                        containerColor = bgColor,
                        contentColor = fgColor
                    )

                    Text(
                        text = if (isRejected) {
                            "আপনার সদস্যপদ আবেদনটি প্রত্যাখ্যান করা হয়েছে"
                        } else {
                            "আপনার সদস্যপদ অ্যাডমিন অনুমোদনের অপেক্ষায় রয়েছে"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = if (isRejected) {
                            "বিস্তারিত জানতে পাঁচবিবি SOS অ্যাডমিন টিমের সাথে যোগাযোগ করুন।"
                        } else {
                            "নিরাপত্তার স্বার্থে কেবল অ্যাডমিন অনুমোদিত সদস্যরাই SOS সতর্কতা পাঠাতে ও জরুরি তথ্য রিপোর্ট করতে পারেন। অনুমোদন হওয়ার সাথে সাথে স্বয়ংক্রিয়ভাবে ড্যাশবোর্ড খুলে যাবে।"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ProfileInfoRow("নাম", profile.fullName)
                        ProfileInfoRow("ইমেইল", profile.email)
                        ProfileInfoRow("মোবাইল", profile.phone)
                        ProfileInfoRow("এলাকা", profile.wardOrArea)
                        ProfileInfoRow("রক্তের গ্রুপ", profile.bloodGroup)
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("pending_signout_button")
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
}

@Composable
private fun ProfileInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
}
