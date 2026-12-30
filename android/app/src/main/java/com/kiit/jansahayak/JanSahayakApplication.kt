
package com.kiit.jansahayak

import android.app.Application
import com.kiit.jansahayak.core.di.AppContainer

class JanSahayakApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        AppContainer.initialize(this)
    }
}
