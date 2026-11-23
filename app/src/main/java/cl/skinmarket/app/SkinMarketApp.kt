package cl.skinmarket.app

import android.app.Application
import cl.skinmarket.app.di.AppContainer

class SkinMarketApp : Application() {
    private var dependencies: AppContainer? = null
    val container: AppContainer
        get() = dependencies ?: AppContainer(this).also { dependencies = it }

    fun reconnect() {
        dependencies = AppContainer(this)
    }
}
