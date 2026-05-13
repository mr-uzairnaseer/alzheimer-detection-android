package com.uzairnaseer.alzheimer.ui.navigation

sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object Login : Screen("login")
    object Register : Screen("register")
    object Home : Screen("home")
    object Upload : Screen("upload")
    object Result : Screen("result/{predictionId}") {
        fun createRoute(predictionId: String) = "result/$predictionId"
    }
}
