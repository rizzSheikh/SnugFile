package com.droid.snugfile.core.files

import android.content.Intent
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SharedUriTest {
    private fun send(uri: String?, action: String = Intent.ACTION_SEND) =
        Intent(action).apply { if (uri != null) putExtra(Intent.EXTRA_STREAM, Uri.parse(uri)) }

    @Test
    fun onlySharedContentUrisAreAccepted() {
        assertEquals("content://a/1", sharedUri(send("content://a/1")))
        assertNull(sharedUri(send("file:///data/data/com.droid.snugfile/x")))
        assertNull(sharedUri(send(null)))
        assertNull(sharedUri(send("content://a/1", Intent.ACTION_VIEW)))
    }
}
