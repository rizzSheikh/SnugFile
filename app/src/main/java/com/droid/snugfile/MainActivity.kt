package com.droid.snugfile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.droid.snugfile.navigation.SnugFileNavHost
import com.droid.snugfile.ui.theme.SnugFileTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SnugFileTheme { SnugFileNavHost() }
        }
    }
}
