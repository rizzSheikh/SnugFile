package com.droid.snugfile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.droid.snugfile.feature.compress.ui.CompressRoute
import com.droid.snugfile.feature.compress.viewmodel.CompressViewModel
import com.droid.snugfile.ui.theme.SnugFileTheme

class MainActivity : ComponentActivity() {
    private val compressViewModel: CompressViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SnugFileTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    CompressRoute(compressViewModel, onAbout = {}, modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}
