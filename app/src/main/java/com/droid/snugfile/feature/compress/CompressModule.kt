package com.droid.snugfile.feature.compress

import com.droid.snugfile.feature.compress.viewmodel.CompressViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val compressModule = module {
    viewModel { CompressViewModel(get(), get(), get()) }
}
