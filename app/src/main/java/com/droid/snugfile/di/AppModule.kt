package com.droid.snugfile.di

import com.droid.snugfile.core.files.FileStore
import com.droid.snugfile.core.files.IncomingFiles
import com.droid.snugfile.feature.about.aboutModule
import com.droid.snugfile.feature.compress.compressModule
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val appModule = module {
    includes(compressModule, aboutModule)
    singleOf(::FileStore)
    singleOf(::IncomingFiles)
}
