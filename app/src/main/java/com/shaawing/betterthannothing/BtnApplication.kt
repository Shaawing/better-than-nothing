package com.shaawing.betterthannothing

import android.app.Application
import com.shaawing.betterthannothing.data.AppContainer

class BtnApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
