package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.model.AdminSettings
import com.example.model.BangladeshLocations
import com.example.model.DefaultMenuCatalog
import com.example.model.MenuCategory
import com.example.model.MenuItem
import com.example.model.Order
import com.example.model.OrderStatus
import com.example.model.PaymentStatus
import com.example.model.UserProfile
import com.example.ui.components.BengaliDropdownField
import com.example.ui.components.formatBdt
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import com.example.viewmodel.OtpState
import com.example.viewmodel.UiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileAndAdminScreen(
    userEmail: String,
    userDisplayName: String,
    isAdminAccount: Boolean,
    adminUnlocked: Boolean,
    adminSettings: AdminSettings,
    userProfile: UserProfile?,
    otpState: OtpState,
    menuState: UiState<List<MenuItem>>,
    adminOrdersState: UiState<List<Order>>,
    isSubmitting: Boolean,
    onSaveProfile: (
        fullName: String,
        phone: String,
        district: String,
        upazila: String,
        area: String,
        addressDetails: String,
        phoneVerified: Boolean
    ) -> Unit,
    onRequestAutoOtp: (
        phone: String,
        fullName: String,
        district: String,
        upazila: String,
        area: String,
        addressDetails: String
    ) -> Unit,
    onUnlockAdmin: (String, String) -> Unit,
    onUpdateAdminCredentials: (String, String, String, String) -> Unit,
    onLockAdmin: () -> Unit,
    onSaveMenuItem: (MenuItem, Boolean) -> Unit,
    onDeleteMenuItem: (String) -> Unit,
    onUpdateOrderStatus: (String, OrderStatus, Long, PaymentStatus) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var fullName by remember { mutableStateOf(userDisplayName) }
    var phone by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("ঢাকা") }
    var upazila by remember { mutableStateOf("ধানমন্ডি") }
    var area by remember { mutableStateOf("") }
    var addressDetails by remember { mutableStateOf("") }
    var virtualAdminPhone by remember { mutableStateOf("") }
    var adminPasswordInput by remember { mutableStateOf("") }
    var showUnlockPassword by remember { mutableStateOf(false) }
    var adminTab by remember { mutableStateOf(0) } // 0 = Menu, 1 = Orders, 2 = Credentials
    var editingMenuItem by remember { mutableStateOf<MenuItem?>(null) }
    var showMenuEditorDialog by remember { mutableStateOf(false) }

    var currentAdminPassword by remember { mutableStateOf("") }
    var newAdminPhone by remember { mutableStateOf(adminSettings.adminPhone) }
    var newAdminPassword by remember { mutableStateOf("") }
    var confirmAdminPassword by remember { mutableStateOf("") }
    var showSettingsPasswords by remember { mutableStateOf(false) }

    LaunchedEffect(userProfile) {
        if (userProfile != null) {
            if (userProfile.fullName.isNotBlank()) fullName = userProfile.fullName
            if (userProfile.phoneNumber.isNotBlank()) phone = userProfile.phoneNumber
            if (userProfile.district.isNotBlank()) district = userProfile.district
            if (userProfile.upazila.isNotBlank()) upazila = userProfile.upazila
            if (userProfile.area.isNotBlank()) area = userProfile.area
            addressDetails = userProfile.addressDetails
        }
    }

    LaunchedEffect(adminSettings.adminPhone, adminSettings.passwordHash) {
        newAdminPhone = adminSettings.adminPhone
        currentAdminPassword = ""
        newAdminPassword = ""
        confirmAdminPassword = ""
    }

    val upazilaOptions = BangladeshLocations.districtUpazilas[district].orEmpty()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Customer Profile Header & Delivery Form
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = fullName.ifBlank { "বাঁশের বাড়ি গ্রাহক" },
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = userEmail.ifBlank { "Signed in with Google" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (userProfile?.phoneVerified == true) {
                            Surface(color = StatusSuccessBg, shape = MaterialTheme.shapes.small) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.VerifiedUser,
                                        contentDescription = null,
                                        tint = StatusSuccess,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "ভেরিফাইড",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StatusSuccess
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider()

                    Text(
                        text = "কাস্টমার প্রোফাইল ও ডেলিভারি ঠিকানা",
                        style = MaterialTheme.typography.titleMedium
                    )

                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("গ্রাহকের নাম") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text("মোবাইল নম্বর (01XXXXXXXXX)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                onRequestAutoOtp(
                                    phone,
                                    fullName,
                                    district,
                                    upazila,
                                    area.ifBlank { upazila },
                                    addressDetails
                                )
                            },
                            enabled = otpState !is OtpState.AutoValidating
                        ) {
                            Text(if (otpState is OtpState.AutoValidating) "যাচাই..." else "OTP যাচাই")
                        }
                    }

                    if (otpState is OtpState.Failed) {
                        Text(
                            text = otpState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else if (otpState is OtpState.AutoValidating) {
                        Text(
                            text = "স্বয়ংক্রিয় OTP (${otpState.generatedOtp}) যাচাই সম্পন্ন হচ্ছে...",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusSuccess
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BengaliDropdownField(
                            label = "জেলা",
                            selectedValue = district,
                            options = BangladeshLocations.districtUpazilas.keys.toList(),
                            onSelected = { newDist ->
                                district = newDist
                                upazila = BangladeshLocations.districtUpazilas[newDist]?.firstOrNull() ?: ""
                            },
                            modifier = Modifier.weight(1f)
                        )
                        BengaliDropdownField(
                            label = "উপজেলা",
                            selectedValue = upazila,
                            options = upazilaOptions,
                            onSelected = { upazila = it },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = area,
                        onValueChange = { area = it },
                        label = { Text("এলাকা") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = addressDetails,
                        onValueChange = { addressDetails = it },
                        label = { Text("বাড়ি / রোড / বিস্তারিত ঠিকানা") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            onSaveProfile(
                                fullName,
                                phone,
                                district,
                                upazila,
                                area.ifBlank { upazila },
                                addressDetails,
                                userProfile?.phoneVerified ?: false
                            )
                        },
                        enabled = !isSubmitting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_profile_button")
                    ) {
                        Text("তথ্য সংরক্ষণ করুন")
                    }
                }
            }
        }

        // Restaurant Owner Admin Panel Section (Virtual Bangladeshi Number)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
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
                                imageVector = Icons.Default.AdminPanelSettings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "রেস্টুরেন্ট মালিক এডমিন প্যানেল",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = "অ্যাডমিন মোবাইল নম্বর: ${adminSettings.adminPhone}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (adminUnlocked) {
                            OutlinedButton(onClick = onLockAdmin) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("লক")
                            }
                        }
                    }

                    if (!adminUnlocked) {
                        val defaultHint = if (!adminSettings.customPasswordSet) {
                            " এবং ডিফল্ট পাসওয়ার্ড (${BangladeshLocations.DEFAULT_ADMIN_PASSWORD})"
                        } else {
                            " ও অ্যাডমিন পাসওয়ার্ড"
                        }
                        Text(
                            text = if (isAdminAccount) {
                                "মেনু ও অর্ডার নিয়ন্ত্রণ করতে অ্যাডমিনের মোবাইল নম্বর (${adminSettings.adminPhone})$defaultHint দিন।"
                            } else {
                                "এই প্যানেলটি শুধুমাত্র অনুমোদিত মালিক অ্যাকাউন্ট (${BangladeshLocations.ADMIN_EMAIL}) ও অ্যাডমিন মোবাইল নম্বর (${adminSettings.adminPhone}) দিয়ে খোলা যায়।"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        OutlinedTextField(
                            value = virtualAdminPhone,
                            onValueChange = { virtualAdminPhone = it },
                            label = { Text("অ্যাডমিন মোবাইল নম্বর") },
                            placeholder = { Text(adminSettings.adminPhone) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_virtual_phone_input")
                        )

                        OutlinedTextField(
                            value = adminPasswordInput,
                            onValueChange = { adminPasswordInput = it },
                            label = { Text("অ্যাডমিন পাসওয়ার্ড") },
                            placeholder = {
                                Text(
                                    if (!adminSettings.customPasswordSet) {
                                        "ডিফল্ট: ${BangladeshLocations.DEFAULT_ADMIN_PASSWORD}"
                                    } else {
                                        "আপনার পাসওয়ার্ড লিখুন"
                                    }
                                )
                            },
                            visualTransformation = if (showUnlockPassword) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            trailingIcon = {
                                IconButton(onClick = { showUnlockPassword = !showUnlockPassword }) {
                                    Icon(
                                        imageVector = if (showUnlockPassword) {
                                            Icons.Default.VisibilityOff
                                        } else {
                                            Icons.Default.Visibility
                                        },
                                        contentDescription = "পাসওয়ার্ড দেখুন বা লুকান"
                                    )
                                }
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_password_input")
                        )

                        Button(
                            onClick = {
                                onUnlockAdmin(virtualAdminPhone, adminPasswordInput)
                                adminPasswordInput = ""
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("unlock_admin_button")
                        ) {
                            Text("এডমিন প্যানেল আনলক করুন")
                        }
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FilterChip(
                                selected = adminTab == 0,
                                onClick = { adminTab = 0 },
                                label = { Text("মেনু কন্ট্রোল") }
                            )
                            FilterChip(
                                selected = adminTab == 1,
                                onClick = { adminTab = 1 },
                                label = { Text("লাইভ অর্ডার") }
                            )
                            FilterChip(
                                selected = adminTab == 2,
                                onClick = { adminTab = 2 },
                                label = { Text("নম্বর ও পাসওয়ার্ড") }
                            )
                        }

                        if (adminTab == 0) {
                            Button(
                                onClick = {
                                    editingMenuItem = null
                                    showMenuEditorDialog = true
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_add_menu_item_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("নতুন খাবার / চা যোগ করুন")
                            }
                        } else if (adminTab == 2) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Key,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "অ্যাডমিন মোবাইল নম্বর ও পাসওয়ার্ড পরিবর্তন",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }

                                    Text(
                                        text = "বর্তমান অ্যাডমিন নম্বর: ${adminSettings.adminPhone}" +
                                            if (!adminSettings.customPasswordSet) {
                                                " • ডিফল্ট পাসওয়ার্ড: ${BangladeshLocations.DEFAULT_ADMIN_PASSWORD}"
                                            } else {
                                                " • কাস্টম পাসওয়ার্ড সেট করা আছে"
                                            },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    OutlinedTextField(
                                        value = currentAdminPassword,
                                        onValueChange = { currentAdminPassword = it },
                                        label = { Text("বর্তমান পাসওয়ার্ড *") },
                                        visualTransformation = if (showSettingsPasswords) {
                                            VisualTransformation.None
                                        } else {
                                            PasswordVisualTransformation()
                                        },
                                        trailingIcon = {
                                            IconButton(onClick = { showSettingsPasswords = !showSettingsPasswords }) {
                                                Icon(
                                                    imageVector = if (showSettingsPasswords) {
                                                        Icons.Default.VisibilityOff
                                                    } else {
                                                        Icons.Default.Visibility
                                                    },
                                                    contentDescription = "পাসওয়ার্ড দেখুন বা লুকান"
                                                )
                                            }
                                        },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("admin_current_password_input")
                                    )

                                    OutlinedTextField(
                                        value = newAdminPhone,
                                        onValueChange = { newAdminPhone = it },
                                        label = { Text("অ্যাডমিনের মোবাইল নম্বর (১১ সংখ্যা)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("admin_new_phone_input")
                                    )

                                    OutlinedTextField(
                                        value = newAdminPassword,
                                        onValueChange = { newAdminPassword = it },
                                        label = { Text("নতুন পাসওয়ার্ড (পরিবর্তন করতে চাইলে)") },
                                        visualTransformation = if (showSettingsPasswords) {
                                            VisualTransformation.None
                                        } else {
                                            PasswordVisualTransformation()
                                        },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("admin_new_password_input")
                                    )

                                    OutlinedTextField(
                                        value = confirmAdminPassword,
                                        onValueChange = { confirmAdminPassword = it },
                                        label = { Text("নতুন পাসওয়ার্ড নিশ্চিত করুন") },
                                        visualTransformation = if (showSettingsPasswords) {
                                            VisualTransformation.None
                                        } else {
                                            PasswordVisualTransformation()
                                        },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("admin_confirm_password_input")
                                    )

                                    Button(
                                        onClick = {
                                            onUpdateAdminCredentials(
                                                currentAdminPassword,
                                                newAdminPhone,
                                                newAdminPassword,
                                                confirmAdminPassword
                                            )
                                        },
                                        enabled = !isSubmitting,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("save_admin_credentials_button")
                                    ) {
                                        Text("অ্যাডমিন নম্বর / পাসওয়ার্ড সংরক্ষণ করুন")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (adminUnlocked && adminTab == 0 && menuState is UiState.Success) {
            items(menuState.data, key = { "admin_${it.id}" }) { item ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.RestaurantMenu,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(item.nameBn, style = MaterialTheme.typography.titleMedium)
                            }
                            Text(
                                text = "${formatBdt(item.priceBdt)} • ${item.categoryEnum().labelBn}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(
                                checked = item.available,
                                onCheckedChange = { checked ->
                                    onSaveMenuItem(item.copy(available = checked), false)
                                }
                            )
                            IconButton(onClick = {
                                editingMenuItem = item
                                showMenuEditorDialog = true
                            }) {
                                Icon(Icons.Default.Edit, contentDescription = "সম্পাদনা")
                            }
                            IconButton(onClick = { onDeleteMenuItem(item.id) }) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "মুছে ফেলুন",
                                    tint = StatusDanger
                                )
                            }
                        }
                    }
                }
            }
        }

        if (adminUnlocked && adminTab == 1 && adminOrdersState is UiState.Success) {
            items(adminOrdersState.data, key = { "admin_ord_${it.id}" }) { order ->
                AdminOrderControlCard(
                    order = order,
                    onUpdateOrderStatus = onUpdateOrderStatus
                )
            }
        }

        item {
            OutlinedButton(
                onClick = onSignOut,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusDanger),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("অ্যাকাউন্ট থেকে সাইন-আউট করুন")
            }
        }
    }

    if (showMenuEditorDialog) {
        MenuEditorDialog(
            initialItem = editingMenuItem,
            onDismiss = { showMenuEditorDialog = false },
            onSave = { item, isNew ->
                showMenuEditorDialog = false
                onSaveMenuItem(item, isNew)
            }
        )
    }
}

