package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.core.model.PanchbibiConstants
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.SnowWhite

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MemberOnboardingScreen(
    defaultName: String,
    userEmail: String,
    isSubmitting: Boolean,
    errorMessage: String?,
    onSubmitRegistration: (fullName: String, phone: String, wardOrArea: String, bloodGroup: String) -> Unit,
    onSignOut: () -> Unit
) {
    var fullName by remember { mutableStateOf(defaultName) }
    var phone by remember { mutableStateOf("") }
    var selectedArea by remember { mutableStateOf(PanchbibiConstants.AREAS.first()) }
    var selectedBloodGroup by remember { mutableStateOf(PanchbibiConstants.BLOOD_GROUPS.first()) }
    var localError by remember { mutableStateOf<String?>(null) }

    val isBootstrappedAdmin = userEmail == PanchbibiConstants.BOOTSTRAPPED_ADMIN_EMAIL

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
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = NavyDeep)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Badge,
                            contentDescription = "সদস্য প্রোফাইল",
                            tint = SnowWhite
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "সদস্য প্রোফাইল সম্পন্ন করুন",
                            style = MaterialTheme.typography.headlineSmall,
                            color = SnowWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (isBootstrappedAdmin) {
                            "অ্যাডমিন অ্যাকাউন্ট হিসেবে আপনার প্রোফাইল সংরক্ষণ করে ড্যাশবোর্ডে প্রবেশ করুন।"
                        } else {
                            "আপনার আবেদন জমা দেওয়ার পর অ্যাডমিন অনুমোদন করলে জরুরি SOS ও রিপোর্টিং সুবিধা চালু হবে।"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = SnowWhite.copy(alpha = 0.85f)
                    )
                }
            }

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
                        text = "ইমেইল: $userEmail",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )

                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("পূর্ণ নাম *") },
                        leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_name_input")
                    )

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("মোবাইল নম্বর *") },
                        placeholder = { Text("017XXXXXXXX") },
                        leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_phone_input")
                    )

                    Text(
                        text = "পাঁচবিবি এলাকা / ইউনিয়ন *",
                        style = MaterialTheme.typography.labelLarge
                    )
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

                    Text(
                        text = "রক্তের গ্রুপ *",
                        style = MaterialTheme.typography.labelLarge
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PanchbibiConstants.BLOOD_GROUPS.forEach { blood ->
                            FilterChip(
                                selected = selectedBloodGroup == blood,
                                onClick = { selectedBloodGroup = blood },
                                label = { Text(blood) }
                            )
                        }
                    }

                    val displayError = localError ?: errorMessage
                    if (displayError != null) {
                        Text(
                            text = displayError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Button(
                        onClick = {
                            localError = null
                            if (fullName.trim().length < 2) {
                                localError = "কমপক্ষে ২ অক্ষরের পূর্ণ নাম লিখুন।"
                                return@Button
                            }
                            if (phone.trim().length < 6) {
                                localError = "সঠিক মোবাইল নম্বর দিন।"
                                return@Button
                            }
                            onSubmitRegistration(fullName, phone, selectedArea, selectedBloodGroup)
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
                            .testTag("onboarding_submit_button")
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                color = SnowWhite,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            Text("আবেদন জমা দিন")
                        }
                    }

                    TextButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .testTag("onboarding_signout_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("অন্য অ্যাকাউন্ট ব্যবহার করুন (লগআউট)")
                    }
                }
            }
        }
    }
}
