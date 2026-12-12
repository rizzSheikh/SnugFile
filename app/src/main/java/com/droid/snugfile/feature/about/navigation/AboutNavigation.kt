package com.droid.snugfile.feature.about.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navOptions
import kotlinx.serialization.Serializable

@Serializable
data object AboutDestination

fun NavController.navigateToAbout() = navigate(AboutDestination, navOptions { launchSingleTop = true })

fun NavGraphBuilder.aboutDestination(onBack: () -> Unit) {
    composable<AboutDestination> { AboutRoute(onBack) }
}
