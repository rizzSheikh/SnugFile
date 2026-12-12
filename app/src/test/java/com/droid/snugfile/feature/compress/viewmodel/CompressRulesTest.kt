package com.droid.snugfile.feature.compress.viewmodel

import com.droid.snugfile.core.files.FileKind
import com.droid.snugfile.core.files.ImportResult
import com.droid.snugfile.core.files.PickedFile
import com.droid.snugfile.core.files.SaveResult
import com.droid.snugfile.core.image.PixelSize
import com.droid.snugfile.core.limit.LimitParse
import com.droid.snugfile.core.limit.SizeRange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File

class CompressRulesTest {
    private val photo = PickedFile(File("a.jpg"), "a.jpg", 5_000_000, FileKind.Photo)
    private val pdf = PickedFile(File("a.pdf"), "a.pdf", 5_000_000, FileKind.Pdf, pages = 101)

    private fun check(file: PickedFile, form: LimitForm) = checkRequest(file, form)

    @Test
    fun aBadLimitSaysWhich() {
        assertEquals(Request.Refused(AppError.BadLimit, LimitParse.MissingMax), check(photo, LimitForm(max = "")))
        assertEquals(Request.Refused(AppError.BadLimit, LimitParse.MinAboveMax), check(photo, LimitForm(min = "300")))
    }

    @Test
    fun pixelSizeMattersOnlyForPhotos() {
        assertEquals(Request.Refused(AppError.BadPixels), check(photo, LimitForm(width = "600")))
        assertEquals(Request.Ok(SizeRange(0, 200_000), PixelSize(6, 4)), check(photo, LimitForm(width = "6", height = "4")))
        assertEquals(Request.Ok(SizeRange(0, 200_000), null), check(pdf.copy(pages = 2), LimitForm(width = "600")))
    }

    @Test
    fun longPdfsAreRefusedOnlyWhenTheyMustBeRebuilt() {
        assertEquals(Request.Refused(AppError.TooManyPages), check(pdf, LimitForm()))
        assertEquals(Request.Ok(SizeRange(0, 6_000_000), null), check(pdf, LimitForm(max = "6000")))
    }

    @Test
    fun everyFailureHasItsMessage() {
        val imports = listOf(
            ImportResult.Unreadable, ImportResult.Locked, ImportResult.NoSpace,
            ImportResult.TooLarge, ImportResult.FileLost, ImportResult.Memory,
        )
        assertEquals(
            listOf(AppError.Unreadable, AppError.Locked, AppError.NoSpace, AppError.TooLarge, AppError.FileLost, AppError.Memory),
            imports.map { it.toError() },
        )
        assertNull(ImportResult.Ok(photo).toError())
        assertEquals(
            listOf(null, AppError.NotEmpty, AppError.NoSpace, AppError.SaveFailed, AppError.SaveFailed),
            listOf(SaveResult.Ok(1), SaveResult.NotEmpty, SaveResult.NoSpace, SaveResult.Mismatch, SaveResult.Failed)
                .map { it.toError() },
        )
    }

    @Test
    fun backGoesOneStepAndDropsTheResult() {
        fun from(screen: Screen) = CompressUiState(screen = screen, savedSize = 1, progress = 1 to 2).afterBack()
        assertEquals(Screen.Home, from(Screen.Limit).screen)
        for (screen in listOf(Screen.Crop, Screen.Working, Screen.Result)) assertEquals(Screen.Limit, from(screen).screen)
        assertEquals(CompressUiState(screen = Screen.Limit), from(Screen.Result))
    }
}
