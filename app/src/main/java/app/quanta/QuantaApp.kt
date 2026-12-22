package app.quanta

import android.app.Application
import android.content.Context
import app.quanta.calc.Calculator
import app.quanta.data.CurrencyRepo
import app.quanta.data.QuantaDatabase
import app.quanta.data.SettingsStore
import app.quanta.service.Notifications
import app.quanta.service.RatesWorker
import app.quanta.update.Updater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class QuantaApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        Notifications.createChannels(this)
        container = AppContainer(this)
        RatesWorker.schedule(this)
    }
}

/** Simple manual dependency container. */
class AppContainer(val appContext: Context) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val settings = SettingsStore(appContext)
    val database: QuantaDatabase = QuantaDatabase.build(appContext)
    val history = database.history()
    val currency = CurrencyRepo(appContext)
    val calculator = Calculator(appContext, history, { settings.settings.value }, scope)
    val updater = Updater(appContext)
}

val Context.quanta: AppContainer
    get() = (applicationContext as QuantaApp).container
