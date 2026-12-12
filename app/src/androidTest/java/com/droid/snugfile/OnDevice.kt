package com.droid.snugfile

import android.os.Build
import org.junit.Assume.assumeFalse

/** Skips on Robolectric, which imitates neither the PDF renderer nor missing providers. */
fun assumeOnDevice() = assumeFalse(Build.FINGERPRINT == "robolectric")
