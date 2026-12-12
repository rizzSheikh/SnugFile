package com.droid.snugfile

import android.os.Build
import org.junit.Assume.assumeFalse

/** Skips on Robolectric, which cannot run the platform PDF renderer. */
fun assumeRealPdfRenderer() = assumeFalse(Build.FINGERPRINT == "robolectric")
