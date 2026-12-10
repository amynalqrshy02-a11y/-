package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiAssistantRepository
import com.example.data.FirestoreStoreRepository
import com.example.data.SampleCatalog
import com.example.model.CartItem
import com.example.model.ChatMessage
import com.example.model.CurrencyConfig
import com.example.model.CurrencyType
import com.example.model.MockOrder
import com.example.model.Product
import com.example.model.ProductReview
import com.example.model.SortOption
import com.example.model.UserAccount
import com.example.model.UserAddress
import com.google.firebase.Timestamp
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID

data class StoreUiState(
    val user: UserAccount = UserAccount(isGuest = false, name = "عميل أمين الدبعي"),
    val currency: CurrencyType = CurrencyType.SAR,
    val isDarkTheme: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val showInstallBanner: Boolean = true,
    val cartItems: List<CartItem> = emptyList(),
    val favoriteIds: Set<String> = emptySet(),
    val addresses: List<UserAddress> = emptyList(),
    val selectedAddress: UserAddress? = null,
    val reviewsByProduct: Map<String, List<ProductReview>> = emptyMap(),
    val orders: List<MockOrder> = emptyList(),
    // Filters & Search
    val productsSearchQuery: String = "",
    val selectedCategory: String = "الكل",
    val selectedSubCategory: String? = null,
    val productsDiscountOnly: Boolean = false,
    val productsSort: SortOption = SortOption.DEFAULT,
    val offersSearchQuery: String = "",
    val offersCategory: String = "الكل",
    val offersMaxPriceSar: Double? = null,
    val offersSort: SortOption = SortOption.DEFAULT,
    // Modals & Sheets
    val showAddressSheet: Boolean = false,
    val showCurrencySheet: Boolean = false,
    val showAiSheet: Boolean = false,
    val toastMessage: String? = null,
    val firestoreError: String? = null,
    // AI Assistant
    val aiMessages: List<ChatMessage> = listOf(
        ChatMessage(
            id = "ai_welcome",
            isUser = false,
            text = "أهلاً بك في مساعد الدبعي الذكي! أساعدك في اختيار أفضل المنتجات المخفضة المناسبة لك. ما هي الفئة التي تبحث عنها أو ميزانيتك التقريبية ولمن تشتري؟"
        )
    ),
    val isAiLoading: Boolean = false
) {
    val cartCount: Int get() = cartItems.sumOf { it.quantity }
    val cartSubtotalSar: Double get() = cartItems.sumOf { it.product.discountedPriceSar * it.quantity }
    val offersActiveFilterCount: Int
        get() {
            var count = 0
            if (offersCategory != "الكل") count++
            if (offersMaxPriceSar != null) count++
            if (offersSort != SortOption.DEFAULT) count++
            if (offersSearchQuery.isNotBlank()) count++
            return count
        }
}

