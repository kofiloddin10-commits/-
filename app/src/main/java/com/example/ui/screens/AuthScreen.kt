package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.GoogleSignInButton
import com.example.data.attemptAutoSignIn
import com.example.model.BangladeshLocations
import com.example.ui.components.BengaliDropdownField
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg
import com.example.viewmodel.OtpState

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var authError by remember { mutableStateOf<String?>(null) }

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
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_banner),
                    contentDescription = "বাঁশের বাড়ি চা-ঘরের দৃশ্য",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.15f),
                                    Color.Black.copy(alpha = 0.72f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(24.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondary,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalCafe,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "অনলাইন অর্ডার ও হোম ডেলিভারি",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "বাঁশের বাড়ি",
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White
                    )
                    Text(
                        text = "মালাই চা, খাঁটি দুধ চা ও মালাই রুটির আসল স্বাদ এখন আপনার দরজায়",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "স্বাগতম! অর্ডার শুরু করতে সাইন-ইন করুন",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "আপনার অ্যাকাউন্ট সুরক্ষিত রাখতে Google সাইন-ইন ও বাংলাদেশি মোবাইল নম্বর OTP ভ্যালিডেশন ব্যবহার করা হয়।",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        FeatureHighlightRow(
                            icon = Icons.Default.PhoneAndroid,
                            title = "মোবাইল নম্বর ও স্বয়ংক্রিয় OTP ভ্যালিডেশন",
                            subtitle = "০১ দিয়ে শুরু ১১ সংখ্যার মোবাইল নম্বরে তাৎক্ষণিক নিরাপত্তা"
                        )
                        FeatureHighlightRow(
                            icon = Icons.Default.Security,
                            title = "রিয়েল-টাইম অর্ডার ট্র্যাকিং ও রি-অর্ডার",
                            subtitle = "আগের অর্ডারগুলো দেখুন এবং এক ট্যাপে পুনরায় অর্ডার করুন"
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        GoogleSignInButton(
                            onAuthSuccess = {
                                authError = null
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                authError = msg
                            }
                        )

                        AnimatedVisibility(visible = !authError.isNullOrBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = authError.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeatureHighlightRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun MobileOtpOnboardingScreen(
    displayName: String,
    otpState: OtpState,
    onRequestAutoOtp: (
        phone: String,
        fullName: String,
        district: String,
        upazila: String,
        area: String,
        addressDetails: String
    ) -> Unit,
    onManualVerify: (String) -> Unit,
    onSkipForNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    var fullName by remember(displayName) { mutableStateOf(displayName) }
    var phone by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("ঢাকা") }
    val upazilas = BangladeshLocations.districtUpazilas[district].orEmpty()
    var upazila by remember(district) { mutableStateOf(upazilas.firstOrNull() ?: "ধানমন্ডি") }
    var area by remember { mutableStateOf("") }
    var otpInput by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Sms,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "মোবাইল নম্বর ও স্বয়ংক্রিয় OTP যাচাই",
                        style = MaterialTheme.typography.headlineSmall
                    )
                }

                Text(
                    text = "দ্রুত ডেলিভারি ও অর্ডার নিরাপত্তার জন্য আপনার বাংলাদেশি মোবাইল নম্বর যাচাই করুন। OTP স্বয়ংক্রিয়ভাবে ভ্যালিডেট হবে।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("আপনার নাম") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("otp_name_input")
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("মোবাইল নম্বর (যেমন: 017XXXXXXXX)") },
                    prefix = { Text("+88 ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("otp_phone_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BengaliDropdownField(
                        label = "জেলা",
                        selectedValue = district,
                        options = BangladeshLocations.districtUpazilas.keys.toList(),
                        onSelected = { selected ->
                            district = selected
                            upazila = BangladeshLocations.districtUpazilas[selected]?.firstOrNull() ?: ""
                        },
                        modifier = Modifier.weight(1f),
                        testTag = "otp_district_dropdown"
                    )
                    BengaliDropdownField(
                        label = "উপজেলা",
                        selectedValue = upazila,
                        options = upazilas,
                        onSelected = { upazila = it },
                        modifier = Modifier.weight(1f),
                        testTag = "otp_upazila_dropdown"
                    )
                }

                OutlinedTextField(
                    value = area,
                    onValueChange = { area = it },
                    label = { Text("এলাকা / মহল্লা") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("otp_area_input")
                )

                when (otpState) {
                    is OtpState.AutoValidating -> {
                        Surface(
                            color = StatusSuccessBg,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = StatusSuccess
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "SMS OTP (${otpState.generatedOtp}) স্বয়ংক্রিয়ভাবে ভ্যালিডেশন হচ্ছে...",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = StatusSuccess
                                    )
                                }
                                OutlinedTextField(
                                    value = otpInput.ifBlank { otpState.generatedOtp },
                                    onValueChange = { otpInput = it },
                                    label = { Text("৬ সংখ্যার OTP কোড") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = { onManualVerify(otpInput.ifBlank { otpState.generatedOtp }) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("OTP নিশ্চিত করুন")
                                }
                            }
                        }
                    }
                    is OtpState.Verified -> {
                        Surface(
                            color = StatusSuccessBg,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = StatusSuccess
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${otpState.phone} সফলভাবে ভেরিফাই হয়েছে!",
                                    color = StatusSuccess,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    is OtpState.Failed -> {
                        Text(
                            text = otpState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    OtpState.Idle -> Unit
                }

                Button(
                    onClick = {
                        onRequestAutoOtp(
                            phone,
                            fullName,
                            district,
                            upazila,
                            area.ifBlank { upazila },
                            ""
                        )
                    },
                    enabled = otpState !is OtpState.AutoValidating,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("send_auto_otp_button")
                ) {
                    Text(
                        text = if (otpState is OtpState.AutoValidating) "যাচাই চলছে..." else "OTP পাঠান ও স্বয়ংক্রিয় যাচাই করুন",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                TextButton(
                    onClick = onSkipForNow,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .testTag("skip_otp_button")
                ) {
                    Text(
                        text = "আপাতত মেনু দেখুন (অর্ডারের সময় যাচাই করা যাবে)",
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
