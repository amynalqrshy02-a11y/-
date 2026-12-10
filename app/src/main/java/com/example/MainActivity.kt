package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ai.configureAppCheck
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOut
import com.example.data.FirestoreStoreRepository
import com.example.data.SampleCatalog
import com.example.ui.components.BottomTab
import com.example.ui.components.FloatingAiButton
import com.example.ui.components.FloatingBottomNavBar
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.AddressPickerBottomSheet
import com.example.ui.screens.AiAssistantBottomSheet
import com.example.ui.screens.AuthOnboardingScreen
import com.example.ui.screens.CartScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.CurrencyBottomSheet
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OffersScreen
import com.example.ui.screens.PrivacyPolicyScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.ProductsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.TermsScreen
import com.example.ui.theme.AminAlDabaiTheme
import com.example.viewmodel.StoreViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

object Routes {
    const val HOME = "home"
    const val PRODUCTS = "products"
    const val OFFERS = "offers"
    const val CATEGORIES = "categories"
    const val CART = "cart"
    const val ACCOUNT = "account"
    const val ABOUT = "about"
    const val PRIVACY = "privacy"
    const val TERMS = "terms"
    const val PRODUCT_DETAIL = "product/{productId}"

    fun productDetail(productId: String) = "product/$productId"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AppRoot()
            }
        }
    }
}

