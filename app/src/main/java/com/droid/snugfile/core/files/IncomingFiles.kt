package com.droid.snugfile.core.files

import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow

/** A file shared in from another app, waiting for the view model to take it. */
class IncomingFiles {
    val pending = MutableStateFlow<Uri?>(null)

    /** Counts shares, so the navigation can return to the screen that shows them. */
    val arrivals = MutableStateFlow(0)

    fun offer(uri: Uri) {
        pending.value = uri
        arrivals.value++
    }
}
