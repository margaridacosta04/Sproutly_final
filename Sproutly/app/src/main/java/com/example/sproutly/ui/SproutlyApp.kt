package com.example.sproutly.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.*
import com.example.sproutly.Session
import com.example.sproutly.network.UserRemote
import com.example.sproutly.ui.components.*

private sealed class BottomItem(
    val route: String,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    object Home : BottomItem("home", "Início", Icons.Default.Home)
    object Ranking : BottomItem("ranking", "Ranking", Icons.Default.Star)
    object Notifications : BottomItem("notifications", "Notificações", Icons.Default.Notifications)
    object Profile : BottomItem("profile", "Perfil", Icons.Default.Person)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SproutlyApp(currentUser: UserRemote?) {
    val navController = rememberNavController()

    LaunchedEffect(currentUser?.id) {
        if (currentUser != null && currentUser.id > 0) {
            Session.userId = currentUser.id
            Session.userName = currentUser.name
            Session.userEmail = currentUser.email
            Session.userRole = currentUser.role
        }
    }

    val items = listOf(
        BottomItem.Home,
        BottomItem.Ranking,
        BottomItem.Notifications,
        BottomItem.Profile
    )

    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    val isLoggedIn = Session.userId > 0
    val showBottomBar = isLoggedIn && currentRoute in items.map { it.route }
    val startDest = if (isLoggedIn) "home" else "login"

    Scaffold(
        bottomBar = { if (showBottomBar) BottomBar(navController, items) }
    ) { padding ->
        AppNavHost(
            navController = navController,
            startDestination = startDest,
            modifier = Modifier.padding(padding),
            onLoggedOut = {
                Session.clear()
                navController.navigate("login") {
                    popUpTo(0) { inclusive = true }
                    launchSingleTop = true
                }
            }
        )
    }
}

@Composable
private fun BottomBar(
    navController: NavHostController,
    items: List<BottomItem>
) {
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    NavigationBar {
        items.forEach { item ->
            NavigationBarItem(
                selected = currentRoute == item.route,
                onClick = {
                    navController.navigate(item.route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = { Icon(item.icon, contentDescription = item.label) },
                label = { Text(item.label) }
            )
        }
    }
}

@Composable
private fun AppNavHost(
    navController: NavHostController,
    startDestination: String,
    modifier: Modifier = Modifier,
    onLoggedOut: () -> Unit
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {

        // ---------------- AUTH ----------------
        composable("login") {
            LoginScreen(
                onLoginSuccess = { user ->
                    Session.userId = user.id
                    Session.userName = user.name
                    Session.userEmail = user.email
                    Session.userRole = user.role

                    navController.navigate("home") {
                        popUpTo("login") { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onGoRegister = { navController.navigate("register") }
            )
        }

        composable("register") {
            RegisterScreen(
                onRegistered = { navController.popBackStack() },
                onBack = { navController.popBackStack() }
            )
        }

        // ---------------- APP (tabs) ----------------
        composable("home") {
            val u = UserRemote(
                Session.userId,
                Session.userName,
                Session.userEmail,
                Session.userRole.ifBlank { "USER" }
            )

            HomeScreen(
                currentUser = u,
                onAddClick = { navController.navigate("create_garden") },
                onGardenClick = { id -> navController.navigate("garden_detail/$id") }
            )
        }

        composable("ranking") {
            val u = UserRemote(Session.userId, Session.userName, Session.userEmail, Session.userRole.ifBlank { "USER" })
            RankingScreen(currentUser = u)
        }

        composable("notifications") {
            NotificationsScreen()
        }

        composable("profile") {
            val u = UserRemote(Session.userId, Session.userName, Session.userEmail, Session.userRole.ifBlank { "USER" })
            ProfileScreen(
                currentUser = u,
                onLogout = onLoggedOut
            )
        }

        // ✅ CREATE GARDEN: aqui é CreateGardenScreen, não GardenDetailRoute
        composable("create_garden") {
            val u = UserRemote(Session.userId, Session.userName, Session.userEmail, Session.userRole.ifBlank { "USER" })
            CreateGardenScreen(
                currentUser = u,
                navController = navController
            )
        }

        // ✅ GARDEN DETAIL: chama GardenDetailRoute (porque renomeaste)
        composable("garden_detail/{gardenId}") { entry ->
            val u = UserRemote(Session.userId, Session.userName, Session.userEmail, Session.userRole.ifBlank { "USER" })
            val gardenId = entry.arguments?.getString("gardenId")?.toIntOrNull() ?: 0

            GardenDetailRoute(
                navController = navController,
                gardenId = gardenId,
                currentUser = u
            )
        }
    }
}
