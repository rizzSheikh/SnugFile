package com.droid.snugfile.feature.compress.ui

import com.droid.snugfile.core.files.FileKind
import com.droid.snugfile.core.files.PickedFile
import java.io.File

/** Fake values for previews and the sample flow. Nothing here touches a real file. */
internal object SampleData {
    val photo = PickedFile(File("sample.jpg"), "IMG_2041.jpg", 3_400_000, FileKind.Photo, widthPx = 3000, heightPx = 4000)
    val pdf = PickedFile(File("sample.pdf"), "passport_scan.pdf", 2_100_000, FileKind.Pdf, pages = 5)
}
