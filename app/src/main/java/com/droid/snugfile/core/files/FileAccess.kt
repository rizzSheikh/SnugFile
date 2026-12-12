package com.droid.snugfile.core.files

import android.content.Intent
import com.droid.snugfile.core.limit.SizeRange
import java.io.File

/** The file work the view model needs; URIs are text so that unit tests can stand in for [FileStore]. */
interface FileAccess {
    suspend fun import(uri: String): ImportResult
    suspend fun save(bytes: ByteArray, target: String, range: SizeRange): SaveResult
    suspend fun cache(bytes: ByteArray, name: String): File
    suspend fun shareIntent(bytes: ByteArray, name: String, kind: FileKind): Intent?
}
