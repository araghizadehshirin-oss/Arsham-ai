package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.data.ADMIN_EMAIL
import com.example.data.ValidationUtils
import com.example.data.attemptAutoSignIn
import com.example.data.onGoogleSignInClicked
import com.example.ui.components.CosmicGlassCard
import com.example.ui.components.CosmicGradientButton
import com.example.ui.components.CosmicOrb
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.CosmicError
import com.example.ui.theme.NebulaViolet
import com.example.ui.theme.SpaceGlassBorder
import com.example.ui.theme.SpaceSurface
import com.example.ui.theme.SpaceVoid
import com.example.ui.theme.StarMist
import com.example.ui.theme.StarMuted
import com.example.ui.theme.StarWhite
import com.example.ui.theme.StarlightGold

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.height(16.dp))
            CosmicOrb(size = 168.dp)
            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "ARSHAM AI",
                style = MaterialTheme.typography.displayLarge.copy(
                    brush = Brush.horizontalGradient(listOf(CosmicCyan, StarWhite, NebulaViolet)),
                    letterSpacing = 3.sp
                ),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "سفر به کهکشان خلاقیت با هوش مصنوعی",
                style = MaterialTheme.typography.titleMedium,
                color = StarMist,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(50.dp),
                color = StarlightGold.copy(alpha = 0.14f),
                border = androidx.compose.foundation.BorderStroke(1.dp, StarlightGold.copy(alpha = 0.4f))
            ) {
                Text(
                    text = "بدون طرح پولی • تجربه یکپارچه فضایی",
                    style = MaterialTheme.typography.labelMedium,
                    color = StarlightGold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FeatureBadge(Icons.Default.AutoAwesome, "چت هوشمند")
                FeatureBadge(Icons.Default.Image, "ساخت تصویر")
                FeatureBadge(Icons.Default.Videocam, "سناریوی ویدیو")
                FeatureBadge(Icons.Default.MusicNote, "ترانه و آکورد")
            }

            Spacer(modifier = Modifier.height(28.dp))

            CosmicGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "ورود به ایستگاه فضایی آرشام",
                        style = MaterialTheme.typography.titleMedium,
                        color = StarWhite
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "با حساب گوگل وارد شوید. دسترسی مدیریت فقط برای ایمیل تأییدشده مدیر فعال است.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StarMuted,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    CosmicGradientButton(
                        onClick = {
                            errorMessage = null
                            isLoading = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = { isLoading = false }
                            )
                        },
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("google_sign_in_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = SpaceVoid,
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.RocketLaunch,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "ورود با حساب گوگل",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = CosmicError,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun FeatureBadge(icon: ImageVector, label: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SpaceSurface.copy(alpha = 0.8f),
        border = androidx.compose.foundation.BorderStroke(1.dp, SpaceGlassBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = CosmicCyan, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = StarWhite)
        }
    }
}

