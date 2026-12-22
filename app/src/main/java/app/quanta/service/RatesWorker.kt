package app.quanta.service

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import app.quanta.quanta
import java.util.concurrent.TimeUnit

/** Keeps currency rates fresh once a day (when online), and checks for app updates. */
class RatesWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val c = applicationContext.quanta
        runCatching { c.updater.checkIfDue() }
        val ok = runCatching { c.currency.refreshIfStale() }.getOrDefault(false)
        return if (ok) Result.success() else Result.retry()
    }

    companion object {
        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<RatesWorker>(12, TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork("rates", ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
