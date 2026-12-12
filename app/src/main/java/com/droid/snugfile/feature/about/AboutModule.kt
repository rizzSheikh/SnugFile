package com.droid.snugfile.feature.about

import com.droid.snugfile.feature.about.viewmodel.AboutViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val aboutModule = module {
    viewModelOf(::AboutViewModel)
}
