package com.example.model

import androidx.annotation.DrawableRes
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.roundToInt

enum class CurrencyType(
    val code: String,
    val arabicName: String,
    val symbol: String,
    val rateFromSar: Double
) {
    SAR(code = "SAR", arabicName = "ريال سعودي", symbol = "ر.س", rateFromSar = 1.0),
    USD(code = "USD", arabicName = "دولار أمريكي", symbol = "$", rateFromSar = 0.27),
    YER(code = "YER", arabicName = "ريال يمني", symbol = "ر.ي", rateFromSar = 67.0)
}

object CurrencyConfig {
    val rates: Map<CurrencyType, Double> = mapOf(
        CurrencyType.SAR to 1.0,
        CurrencyType.USD to 0.27,
        CurrencyType.YER to 67.0
    )

    fun convertFromSar(priceSar: Double, target: CurrencyType): Double {
        val rate = rates[target] ?: target.rateFromSar
        return priceSar * rate
    }

    fun format(priceSar: Double, currency: CurrencyType): String {
        val converted = convertFromSar(priceSar, currency)
        val symbols = DecimalFormatSymbols(Locale.US)
        val formattedNumber = when (currency) {
            CurrencyType.YER -> DecimalFormat("#,##0", symbols).format(converted.roundToInt())
            CurrencyType.USD -> DecimalFormat("#,##0.00", symbols).format(converted)
            CurrencyType.SAR -> {
                if (converted % 1.0 == 0.0) {
                    DecimalFormat("#,##0", symbols).format(converted.roundToInt())
                } else {
                    DecimalFormat("#,##0.##", symbols).format(converted)
                }
            }
        }
        return "$formattedNumber ${currency.symbol}"
    }
}

data class Product(
    val id: String,
    val name: String,
    val nameAr: String,
    @DrawableRes val images: List<Int>,
    val priceSar: Double,
    val discountPercent: Int,
    val category: String,
    val subCategory: String,
    val store: String,
    val description: String,
    val benefits: List<String>,
    val rating: Double,
    val reviewCount: Int = 0,
    val isFeaturedBanner: Boolean = false
) {
    val discountedPriceSar: Double
        get() = if (discountPercent > 0) {
            priceSar * (100 - discountPercent) / 100.0
        } else {
            priceSar
        }
}

data class SubCategoryItem(
    val id: String,
    val name: String,
    @DrawableRes val imageRes: Int? = null
)

data class CategoryItem(
    val id: String,
    val name: String,
    @DrawableRes val imageRes: Int,
    val subCategories: List<SubCategoryItem>
)

data class CartItem(
    val product: Product,
    val quantity: Int
)

data class UserAddress(
    val id: String,
    val label: String,
    val city: String,
    val details: String
)

data class UserAccount(
    val isGuest: Boolean = true,
    val name: String = "زائر",
    val phone: String = "",
    val email: String = ""
)

data class ProductReview(
    val id: String,
    val author: String,
    val stars: Int,
    val comment: String,
    val date: String
)

data class MockOrder(
    val id: String,
    val date: String,
    val totalFormatted: String,
    val itemCount: Int,
    val status: String
)

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val recommendedProductIds: List<String> = emptyList(),
    val isError: Boolean = false
)

enum class SortOption(val labelAr: String) {
    DEFAULT("الافتراضي"),
    PRICE_LOW_TO_HIGH("السعر: من الأقل للأعلى"),
    PRICE_HIGH_TO_LOW("السعر: من الأعلى للأقل"),
    HIGHEST_DISCOUNT("أعلى نسبة خصم")
}

data class CountryDialCode(
    val flag: String,
    val nameAr: String,
    val code: String
)
