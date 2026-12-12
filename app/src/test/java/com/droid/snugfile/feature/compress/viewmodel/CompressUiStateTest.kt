package com.droid.snugfile.feature.compress.viewmodel

import com.droid.snugfile.core.files.FileKind
import com.droid.snugfile.core.files.PickedFile
import com.droid.snugfile.core.image.CropRect
import com.droid.snugfile.core.limit.FitResult
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class CompressUiStateTest {
    @Test
    fun aNewFileClearsEverythingButTheForm() {
        val old = CompressUiState(
            screen = Screen.Result,
            form = LimitForm(max = "50"),
            crop = CropRect.Full,
            result = FitResult.TooBig(1),
            savedSize = 1,
            error = AppError.SaveFailed,
        )
        val file = PickedFile(File("b.jpg"), "b.jpg", 2, FileKind.Photo)
        assertEquals(CompressUiState(screen = Screen.Limit, file = file, form = LimitForm(max = "50")), old.withFile(file))
    }
}
