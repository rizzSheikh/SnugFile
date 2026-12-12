package com.droid.snugfile.di

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import com.droid.snugfile.feature.compress.viewmodel.Compressor
import kotlinx.coroutines.CoroutineScope
import org.junit.Test
import org.koin.test.verify.verify

class AppModuleTest {
    @Test
    fun everyDependencyIsDeclared() {
        appModule.verify(extraTypes = listOf(Context::class, SavedStateHandle::class, Compressor::class, CoroutineScope::class))
    }
}
