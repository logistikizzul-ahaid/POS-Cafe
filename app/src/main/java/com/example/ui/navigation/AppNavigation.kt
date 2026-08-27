package com.example.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.history.TransactionHistoryScreen
import com.example.ui.pos.PosScreen
import com.example.ui.products.ProductManagementScreen
import com.example.ui.reports.ReportsScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.stock.StockManagementScreen
import com.example.ui.theme.GeometricBorder
import com.example.ui.theme.GeometricCard
import com.example.ui.theme.GeometricSurface
import com.example.ui.theme.MetroCobalt
import com.example.ui.theme.MetroCrimson
import com.example.ui.viewmodel.PosViewModel

enum class NavDestination(
    val title: String,
    val icon: ImageVector
) {
    POS("Kasir", Icons.Default.PointOfSale),
    HISTORY("Riwayat", Icons.Default.History),
    PRODUCTS("Menu", Icons.Default.RestaurantMenu),
    STOCK("Stok", Icons.Default.Inventory),
    REPORTS("Laporan", Icons.Default.Assessment),
    SETTINGS("Pengaturan", Icons.Default.Settings)
}

@Composable
fun AppNavigation(
    viewModel: PosViewModel,
    modifier: Modifier = Modifier
) {
    var currentDestination by remember { mutableStateOf(NavDestination.POS) }
    val cartItems by viewModel.cartItems.collectAsState()
    val totalCartCount = cartItems.sumOf { it.quantity }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isLandscape = maxWidth > maxHeight

        if (isLandscape) {
            // LANDSCAPE: Side NavigationRail on the left for maximum horizontal space
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = GeometricSurface,
                    contentColor = Color.White,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    NavDestination.values().forEach { destination ->
                        val isSelected = currentDestination == destination
                        NavigationRailItem(
                            selected = isSelected,
                            onClick = { currentDestination = destination },
                            icon = {
                                if (destination == NavDestination.POS && totalCartCount > 0) {
                                    BadgedBox(
                                        badge = {
                                            Badge(
                                                containerColor = MetroCrimson,
                                                contentColor = Color.White
                                            ) {
                                                Text("$totalCartCount")
                                            }
                                        }
                                    ) {
                                        Icon(destination.icon, contentDescription = destination.title)
                                    }
                                } else {
                                    Icon(destination.icon, contentDescription = destination.title)
                                }
                            },
                            label = {
                                Text(
                                    text = destination.title,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = Color.White,
                                selectedTextColor = Color.White,
                                indicatorColor = MetroCobalt,
                                unselectedIconColor = Color.White.copy(alpha = 0.50f),
                                unselectedTextColor = Color.White.copy(alpha = 0.50f)
                            )
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (currentDestination) {
                        NavDestination.POS -> PosScreen(viewModel = viewModel)
                        NavDestination.HISTORY -> TransactionHistoryScreen(viewModel = viewModel)
                        NavDestination.PRODUCTS -> ProductManagementScreen(viewModel = viewModel)
                        NavDestination.STOCK -> StockManagementScreen(viewModel = viewModel)
                        NavDestination.REPORTS -> ReportsScreen(viewModel = viewModel)
                        NavDestination.SETTINGS -> SettingsScreen(viewModel = viewModel)
                    }
                }
            }
        } else {
            // PORTRAIT: Bottom Navigation Bar
            Scaffold(
                bottomBar = {
                    NavigationBar(
                        containerColor = GeometricSurface,
                        contentColor = Color.White
                    ) {
                        NavDestination.values().forEach { destination ->
                            val isSelected = currentDestination == destination
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = { currentDestination = destination },
                                icon = {
                                    if (destination == NavDestination.POS && totalCartCount > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge(
                                                    containerColor = MetroCrimson,
                                                    contentColor = Color.White
                                                ) {
                                                    Text("$totalCartCount")
                                                }
                                            }
                                        ) {
                                            Icon(destination.icon, contentDescription = destination.title)
                                        }
                                    } else {
                                        Icon(destination.icon, contentDescription = destination.title)
                                    }
                                },
                                label = {
                                    Text(
                                        text = destination.title,
                                        fontSize = 10.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Color.White,
                                    selectedTextColor = Color.White,
                                    indicatorColor = MetroCobalt,
                                    unselectedIconColor = Color.White.copy(alpha = 0.50f),
                                    unselectedTextColor = Color.White.copy(alpha = 0.50f)
                                )
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (currentDestination) {
                        NavDestination.POS -> PosScreen(viewModel = viewModel)
                        NavDestination.HISTORY -> TransactionHistoryScreen(viewModel = viewModel)
                        NavDestination.PRODUCTS -> ProductManagementScreen(viewModel = viewModel)
                        NavDestination.STOCK -> StockManagementScreen(viewModel = viewModel)
                        NavDestination.REPORTS -> ReportsScreen(viewModel = viewModel)
                        NavDestination.SETTINGS -> SettingsScreen(viewModel = viewModel)
                    }
                }
            }
        }
    }
}

