package com.example.picointerior.p83c4a91e.platform

import android.app.Application
import com.pico.spatial.ui.foundation.dsl.launch
import com.example.picointerior.p83c4a91e.mainApp

class SpatialApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        launch(::mainApp)
    }
}
