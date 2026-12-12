package com.droid.snugfile.navigation

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.droid.snugfile.core.files.IncomingFiles
import org.koin.compose.koinInject
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.droid.snugfile.feature.about.navigation.aboutDestination
import com.droid.snugfile.feature.about.navigation.navigateToAbout
import com.droid.snugfile.feature.compress.navigation.CompressDestination
import com.droid.snugfile.feature.compress.navigation.compressDestination

@Composable
fun SnugFileNavHost(navController: NavHostController = rememberNavController()) {
    val incoming = koinInject<IncomingFiles>()
    val arrivals by incoming.arrivals.collectAsStateWithLifecycle()
    Scaffold { padding ->
        NavHost(navController, startDestination = CompressDestination, Modifier.padding(padding).consumeWindowInsets(padding)) {
            compressDestination(onAbout = navController::navigateToAbout)
            // Popping to the start is safe against a double tap; a plain pop could empty the stack.
            aboutDestination(onBack = { navController.popBackStack(CompressDestination, inclusive = false) })
        }
        // After NavHost: it sets the graph, and a share that starts the app arrives before that.
        LaunchedEffect(arrivals) {
            if (arrivals != incoming.handled) navController.popBackStack(CompressDestination, inclusive = false)
            incoming.handled = arrivals
        }
    }
}
