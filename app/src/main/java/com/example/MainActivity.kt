package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.BasherBariRepository
import com.example.data.MapsGroundingService
import com.example.data.authStateFlow
import com.example.data.signOut
import com.example.firebase.configureAppCheck
import com.example.model.AdminSettings
import com.example.ui.components.toBengaliNumber
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CartCheckoutScreen
import com.example.ui.screens.MenuScreen
import com.example.ui.screens.MobileOtpOnboardingScreen
import com.example.ui.screens.OrderHistoryAndTrackingScreen
import com.example.ui.screens.ProfileAndAdminScreen
import com.example.ui.theme.BasherBariTheme
import com.example.viewmodel.AppTab
import com.example.viewmodel.BasherBariViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Mandatory Step 1: Configure App Check with launch intent before setContent/ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            BasherBariTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation()
                }
            }
        }
    }
}

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        val uid = user.uid
        val email = user.email.orEmpty()
        val displayName = user.displayName.orEmpty()

        key(uid) {
            val viewModel: BasherBariViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        BasherBariViewModel(
                            repository = BasherBariRepository(db),
                            mapsService = MapsGroundingService(),
                            currentUserId = uid,
                            currentUserEmail = email,
                            currentUserDisplayName = displayName
                        )
                    }
                }
            )

            AuthenticatedBasherBariApp(
                viewModel = viewModel,
                userEmail = email,
                userDisplayName = displayName
            )
        }
    }
}

