package com.droid.snugfile.core.files

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import androidx.core.content.IntentCompat

/** The file shared by [intent]. Only content URIs: a file:// one could point at this app's own private files. */
fun sharedUri(intent: Intent): String? {
    if (intent.action != Intent.ACTION_SEND) return null
    val uri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
    return uri?.takeIf { it.scheme == ContentResolver.SCHEME_CONTENT }?.toString()
}
