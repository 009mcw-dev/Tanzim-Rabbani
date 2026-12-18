package com.example.ui.screens

import android.util.Patterns
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.core.model.PanchbibiConstants
import com.example.data.repository.onGoogleSignInClicked
import com.example.data.repository.sendPasswordReset
import com.example.data.repository.signInWithEmailPassword
import com.example.ui.components.FirebaseSetupGuideDialog
import com.example.ui.theme.ApprovedGreen
import com.example.ui.theme.ApprovedGreenContainer
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SnowWhite
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onRegisterWithEmail: (
        fullName: String,
        phone: String,
        wardOrArea: String,
        bloodGroup: String,
        email: String,
        password: String,
        onResult: (Result<Unit>) -> Unit
    ) -> Unit = { _, _, _, _, _, _, _ -> }
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var selectedTabIndex by remember { mutableIntStateOf(0) } // 0 = লগইন, 1 = নিবন্ধন
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var selectedArea by remember { mutableStateOf(PanchbibiConstants.AREAS.first()) }
    var selectedBloodGroup by remember { mutableStateOf(PanchbibiConstants.BLOOD_GROUPS.first()) }
    var passwordVisible by remember { mutableStateOf(false) }

    var formValidationError by remember { mutableStateOf<String?>(null) }
    var authSuccessNotice by remember { mutableStateOf<String?>(null) }
    var googleError by remember { mutableStateOf<String?>(null) }
    var isGoogleLoading by remember { mutableStateOf(false) }
    var isEmailLoading by remember { mutableStateOf(false) }
    var showFirebaseGuide by remember { mutableStateOf(false) }
    var showForgotPasswordDialog by remember { mutableStateOf(false) }

    if (showFirebaseGuide) {
        FirebaseSetupGuideDialog(onDismiss = { showFirebaseGuide = false })
    }

    if (showForgotPasswordDialog) {
        PasswordResetDialog(
            initialEmail = email,
            onDismiss = { showForgotPasswordDialog = false },
            onResetSent = { sentEmail ->
                showForgotPasswordDialog = false
                formValidationError = null
                authSuccessNotice =
                    "পাসওয়ার্ড রিসেট লিংক '$sentEmail' ঠিকানায় পাঠানো হয়েছে। আপনার ইনবক্স ও স্প্যাম ফোল্ডার পরীক্ষা করুন।"
            }
        )
    }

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
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Header Card
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = NavyDeep),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(144.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_panchbibi_banner_1797578536580),
                            contentDescription = "পাঁচবিবি SOS সতর্কতা ব্যানার",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            NavyDeep.copy(alpha = 0.30f),
                                            NavyDeep.copy(alpha = 0.90f)
                                        )
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = EmergencyRed,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Shield,
                                        contentDescription = "পাঁচবিবি SOS লোগো",
                                        tint = SnowWhite,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "পাঁচবিবি SOS সতর্কতা",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = SnowWhite,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "পাঁচবিবি জরুরি সেবা ও নাগরিক নিরাপত্তা নেটওয়ার্ক",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SnowWhite.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }

            // Primary Working Firebase Auth Card (Google Sign-In via Credential Manager)
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Security,
                            contentDescription = "নিরাপদ প্রবেশ",
                            tint = NavyPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "তাৎক্ষণিক Firebase প্রবেশ",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "Cloud Firestore ও সদস্য ড্যাশবোর্ড সরাসরি ব্যবহার করতে আপনার Google অ্যাকাউন্ট দিয়ে সাইন-ইন করুন।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (googleError != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = googleError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            googleError = null
                            isGoogleLoading = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isGoogleLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isGoogleLoading = false
                                    googleError = msg
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    isGoogleLoading = false
                                }
                            )
                        },
                        enabled = !isGoogleLoading && !isEmailLoading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NavyDeep,
                            contentColor = SnowWhite
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("google_sign_in_button")
                    ) {
                        if (isGoogleLoading) {
                            CircularProgressIndicator(
                                color = SnowWhite,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("যাচাই করা হচ্ছে...")
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Login,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Google অ্যাকাউন্ট দিয়ে প্রবেশ করুন")
                        }
                    }
                }
            }

            // Email & Password Login / Registration Interface (Requirement 3 + Requirement 15 Transparency)
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SegmentedButton(
                            selected = selectedTabIndex == 0,
                            onClick = {
                                selectedTabIndex = 0
                                formValidationError = null
                                authSuccessNotice = null
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            modifier = Modifier.testTag("login_tab_button")
                        ) {
                            Text("ইমেইল লগইন")
                        }
                        SegmentedButton(
                            selected = selectedTabIndex == 1,
                            onClick = {
                                selectedTabIndex = 1
                                formValidationError = null
                                authSuccessNotice = null
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            modifier = Modifier.testTag("register_tab_button")
                        ) {
                            Text("সদস্য নিবন্ধন")
                        }
                    }

                    AnimatedVisibility(visible = selectedTabIndex == 1) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = fullName,
                                onValueChange = { fullName = it },
                                label = { Text("পূর্ণ নাম") },
                                placeholder = { Text("যেমন: মো. রফিকুল ইসলাম") },
                                leadingIcon = {
                                    Icon(Icons.Filled.Person, contentDescription = null)
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("register_name_input")
                            )
                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = it },
                                label = { Text("মোবাইল নম্বর") },
                                placeholder = { Text("017XXXXXXXX") },
                                leadingIcon = {
                                    Icon(Icons.Filled.Phone, contentDescription = null)
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("register_phone_input")
                            )
                            Text(
                                text = "পাঁচবিবি এলাকা / ইউনিয়ন নির্বাচন করুন:",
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
                                text = "রক্তের গ্রুপ:",
                                style = MaterialTheme.typography.labelLarge
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PanchbibiConstants.BLOOD_GROUPS.forEach { group ->
                                    FilterChip(
                                        selected = selectedBloodGroup == group,
                                        onClick = { selectedBloodGroup = group },
                                        label = { Text(group) }
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("ইমেইল ঠিকানা") },
                        placeholder = { Text("name@example.com") },
                        leadingIcon = {
                            Icon(Icons.Filled.Email, contentDescription = null)
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("email_input")
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("পাসওয়ার্ড") },
                        leadingIcon = {
                            Icon(Icons.Filled.Lock, contentDescription = null)
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = { passwordVisible = !passwordVisible },
                                modifier = Modifier.testTag("toggle_password_visibility")
                            ) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (passwordVisible) "পাসওয়ার্ড লুকান" else "পাসওয়ার্ড দেখুন"
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("password_input")
                    )

                    AnimatedVisibility(visible = selectedTabIndex == 1) {
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = { confirmPassword = it },
                            label = { Text("পাসওয়ার্ড নিশ্চিত করুন") },
                            leadingIcon = {
                                Icon(Icons.Filled.Lock, contentDescription = null)
                            },
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("confirm_password_input")
                        )
                    }

                    AnimatedVisibility(visible = selectedTabIndex == 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = { showForgotPasswordDialog = true },
                                enabled = !isEmailLoading && !isGoogleLoading,
                                modifier = Modifier.testTag("forgot_password_button")
                            ) {
                                Text("পাসওয়ার্ড ভুলে গেছেন?")
                            }
                        }
                    }

                    if (formValidationError != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = formValidationError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    if (authSuccessNotice != null) {
                        Surface(
                            color = ApprovedGreenContainer,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ApprovedGreen.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "সফল",
                                    tint = ApprovedGreen,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = authSuccessNotice!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            formValidationError = null
                            authSuccessNotice = null
                            val cleanEmail = email.trim()
                            if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
                                formValidationError = "সঠিক ইমেইল ঠিকানা লিখুন।"
                                return@OutlinedButton
                            }
                            if (password.length < 6) {
                                formValidationError = "পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে।"
                                return@OutlinedButton
                            }
                            if (selectedTabIndex == 0) {
                                isEmailLoading = true
                                scope.launch {
                                    val result = signInWithEmailPassword(
                                        email = cleanEmail,
                                        password = password
                                    )
                                    isEmailLoading = false
                                    result.fold(
                                        onSuccess = { onAuthSuccess() },
                                        onFailure = { error ->
                                            formValidationError = error.message
                                                ?: "লগইন করতে সমস্যা হয়েছে।"
                                        }
                                    )
                                }
                            } else {
                                if (fullName.trim().length !in 2..60) {
                                    formValidationError = "আপনার পূর্ণ নাম ২ থেকে ৬০ অক্ষরের মধ্যে লিখুন।"
                                    return@OutlinedButton
                                }
                                if (phone.trim().length !in 6..20) {
                                    formValidationError = "সঠিক মোবাইল নম্বর দিন (৬–২০ অক্ষর)।"
                                    return@OutlinedButton
                                }
                                if (password != confirmPassword) {
                                    formValidationError = "দুটি পাসওয়ার্ড মিলছে না।"
                                    return@OutlinedButton
                                }
                                isEmailLoading = true
                                onRegisterWithEmail(
                                    fullName.trim(),
                                    phone.trim(),
                                    selectedArea,
                                    selectedBloodGroup,
                                    cleanEmail,
                                    password
                                ) { result ->
                                    isEmailLoading = false
                                    result.fold(
                                        onSuccess = { onAuthSuccess() },
                                        onFailure = { error ->
                                            formValidationError = error.message
                                                ?: "নিবন্ধন করতে সমস্যা হয়েছে।"
                                        }
                                    )
                                }
                            }
                        },
                        enabled = !isEmailLoading && !isGoogleLoading,
                        border = BorderStroke(1.5.dp, NavyPrimary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("email_auth_submit_button")
                    ) {
                        if (isEmailLoading) {
                            CircularProgressIndicator(
                                color = NavyPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(if (selectedTabIndex == 0) "লগইন হচ্ছে..." else "নিবন্ধন সম্পন্ন হচ্ছে...")
                        } else {
                            Icon(
                                imageVector = if (selectedTabIndex == 0) Icons.AutoMirrored.Filled.Login else Icons.Filled.PersonAdd,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (selectedTabIndex == 0) "ইমেইল দিয়ে লগইন করুন" else "নতুন সদস্য নিবন্ধন করুন")
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ব্যাকএন্ড: Firebase Auth ও Firestore",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(
                            onClick = { showFirebaseGuide = true },
                            modifier = Modifier.testTag("open_firebase_guide_button")
                        ) {
                            Text("কনফিগারেশন নির্দেশিকা")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PasswordResetDialog(
    initialEmail: String,
    onDismiss: () -> Unit,
    onResetSent: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var resetEmail by remember(initialEmail) { mutableStateOf(initialEmail) }
    var isSending by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isSending) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Filled.LockReset,
                contentDescription = "পাসওয়ার্ড রিসেট",
                tint = NavyPrimary
            )
        },
        title = {
            Text(
                text = "পাসওয়ার্ড রিসেট করুন",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "আপনার নিবন্ধিত ইমেইল ঠিকানাটি লিখুন। Firebase Authentication থেকে পাসওয়ার্ড রিসেট করার লিংক পাঠানো হবে।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = resetEmail,
                    onValueChange = {
                        resetEmail = it
                        errorMessage = null
                    },
                    label = { Text("ইমেইল ঠিকানা") },
                    placeholder = { Text("name@example.com") },
                    leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    enabled = !isSending,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reset_password_email_input")
                )
                if (errorMessage != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = resetEmail.trim()
                    if (!Patterns.EMAIL_ADDRESS.matcher(clean).matches()) {
                        errorMessage = "সঠিক ইমেইল ঠিকানা লিখুন।"
                        return@Button
                    }
                    isSending = true
                    errorMessage = null
                    scope.launch {
                        val result = sendPasswordReset(clean)
                        isSending = false
                        result.fold(
                            onSuccess = { onResetSent(clean) },
                            onFailure = { err ->
                                errorMessage = err.message ?: "পাসওয়ার্ড রিসেট ইমেইল পাঠানো যায়নি।"
                            }
                        )
                    }
                },
                enabled = !isSending,
                colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                modifier = Modifier.testTag("send_password_reset_button")
            ) {
                if (isSending) {
                    CircularProgressIndicator(
                        color = SnowWhite,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(if (isSending) "পাঠানো হচ্ছে..." else "রিসেট লিংক পাঠান")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSending,
                modifier = Modifier.testTag("cancel_password_reset_button")
            ) {
                Text("বাতিল")
            }
        }
    )
}
