package com.finance.manager.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector

// навігаційна структура додатку
sealed class Screen(val route: String) {
    // екран авторизації
    object Auth : Screen("auth")

    // головна сторінка
    object Home : Screen("home")

    // список транзакцій
    object Transactions : Screen("transactions")

    // рахунки користувача
    object Accounts : Screen("accounts")

    // статистика та графіки
    object Statistics : Screen("statistics")

    // управління бюджетами
    object Budgets : Screen("budgets")

    // профіль користувача
    object Profile : Screen("profile")

    // панель адміністратора
    object AdminPanel : Screen("admin_panel")
}

// елементи нижньої навігації
sealed class BottomNavItem(
    val screen: Screen,
    val title: String,
    val icon: ImageVector
) {
    object Home : BottomNavItem(
        screen = Screen.Home,
        title = "Головна",
        icon = Icons.Filled.Home
    )

    object Transactions : BottomNavItem(
        screen = Screen.Transactions,
        title = "Транзакції",
        icon = Icons.Filled.List
    )

    object Statistics : BottomNavItem(
        screen = Screen.Statistics,
        title = "Статистика",
        icon = Icons.Filled.BarChart
    )

    object Profile : BottomNavItem(
        screen = Screen.Profile,
        title = "Профіль",
        icon = Icons.Filled.Person
    )
}

// список всіх елементів нижньої навігації
val bottomNavItems = listOf(
    BottomNavItem.Home,
    BottomNavItem.Transactions,
    BottomNavItem.Statistics,
    BottomNavItem.Profile
)
