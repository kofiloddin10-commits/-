package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.Order
import com.example.model.OrderStatus
import com.example.model.UserProfile
import com.example.model.drawableResForImageKey
import com.example.ui.components.GoogleMapsGroundingCard
import com.example.ui.components.formatBdt
import com.example.ui.components.toBengaliNumber
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerBg
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoBg
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import com.example.viewmodel.MapsUiState
import com.example.viewmodel.UiState
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

private enum class OrderFilterMode(val labelBn: String) {
    ALL("সকল অর্ডার হিস্ট্রি"),
    ACTIVE("লাইভ ট্র্যাকিং")
}

@Composable
fun OrderHistoryAndTrackingScreen(
    ordersState: UiState<List<Order>>,
    userProfile: UserProfile?,
    mapsState: MapsUiState,
    onReorder: (Order) -> Unit,
    onCancelOrder: (String) -> Unit,
    onBrowseMenu: () -> Unit,
    onLookupMapsQuery: (district: String, upazila: String, area: String, query: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    var filterMode by remember { mutableStateOf(OrderFilterMode.ALL) }
    var mapsCustomQuery by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "অর্ডার হিস্ট্রি ও লাইভ ট্র্যাকিং",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "আপনার পূর্বের সকল অর্ডার দেখুন এবং 'রি-অর্ডার' বাটনে ট্যাপ করে এক ক্লিকে পুনরায় অর্ডার করুন।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OrderFilterMode.entries.forEach { mode ->
                        FilterChip(
                            selected = filterMode == mode,
                            onClick = { filterMode = mode },
                            label = { Text(mode.labelBn) },
                            modifier = Modifier.testTag("order_filter_${mode.name}")
                        )
                    }
                }
            }
        }

        when (ordersState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.1f),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = ordersState.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
            is UiState.Success -> {
                val allOrders = ordersState.data
                val displayedOrders = if (filterMode == OrderFilterMode.ACTIVE) {
                    allOrders.filter {
                        val s = it.statusEnum()
                        s == OrderStatus.PLACED || s == OrderStatus.PREPARING || s == OrderStatus.ON_THE_WAY
                    }
                } else {
                    allOrders
                }

                if (displayedOrders.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                    modifier = Modifier.size(56.dp)
                                )
                                Text(
                                    text = if (filterMode == OrderFilterMode.ACTIVE) {
                                        "বর্তমানে কোনো চলমান অর্ডার নেই"
                                    } else {
                                        "এখনো কোনো অর্ডার হিস্ট্রি নেই"
                                    },
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = "বাঁশের বাড়ির গরম মালাই চা ও মালাই রুটি অর্ডার করলেই এখানে আপনার অর্ডার হিস্ট্রি ও রি-অর্ডার অপশন দেখা যাবে।",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = onBrowseMenu,
                                    modifier = Modifier.testTag("empty_history_browse_menu")
                                ) {
                                    Text("মেনু থেকে অর্ডার করুন")
                                }
                            }
                        }
                    }
                } else {
                    items(displayedOrders, key = { it.id }) { order ->
                        OrderHistoryCard(
                            order = order,
                            onReorder = { onReorder(order) },
                            onCancelOrder = { onCancelOrder(order.id) }
                        )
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
                    Text(
                        text = "কাছাকাছি ডেলিভারি ও এলাকার তথ্য (Google Maps)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    OutlinedTextField(
                        value = mapsCustomQuery,
                        onValueChange = { mapsCustomQuery = it },
                        label = { Text("প্রশ্ন লিখুন (যেমন: ধানমন্ডি থেকে ডেলিভারি রুট বা ল্যান্ডমার্ক)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    GoogleMapsGroundingCard(
                        mapsState = mapsState,
                        onLookupClick = {
                            onLookupMapsQuery(
                                userProfile?.district ?: "ঢাকা",
                                userProfile?.upazila ?: "ধানমন্ডি",
                                userProfile?.area?.ifBlank { "ধানমন্ডি" } ?: "ধানমন্ডি",
                                mapsCustomQuery.ifBlank { null }
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun OrderHistoryCard(
    order: Order,
    onReorder: () -> Unit,
    onCancelOrder: () -> Unit
) {
    val status = order.statusEnum()
    val paymentMethod = order.paymentMethodEnum()
    val paymentStatus = order.paymentStatusEnum()
    val isLiveOrder = status == OrderStatus.PLACED ||
        status == OrderStatus.PREPARING ||
        status == OrderStatus.ON_THE_WAY

    val (badgeBg, badgeFg) = when (status) {
        OrderStatus.PLACED -> StatusInfoBg to StatusInfo
        OrderStatus.PREPARING -> StatusWarningBg to StatusWarning
        OrderStatus.ON_THE_WAY -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
        OrderStatus.DELIVERED -> StatusSuccessBg to StatusSuccess
        OrderStatus.CANCELLED -> StatusDangerBg to StatusDanger
    }

    val formattedDate = remember(order.createdAt) {
        val date = (order.createdAt ?: Timestamp.now()).toDate()
        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(date)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("order_history_card_${order.id}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (isLiveOrder) 1.5.dp else 1.dp,
            color = if (isLiveOrder) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLiveOrder) 3.dp else 1.dp)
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "অর্ডার #${order.id.takeLast(6).uppercase()}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = formattedDate,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(color = badgeBg, shape = MaterialTheme.shapes.small) {
                    Text(
                        text = status.labelBn,
                        style = MaterialTheme.typography.labelLarge,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (isLiveOrder) {
                LiveOrderProgressStepper(currentStatus = status, estimatedMinutes = order.estimatedMinutes)
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                order.items.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Image(
                                painter = painterResource(id = drawableResForImageKey(item.imageKey)),
                                contentDescription = item.nameBn,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(MaterialTheme.shapes.small)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "${toBengaliNumber(item.quantity)}× ${item.nameBn}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Text(
                            text = formatBdt(item.priceBdt * item.quantity),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "ডেলিভারি ঠিকানা: ${order.area}, ${order.upazila}, ${order.district}" +
                        if (order.addressDetails.isNotBlank()) " (${order.addressDetails})" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "পেমেন্ট: ${paymentMethod.labelBn} • ${paymentStatus.labelBn}" +
                        if (order.paymentTxnId.isNotBlank()) " (${order.paymentTxnId})" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "সর্বমোট বিল",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatBdt(order.totalBdt),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (status == OrderStatus.PLACED) {
                        OutlinedButton(
                            onClick = onCancelOrder,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusDanger),
                            modifier = Modifier.testTag("cancel_order_${order.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Cancel,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("বাতিল")
                        }
                    }

                    Button(
                        onClick = onReorder,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        modifier = Modifier.testTag("reorder_button_${order.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Replay,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("রি-অর্ডার")
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveOrderProgressStepper(
    currentStatus: OrderStatus,
    estimatedMinutes: Long
) {
    val steps = listOf(
        OrderStatus.PLACED to Icons.Default.Check,
        OrderStatus.PREPARING to Icons.Default.LocalCafe,
        OrderStatus.ON_THE_WAY to Icons.Default.DeliveryDining,
        OrderStatus.DELIVERED to Icons.Default.Check
    )

    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "আনুমানিক সময়: ${toBengaliNumber(estimatedMinutes)} মিনিট",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = "লাইভ ট্র্যাকিং",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                steps.forEach { (stepStatus, icon) ->
                    val reached = currentStatus.stepIndex >= stepStatus.stepIndex
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(
                                    if (reached) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = stepStatus.labelBn,
                                tint = if (reached) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stepStatus.labelBn,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (reached) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
