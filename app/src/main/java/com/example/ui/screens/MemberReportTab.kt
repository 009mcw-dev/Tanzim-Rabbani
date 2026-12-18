package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Title
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.model.ReportCategory
import com.example.core.model.UserProfile
import com.example.ui.components.categoryIcon
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.SnowWhite

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MemberReportTab(
    profile: UserProfile,
    isSubmitting: Boolean,
    onSubmitReport: (
        category: ReportCategory,
        title: String,
        description: String,
        contactPhone: String,
        onSuccess: () -> Unit
    ) -> Unit
) {
    var selectedCategory by remember { mutableStateOf(ReportCategory.ACCIDENT) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var contactPhone by remember { mutableStateOf(profile.phone) }
    var localError by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "জরুরি তথ্য রিপোর্ট ফর্ম",
                    style = MaterialTheme.typography.titleLarge,
                    color = NavyDeep,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "পাঁচবিবি এলাকার যেকোনো জরুরি ঘটনা বা সাহায্যের তথ্য জমা দিন। সকল রিপোর্ট সরাসরি অ্যাডমিন ড্যাশবোর্ডে পৌঁছাবে।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "জরুরি বিভাগ নির্বাচন করুন *",
                    style = MaterialTheme.typography.labelLarge
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReportCategory.entries.forEach { category ->
                        val isSelected = selectedCategory == category
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedCategory = category },
                            leadingIcon = {
                                Icon(
                                    imageVector = categoryIcon(category),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            label = { Text(category.bengaliLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmergencyRed,
                                selectedLabelColor = SnowWhite,
                                selectedLeadingIconColor = SnowWhite
                            ),
                            modifier = Modifier.testTag("report_category_${category.name}")
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 100) title = it },
                    label = { Text("ঘটনার সংক্ষিপ্ত শিরোনাম *") },
                    placeholder = { Text("যেমন: পাঁচবিবি স্টেশন রোডে সড়ক দুর্ঘটনা") },
                    leadingIcon = { Icon(Icons.Filled.Title, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("report_title_input")
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 1000) description = it },
                    label = { Text("বিস্তারিত তথ্য *") },
                    placeholder = { Text("ঘটনার ধরন, প্রয়োজনীয় সহায়তা ও এলাকার বিবরণ লিখুন...") },
                    leadingIcon = { Icon(Icons.Filled.Description, contentDescription = null) },
                    minLines = 4,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("report_description_input")
                )

                OutlinedTextField(
                    value = contactPhone,
                    onValueChange = { if (it.length <= 20) contactPhone = it },
                    label = { Text("যোগাযোগের মোবাইল নম্বর (ঐচ্ছিক)") },
                    leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("report_phone_input")
                )

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PrivacyTip,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "গোপনীয়তা: রিপোর্টের সাথে শুধু আপনার প্রোফাইল এলাকা (${profile.wardOrArea}) যুক্ত হবে, কোনো লাইভ লোকেশন নয়।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                if (localError != null) {
                    Text(
                        text = localError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Button(
                    onClick = {
                        localError = null
                        if (title.trim().length < 3) {
                            localError = "কমপক্ষে ৩ অক্ষরের শিরোনাম লিখুন।"
                            return@Button
                        }
                        if (description.trim().length < 5) {
                            localError = "কমপক্ষে ৫ অক্ষরের বিস্তারিত বিবরণ লিখুন।"
                            return@Button
                        }
                        onSubmitReport(selectedCategory, title, description, contactPhone) {
                            title = ""
                            description = ""
                        }
                    },
                    enabled = !isSubmitting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NavyDeep,
                        contentColor = SnowWhite
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("submit_report_button")
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            color = SnowWhite,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("জরুরি রিপোর্ট জমা দিন")
                    }
                }
            }
        }
    }
}
