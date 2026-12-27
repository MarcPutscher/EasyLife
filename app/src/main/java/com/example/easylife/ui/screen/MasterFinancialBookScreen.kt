package com.example.easylife.ui.screen

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

sealed class BottomNavItem(val route: String, val title: String, val icon: ImageVector) {
    object Home : BottomNavItem("home", "Home", Icons.Default.Home)
    object Balance : BottomNavItem("balance", "Bilanz", Icons.Default.AccountBalance)
    object Compare : BottomNavItem("compare", "Vergleichen", Icons.Default.CompareArrows)
    object Trashcan : BottomNavItem("trashcan", "Papierkorb", Icons.Default.Delete)
    object Settings : BottomNavItem("settings", "Einstellungen", Icons.Default.Settings)
}

@Composable
fun MasterFinancialBookScreen() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val bottomNavItems = listOf(
        BottomNavItem.Home,
        BottomNavItem.Balance,
        BottomNavItem.Compare,
        BottomNavItem.Trashcan,
        BottomNavItem.Settings
    )

    val showBottomBar = bottomNavItems.any { it.route == currentRoute }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomNavItems.forEach { item ->
                        NavigationBarItem(
                            selected = currentRoute == item.route,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(item.icon, contentDescription = item.title) },
                            label = { Text(item.title) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = BottomNavItem.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            // 1. Home Screen
            composable("home") {
                TransaktionenScreen(
                    onOpenToDo = { navController.navigate("todo") }
                )
            }

            // 2. Add Item Screen
            composable(
                route = "add_item?transaktionId={transaktionId}&orderId={orderId}",
                arguments = listOf(
                    navArgument("transaktionId") {
                        type = NavType.StringType
                        nullable = true
                    },
                    navArgument("orderId") {
                        type = NavType.StringType
                        nullable = true
                    }
                )
            ) {
                AddItemScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onOpenAddOrder = { txId, orderId ->
                        val route = "add_order?transaktionId=${txId ?: ""}&orderId=${orderId ?: ""}"
                        navController.navigate(route)
                    }
                )
            }

            // 3. Add Order Screen
            composable(
                route = "add_order?transaktionId={transaktionId}&orderId={orderId}",
                arguments = listOf(
                    navArgument("transaktionId") {
                        type = NavType.StringType
                        nullable = true
                    },
                    navArgument("orderId") {
                        type = NavType.StringType
                        nullable = true
                    }
                )
            ) {
                AddOrderScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            // 4. Edit Item Screen (Single transaction)
            composable(
                route = "edit_item/{transaktionId}",
                arguments = listOf(
                    navArgument("transaktionId") { type = NavType.IntType }
                )
            ) {
                EditItemScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            // 5. Edit Item With Order Screen (Recurring series)
            composable(
                route = "edit_item_with_order/{transaktionId}/{orderId}/{editId}",
                arguments = listOf(
                    navArgument("transaktionId") { type = NavType.IntType },
                    navArgument("orderId") { type = NavType.IntType },
                    navArgument("editId") { type = NavType.IntType }
                )
            ) {
                EditItemWithOrderScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onOpenEditOrder = { txId, orderId, editId ->
                        navController.navigate("edit_order/$txId/$orderId/$editId")
                    }
                )
            }

            // 6. Edit Order Screen
            composable(
                route = "edit_order/{transaktionId}/{orderId}/{editId}",
                arguments = listOf(
                    navArgument("transaktionId") { type = NavType.IntType },
                    navArgument("orderId") { type = NavType.IntType },
                    navArgument("editId") { type = NavType.IntType }
                )
            ) {
                EditOrderScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            // 7. Balance Screen
            composable("balance") {
                BalanceScreen(
                    onOpenProfileManager = {
                        navController.navigate("manage_categories_profiles?tab=1")
                    }
                )
            }

            // 8. Compare Screen
            composable("compare") {
                CompareScreen(
                    onOpenProfileManager = {
                        navController.navigate("manage_categories_profiles?tab=1")
                    }
                )
            }

            // 9. Trashcan Screen
            composable("trashcan") {
                TrashcanScreen()
            }

            // 10. Settings Screen
            composable("settings") {
                SettingsScreen(
                    onOpenStylingColor = { navController.navigate("styling_color") },
                    onOpenCategoriesAndProfiles = { tab ->
                        navController.navigate("manage_categories_profiles?tab=$tab")
                    },
                    onOpenToDo = { navController.navigate("todo") }
                )
            }

            // 11. Styling Color Screen
            composable("styling_color") {
                StylingColorScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            // 12. Kategorien & Bilanzprofile Verwaltung
            composable(
                route = "manage_categories_profiles?tab={tab}",
                arguments = listOf(
                    navArgument("tab") {
                        type = NavType.IntType
                        defaultValue = 0
                    }
                )
            ) { backStackEntry ->
                val tab = backStackEntry.arguments?.getInt("tab") ?: 0
                CategoryAndBalanceProfileScreen(
                    initialTab = tab,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            // 13. To-Do Verwaltung
            composable("todo") {
                ToDoScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }
    }
}
