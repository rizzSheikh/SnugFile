package com.droid.snugfile.feature.compress.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

@Serializable
data object CompressDestination

fun NavGraphBuilder.compressDestination(onAbout: () -> Unit) {
    composable<CompressDestination> { CompressRoute(onAbout) }
}
