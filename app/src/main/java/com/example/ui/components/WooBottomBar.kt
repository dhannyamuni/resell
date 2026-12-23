package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import com.example.data.model.WooNavTab
import com.example.ui.theme.WooPurple

@Composable
fun WooBottomBar(
    selectedTab: WooNavTab,
    cartItemCount: Int,
    onTabSelected: (WooNavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationBar(
        modifier = modifier.testTag("woo_bottom_bar"),
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = Dp(8f)
    ) {
        WooNavTab.values().forEach { tab ->
            val isSelected = tab == selectedTab
            val icon = when (tab) {
                WooNavTab.CATEGORY -> if (isSelected) Icons.Filled.GridView else Icons.Outlined.GridView
                WooNavTab.WISHLIST -> if (isSelected) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder
                WooNavTab.HOME -> if (isSelected) Icons.Filled.Home else Icons.Outlined.Home
                WooNavTab.CART -> if (isSelected) Icons.Filled.ShoppingCart else Icons.Outlined.ShoppingCart
                WooNavTab.PROFILE -> if (isSelected) Icons.Filled.Person else Icons.Outlined.Person
            }

            NavigationBarItem(
                selected = isSelected,
                onClick = { onTabSelected(tab) },
                label = {
                    Text(
                        text = tab.title,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                },
                icon = {
                    if (tab == WooNavTab.CART && cartItemCount > 0) {
                        BadgedBox(
                            badge = {
                                Badge(
                                    containerColor = Color(0xFFFE2060)
                                ) {
                                    Text(
                                        text = if (cartItemCount > 99) "99+" else cartItemCount.toString(),
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        ) {
                            Icon(imageVector = icon, contentDescription = tab.title)
                        }
                    } else {
                        Icon(imageVector = icon, contentDescription = tab.title)
                    }
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = WooPurple,
                    selectedTextColor = WooPurple,
                    indicatorColor = WooPurple.copy(alpha = 0.14f),
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
            )
        }
    }
}
