package com.uzairnaseer.alzheimer.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.uzairnaseer.alzheimer.ui.screens.auth.LoginScreen
import com.uzairnaseer.alzheimer.ui.screens.auth.RegisterScreen
import com.uzairnaseer.alzheimer.ui.screens.home.HomeScreen
import com.uzairnaseer.alzheimer.ui.screens.result.ResultScreen
import com.uzairnaseer.alzheimer.ui.screens.splash.SplashScreen
import com.uzairnaseer.alzheimer.ui.screens.upload.UploadScreen

@Composable
fun NavGraph(navController: NavHostController) {
    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route
    ) {
        composable(Screen.Splash.route) {
            SplashScreen(onNext = {
                navController.navigate(Screen.Login.route) {
                    popUpTo(Screen.Splash.route) { inclusive = true }
                }
            })
        }
        composable(Screen.Login.route) {
            LoginScreen(
                onNavigateToRegister = { navController.navigate(Screen.Register.route) },
                onLoginSuccess = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                }
            )
        }
        composable(Screen.Register.route) {
            RegisterScreen(
                onNavigateToLogin = { navController.popBackStack() },
                onRegisterSuccess = { navController.popBackStack() }
            )
        }
        composable(Screen.Home.route) {
            HomeScreen(
                onNavigateToUpload = { navController.navigate(Screen.Upload.route) },
                onNavigateToResult = { id -> navController.navigate(Screen.Result.createRoute(id)) },
                onLogout = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                }
            )
        }
        composable(Screen.Upload.route) {
            UploadScreen(
                onNavigateBack = { navController.popBackStack() },
                onUploadSuccess = { id ->
                    navController.navigate(Screen.Result.createRoute(id)) {
                        popUpTo(Screen.Upload.route) { inclusive = true }
                    }
                }
            )
        }
        composable(Screen.Result.route) { backStackEntry ->
            val id = backStackEntry.arguments?.getString("predictionId") ?: ""
            ResultScreen(
                predictionId = id,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
