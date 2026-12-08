package com.sggg5.wereadvr.platform

import android.app.Application
import com.pico.spatial.ui.foundation.dsl.launch
import com.sggg5.wereadvr.mainApp

class SpatialApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        launch(::mainApp)
    }
}
