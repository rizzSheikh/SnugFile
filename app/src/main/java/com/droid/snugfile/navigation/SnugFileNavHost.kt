package com.droid.snugfile.navigation

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.droid.snugfile.feature.about.navigation.aboutDestination
import com.droid.snugfile.feature.about.navigation.navigateToAbout
import com.droid.snugfile.feature.compress.navigation.CompressDestination
import com.droid.snugfile.feature.compress.navigation.compressDestination

@Composable
fun SnugFileNavHost(navController: NavHostController = rememberNavController()) {
    Scaffold { padding ->
        NavHost(navController, startDestination = CompressDestination, Modifier.padding(padding).consumeWindowInsets(padding)) {
            compressDestination(onAbout = navController::navigateToAbout)
            // Popping to the start is safe against a double tap; a plain pop could empty the stack.
            aboutDestination(onBack = { navController.popBackStack(CompressDestination, inclusive = false) })
        }
    }
}
