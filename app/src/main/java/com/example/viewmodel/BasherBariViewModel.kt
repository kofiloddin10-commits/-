package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BasherBariRepository
import com.example.data.MapsGroundingResponse
import com.example.data.MapsGroundingService
import com.example.model.AdminSettings
import com.example.model.BangladeshLocations
import com.example.model.CartItem
import com.example.model.MenuItem
import com.example.model.Order
import com.example.model.OrderItem
import com.example.model.OrderStatus
import com.example.model.PaymentMethod
import com.example.model.PaymentStatus
import com.example.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

private const val TAG = "BasherBariVM"
private const val STOP_TIMEOUT_MILLIS = 5000L

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface MapsUiState {
    data object Idle : MapsUiState
    data object Loading : MapsUiState
    data class Success(val result: MapsGroundingResponse) : MapsUiState
    data class Error(val message: String) : MapsUiState
}

sealed interface OtpState {
    data object Idle : OtpState
    data class AutoValidating(val phone: String, val generatedOtp: String) : OtpState
    data class Verified(val phone: String) : OtpState
    data class Failed(val message: String) : OtpState
}

enum class AppTab(val route: String) {
    MENU("menu"),
    CART("cart"),
    ORDERS("orders"),
    PROFILE("profile")
}

class BasherBariViewModel(
    private val repository: BasherBariRepository,
    private val mapsService: MapsGroundingService,
    private val currentUserId: String,
    private val currentUserEmail: String,
    private val currentUserDisplayName: String
) : ViewModel() {

    val isAdminAccount: Boolean =
        currentUserEmail.equals(BangladeshLocations.ADMIN_EMAIL, ignoreCase = true)

    private fun Throwable.unwrapFirestoreException(): FirebaseFirestoreException? =
        generateSequence(this) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
            .catch { error ->
                val fsError = error.unwrapFirestoreException()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w(TAG, "Error observing profile", root)
                emit(UiState.Error(root.message ?: "প্রোফাইল লোড করতে সমস্যা হয়েছে।"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val menuState: StateFlow<UiState<List<MenuItem>>> =
        repository.observeMenuItems()
            .map<List<MenuItem>, UiState<List<MenuItem>>> { UiState.Success(it) }
            .catch { error ->
                val fsError = error.unwrapFirestoreException()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w(TAG, "Error observing menu", root)
                emit(UiState.Error(root.message ?: "মেনু লোড করতে সমস্যা হয়েছে।"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val userOrdersState: StateFlow<UiState<List<Order>>> =
        repository.observeUserOrders(currentUserId)
            .map<List<Order>, UiState<List<Order>>> { UiState.Success(it) }
            .catch { error ->
                val fsError = error.unwrapFirestoreException()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w(TAG, "Error observing orders", root)
                emit(UiState.Error(root.message ?: "অর্ডার হিস্ট্রি লোড করতে সমস্যা হয়েছে।"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val adminOrdersState: StateFlow<UiState<List<Order>>> =
        if (isAdminAccount) {
            repository.observeAllOrdersForAdmin()
                .map<List<Order>, UiState<List<Order>>> { UiState.Success(it) }
                .catch { error ->
                    val fsError = error.unwrapFirestoreException()
                    if (fsError == null && error is CancellationException) throw error
                    val root = fsError ?: error
                    Log.w(TAG, "Error observing admin orders", root)
                    emit(UiState.Error(root.message ?: "এডমিন অর্ডার লোড ব্যর্থ।"))
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                    initialValue = UiState.Loading
                )
        } else {
            flowOf<UiState<List<Order>>>(UiState.Success(emptyList())).stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Success(emptyList())
            )
        }

    val adminSettingsState: StateFlow<UiState<AdminSettings>> =
        if (isAdminAccount) {
            repository.observeAdminSettings()
                .map<AdminSettings, UiState<AdminSettings>> { UiState.Success(it) }
                .catch { error ->
                    val fsError = error.unwrapFirestoreException()
                    if (fsError == null && error is CancellationException) throw error
                    val root = fsError ?: error
                    Log.w(TAG, "Error observing admin settings", root)
                    emit(UiState.Success(AdminSettings()))
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                    initialValue = UiState.Success(AdminSettings())
                )
        } else {
            flowOf<UiState<AdminSettings>>(UiState.Success(AdminSettings())).stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Success(AdminSettings())
            )
        }

    private val _cartItems = MutableStateFlow<List<CartItem>>(emptyList())
    val cartItems: StateFlow<List<CartItem>> = _cartItems.asStateFlow()

    private val _selectedTab = MutableStateFlow(AppTab.MENU)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _otpState = MutableStateFlow<OtpState>(OtpState.Idle)
    val otpState: StateFlow<OtpState> = _otpState.asStateFlow()

    private val _adminUnlocked = MutableStateFlow(false)
    val adminUnlocked: StateFlow<Boolean> = _adminUnlocked.asStateFlow()

    private val _mapsState = MutableStateFlow<MapsUiState>(MapsUiState.Idle)
    val mapsState: StateFlow<MapsUiState> = _mapsState.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    init {
        if (isAdminAccount) {
            viewModelScope.launch {
                repository.seedDefaultMenuIfAdmin()
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun addToCart(item: MenuItem) {
        if (!item.available) {
            emitSnackbar("এই খাবারটি বর্তমানে স্টকে নেই।")
            return
        }
        val current = _cartItems.value.toMutableList()
        val index = current.indexOfFirst { it.itemId == item.id }
        if (index >= 0) {
            val existing = current[index]
            current[index] = existing.copy(quantity = existing.quantity + 1)
        } else {
            current.add(
                CartItem(
                    itemId = item.id,
                    nameBn = item.nameBn,
                    priceBdt = item.priceBdt,
                    quantity = 1,
                    imageKey = item.imageKey
                )
            )
        }
        _cartItems.value = current
        emitSnackbar("${item.nameBn} কার্টে যোগ করা হয়েছে।")
    }

    fun incrementCartItem(itemId: String) {
        _cartItems.value = _cartItems.value.map {
            if (it.itemId == itemId) it.copy(quantity = (it.quantity + 1).coerceAtMost(30)) else it
        }
    }

    fun decrementCartItem(itemId: String) {
        _cartItems.value = _cartItems.value.mapNotNull {
            if (it.itemId == itemId) {
                if (it.quantity <= 1) null else it.copy(quantity = it.quantity - 1)
            } else {
                it
            }
        }
    }

    fun clearCart() {
        _cartItems.value = emptyList()
    }

    fun reorderFromHistory(order: Order) {
        if (order.items.isEmpty()) {
            emitSnackbar("এই অর্ডারে কোনো খাবার পাওয়া যায়নি।")
            return
        }
        val currentMap = _cartItems.value.associateBy { it.itemId }.toMutableMap()
        order.items.forEach { orderItem ->
            val existing = currentMap[orderItem.itemId]
            val qty = orderItem.quantity.toInt().coerceIn(1, 20)
            if (existing != null) {
                currentMap[orderItem.itemId] = existing.copy(quantity = (existing.quantity + qty).coerceAtMost(30))
            } else {
                currentMap[orderItem.itemId] = CartItem(
                    itemId = orderItem.itemId,
                    nameBn = orderItem.nameBn,
                    priceBdt = orderItem.priceBdt,
                    quantity = qty,
                    imageKey = orderItem.imageKey
                )
            }
        }
        _cartItems.value = currentMap.values.toList()
        _selectedTab.value = AppTab.CART
        emitSnackbar("আগের অর্ডারের খাবারগুলো রি-অর্ডারের জন্য কার্টে যোগ করা হয়েছে!")
    }

    fun startAutoOtpVerification(
        rawPhone: String,
        fullName: String,
        district: String,
        upazila: String,
        area: String,
        addressDetails: String
    ) {
        val normalized = BangladeshLocations.normalizeBangladeshiMobile(rawPhone)
        if (!BangladeshLocations.isValidBangladeshiMobile(normalized)) {
            _otpState.value = OtpState.Failed("সঠিক ১১ সংখ্যার বাংলাদেশি মোবাইল নম্বর দিন (যেমন: 017XXXXXXXX)।")
            return
        }
        val code = (100000 + Random.nextInt(900000)).toString()
        _otpState.value = OtpState.AutoValidating(phone = normalized, generatedOtp = code)
        viewModelScope.launch {
            // Simulate automatic SMS Retriever OTP auto-detection & validation
            delay(1300L)
            val profile = UserProfile(
                userId = currentUserId,
                fullName = fullName.ifBlank { currentUserDisplayName.ifBlank { "বাঁশের বাড়ি অতিথি" } },
                phoneNumber = normalized,
                phoneVerified = true,
                district = district.ifBlank { "ঢাকা" },
                upazila = upazila.ifBlank { "ধানমন্ডি" },
                area = area.ifBlank { "মূল সড়ক" },
                addressDetails = addressDetails,
                email = currentUserEmail
            )
            repository.saveUserProfile(profile)
                .onSuccess {
                    _otpState.value = OtpState.Verified(normalized)
                    emitSnackbar("মোবাইল নম্বর ($normalized) স্বয়ংক্রিয় OTP দিয়ে ভেরিফাই সম্পন্ন হয়েছে!")
                }
                .onFailure { error ->
                    _otpState.value = OtpState.Failed(error.localizedMessage ?: "প্রোফাইল সংরক্ষণ ব্যর্থ হয়েছে।")
                }
        }
    }

    fun verifyOtpManually(enteredCode: String, currentProfile: UserProfile?) {
        val state = _otpState.value
        if (state is OtpState.AutoValidating && enteredCode.trim() == state.generatedOtp) {
            viewModelScope.launch {
                val profile = (currentProfile ?: UserProfile(userId = currentUserId)).copy(
                    userId = currentUserId,
                    fullName = currentProfile?.fullName?.ifBlank { currentUserDisplayName.ifBlank { "বাঁশের বাড়ি অতিথি" } }
                        ?: currentUserDisplayName.ifBlank { "বাঁশের বাড়ি অতিথি" },
                    phoneNumber = state.phone,
                    phoneVerified = true,
                    district = currentProfile?.district?.ifBlank { "ঢাকা" } ?: "ঢাকা",
                    upazila = currentProfile?.upazila?.ifBlank { "ধানমন্ডি" } ?: "ধানমন্ডি",
                    area = currentProfile?.area?.ifBlank { "মূল সড়ক" } ?: "মূল সড়ক",
                    email = currentUserEmail
                )
                repository.saveUserProfile(profile)
                    .onSuccess {
                        _otpState.value = OtpState.Verified(state.phone)
                        emitSnackbar("OTP ভেরিফাই সফল হয়েছে!")
                    }
                    .onFailure { e ->
                        _otpState.value = OtpState.Failed(e.localizedMessage ?: "ভেরিফিকেশন ব্যর্থ।")
                    }
            }
        } else {
            _otpState.value = OtpState.Failed("ভুল OTP কোড। অনুগ্রহ করে আবার চেষ্টা করুন।")
        }
    }

    fun resetOtpState() {
        _otpState.value = OtpState.Idle
    }

    fun saveDeliveryProfile(
        fullName: String,
        phoneNumber: String,
        district: String,
        upazila: String,
        area: String,
        addressDetails: String,
        phoneVerified: Boolean
    ) {
        val normalizedPhone = BangladeshLocations.normalizeBangladeshiMobile(phoneNumber)
        if (fullName.isBlank() || !BangladeshLocations.isValidBangladeshiMobile(normalizedPhone) || area.isBlank()) {
            emitSnackbar("নাম, সঠিক মোবাইল নম্বর এবং এলাকা পূরণ করুন।")
            return
        }
        viewModelScope.launch {
            _isSubmitting.value = true
            val profile = UserProfile(
                userId = currentUserId,
                fullName = fullName,
                phoneNumber = normalizedPhone,
                phoneVerified = phoneVerified,
                district = district,
                upazila = upazila,
                area = area,
                addressDetails = addressDetails,
                email = currentUserEmail
            )
            repository.saveUserProfile(profile)
                .onSuccess {
                    emitSnackbar("ডেলিভারি তথ্য সফলভাবে সংরক্ষণ করা হয়েছে।")
                }
                .onFailure { e ->
                    emitSnackbar(e.localizedMessage ?: "ডেলিভারি তথ্য সংরক্ষণ ব্যর্থ হয়েছে।")
                }
            _isSubmitting.value = false
        }
    }

    fun placeOrder(
        customerName: String,
        customerPhone: String,
        district: String,
        upazila: String,
        area: String,
        addressDetails: String,
        paymentMethod: PaymentMethod,
        paymentTxnId: String,
        orderNote: String
    ) {
        val items = _cartItems.value
        if (items.isEmpty()) {
            emitSnackbar("আপনার কার্ট খালি!")
            return
        }
        val normalizedPhone = BangladeshLocations.normalizeBangladeshiMobile(customerPhone)
        if (customerName.isBlank() || !BangladeshLocations.isValidBangladeshiMobile(normalizedPhone) || area.isBlank()) {
            emitSnackbar("অনুগ্রহ করে নাম, সঠিক মোবাইল নম্বর এবং এলাকার নাম দিন।")
            return
        }

        val subtotal = items.sumOf { it.priceBdt * it.quantity }
        val deliveryFee = if (subtotal >= 300L) 0L else 30L
        val total = subtotal + deliveryFee
        val paymentStatus = if (paymentMethod.isOnlineGateway) PaymentStatus.PAID else PaymentStatus.PENDING
        val finalTxn = if (paymentMethod.isOnlineGateway) {
            paymentTxnId.ifBlank { "TXN-BB-${Random.nextInt(100000, 999999)}" }
        } else {
            "COD-${Random.nextInt(10000, 99999)}"
        }

        val order = Order(
            userId = currentUserId,
            customerName = customerName,
            customerPhone = normalizedPhone,
            district = district,
            upazila = upazila,
            area = area,
            addressDetails = addressDetails,
            items = items.map {
                OrderItem(
                    itemId = it.itemId,
                    nameBn = it.nameBn,
                    priceBdt = it.priceBdt,
                    quantity = it.quantity.toLong(),
                    imageKey = it.imageKey
                )
            },
            subtotalBdt = subtotal,
            deliveryFeeBdt = deliveryFee,
            totalBdt = total,
            paymentMethod = paymentMethod.name,
            paymentStatus = paymentStatus.name,
            paymentTxnId = finalTxn,
            status = OrderStatus.PLACED.name,
            orderNote = orderNote,
            estimatedMinutes = 25L
        )

        viewModelScope.launch {
            _isSubmitting.value = true
            val existingProfile = (userProfileState.value as? UiState.Success)?.data
            // Save updated customer delivery details to profile
            repository.saveUserProfile(
                UserProfile(
                    userId = currentUserId,
                    fullName = customerName,
                    phoneNumber = normalizedPhone,
                    phoneVerified = existingProfile?.phoneVerified ?: false,
                    district = district,
                    upazila = upazila,
                    area = area,
                    addressDetails = addressDetails,
                    email = currentUserEmail
                )
            )
            repository.placeOrder(order)
                .onSuccess {
                    _cartItems.value = emptyList()
                    _selectedTab.value = AppTab.ORDERS
                    emitSnackbar("অর্ডার সফলভাবে সম্পন্ন হয়েছে! লাইভ ট্র্যাকিং চালু হয়েছে।")
                }
                .onFailure { e ->
                    emitSnackbar(e.localizedMessage ?: "অর্ডার সম্পন্ন করা যায়নি।")
                }
            _isSubmitting.value = false
        }
    }

    fun cancelOrder(orderId: String) {
        viewModelScope.launch {
            repository.cancelOrderByCustomer(orderId)
                .onSuccess { emitSnackbar("অর্ডারটি বাতিল করা হয়েছে।") }
                .onFailure { e -> emitSnackbar(e.localizedMessage ?: "অর্ডার বাতিল করা যায়নি।") }
        }
    }

    fun unlockAdminWithCredentials(enteredNumber: String, enteredPassword: String) {
        if (!isAdminAccount) {
            emitSnackbar("এই Google অ্যাকাউন্টটি ($currentUserEmail) অনুমোদিত মালিক অ্যাকাউন্ট (${BangladeshLocations.ADMIN_EMAIL}) নয়।")
            return
        }
        val activeSettings = (adminSettingsState.value as? UiState.Success)?.data ?: AdminSettings()
        val normalized = BangladeshLocations.normalizeBangladeshiMobile(enteredNumber)
        if (normalized != activeSettings.adminPhone) {
            emitSnackbar("অ্যাডমিন মোবাইল নম্বর মেলেনি।")
            return
        }
        if (enteredPassword.isBlank() ||
            BangladeshLocations.hashAdminPassword(enteredPassword) != activeSettings.passwordHash
        ) {
            emitSnackbar("অ্যাডমিন পাসওয়ার্ড সঠিক নয়।")
            return
        }
        _adminUnlocked.value = true
        viewModelScope.launch {
            repository.seedDefaultMenuIfAdmin()
        }
        emitSnackbar("বাঁশের বাড়ি এডমিন প্যানেল আনলক হয়েছে!")
    }

    fun updateAdminCredentials(
        currentPassword: String,
        newPhone: String,
        newPassword: String,
        confirmPassword: String
    ) {
        if (!isAdminAccount || !_adminUnlocked.value) {
            emitSnackbar("প্রথমে এডমিন প্যানেল আনলক করুন।")
            return
        }
        val activeSettings = (adminSettingsState.value as? UiState.Success)?.data ?: AdminSettings()
        if (currentPassword.isBlank() ||
            BangladeshLocations.hashAdminPassword(currentPassword) != activeSettings.passwordHash
        ) {
            emitSnackbar("বর্তমান পাসওয়ার্ড সঠিক নয়।")
            return
        }
        val normalizedPhone = BangladeshLocations.normalizeBangladeshiMobile(newPhone)
        if (!BangladeshLocations.isValidBangladeshiMobile(normalizedPhone)) {
            emitSnackbar("সঠিক ১১ সংখ্যার বাংলাদেশি মোবাইল নম্বর দিন (যেমন: 01726054249)।")
            return
        }

        val hasNewPassword = newPassword.isNotBlank() || confirmPassword.isNotBlank()
        val finalHash: String
        val finalCustomPasswordSet: Boolean
        if (hasNewPassword) {
            if (newPassword.length < 4) {
                emitSnackbar("নতুন পাসওয়ার্ড কমপক্ষে ৪ অক্ষরের হতে হবে।")
                return
            }
            if (newPassword != confirmPassword) {
                emitSnackbar("নতুন পাসওয়ার্ড ও নিশ্চিত পাসওয়ার্ড মেলেনি।")
                return
            }
            finalHash = BangladeshLocations.hashAdminPassword(newPassword)
            finalCustomPasswordSet = true
        } else {
            finalHash = activeSettings.passwordHash
            finalCustomPasswordSet = activeSettings.customPasswordSet
        }

        viewModelScope.launch {
            _isSubmitting.value = true
            repository.saveAdminSettings(
                adminPhone = normalizedPhone,
                passwordHash = finalHash,
                customPasswordSet = finalCustomPasswordSet
            ).onSuccess {
                val msg = if (hasNewPassword) {
                    "অ্যাডমিন মোবাইল নম্বর ($normalizedPhone) ও পাসওয়ার্ড সফলভাবে পরিবর্তন হয়েছে!"
                } else {
                    "অ্যাডমিন মোবাইল নম্বর ($normalizedPhone) সফলভাবে পরিবর্তন হয়েছে!"
                }
                emitSnackbar(msg)
            }.onFailure { error ->
                emitSnackbar(error.localizedMessage ?: "অ্যাডমিন তথ্য পরিবর্তন ব্যর্থ হয়েছে।")
            }
            _isSubmitting.value = false
        }
    }

    fun lockAdminPanel() {
        _adminUnlocked.value = false
    }

    fun saveMenuItemByAdmin(item: MenuItem, isNew: Boolean) {
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.upsertMenuItem(item, isNew)
                .onSuccess {
                    emitSnackbar(if (isNew) "নতুন পণ্য মেনুতে যোগ করা হয়েছে!" else "পণ্য সফলভাবে আপডেট হয়েছে!")
                }
                .onFailure { e ->
                    emitSnackbar(e.localizedMessage ?: "মেনু আপডেট ব্যর্থ হয়েছে।")
                }
            _isSubmitting.value = false
        }
    }

    fun deleteMenuItemByAdmin(itemId: String) {
        viewModelScope.launch {
            repository.deleteMenuItem(itemId)
                .onSuccess { emitSnackbar("পণ্য মেনু থেকে সরানো হয়েছে।") }
                .onFailure { e -> emitSnackbar(e.localizedMessage ?: "পণ্য মুছে ফেলা যায়নি।") }
        }
    }

    fun updateOrderStatusByAdmin(
        orderId: String,
        newStatus: OrderStatus,
        estimatedMinutes: Long,
        paymentStatus: PaymentStatus
    ) {
        viewModelScope.launch {
            repository.updateOrderStatusByAdmin(orderId, newStatus, estimatedMinutes, paymentStatus)
                .onSuccess { emitSnackbar("অর্ডার স্ট্যাটাস '${newStatus.labelBn}'-এ আপডেট হয়েছে।") }
                .onFailure { e -> emitSnackbar(e.localizedMessage ?: "স্ট্যাটাস আপডেট ব্যর্থ হয়েছে।") }
        }
    }

    fun lookupAreaWithGoogleMaps(
        district: String,
        upazila: String,
        area: String,
        customQuery: String? = null
    ) {
        viewModelScope.launch {
            _mapsState.value = MapsUiState.Loading
            mapsService.lookupDeliveryAreaInfo(district, upazila, area, customQuery)
                .onSuccess { response ->
                    _mapsState.value = MapsUiState.Success(response)
                }
                .onFailure { e ->
                    _mapsState.value = MapsUiState.Error(
                        e.localizedMessage ?: "Google Maps তথ্য আনতে সমস্যা হয়েছে।"
                    )
                }
        }
    }

    fun clearMapsLookup() {
        _mapsState.value = MapsUiState.Idle
    }

    fun emitSnackbar(message: String) {
        _snackbarMessages.tryEmit(message)
    }
}
