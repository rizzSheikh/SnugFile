package com.droid.snugfile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.droid.snugfile.feature.about.ui.AboutRoute
import com.droid.snugfile.feature.about.viewmodel.AboutViewModel
import com.droid.snugfile.feature.compress.ui.CompressRoute
import com.droid.snugfile.feature.compress.viewmodel.CompressViewModel
import com.droid.snugfile.ui.theme.SnugFileTheme

class MainActivity : ComponentActivity() {
    private val compressViewModel: CompressViewModel by viewModels()

    private val aboutViewModel: AboutViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SnugFileTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    var showAbout by rememberSaveable { mutableStateOf(false) }
                    val modifier = Modifier.padding(innerPadding)
                    if (showAbout) AboutRoute(aboutViewModel, onBack = { showAbout = false }, modifier = modifier)
                    else CompressRoute(compressViewModel, onAbout = { showAbout = true }, modifier = modifier)
                }
            }
        }
    }
}
