package ai.nobodywho.starter.ui

import ai.nobodywho.starter.ui.screens.AudioScreen
import ai.nobodywho.starter.ui.screens.ChatScreen
import ai.nobodywho.starter.ui.screens.DecisionScreen
import ai.nobodywho.starter.ui.screens.EmbeddingsScreen
import ai.nobodywho.starter.ui.screens.MoreScreen
import ai.nobodywho.starter.ui.screens.RagScreen
import ai.nobodywho.starter.ui.screens.VisionScreen
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController

private enum class AppTab(val route: String, val label: String, val icon: ImageVector) {
    Chat("chat", "Chat", Icons.Outlined.ChatBubbleOutline),
    Vision("vision", "Vision", Icons.Outlined.Visibility),
    Audio("audio", "Audio", Icons.Outlined.GraphicEq),
    More("more_tab", "More", Icons.Outlined.MoreHoriz),
}

private object Routes {
    const val MORE = "more"
    const val EMBEDDINGS = "embeddings"
    const val RAG = "rag"
    const val DECISION = "decision"
}

@Composable
fun StarterApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    Scaffold(
        bottomBar = {
            NavigationBar {
                AppTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true,
                        onClick = {
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(tab.icon, contentDescription = null) },
                        label = { Text(tab.label) },
                    )
                }
            }
        },
        // Each screen draws its own top app bar (and status bar inset).
        contentWindowInsets = WindowInsets(0),
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AppTab.Chat.route,
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        ) {
            composable(AppTab.Chat.route) { ChatScreen() }
            composable(AppTab.Vision.route) { VisionScreen() }
            composable(AppTab.Audio.route) { AudioScreen() }
            navigation(startDestination = Routes.MORE, route = AppTab.More.route) {
                composable(Routes.MORE) {
                    MoreScreen(
                        onOpenEmbeddings = { navController.navigate(Routes.EMBEDDINGS) },
                        onOpenRag = { navController.navigate(Routes.RAG) },
                        onOpenDecision = { navController.navigate(Routes.DECISION) },
                    )
                }
                composable(Routes.EMBEDDINGS) { EmbeddingsScreen(onBack = navController::popBackStack) }
                composable(Routes.RAG) { RagScreen(onBack = navController::popBackStack) }
                composable(Routes.DECISION) { DecisionScreen(onBack = navController::popBackStack) }
            }
        }
    }
}
