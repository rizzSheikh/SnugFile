package com.droid.snugfile.di

import com.droid.snugfile.feature.about.aboutModule
import com.droid.snugfile.feature.compress.compressModule
import org.koin.dsl.module

val appModule = module {
    includes(compressModule, aboutModule)
}
