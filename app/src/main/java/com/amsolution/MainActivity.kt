package com.amsolution

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.amsolution.ui.screens.backtest.BacktestScreen
import com.amsolution.ui.screens.editor.BlockEditorScreen
import com.amsolution.ui.screens.editor.ScratchEditorScreen
import com.amsolution.ui.screens.market.MarketScreen
import com.amsolution.ui.screens.home.HomeScreen
import com.amsolution.ui.theme.AMSolutionTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AMSolutionTheme {
                AMSolutionApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AMSolutionApp() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    // 바텀 내비게이션 표시 여부
    val showBottomBar = currentDestination?.route in listOf(
        AMRoutes.HOME, AMRoutes.MARKET
    )

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomNavItems.forEach { item ->
                        NavigationBarItem(
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label) },
                            selected = currentDestination?.hierarchy?.any { it.route == item.route } == true,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AMRoutes.HOME,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(AMRoutes.HOME) {
                HomeScreen(
                    onCreateNew = { navController.navigate(AMRoutes.EDITOR) },
                    onEditAlgorithm = { id -> navController.navigate("${AMRoutes.EDITOR}/$id") },
                    onBacktest = { id -> navController.navigate("${AMRoutes.BACKTEST}/$id") },
                    onMarket = { navController.navigate(AMRoutes.MARKET) }
                )
            }
            composable(AMRoutes.EDITOR) {
                ScratchEditorScreen(
                    algorithmId = null,
                    onBack = { navController.popBackStack() },
                    onBacktest = { id -> navController.navigate("${AMRoutes.BACKTEST}/$id") }
                )
            }
            composable(
                route = "${AMRoutes.EDITOR}/{algorithmId}",
                arguments = listOf(navArgument("algorithmId") { type = NavType.StringType })
            ) { backStackEntry ->
                ScratchEditorScreen(
                    algorithmId = backStackEntry.arguments?.getString("algorithmId"),
                    onBack = { navController.popBackStack() },
                    onBacktest = { id -> navController.navigate("${AMRoutes.BACKTEST}/$id") }
                )
            }
            composable(
                route = "${AMRoutes.BACKTEST}/{algorithmId}",
                arguments = listOf(navArgument("algorithmId") { type = NavType.StringType })
            ) { backStackEntry ->
                BacktestScreen(
                    algorithmId = backStackEntry.arguments?.getString("algorithmId") ?: "",
                    onBack = { navController.popBackStack() }
                )
            }
            composable(AMRoutes.MARKET) {
                MarketScreen(
                    onPostClick = { /* 상세 화면 이동 */ },
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}

object AMRoutes {
    const val HOME = "home"
    const val EDITOR = "editor"
    const val BACKTEST = "backtest"
    const val MARKET = "market"
}

data class BottomNavItem(
    val route: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val label: String
)

val bottomNavItems = listOf(
    BottomNavItem(AMRoutes.HOME, Icons.Default.Home, "홈"),
    BottomNavItem(AMRoutes.MARKET, Icons.Default.Store, "마켓")
)
