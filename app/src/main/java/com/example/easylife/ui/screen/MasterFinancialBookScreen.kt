package com.example.easylife.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.easylife.ui.components.AppStartupUpdateChecker
import com.example.easylife.ui.components.IncomingSharedReceiptOverlay

/** Unteres ContentPadding für scrollbare Listen, damit das letzte Item vollständig über die schwebende BottomBar gescrollt & angetippt werden kann. */
val FloatingBottomBarListPadding = 108.dp

/** Unterer Abstand für FABs & Snackbars direkt oberhalb der schwebenden BottomBar. */
val FloatingBottomBarOverlayOffset = 84.dp

sealed class BottomNavItem(val route: String, val title: String, val icon: ImageVector) {
    object Home : BottomNavItem("home", "Home", Icons.Default.Home)
    object Balance : BottomNavItem("balance", "Bilanz", Icons.Default.AccountBalance)
    object Compare : BottomNavItem("compare", "Vergleich", Icons.AutoMirrored.Filled.CompareArrows)
    object Trashcan : BottomNavItem("trashcan", "Papierkorb", Icons.Default.Delete)
    object Settings : BottomNavItem("settings", "Optionen", Icons.Default.Settings)
}

@Composable
fun MasterFinancialBookScreen() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val pendingWidgetAction by com.example.easylife.data.util.WidgetLaunchBridge.pendingAction.collectAsState()

    LaunchedEffect(pendingWidgetAction) {
        if (pendingWidgetAction != null && currentRoute != BottomNavItem.Home.route) {
            navController.navigate(BottomNavItem.Home.route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val bottomNavItems = listOf(
        BottomNavItem.Home,
        BottomNavItem.Balance,
        BottomNavItem.Compare,
        BottomNavItem.Trashcan,
        BottomNavItem.Settings
    )

    val showBottomBar = bottomNavItems.any { it.route == currentRoute }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        // Volle Bildschirmhöhe bis ganz nach unten – Listen laufen nahtlos hinter der schwebenden Pill-Bar durch
        // Kurze Übergangszeiten (110 ms / 80 ms statt 700 ms Standard-Crossfade) für sofortigen Seitenwechsel
        NavHost(
            navController = navController,
            startDestination = BottomNavItem.Home.route,
            enterTransition = { fadeIn(animationSpec = tween(durationMillis = 110)) },
            exitTransition = { fadeOut(animationSpec = tween(durationMillis = 80)) },
            popEnterTransition = { fadeIn(animationSpec = tween(durationMillis = 110)) },
            popExitTransition = { fadeOut(animationSpec = tween(durationMillis = 80)) },
            modifier = Modifier.fillMaxSize()
        ) {
            composable("home") {
                TransaktionenScreen()
            }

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

            composable("balance") {
                BalanceScreen(
                    onOpenProfileManager = {
                        navController.navigate("manage_categories_profiles?tab=1")
                    }
                )
            }

            composable("compare") {
                CompareScreen(
                    onOpenProfileManager = {
                        navController.navigate("manage_categories_profiles?tab=1")
                    }
                )
            }

            composable("trashcan") {
                TrashcanScreen()
            }

            composable("settings") {
                SettingsScreen(
                    onOpenStylingColor = { navController.navigate("styling_color") },
                    onOpenCategoriesAndProfiles = { tab ->
                        navController.navigate("manage_categories_profiles?tab=$tab")
                    },
                    onOpenHelpGuide = { navController.navigate("help_guide") },
                    onOpenBetaFeature = { route -> navController.navigate(route) }
                )
            }

            composable("beta_fixed_costs") {
                FixedCostsScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onEditOrder = { txId, orderPrefix ->
                        navController.navigate("add_order?transaktionId=$txId&orderId=$orderPrefix")
                    }
                )
            }

            composable("beta_spending_insights") {
                SpendingInsightsScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable("beta_receipt_archive") {
                ReceiptArchiveScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable("beta_widget_quick_actions") {
                WidgetAndQuickBookingScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onApplyTemplateToHome = {
                        navController.navigate(BottomNavItem.Home.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }

            composable("beta_privacy_security") {
                PrivacySecurityScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable("beta_automation_settings") {
                AutomationSettingsScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable("help_guide") {
                HelpGuideScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToRoute = { targetRoute ->
                        val isBottomTab = bottomNavItems.any { it.route == targetRoute }
                        if (isBottomTab) {
                            navController.navigate(targetRoute) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        } else {
                            navController.navigate(targetRoute) {
                                launchSingleTop = true
                            }
                        }
                    }
                )
            }

            composable("styling_color") {
                StylingColorScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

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
        }

        // Schwebende Pill-Navigationsleiste als nahtloses Overlay am unteren Rand
        if (showBottomBar) {
            FloatingPillBottomBar(
                items = bottomNavItems,
                currentRoute = currentRoute,
                onSelect = { item ->
                    navController.navigate(item.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        // Automatische, lautlose Update-Prüfung einmalig beim App-Start
        AppStartupUpdateChecker()

        // Eingehende digitale Kassenbons aus anderen Apps ("Teilen -> EasyLife" / "Öffnen mit")
        IncomingSharedReceiptOverlay(
            onNavigateToHome = {
                if (currentRoute != BottomNavItem.Home.route) {
                    navController.navigate(BottomNavItem.Home.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }
        )
    }
}

@Composable
private fun FloatingPillBottomBar(
    items: List<BottomNavItem>,
    currentRoute: String?,
    onSelect: (BottomNavItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = MaterialTheme.colorScheme.background

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        bgColor.copy(alpha = 0.55f),
                        bgColor.copy(alpha = 0.92f)
                    )
                )
            )
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
            shadowElevation = 10.dp,
            tonalElevation = 4.dp,
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val isSelected = currentRoute == item.route
                    FloatingNavTabItem(
                        item = item,
                        isSelected = isSelected,
                        onClick = { onSelect(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingNavTabItem(
    item: BottomNavItem,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val pillColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            Color.Transparent
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "navPillColor"
    )
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "navContentColor"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (isSelected) 1.12f else 0.96f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "navIconScale"
    )
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(22.dp))
            .background(pillColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            .padding(
                horizontal = if (isSelected) 14.dp else 10.dp,
                vertical = 9.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = item.icon,
            contentDescription = item.title,
            tint = contentColor,
            modifier = Modifier
                .size(22.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                }
        )

        AnimatedVisibility(
            visible = isSelected,
            enter = fadeIn() + expandHorizontally(),
            exit = fadeOut() + shrinkHorizontally()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
