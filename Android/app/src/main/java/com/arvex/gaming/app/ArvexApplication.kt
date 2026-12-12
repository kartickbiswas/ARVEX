package com.arvex.gaming.app

import android.app.Application

/**
 * Application entry point of ARVEX.
 *
 * It creates the single [AppContainer] in [onCreate], before any Activity exists. The container uses
 * the application context only, so configuration changes and Activity recreation never recreate the
 * dependencies.
 */
class ArvexApplication : Application() {

    /** Application-owned dependencies. Created once for the process. */
    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        // Touch the container so a wiring failure is reported at startup, not on first screen use.
        container
    }
}
