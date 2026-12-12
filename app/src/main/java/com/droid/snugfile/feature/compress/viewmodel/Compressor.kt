package com.droid.snugfile.feature.compress.viewmodel

import com.droid.snugfile.core.image.CropRect
import com.droid.snugfile.core.image.PixelSize
import com.droid.snugfile.core.image.compressPhoto
import com.droid.snugfile.core.limit.FitResult
import com.droid.snugfile.core.limit.SizeRange
import com.droid.snugfile.core.pdf.compressPdf
import java.io.File

/** The slow, platform-bound work; replaced in unit tests. */
interface Compressor {
    fun photo(source: File, range: SizeRange, crop: CropRect?, pixels: PixelSize?, checkCancelled: () -> Unit): FitResult
    fun pdf(source: File, range: SizeRange, onPage: (page: Int, count: Int) -> Unit): FitResult
}

object PlatformCompressor : Compressor {
    override fun photo(source: File, range: SizeRange, crop: CropRect?, pixels: PixelSize?, checkCancelled: () -> Unit) =
        compressPhoto(source, range, crop, pixels, checkCancelled)

    override fun pdf(source: File, range: SizeRange, onPage: (page: Int, count: Int) -> Unit) =
        compressPdf(source, range, onPage = onPage)
}
