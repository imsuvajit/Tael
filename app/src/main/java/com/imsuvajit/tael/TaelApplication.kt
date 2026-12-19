package com.imsuvajit.tael

import android.app.Application
import androidx.work.Configuration

class TaelApplication : Application(), Configuration.Provider {
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().build()
}
