package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.BangladeshLocations
import com.example.model.CartItem
import com.example.model.PaymentMethod
import com.example.model.UserProfile
import com.example.model.drawableResForImageKey
import com.example.ui.components.BengaliDropdownField
import com.example.ui.components.GoogleMapsGroundingCard
import com.example.ui.components.formatBdt
import com.example.ui.components.toBengaliNumber
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg
import com.example.viewmodel.MapsUiState
import kotlin.random.Random

@Composable
fun CartCheckoutScreen(
    cartItems: List<CartItem>,
    userProfile: UserProfile?,
    mapsState: MapsUiState,
    isSubmitting: Boolean,
    onIncrementCart: (String) -> Unit,
    onDecrementCart: (String) -> Unit,
    onClearCart: () -> Unit,
    onBrowseMenu: () -> Unit,
    onLookupMapsArea: (district: String, upazila: String, area: String) -> Unit,
    onPlaceOrder: (
        customerName: String,
        customerPhone: String,
        district: String,
        upazila: String,
        area: String,
        addressDetails: String,
        paymentMethod: PaymentMethod,
        paymentTxnId: String,
        orderNote: String
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("ঢাকা") }
    var upazila by remember { mutableStateOf("ধানমন্ডি") }
    var area by remember { mutableStateOf("") }
    var addressDetails by remember { mutableStateOf("") }
    var orderNote by remember { mutableStateOf("") }
    var selectedPayment by remember { mutableStateOf(PaymentMethod.COD) }
    var showPaymentGatewayDialog by remember { mutableStateOf(false) }

    LaunchedEffect(userProfile) {
        if (userProfile != null) {
            if (customerName.isBlank()) customerName = userProfile.fullName
            if (customerPhone.isBlank()) customerPhone = userProfile.phoneNumber
            if (userProfile.district.isNotBlank()) district = userProfile.district
            if (userProfile.upazila.isNotBlank()) upazila = userProfile.upazila
            if (area.isBlank()) area = userProfile.area
            if (addressDetails.isBlank()) addressDetails = userProfile.addressDetails
        }
    }

    val upazilaOptions = BangladeshLocations.districtUpazilas[district].orEmpty()
    val subtotal = cartItems.sumOf { it.priceBdt * it.quantity }
    val deliveryFee = if (subtotal >= 300L || subtotal == 0L) 0L else 30L
    val total = subtotal + deliveryFee

    if (cartItems.isEmpty()) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.ShoppingCart,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                modifier = Modifier.size(72.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "আপনার কার্টটি এখন খালি",
                style = MaterialTheme.typography.headlineSmall
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "মেনু থেকে গরম মালাই চা, দুধ চা বা মালাই রুটি যোগ করুন অথবা অর্ডার হিস্ট্রি থেকে রি-অর্ডার করুন।",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = onBrowseMenu,
                modifier = Modifier.testTag("empty_cart_browse_menu")
            ) {
                Text("মেনু দেখুন")
            }
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "কার্ট রিভিউ (${toBengaliNumber(cartItems.sumOf { it.quantity })}টি আইটেম)",
                    style = MaterialTheme.typography.headlineSmall
                )
                TextButton(onClick = onClearCart) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("খালি করুন")
                }
            }
        }

        items(cartItems, key = { it.itemId }) { item ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = drawableResForImageKey(item.imageKey)),
                        contentDescription = item.nameBn,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(58.dp)
                            .clip(MaterialTheme.shapes.small)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.nameBn, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${formatBdt(item.priceBdt)} × ${toBengaliNumber(item.quantity)} = ${formatBdt(item.priceBdt * item.quantity)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onDecrementCart(item.itemId) }) {
                            Icon(Icons.Default.Remove, contentDescription = "কমান")
                        }
                        Text(
                            text = toBengaliNumber(item.quantity),
                            style = MaterialTheme.typography.titleMedium
                        )
                        IconButton(onClick = { onIncrementCart(item.itemId) }) {
                            Icon(Icons.Default.Add, contentDescription = "বাড়ান")
                        }
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.LocalShipping,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "গ্রাহক ও ডেলিভারি তথ্য",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }

                    if (userProfile?.phoneVerified == true) {
                        Surface(color = StatusSuccessBg, shape = MaterialTheme.shapes.small) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = StatusSuccess,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "OTP ভেরিফাইড কাস্টমার প্রোফাইল",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = StatusSuccess
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = customerName,
                        onValueChange = { customerName = it },
                        label = { Text("গ্রাহকের নাম *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_name_input")
                    )

                    OutlinedTextField(
                        value = customerPhone,
                        onValueChange = { customerPhone = it },
                        label = { Text("যোগাযোগ নম্বর (01XXXXXXXXX) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_phone_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BengaliDropdownField(
                            label = "জেলা *",
                            selectedValue = district,
                            options = BangladeshLocations.districtUpazilas.keys.toList(),
                            onSelected = { newDist ->
                                district = newDist
                                upazila = BangladeshLocations.districtUpazilas[newDist]?.firstOrNull() ?: ""
                            },
                            modifier = Modifier.weight(1f),
                            testTag = "checkout_district_dropdown"
                        )
                        BengaliDropdownField(
                            label = "উপজেলা *",
                            selectedValue = upazila,
                            options = upazilaOptions,
                            onSelected = { upazila = it },
                            modifier = Modifier.weight(1f),
                            testTag = "checkout_upazila_dropdown"
                        )
                    }

                    OutlinedTextField(
                        value = area,
                        onValueChange = { area = it },
                        label = { Text("এলাকা (যেমন: জিগাতলা, রোড ৪) *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_area_input")
                    )

                    OutlinedTextField(
                        value = addressDetails,
                        onValueChange = { addressDetails = it },
                        label = { Text("বাসা / ফ্ল্যাট / ল্যান্ডমার্ক") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = orderNote,
                        onValueChange = { orderNote = it },
                        label = { Text("বিশেষ নির্দেশনা (যেমন: চিনি কম, গরম চা)") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    GoogleMapsGroundingCard(
                        mapsState = mapsState,
                        onLookupClick = {
                            onLookupMapsArea(district, upazila, area.ifBlank { upazila })
                        }
                    )
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Payments,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "পেমেন্ট মাধ্যম নির্বাচন করুন",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }

                    PaymentMethod.entries.forEach { method ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(
                                1.dp,
                                if (selectedPayment == method) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                            ),
                            color = if (selectedPayment == method) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedPayment = method }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selectedPayment == method,
                                    onClick = { selectedPayment = method }
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(method.labelBn, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        method.subtitleBn,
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

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryRow("খাবারের মূল্য", formatBdt(subtotal))
                    SummaryRow(
                        "ডেলিভারি চার্জ",
                        if (deliveryFee == 0L) "ফ্রি" else formatBdt(deliveryFee)
                    )
                    HorizontalDivider()
                    SummaryRow("সর্বমোট পরিশোধযোগ্য", formatBdt(total), bold = true)

                    Spacer(modifier = Modifier.height(6.dp))

                    Button(
                        onClick = {
                            if (selectedPayment.isOnlineGateway) {
                                showPaymentGatewayDialog = true
                            } else {
                                onPlaceOrder(
                                    customerName,
                                    customerPhone,
                                    district,
                                    upazila,
                                    area,
                                    addressDetails,
                                    selectedPayment,
                                    "",
                                    orderNote
                                )
                            }
                        },
                        enabled = !isSubmitting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("place_order_button")
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = if (selectedPayment.isOnlineGateway) {
                                    "পেমেন্ট গেটওয়ে দিয়ে অর্ডার করুন (${formatBdt(total)})"
                                } else {
                                    "অর্ডার কনফার্ম করুন (${formatBdt(total)})"
                                },
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPaymentGatewayDialog) {
        OnlinePaymentGatewayDialog(
            method = selectedPayment,
            amountBdt = total,
            defaultPhone = customerPhone,
            onDismiss = { showPaymentGatewayDialog = false },
            onConfirmPayment = { txnId ->
                showPaymentGatewayDialog = false
                onPlaceOrder(
                    customerName,
                    customerPhone,
                    district,
                    upazila,
                    area,
                    addressDetails,
                    selectedPayment,
                    txnId,
                    orderNote
                )
            }
        )
    }
}

@Composable
private fun SummaryRow(label: String, value: String, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            color = if (bold) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun OnlinePaymentGatewayDialog(
    method: PaymentMethod,
    amountBdt: Long,
    defaultPhone: String,
    onDismiss: () -> Unit,
    onConfirmPayment: (String) -> Unit
) {
    var accountInput by remember { mutableStateOf(defaultPhone) }
    var pinOrCvv by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.CreditCard,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("${method.labelBn} পেমেন্ট গেটওয়ে") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "বাঁশের বাড়ি সুরক্ষিত পেমেন্ট গেটওয়ে • পরিশোধের পরিমাণ: ${formatBdt(amountBdt)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedTextField(
                    value = accountInput,
                    onValueChange = { accountInput = it },
                    label = {
                        Text(
                            if (method == PaymentMethod.CARD) "কার্ড নম্বর (১৬ সংখ্যা)" else "${method.labelBn} অ্যাকাউন্ট নম্বর"
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pinOrCvv,
                    onValueChange = { pinOrCvv = it },
                    label = {
                        Text(if (method == PaymentMethod.CARD) "CVV / PIN" else "গেটওয়ে পিন / OTP (৪-৬ সংখ্যা)")
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (accountInput.trim().length < 6 || pinOrCvv.trim().length < 3) {
                        errorText = "সঠিক অ্যাকাউন্ট নম্বর ও পিন দিন।"
                    } else {
                        val txn = "TXN-${method.name}-${Random.nextInt(100000, 999999)}"
                        onConfirmPayment(txn)
                    }
                },
                modifier = Modifier.testTag("confirm_gateway_payment_button")
            ) {
                Text("পেমেন্ট সম্পন্ন করুন")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("বাতিল")
            }
        }
    )
}