class StoreViewModel(
    private val repository: FirestoreStoreRepository,
    private val currentUserId: String,
    initialUserName: String,
    initialUserEmail: String,
    private val aiRepository: AiAssistantRepository = AiAssistantRepository()
) : ViewModel() {

    private companion object {
        const val TAG = "StoreViewModel"
    }

    private val _uiState = MutableStateFlow(
        StoreUiState(
            user = UserAccount(
                isGuest = false,
                name = initialUserName.ifBlank { "عميل أمين الدبعي" },
                email = initialUserEmail
            )
        )
    )
    val uiState: StateFlow<StoreUiState> = _uiState.asStateFlow()

    private val aiHistory = mutableListOf<Content>()
    private var selectedAddressIdFromProfile: String? = null

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(initialUserName, initialUserEmail)
                .onFailure { err ->
                    _uiState.update { it.copy(firestoreError = err.localizedMessage) }
                }
        }
        observeUserStreams()
    }

    private fun <T> Flow<T>.catchFirestoreErrors(label: String): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing $label", rootError)
        _uiState.update {
            it.copy(firestoreError = rootError.message ?: "تعذّر مزامنة البيانات السحابية")
        }
    }

    private fun observeUserStreams() {
        viewModelScope.launch {
            repository.observeProfile(currentUserId)
                .catchFirestoreErrors("profile")
                .collect { profile ->
                    if (profile != null) {
                        val currency = CurrencyType.entries.firstOrNull { it.code == profile.currency }
                            ?: CurrencyType.SAR
                        selectedAddressIdFromProfile = profile.selectedAddressId
                        _uiState.update { state ->
                            val matchedAddr = state.addresses.find { it.id == profile.selectedAddressId }
                                ?: state.selectedAddress
                            state.copy(
                                user = UserAccount(
                                    isGuest = false,
                                    name = profile.displayName.ifBlank { state.user.name },
                                    email = profile.email.ifBlank { state.user.email }
                                ),
                                currency = currency,
                                isDarkTheme = profile.darkMode,
                                notificationsEnabled = profile.notificationsEnabled,
                                selectedAddress = matchedAddr
                            )
                        }
                    }
                }
        }

        viewModelScope.launch {
            repository.observeCart(currentUserId)
                .catchFirestoreErrors("cart")
                .collect { docs ->
                    val productById = SampleCatalog.products.associateBy { it.id }
                    val items = docs.mapNotNull { doc ->
                        val product = productById[doc.productId] ?: return@mapNotNull null
                        val qty = doc.quantity.toInt().coerceIn(1, 99)
                        CartItem(product = product, quantity = qty)
                    }
                    _uiState.update { it.copy(cartItems = items) }
                }
        }

        viewModelScope.launch {
            repository.observeFavorites(currentUserId)
                .catchFirestoreErrors("favorites")
                .collect { docs ->
                    val favIds = docs.map { it.productId }.toSet()
                    _uiState.update { it.copy(favoriteIds = favIds) }
                }
        }

        viewModelScope.launch {
            repository.observeAddresses(currentUserId)
                .catchFirestoreErrors("addresses")
                .collect { docs ->
                    val mapped = docs.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                        .map { doc ->
                            UserAddress(
                                id = doc.id,
                                label = doc.label,
                                city = doc.city,
                                details = doc.details
                            )
                        }
                    _uiState.update { state ->
                        val selected = mapped.find { it.id == selectedAddressIdFromProfile }
                            ?: mapped.find { it.id == state.selectedAddress?.id }
                            ?: mapped.firstOrNull()
                        state.copy(addresses = mapped, selectedAddress = selected)
                    }
                }
        }

        viewModelScope.launch {
            repository.observeOrders(currentUserId)
                .catchFirestoreErrors("orders")
                .collect { docs ->
                    val formatter = SimpleDateFormat("yyyy/MM/dd", Locale.US)
                    val mapped = docs.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                        .map { doc ->
                            val dateStr = doc.createdAt?.toDate()?.let { formatter.format(it) } ?: "اليوم"
                            val statusAr = when (doc.status) {
                                "confirmed" -> "مؤكد"
                                "shipped" -> "قيد الشحن"
                                "delivered" -> "تم التسليم"
                                else -> "قيد المراجعة عبر واتساب"
                            }
                            MockOrder(
                                id = doc.orderNumber.ifBlank { doc.id },
                                date = dateStr,
                                totalFormatted = doc.totalFormatted,
                                itemCount = doc.itemCount.toInt(),
                                status = statusAr
                            )
                        }
                    _uiState.update { it.copy(orders = mapped) }
                }
        }

        viewModelScope.launch {
            repository.observeReviews(currentUserId)
                .catchFirestoreErrors("reviews")
                .collect { docs ->
                    val grouped = docs.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                        .groupBy { it.productId }
                        .mapValues { (_, list) ->
                            list.map { doc ->
                                ProductReview(
                                    id = doc.id,
                                    author = doc.authorName,
                                    stars = doc.stars.toInt().coerceIn(1, 5),
                                    comment = doc.comment,
                                    date = "مسجّل"
                                )
                            }
                        }
                    _uiState.update { it.copy(reviewsByProduct = grouped) }
                }
        }
    }

    fun updateUserName(newName: String) {
        val trimmed = newName.trim().take(60)
        if (trimmed.isBlank()) return
        _uiState.update { it.copy(user = it.user.copy(name = trimmed)) }
        viewModelScope.launch {
            repository.updateProfileFields(mapOf("displayName" to trimmed))
                .onSuccess { showToast("تم تحديث اسم الحساب") }
                .onFailure { err -> showToast(err.localizedMessage ?: "تعذّر حفظ الاسم") }
        }
    }

    fun setCurrency(currency: CurrencyType) {
        _uiState.update { it.copy(currency = currency, showCurrencySheet = false) }
        viewModelScope.launch {
            repository.updateProfileFields(mapOf("currency" to currency.code))
                .onSuccess { showToast("تم تغيير العملة إلى ${currency.arabicName}") }
                .onFailure { err -> showToast(err.localizedMessage ?: "تعذّر حفظ العملة") }
        }
    }

    fun toggleDarkTheme(enabled: Boolean) {
        _uiState.update { it.copy(isDarkTheme = enabled) }
        viewModelScope.launch {
            repository.updateProfileFields(mapOf("darkMode" to enabled))
                .onFailure { err -> showToast(err.localizedMessage ?: "تعذّر حفظ المظهر") }
        }
    }

    fun toggleNotifications(enabled: Boolean) {
        _uiState.update { it.copy(notificationsEnabled = enabled) }
        viewModelScope.launch {
            repository.updateProfileFields(mapOf("notificationsEnabled" to enabled))
                .onSuccess {
                    showToast(if (enabled) "تم تفعيل الإشعارات" else "تم إيقاف الإشعارات")
                }
                .onFailure { err -> showToast(err.localizedMessage ?: "تعذّر تحديث الإشعارات") }
        }
    }

    fun dismissInstallBanner() {
        _uiState.update { it.copy(showInstallBanner = false) }
    }

    fun triggerInstallBanner() {
        _uiState.update {
            it.copy(
                showInstallBanner = false,
                toastMessage = "أنت تستخدم بالفعل تطبيق أمين الدبعي المثبت!"
            )
        }
    }

    fun toggleFavorite(productId: String) {
        val currentlyFav = productId in _uiState.value.favoriteIds
        viewModelScope.launch {
            repository.toggleFavorite(productId, currentlyFav)
                .onFailure { err -> showToast(err.localizedMessage ?: "تعذّر تحديث المفضلة") }
        }
    }

    fun addToCart(product: Product, quantity: Int = 1) {
        val existingQty = _uiState.value.cartItems.find { it.product.id == product.id }?.quantity ?: 0
        val newQty = (existingQty + quantity).coerceIn(1, 99)
        viewModelScope.launch {
            repository.setCartQuantity(product.id, newQty)
                .onSuccess { showToast("تمت إضافة ${product.nameAr} إلى السلة") }
                .onFailure { err -> showToast(err.localizedMessage ?: "تعذّر الإضافة للسلة") }
        }
    }

    fun updateCartQuantity(productId: String, newQty: Int) {
        viewModelScope.launch {
            repository.setCartQuantity(productId, newQty)
                .onFailure { err -> showToast(err.localizedMessage ?: "تعذّر تحديث السلة") }
        }
    }

    fun checkoutCart(): String {
        val state = _uiState.value
        val totalSar = state.cartSubtotalSar
        val totalFormatted = CurrencyConfig.format(totalSar, state.currency)
        val itemCount = state.cartCount.coerceAtLeast(1)
        val orderNumber = "ORD-${(1000..9999).random()}"
        val productIds = state.cartItems.map { it.product.id }
        val summaryLines = buildString {
            appendLine("طلب جديد ($orderNumber) من متجر أمين الدبعي:")
            state.cartItems.forEach { item ->
                val price = CurrencyConfig.format(item.product.discountedPriceSar * item.quantity, state.currency)
                appendLine("• ${item.product.nameAr} × ${item.quantity} = $price")
            }
            appendLine("الإجمالي: $totalFormatted")
            state.selectedAddress?.let { addr ->
                appendLine("العنوان: ${addr.label} - ${addr.city} (${addr.details})")
            }
        }
        viewModelScope.launch {
            repository.createOrder(
                orderNumber = orderNumber,
                totalFormatted = totalFormatted,
                totalSar = totalSar,
                itemCount = itemCount,
                summary = summaryLines
            ).onSuccess {
                repository.clearCart(productIds)
                showToast("تم حفظ الطلب #$orderNumber")
            }.onFailure { err ->
                showToast(err.localizedMessage ?: "تعذّر حفظ الطلب")
            }
        }
        return summaryLines
    }

    fun addAddress(label: String, city: String, details: String) {
        viewModelScope.launch {
            repository.addAddress(label, city, details)
                .onSuccess { newId ->
                    repository.updateProfileFields(mapOf("selectedAddressId" to newId))
                    _uiState.update { it.copy(showAddressSheet = false) }
                    showToast("تم حفظ العنوان بنجاح")
                }
                .onFailure { err -> showToast(err.localizedMessage ?: "تعذّر حفظ العنوان") }
        }
    }

    fun selectAddress(address: UserAddress) {
        _uiState.update { it.copy(selectedAddress = address, showAddressSheet = false) }
        viewModelScope.launch {
            repository.updateProfileFields(mapOf("selectedAddressId" to address.id))
                .onFailure { err -> showToast(err.localizedMessage ?: "تعذّر اختيار العنوان") }
        }
    }

    fun addReview(productId: String, stars: Int, comment: String) {
        val authorName = _uiState.value.user.name.ifBlank { "عميل المتجر" }
        viewModelScope.launch {
            repository.addReview(productId, authorName, stars, comment)
                .onSuccess { showToast("شكراً لك! تمت إضافة تقييمك") }
                .onFailure { err -> showToast(err.localizedMessage ?: "تعذّر إرسال التقييم") }
        }
    }

    // Filter setters
    fun setProductsSearch(query: String) {
        _uiState.update { it.copy(productsSearchQuery = query) }
    }

    fun setProductsCategory(category: String, subCategory: String? = null) {
        _uiState.update {
            it.copy(
                selectedCategory = category,
                selectedSubCategory = subCategory
            )
        }
    }

    fun setProductsFilter(discountOnly: Boolean, sort: SortOption) {
        _uiState.update { it.copy(productsDiscountOnly = discountOnly, productsSort = sort) }
    }

    fun setOffersSearch(query: String) {
        _uiState.update { it.copy(offersSearchQuery = query) }
    }

    fun setOffersFilter(category: String, maxPriceSar: Double?, sort: SortOption) {
        _uiState.update {
            it.copy(
                offersCategory = category,
                offersMaxPriceSar = maxPriceSar,
                offersSort = sort
            )
        }
    }

    fun getFilteredProducts(): List<Product> {
        val state = _uiState.value
        val query = state.productsSearchQuery.trim()
        var list = SampleCatalog.products.filter { product ->
            val matchesQuery = query.isBlank() ||
                product.nameAr.contains(query, ignoreCase = true) ||
                product.name.contains(query, ignoreCase = true) ||
                product.store.contains(query, ignoreCase = true) ||
                product.category.contains(query, ignoreCase = true)
            val matchesCat = state.selectedCategory == "الكل" || product.category == state.selectedCategory
            val matchesSub = state.selectedSubCategory == null || product.subCategory == state.selectedSubCategory
            val matchesDiscount = !state.productsDiscountOnly || product.discountPercent > 0
            matchesQuery && matchesCat && matchesSub && matchesDiscount
        }
        list = when (state.productsSort) {
            SortOption.DEFAULT -> list
            SortOption.PRICE_LOW_TO_HIGH -> list.sortedBy { it.discountedPriceSar }
            SortOption.PRICE_HIGH_TO_LOW -> list.sortedByDescending { it.discountedPriceSar }
            SortOption.HIGHEST_DISCOUNT -> list.sortedByDescending { it.discountPercent }
        }
        return list
    }

    fun getFilteredOffers(): List<Product> {
        val state = _uiState.value
        val query = state.offersSearchQuery.trim()
        var list = SampleCatalog.products.filter { product ->
            product.discountPercent > 0 &&
                (query.isBlank() ||
                    product.nameAr.contains(query, ignoreCase = true) ||
                    product.name.contains(query, ignoreCase = true) ||
                    product.store.contains(query, ignoreCase = true)) &&
                (state.offersCategory == "الكل" || product.category == state.offersCategory) &&
                (state.offersMaxPriceSar == null || product.discountedPriceSar <= state.offersMaxPriceSar)
        }
        list = when (state.offersSort) {
            SortOption.DEFAULT -> list
            SortOption.PRICE_LOW_TO_HIGH -> list.sortedBy { it.discountedPriceSar }
            SortOption.PRICE_HIGH_TO_LOW -> list.sortedByDescending { it.discountedPriceSar }
            SortOption.HIGHEST_DISCOUNT -> list.sortedByDescending { it.discountPercent }
        }
        return list
    }

    // Sheet Controls
    fun openAddressSheet(open: Boolean) = _uiState.update { it.copy(showAddressSheet = open) }
    fun openCurrencySheet(open: Boolean) = _uiState.update { it.copy(showCurrencySheet = open) }
    fun openAiSheet(open: Boolean) = _uiState.update { it.copy(showAiSheet = open) }
    fun showToast(message: String) = _uiState.update { it.copy(toastMessage = message) }
    fun consumeToast() = _uiState.update { it.copy(toastMessage = null) }

    // AI Assistant
    fun sendAiMessage(userText: String) {
        val trimmed = userText.trim()
        if (trimmed.isEmpty() || _uiState.value.isAiLoading) return

        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = trimmed
        )
        _uiState.update {
            it.copy(
                aiMessages = it.aiMessages + userMsg,
                isAiLoading = true
            )
        }

        val currentCurrency = _uiState.value.currency
        viewModelScope.launch {
            val result = aiRepository.askAssistant(
                history = aiHistory.toList(),
                userMessage = trimmed,
                currency = currentCurrency
            )
            result.onSuccess { response ->
                aiHistory.add(content("user") { text(trimmed) })
                aiHistory.add(content("model") { text(response.message) })
                val botMsg = ChatMessage(
                    id = UUID.randomUUID().toString(),
                    isUser = false,
                    text = response.message,
                    recommendedProductIds = response.productIds
                )
                _uiState.update {
                    it.copy(
                        aiMessages = it.aiMessages + botMsg,
                        isAiLoading = false
                    )
                }
            }.onFailure { err ->
                val errorMsg = ChatMessage(
                    id = UUID.randomUUID().toString(),
                    isUser = false,
                    text = err.message ?: "حدث خطأ غير متوقع أثناء الاتصال بالمساعد الذكي.",
                    isError = true
                )
                _uiState.update {
                    it.copy(
                        aiMessages = it.aiMessages + errorMsg,
                        isAiLoading = false
                    )
                }
            }
        }
    }
}