@Composable
private fun AdminOrderControlCard(
    order: Order,
    onUpdateOrderStatus: (String, OrderStatus, Long, PaymentStatus) -> Unit
) {
    val currentStatus = order.statusEnum()
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "অর্ডার #${order.id.takeLast(6).uppercase()} • ${order.customerName}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Surface(color = StatusWarningBg, shape = MaterialTheme.shapes.small) {
                    Text(
                        text = currentStatus.labelBn,
                        style = MaterialTheme.typography.labelSmall,
                        color = StatusWarning,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = "${order.customerPhone} • ${order.area}, ${order.upazila}, ${order.district}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "মোট: ${formatBdt(order.totalBdt)} (${order.paymentMethodEnum().labelBn})",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    OrderStatus.PREPARING to 18L,
                    OrderStatus.ON_THE_WAY to 10L,
                    OrderStatus.DELIVERED to 5L
                ).forEach { (nextStatus, eta) ->
                    OutlinedButton(
                        onClick = {
                            val payStatus = if (nextStatus == OrderStatus.DELIVERED) {
                                PaymentStatus.PAID
                            } else {
                                order.paymentStatusEnum()
                            }
                            onUpdateOrderStatus(order.id, nextStatus, eta, payStatus)
                        },
                        enabled = currentStatus != nextStatus,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(nextStatus.labelBn, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuEditorDialog(
    initialItem: MenuItem?,
    onDismiss: () -> Unit,
    onSave: (MenuItem, Boolean) -> Unit
) {
    val isNew = initialItem == null
    var nameBn by remember { mutableStateOf(initialItem?.nameBn ?: "") }
    var nameEn by remember { mutableStateOf(initialItem?.nameEn ?: "") }
    var category by remember { mutableStateOf(initialItem?.categoryEnum() ?: MenuCategory.CHA) }
    var priceText by remember { mutableStateOf(initialItem?.priceBdt?.toString() ?: "60") }
    var prepText by remember { mutableStateOf(initialItem?.prepMinutes?.toString() ?: "10") }
    var description by remember { mutableStateOf(initialItem?.description ?: "") }
    var imageKey by remember { mutableStateOf(initialItem?.imageKey ?: "img_malai_cha") }
    var popular by remember { mutableStateOf(initialItem?.popular ?: true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) "নতুন পণ্য যোগ করুন" else "পণ্য আপডেট করুন") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = nameBn,
                    onValueChange = { nameBn = it },
                    label = { Text("খাবারের বাংলা নাম *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nameEn,
                    onValueChange = { nameEn = it },
                    label = { Text("ইংরেজি নাম *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                BengaliDropdownField(
                    label = "ক্যাটাগরি",
                    selectedValue = category.labelBn,
                    options = MenuCategory.entries.map { it.labelBn },
                    onSelected = { label ->
                        category = MenuCategory.entries.first { it.labelBn == label }
                    }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text("দাম (৳) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = prepText,
                        onValueChange = { prepText = it },
                        label = { Text("সময় (মিনিট)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                BengaliDropdownField(
                    label = "খাবারের ছবি",
                    selectedValue = DefaultMenuCatalog.imageOptions.firstOrNull { it.first == imageKey }?.second ?: "মালাই চা",
                    options = DefaultMenuCatalog.imageOptions.map { it.second },
                    onSelected = { label ->
                        imageKey = DefaultMenuCatalog.imageOptions.first { it.second == label }.first
                    }
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("বিবরণ") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("জনপ্রিয় হিসেবে দেখান")
                    Switch(checked = popular, onCheckedChange = { popular = it })
                }
                if (errorMsg != null) {
                    Text(
                        text = errorMsg.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val price = priceText.toLongOrNull()
                    val prep = prepText.toLongOrNull() ?: 10L
                    if (nameBn.isBlank() || nameEn.isBlank() || price == null || price <= 0L) {
                        errorMsg = "সঠিক নাম ও মূল্য লিখুন।"
                    } else {
                        val updated = (initialItem ?: MenuItem()).copy(
                            nameBn = nameBn,
                            nameEn = nameEn,
                            category = category.name,
                            description = description.ifBlank { "বাঁশের বাড়ির সুস্বাদু পরিবেশনা।" },
                            priceBdt = price,
                            prepMinutes = prep.coerceIn(1L, 180L),
                            imageKey = imageKey,
                            available = initialItem?.available ?: true,
                            popular = popular
                        )
                        onSave(updated, isNew)
                    }
                },
                modifier = Modifier.testTag("admin_save_menu_button")
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("সংরক্ষণ")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("বাতিল")
            }
        }
    )
}
