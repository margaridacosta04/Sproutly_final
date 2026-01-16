package com.example.sproutly.utils

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.vector.ImageVector

data class BottomNavItem(val label: String, val icon: ImageVector, val route: String)

object SproutlyDestinations {
    const val LOGIN_ROUTE = "login"
    const val REGISTER_ROUTE = "register"
    const val HOME_ROUTE = "home"
    const val CREATE_GARDEN_ROUTE = "create_garden"
    const val RANKING_ROUTE = "ranking"
    const val PROFILE_ROUTE = "profile"
    const val NOTIFICATIONS_ROUTE = "notifications" // NOVA ROTA

    val bottomNavItems = listOf(
        BottomNavItem("Início", Icons.Default.Home, HOME_ROUTE),
        BottomNavItem("Ranking", Icons.Default.Star, RANKING_ROUTE),
        BottomNavItem("Perfil", Icons.Default.Person, PROFILE_ROUTE)
    )
}