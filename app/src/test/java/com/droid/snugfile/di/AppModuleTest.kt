package com.droid.snugfile.di

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import org.junit.Test
import org.koin.test.verify.verify

class AppModuleTest {
    @Test
    fun everyDependencyIsDeclared() {
        appModule.verify(extraTypes = listOf(Context::class, SavedStateHandle::class))
    }
}
