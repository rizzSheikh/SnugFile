package com.droid.snugfile

import android.app.Application
import com.droid.snugfile.di.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class SnugFileApp : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@SnugFileApp)
            modules(appModule)
        }
    }
}