@Composable
fun MandatoryRegistrationScreen(
    userEmail: String,
    isBusy: Boolean,
    serverError: String?,
    onSubmit: (firstName: String, lastName: String, nationalId: String, phone: String, consent: Boolean) -> Unit,
    onSignOut: () -> Unit,
    onClearError: () -> Unit
) {
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var nationalId by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var privacyAccepted by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = CosmicCyan,
        unfocusedBorderColor = SpaceGlassBorder,
        focusedLabelColor = CosmicCyan,
        unfocusedLabelColor = StarMist,
        focusedTextColor = StarWhite,
        unfocusedTextColor = StarWhite,
        cursorColor = CosmicCyan,
        focusedContainerColor = SpaceSurface.copy(alpha = 0.55f),
        unfocusedContainerColor = SpaceSurface.copy(alpha = 0.35f)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .imePadding()
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 500.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CosmicOrb(size = 88.dp)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "تکمیل ثبت‌نام الزامی",
                style = MaterialTheme.typography.headlineSmall,
                color = StarWhite
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = userEmail,
                style = MaterialTheme.typography.bodySmall,
                color = CosmicCyan
            )
            Spacer(modifier = Modifier.height(16.dp))

            CosmicGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "برای دسترسی به Arsham AI، لطفاً مشخصات هویتی خود را دقیق وارد کنید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StarMist
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = firstName,
                        onValueChange = { firstName = it; localError = null; onClearError() },
                        label = { Text("نام") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = CosmicCyan) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = textFieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("reg_first_name")
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = lastName,
                        onValueChange = { lastName = it; localError = null; onClearError() },
                        label = { Text("نام خانوادگی") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = CosmicCyan) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = textFieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("reg_last_name")
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = nationalId,
                        onValueChange = { input ->
                            val cleaned = ValidationUtils.normalizeDigits(input).filter { it.isDigit() }.take(10)
                            nationalId = cleaned
                            localError = null
                            onClearError()
                        },
                        label = { Text("کد ملی (۱۰ رقم)") },
                        leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null, tint = NebulaViolet) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = textFieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("reg_national_id")
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { input ->
                            phone = ValidationUtils.normalizeDigits(input).filter { it.isDigit() || it == '+' }.take(15)
                            localError = null
                            onClearError()
                        },
                        label = { Text("شماره تلفن (مثال: 09123456789)") },
                        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = NebulaViolet) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = textFieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("reg_phone")
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = NebulaViolet.copy(alpha = 0.10f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, NebulaViolet.copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Checkbox(
                                checked = privacyAccepted,
                                onCheckedChange = { privacyAccepted = it; localError = null },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = CosmicCyan,
                                    checkmarkColor = SpaceVoid,
                                    uncheckedColor = StarMist
                                ),
                                modifier = Modifier.testTag("reg_privacy_checkbox")
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Column(modifier = Modifier.padding(top = 10.dp, end = 6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.Shield,
                                        contentDescription = null,
                                        tint = StarlightGold,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "اطلاعیه حریم خصوصی",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StarlightGold
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "تأیید می‌کنم که مشخصات ثبت‌نامی و تاریخچه گفتگوهایم برای پشتیبانی و نظارت توسط مدیر سامانه ($ADMIN_EMAIL) قابل مشاهده است.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StarMist
                                )
                            }
                        }
                    }

                    val displayError = localError ?: serverError
                    if (!displayError.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = displayError,
                            style = MaterialTheme.typography.bodySmall,
                            color = CosmicError
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    CosmicGradientButton(
                        onClick = {
                            val cleanFirst = firstName.trim()
                            val cleanLast = lastName.trim()
                            val cleanNational = ValidationUtils.cleanNationalId(nationalId)
                            val cleanPhone = ValidationUtils.cleanPhone(phone)
                            when {
                                cleanFirst.length < 2 -> localError = "لطفاً نام خود را کامل وارد کنید (حداقل ۲ حرف)."
                                cleanLast.length < 2 -> localError = "لطفاً نام خانوادگی خود را کامل وارد کنید."
                                !ValidationUtils.isValidIranianNationalId(cleanNational) ->
                                    localError = "کد ملی واردشده نامعتبر است (الگوریتم ۱۰ رقمی ایران)."
                                !ValidationUtils.isValidPhone(cleanPhone) ->
                                    localError = "شماره تلفن باید بین ۱۰ تا ۱۵ رقم معتبر باشد."
                                !privacyAccepted -> localError = "برای ورود باید اطلاعیه حریم خصوصی را تأیید کنید."
                                else -> onSubmit(cleanFirst, cleanLast, cleanNational, cleanPhone, true)
                            }
                        },
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth().testTag("reg_submit_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = SpaceVoid,
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            Text(
                                text = "ثبت اطلاعات و ورود به Arsham AI",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            TextButton(onClick = onSignOut, modifier = Modifier.testTag("reg_sign_out_button")) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = StarMist, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("خروج از این حساب گوگل", color = StarMist)
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
