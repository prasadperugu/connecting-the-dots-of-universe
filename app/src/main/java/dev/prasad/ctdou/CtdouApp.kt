package dev.prasad.ctdou

import android.app.Application
import dev.prasad.ctdou.di.AppContainer

class CtdouApp : Application() {
    val container = AppContainer()
}