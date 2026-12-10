package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.SentimentSatisfiedAlt
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.SentimentSatisfiedAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CurrencyConfig
import com.example.model.CurrencyType
import com.example.model.Product
import com.example.ui.theme.DarkGlassNav
import com.example.ui.theme.DeepEspresso
import com.example.ui.theme.DiscountRed
import com.example.ui.theme.GlassWhite
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldDark

enum class BottomTab(
    val route: String,
    val labelAr: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    PRODUCTS("products", "المنتجات", Icons.Filled.Inventory2, Icons.Outlined.Inventory2),
    OFFERS("offers", "العروض", Icons.Filled.LocalOffer, Icons.Outlined.LocalOffer),
    CATEGORIES("categories", "الفئات", Icons.Filled.GridView, Icons.Outlined.GridView),
    ACCOUNT("account", "حسابي", Icons.Filled.SentimentSatisfiedAlt, Icons.Outlined.SentimentSatisfiedAlt)
}

/**
 * Floating pill-shaped bottom navigation bar with 4 tabs + separate floating Cart button on the far left (in RTL: end of Row).
 */
@Composable
fun FloatingBottomNavBar(
    currentRoute: String?,
    cartCount: Int,
    isDarkTheme: Boolean,
    onTabSelected: (BottomTab) -> Unit,
    onCartClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val navBg = if (isDarkTheme) DarkGlassNav else GlassWhite
    val activeBubbleColor = if (isDarkTheme) GoldAccent.copy(alpha = 0.22f) else Color.White
    val activeIconColor = if (isDarkTheme) GoldAccent else DeepEspresso
    val inactiveIconColor = MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.widthIn(max = 430.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Pill bar with 4 icons (Products, Offers, Categories, Account)
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(64.dp)
                    .shadow(14.dp, RoundedCornerShape(32.dp), ambientColor = Color.Black.copy(alpha = 0.14f)),
                shape = RoundedCornerShape(32.dp),
                color = navBg,
                border = BorderStroke(
                    1.dp,
                    if (isDarkTheme) GoldAccent.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.85f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BottomTab.entries.forEach { tab ->
                        val isSelected = currentRoute == tab.route
                        val bubbleColor by animateColorAsState(
                            targetValue = if (isSelected) activeBubbleColor else Color.Transparent,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "nav_bubble"
                        )
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(bubbleColor)
                                .then(
                                    if (isSelected && !isDarkTheme) {
                                        Modifier.border(1.dp, GoldAccent.copy(alpha = 0.35f), CircleShape)
                                    } else Modifier
                                )
                                .clickable { onTabSelected(tab) }
                                .testTag("nav_${tab.route}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.labelAr,
                                tint = if (isSelected) activeIconColor else inactiveIconColor,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }

            // Separate round floating Cart button on the far left (end in RTL)
            Box(
                modifier = Modifier.size(62.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .size(58.dp)
                        .shadow(14.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.18f))
                        .clip(CircleShape)
                        .clickable { onCartClick() }
                        .testTag("nav_cart_button"),
                    shape = CircleShape,
                    color = if (currentRoute == "cart") GoldAccent else navBg,
                    border = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.55f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.ShoppingBag,
                            contentDescription = "السلة",
                            tint = if (currentRoute == "cart") DeepEspresso else activeIconColor,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                if (cartCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(2.dp)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .border(1.5.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (cartCount > 99) "99+" else cartCount.toString(),
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FloatingAiButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .shadow(12.dp, CircleShape, ambientColor = GoldDark.copy(alpha = 0.45f))
            .clip(CircleShape)
            .clickable { onClick() }
            .minimumInteractiveComponentSize()
            .testTag("ai_assistant_fab"),
        shape = CircleShape,
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .background(
                    Brush.linearGradient(
                        colors = listOf(GoldAccent, GoldDark)
                    )
                )
                .border(1.5.dp, Color.White.copy(alpha = 0.65f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = "مساعد الدبعي الذكي",
                tint = DeepEspresso,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
fun StoreLogoMark(
    size: Dp = 92.dp,
    showRotatedFrames: Boolean = false
) {
    Box(
        modifier = Modifier.size(size + if (showRotatedFrames) 28.dp else 0.dp),
        contentAlignment = Alignment.Center
    ) {
        if (showRotatedFrames) {
            Box(
                modifier = Modifier
                    .size(size + 14.dp)
                    .rotate(14f)
                    .border(1.2.dp, GoldAccent.copy(alpha = 0.45f), RoundedCornerShape(26.dp))
            )
            Box(
                modifier = Modifier
                    .size(size + 14.dp)
                    .rotate(-12f)
                    .border(1.2.dp, GoldAccent.copy(alpha = 0.30f), RoundedCornerShape(26.dp))
            )
        }
        Surface(
            modifier = Modifier
                .size(size)
                .shadow(12.dp, RoundedCornerShape(24.dp), ambientColor = GoldDark.copy(alpha = 0.25f)),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF1B1C16),
            border = BorderStroke(1.5.dp, GoldAccent.copy(alpha = 0.65f))
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_app_icon_fg),
                contentDescription = "شعار متجر أمين الدبعي",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun ProductCard(
    product: Product,
    currency: CurrencyType,
    isFavorite: Boolean,
    onCardClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToCart: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(24.dp), ambientColor = Color.Black.copy(alpha = 0.08f))
            .clip(RoundedCornerShape(24.dp))
            .clickable { onCardClick() }
            .testTag("product_card_${product.id}"),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(158.dp)
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            ) {
                Image(
                    painter = painterResource(id = product.images.first()),
                    contentDescription = product.nameAr,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Top-right favorite button (Start in RTL = TopStart/TopEnd carefully placed)
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.88f))
                        .testTag("fav_${product.id}")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = if (isFavorite) "إزالة من المفضلة" else "إضافة للمفضلة",
                        tint = if (isFavorite) DiscountRed else DeepEspresso,
                        modifier = Modifier.size(19.dp)
                    )
                }

                if (product.discountPercent > 0) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = DiscountRed
                    ) {
                        Text(
                            text = "-${product.discountPercent}%",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = product.nameAr,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    minLines = 2
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        if (product.discountPercent > 0) {
                            Text(
                                text = CurrencyConfig.format(product.discountedPriceSar, currency),
                                style = MaterialTheme.typography.labelLarge,
                                color = GoldDark,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = CurrencyConfig.format(product.priceSar, currency),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    textDecoration = TextDecoration.LineThrough
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(
                                text = CurrencyConfig.format(product.priceSar, currency),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable { onAddToCart() }
                            .testTag("add_cart_${product.id}"),
                        shape = CircleShape,
                        color = GoldAccent
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = "أضف إلى السلة",
                                tint = DeepEspresso,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
