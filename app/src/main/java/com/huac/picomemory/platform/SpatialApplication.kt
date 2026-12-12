package com.huac.picomemory.platform

import android.app.Application
import com.pico.spatial.ui.foundation.dsl.launch
import com.huac.picomemory.mainApp

class SpatialApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        launch(::mainApp)
    }
}
