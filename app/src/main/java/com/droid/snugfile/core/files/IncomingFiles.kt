package com.droid.snugfile.core.files

import kotlinx.coroutines.flow.MutableStateFlow

/** A file shared in from another app, waiting for the view model to take it. */
class IncomingFiles {
    val pending = MutableStateFlow<String?>(null)

    /** Counts shares, so the navigation can return to the screen that shows them. */
    val arrivals = MutableStateFlow(0)

    /** The last count the navigation acted on; a recreated screen must not repeat it. */
    var handled = 0

    fun offer(uri: String) {
        pending.value = uri
        arrivals.value++
    }
}