private data class NavTabMeta(
    val tab: AppTab,
    val labelBn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedBasherBariApp(
    viewModel: BasherBariViewModel,
    userEmail: String,
    userDisplayName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val userProfileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val menuState by viewModel.menuState.collectAsStateWithLifecycle()
    val ordersState by viewModel.userOrdersState.collectAsStateWithLifecycle()
    val adminOrdersState by viewModel.adminOrdersState.collectAsStateWithLifecycle()
    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val otpState by viewModel.otpState.collectAsStateWithLifecycle()
    val adminUnlocked by viewModel.adminUnlocked.collectAsStateWithLifecycle()
    val adminSettingsState by viewModel.adminSettingsState.collectAsStateWithLifecycle()
    val mapsState by viewModel.mapsState.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()

    var skippedOtpOnboarding by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val loadedProfile = (userProfileState as? UiState.Success)?.data
    val loadedAdminSettings = (adminSettingsState as? UiState.Success)?.data ?: AdminSettings()
    val needsOtpOnboarding = userProfileState is UiState.Success &&
        (loadedProfile == null || !loadedProfile.phoneVerified) &&
        !skippedOtpOnboarding

    if (needsOtpOnboarding) {
        MobileOtpOnboardingScreen(
            displayName = userDisplayName,
            otpState = otpState,
            onRequestAutoOtp = viewModel::startAutoOtpVerification,
            onManualVerify = { code -> viewModel.verifyOtpManually(code, loadedProfile) },
            onSkipForNow = { skippedOtpOnboarding = true }
        )
        return
    }

    if (selectedTab != AppTab.MENU) {
        BackHandler {
            viewModel.selectTab(AppTab.MENU)
        }
    }

    val totalCartItems = remember(cartItems) { cartItems.sumOf { it.quantity } }
    val navTabs = remember {
        listOf(
            NavTabMeta(AppTab.MENU, "মেনু", Icons.Filled.RestaurantMenu, Icons.Outlined.RestaurantMenu),
            NavTabMeta(AppTab.CART, "কার্ট", Icons.Filled.ShoppingCart, Icons.Outlined.ShoppingCart),
            NavTabMeta(AppTab.ORDERS, "অর্ডার হিস্ট্রি", Icons.Filled.History, Icons.Outlined.History),
            NavTabMeta(AppTab.PROFILE, "প্রোফাইল", Icons.Filled.Person, Icons.Outlined.Person)
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = "বাঁশের বাড়ি",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.primary
                    )
                )
            },
            bottomBar = {
                if (!isWideScreen) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        navTabs.forEach { item ->
                            val selected = selectedTab == item.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    NavTabIcon(
                                        item = item,
                                        selected = selected,
                                        cartBadgeCount = if (item.tab == AppTab.CART) totalCartItems else 0
                                    )
                                },
                                label = {
                                    Text(
                                        text = item.labelBn,
                                        maxLines = 1
                                    )
                                },
                                modifier = Modifier.testTag("nav_tab_${item.tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWideScreen) {
                    NavigationRail(
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        Spacer(modifier = Modifier.weight(1f))
                        navTabs.forEach { item ->
                            val selected = selectedTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    NavTabIcon(
                                        item = item,
                                        selected = selected,
                                        cartBadgeCount = if (item.tab == AppTab.CART) totalCartItems else 0
                                    )
                                },
                                label = { Text(item.labelBn) },
                                modifier = Modifier.testTag("rail_tab_${item.tab.route}")
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxSize()

                    when (selectedTab) {
                        AppTab.MENU -> MenuScreen(
                            menuState = menuState,
                            cartItems = cartItems,
                            onAddToCart = viewModel::addToCart,
                            onIncrementCart = viewModel::incrementCartItem,
                            onDecrementCart = viewModel::decrementCartItem,
                            onOpenCart = { viewModel.selectTab(AppTab.CART) },
                            onOpenOrders = { viewModel.selectTab(AppTab.ORDERS) },
                            modifier = contentModifier
                        )
                        AppTab.CART -> CartCheckoutScreen(
                            cartItems = cartItems,
                            userProfile = loadedProfile,
                            mapsState = mapsState,
                            isSubmitting = isSubmitting,
                            onIncrementCart = viewModel::incrementCartItem,
                            onDecrementCart = viewModel::decrementCartItem,
                            onClearCart = viewModel::clearCart,
                            onBrowseMenu = { viewModel.selectTab(AppTab.MENU) },
                            onLookupMapsArea = { district, upazila, area ->
                                viewModel.lookupAreaWithGoogleMaps(district, upazila, area)
                            },
                            onPlaceOrder = viewModel::placeOrder,
                            modifier = contentModifier
                        )
                        AppTab.ORDERS -> OrderHistoryAndTrackingScreen(
                            ordersState = ordersState,
                            userProfile = loadedProfile,
                            mapsState = mapsState,
                            onReorder = viewModel::reorderFromHistory,
                            onCancelOrder = viewModel::cancelOrder,
                            onBrowseMenu = { viewModel.selectTab(AppTab.MENU) },
                            onLookupMapsQuery = viewModel::lookupAreaWithGoogleMaps,
                            modifier = contentModifier
                        )
                        AppTab.PROFILE -> ProfileAndAdminScreen(
                            userEmail = userEmail,
                            userDisplayName = userDisplayName,
                            isAdminAccount = viewModel.isAdminAccount,
                            adminUnlocked = adminUnlocked,
                            adminSettings = loadedAdminSettings,
                            userProfile = loadedProfile,
                            otpState = otpState,
                            menuState = menuState,
                            adminOrdersState = adminOrdersState,
                            isSubmitting = isSubmitting,
                            onSaveProfile = viewModel::saveDeliveryProfile,
                            onRequestAutoOtp = viewModel::startAutoOtpVerification,
                            onUnlockAdmin = viewModel::unlockAdminWithCredentials,
                            onUpdateAdminCredentials = viewModel::updateAdminCredentials,
                            onLockAdmin = viewModel::lockAdminPanel,
                            onSaveMenuItem = viewModel::saveMenuItemByAdmin,
                            onDeleteMenuItem = viewModel::deleteMenuItemByAdmin,
                            onUpdateOrderStatus = viewModel::updateOrderStatusByAdmin,
                            onSignOut = {
                                signOut(credentialManager = credentialManager, scope = scope)
                            },
                            modifier = contentModifier
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NavTabIcon(
    item: NavTabMeta,
    selected: Boolean,
    cartBadgeCount: Int
) {
    val icon = if (selected) item.selectedIcon else item.unselectedIcon
    if (cartBadgeCount > 0) {
        BadgedBox(
            badge = {
                Badge {
                    Text(toBengaliNumber(cartBadgeCount))
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = item.labelBn)
        }
    } else {
        Icon(imageVector = icon, contentDescription = item.labelBn)
    }
}
