package dev.prasad.ctdou

import android.app.Application
import dev.prasad.ctdou.di.AppContainer

class CtdouApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
