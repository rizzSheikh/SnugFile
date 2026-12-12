package com.droid.snugfile.feature.compress.viewmodel

import com.droid.snugfile.core.files.PickedFile
import com.droid.snugfile.core.image.CropRect
import com.droid.snugfile.core.limit.FitResult
import com.droid.snugfile.core.limit.LimitParse
import com.droid.snugfile.core.limit.SizeRange
import com.droid.snugfile.core.limit.SizeUnit

enum class Screen { Home, Limit, Crop, Working, Result }

enum class AppError { TooLarge, Unreadable, Locked, NoSpace, Memory, FileLost, BadLimit, BadPixels, NotEmpty, SaveFailed, TooManyPages }

data class LimitForm(
    val min: String = "",
    val max: String = "200",
    val unit: SizeUnit = SizeUnit.KB,
    val width: String = "",
    val height: String = "",
)

data class CompressUiState(
    val screen: Screen = Screen.Home,
    val file: PickedFile? = null,
    val form: LimitForm = LimitForm(),
    val crop: CropRect? = null,
    val progress: Pair<Int, Int>? = null,
    val result: FitResult? = null,
    val range: SizeRange? = null,
    val savedSize: Long? = null,
    val error: AppError? = null,
    /** Which message a [AppError.BadLimit] shows. */
    val limitError: LimitParse? = null,
) {
    /** A new file clears everything that belonged to the old one; the typed limit stays. */
    fun withFile(file: PickedFile) = CompressUiState(screen = Screen.Limit, file = file, form = form)
}
