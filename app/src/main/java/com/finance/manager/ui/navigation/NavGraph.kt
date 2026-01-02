package com.finance.manager.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.finance.manager.ui.screens.*
import com.finance.manager.ui.screens.auth.LoginScreen
import com.finance.manager.ui.screens.auth.RegisterScreen

@Composable
fun NavGraph(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    startDestination: String = Screen.Home.route
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        // авторизація
        composable(route = "login") {
            LoginScreen(
                onNavigateToRegister = {
                    navController.navigate("register")
                },
                onLoginSuccess = {
                    // переходимо на головну та очищаємо стек авторизації
                    navController.navigate(Screen.Home.route) {
                        popUpTo("login") { inclusive = true }
                    }
                }
            )
        }

        // реєстрація
        composable(route = "register") {
            RegisterScreen(
                onNavigateToLogin = {
                    navController.popBackStack()
                },
                onRegisterSuccess = {
                    // переходимо на головну та очищаємо стек авторизації
                    navController.navigate(Screen.Home.route) {
                        popUpTo("register") { inclusive = true }
                    }
                }
            )
        }

        // головна сторінка
        composable(route = Screen.Home.route) {
            HomeScreen()
        }

        // транзакції
        composable(route = Screen.Transactions.route) {
            TransactionsScreen()
        }

        // статистика
        composable(route = Screen.Statistics.route) {
            StatisticsScreen()
        }

        // профіль
        composable(route = Screen.Profile.route) {
            ProfileScreen(
                onLogout = {
                    // при виході переходимо на логін та очищаємо весь стек
                    navController.navigate("login") {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        // рахунки
        composable(route = Screen.Accounts.route) {
            AccountsScreen()
        }

        // бюджети
        composable(route = Screen.Budgets.route) {
            BudgetsScreen()
        }

        // інші екрани додамо пізніше (адмін панель)
    }
}