@Composable
fun AppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isSplashDone by remember { mutableStateOf(false) }
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
            onUnauthenticated = {},
            scope = scope
        )
        delay(2000L)
        isSplashDone = true
    }

    AminAlDabaiTheme(darkTheme = false) {
        if (!isSplashDone) {
            SplashScreen()
        } else {
            val user = currentUser
            if (user == null) {
                AuthOnboardingScreen(
                    onAuthSuccess = { currentUser = Firebase.auth.currentUser }
                )
            } else {
                val uid = user.uid
                key(uid) {
                    val storeViewModel: StoreViewModel = viewModel(
                        key = uid,
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY]) {
                                    "APPLICATION_KEY missing from CreationExtras"
                                }
                                val databaseId = app.getString(R.string.firestore_database_id)
                                val db = FirebaseFirestore.getInstance(databaseId)
                                StoreViewModel(
                                    repository = FirestoreStoreRepository(db),
                                    currentUserId = uid,
                                    initialUserName = user.displayName.orEmpty(),
                                    initialUserEmail = user.email.orEmpty()
                                )
                            }
                        }
                    )
                    AuthenticatedStoreApp(
                        viewModel = storeViewModel,
                        onSignOut = {
                            signOut(
                                credentialManager = credentialManager,
                                scope = scope,
                                onSignOutComplete = { currentUser = null }
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun AuthenticatedStoreApp(
    viewModel: StoreViewModel,
    onSignOut: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.toastMessage) {
        val message = uiState.toastMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.consumeToast()
        }
    }

    LaunchedEffect(uiState.firestoreError) {
        val err = uiState.firestoreError
        if (!err.isNullOrBlank()) {
            snackbarHostState.showSnackbar(err)
        }
    }

    AminAlDabaiTheme(darkTheme = uiState.isDarkTheme) {
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route

        val showBottomBar = currentRoute in setOf(
            Routes.HOME,
            Routes.PRODUCTS,
            Routes.OFFERS,
            Routes.CATEGORIES,
            Routes.CART,
            Routes.ACCOUNT
        )
        val showAiButton = currentRoute == Routes.HOME || currentRoute == Routes.OFFERS

        val filteredProducts = remember(
            uiState.productsSearchQuery,
            uiState.selectedCategory,
            uiState.selectedSubCategory,
            uiState.productsDiscountOnly,
            uiState.productsSort
        ) {
            viewModel.getFilteredProducts()
        }

        val filteredOffers = remember(
            uiState.offersSearchQuery,
            uiState.offersCategory,
            uiState.offersMaxPriceSar,
            uiState.offersSort
        ) {
            viewModel.getFilteredOffers()
        }

        fun navigateTab(route: String) {
            navController.navigate(route) {
                popUpTo(Routes.HOME) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = Routes.HOME,
                modifier = Modifier.fillMaxSize()
            ) {
                composable(Routes.HOME) {
                    HomeScreen(
                        selectedAddress = uiState.selectedAddress,
                        currency = uiState.currency,
                        showInstallBanner = uiState.showInstallBanner,
                        onOpenAddressPicker = { viewModel.openAddressSheet(true) },
                        onOpenAccount = { navigateTab(Routes.ACCOUNT) },
                        onSearchSubmitted = { query ->
                            viewModel.setProductsSearch(query)
                            viewModel.setProductsCategory("الكل", null)
                            navigateTab(Routes.PRODUCTS)
                        },
                        onDiscoverProducts = {
                            viewModel.setProductsCategory("الكل", null)
                            navigateTab(Routes.PRODUCTS)
                        },
                        onProductClick = { productId ->
                            navController.navigate(Routes.productDetail(productId))
                        },
                        onInstallBannerClick = { viewModel.triggerInstallBanner() },
                        onDismissInstallBanner = { viewModel.dismissInstallBanner() }
                    )
                }

                composable(Routes.PRODUCTS) {
                    ProductsScreen(
                        products = filteredProducts,
                        searchQuery = uiState.productsSearchQuery,
                        selectedCategory = uiState.selectedCategory,
                        discountOnly = uiState.productsDiscountOnly,
                        sortOption = uiState.productsSort,
                        currency = uiState.currency,
                        favoriteIds = uiState.favoriteIds,
                        onBackClick = { navigateTab(Routes.HOME) },
                        onSearchChange = { viewModel.setProductsSearch(it) },
                        onCategorySelect = { cat -> viewModel.setProductsCategory(cat, null) },
                        onFilterChange = { discountOnly, sort ->
                            viewModel.setProductsFilter(discountOnly, sort)
                        },
                        onProductClick = { productId ->
                            navController.navigate(Routes.productDetail(productId))
                        },
                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                        onAddToCart = { viewModel.addToCart(it) }
                    )
                }

                composable(Routes.OFFERS) {
                    OffersScreen(
                        discountedProducts = filteredOffers,
                        searchQuery = uiState.offersSearchQuery,
                        selectedCategory = uiState.offersCategory,
                        maxPriceSar = uiState.offersMaxPriceSar,
                        sortOption = uiState.offersSort,
                        activeFilterCount = uiState.offersActiveFilterCount,
                        currency = uiState.currency,
                        favoriteIds = uiState.favoriteIds,
                        onSearchChange = { viewModel.setOffersSearch(it) },
                        onFilterApply = { cat, maxPrice, sort ->
                            viewModel.setOffersFilter(cat, maxPrice, sort)
                        },
                        onProductClick = { productId ->
                            navController.navigate(Routes.productDetail(productId))
                        },
                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                        onAddToCart = { viewModel.addToCart(it) }
                    )
                }

                composable(Routes.CATEGORIES) {
                    CategoriesScreen(
                        onSubCategorySelected = { categoryName, subCategoryName ->
                            viewModel.setProductsCategory(categoryName, subCategoryName)
                            navigateTab(Routes.PRODUCTS)
                        }
                    )
                }

                composable(Routes.CART) {
                    CartScreen(
                        cartItems = uiState.cartItems,
                        currency = uiState.currency,
                        subtotalSar = uiState.cartSubtotalSar,
                        onOpenCurrencySheet = { viewModel.openCurrencySheet(true) },
                        onBrowseProducts = { navigateTab(Routes.PRODUCTS) },
                        onUpdateQuantity = { id, qty -> viewModel.updateCartQuantity(id, qty) },
                        onCheckout = { viewModel.checkoutCart() }
                    )
                }

                composable(Routes.ACCOUNT) {
                    AccountScreen(
                        user = uiState.user,
                        currency = uiState.currency,
                        isDarkTheme = uiState.isDarkTheme,
                        notificationsEnabled = uiState.notificationsEnabled,
                        orders = uiState.orders,
                        onOpenAbout = { navController.navigate(Routes.ABOUT) },
                        onUpdateName = { viewModel.updateUserName(it) },
                        onLogout = onSignOut,
                        onToggleDarkTheme = { viewModel.toggleDarkTheme(it) },
                        onToggleNotifications = { viewModel.toggleNotifications(it) },
                        onOpenCurrencySheet = { viewModel.openCurrencySheet(true) }
                    )
                }

                composable(
                    route = Routes.PRODUCT_DETAIL,
                    arguments = listOf(navArgument("productId") { type = NavType.StringType })
                ) { entry ->
                    val productId = entry.arguments?.getString("productId")
                    val product = SampleCatalog.products.find { it.id == productId }
                        ?: SampleCatalog.products.first()

                    ProductDetailScreen(
                        product = product,
                        currency = uiState.currency,
                        isFavorite = product.id in uiState.favoriteIds,
                        reviews = uiState.reviewsByProduct[product.id].orEmpty(),
                        onBackClick = { navController.popBackStack() },
                        onToggleFavorite = { viewModel.toggleFavorite(product.id) },
                        onAddToCart = { qty -> viewModel.addToCart(product, qty) },
                        onAddReview = { stars, comment ->
                            viewModel.addReview(product.id, stars, comment)
                        }
                    )
                }

                composable(Routes.ABOUT) {
                    AboutScreen(
                        onBackClick = { navController.popBackStack() },
                        onOpenPrivacyPolicy = { navController.navigate(Routes.PRIVACY) },
                        onOpenTerms = { navController.navigate(Routes.TERMS) },
                        onSocialClick = { platform ->
                            viewModel.showToast("حساب متجر أمين الدبعي على $platform: @aminaldabai")
                        }
                    )
                }

                composable(Routes.PRIVACY) {
                    PrivacyPolicyScreen(onBackClick = { navController.popBackStack() })
                }

                composable(Routes.TERMS) {
                    TermsScreen(onBackClick = { navController.popBackStack() })
                }
            }

            if (showAiButton) {
                FloatingAiButton(
                    onClick = { viewModel.openAiSheet(true) },
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .navigationBarsPadding()
                        .padding(start = 18.dp, bottom = 92.dp)
                )
            }

            if (showBottomBar) {
                FloatingBottomNavBar(
                    currentRoute = currentRoute,
                    cartCount = uiState.cartCount,
                    isDarkTheme = uiState.isDarkTheme,
                    onTabSelected = { tab ->
                        val target = when (tab) {
                            BottomTab.PRODUCTS -> Routes.PRODUCTS
                            BottomTab.OFFERS -> Routes.OFFERS
                            BottomTab.CATEGORIES -> Routes.CATEGORIES
                            BottomTab.ACCOUNT -> Routes.ACCOUNT
                        }
                        navigateTab(target)
                    },
                    onCartClick = { navigateTab(Routes.CART) },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = if (showBottomBar) 88.dp else 20.dp)
            )
        }

        if (uiState.showCurrencySheet) {
            CurrencyBottomSheet(
                currentCurrency = uiState.currency,
                onSelectCurrency = { viewModel.setCurrency(it) },
                onDismiss = { viewModel.openCurrencySheet(false) }
            )
        }

        if (uiState.showAddressSheet) {
            AddressPickerBottomSheet(
                addresses = uiState.addresses,
                selectedAddress = uiState.selectedAddress,
                onAddAddress = { label, city, details ->
                    viewModel.addAddress(label, city, details)
                },
                onSelectAddress = { viewModel.selectAddress(it) },
                onDismiss = { viewModel.openAddressSheet(false) }
            )
        }

        if (uiState.showAiSheet) {
            AiAssistantBottomSheet(
                messages = uiState.aiMessages,
                isLoading = uiState.isAiLoading,
                currency = uiState.currency,
                onSendMessage = { viewModel.sendAiMessage(it) },
                onProductClick = { productId ->
                    viewModel.openAiSheet(false)
                    navController.navigate(Routes.productDetail(productId))
                },
                onAddToCart = { viewModel.addToCart(it) },
                onDismiss = { viewModel.openAiSheet(false) }
            )
        }
    }
}
