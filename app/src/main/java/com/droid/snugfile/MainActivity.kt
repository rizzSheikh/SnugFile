package com.droid.snugfile

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.droid.snugfile.core.files.IncomingFiles
import com.droid.snugfile.core.files.sharedUri
import org.koin.android.ext.android.inject
import com.droid.snugfile.navigation.SnugFileNavHost
import com.droid.snugfile.ui.theme.SnugFileTheme

class MainActivity : ComponentActivity() {
    private val incoming: IncomingFiles by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // A recreated activity, or one reopened from recents, has already handled its intent.
        if (savedInstanceState == null && intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY == 0) receive(intent)
        setContent {
            SnugFileTheme { SnugFileNavHost() }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        receive(intent)
    }

    private fun receive(intent: Intent) {
        sharedUri(intent)?.let(incoming::offer)
    }
}
