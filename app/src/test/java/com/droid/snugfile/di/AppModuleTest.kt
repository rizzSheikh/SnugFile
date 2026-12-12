package com.droid.snugfile.di

import org.junit.Test
import org.koin.test.verify.verify

class AppModuleTest {
    @Test
    fun everyDependencyIsDeclared() {
        appModule.verify()
    }
}
