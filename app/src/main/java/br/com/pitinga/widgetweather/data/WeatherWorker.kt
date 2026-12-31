package br.com.pitinga.widgetweather.data

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import br.com.pitinga.widgetweather.widget.SixDayWidgetProvider
import br.com.pitinga.widgetweather.widget.WeatherWidgetProvider
import java.util.concurrent.TimeUnit

class WeatherWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val repo = WeatherRepository(applicationContext)
        val weekendResult = repo.fetchAndCache()
        val sixDayResult = repo.fetchAndCacheSixDay()
        WeatherWidgetProvider.updateAllWidgets(applicationContext)
        SixDayWidgetProvider.updateAllWidgets(applicationContext)
        return if (weekendResult.isSuccess || sixDayResult.isSuccess) Result.success() else Result.retry()
    }

    companion object {
        private const val PERIODIC_WORK_NAME = "weather_periodic_sync"
        private const val ONETIME_WORK_NAME = "weather_manual_sync"
        private const val PREFS_NAME = "weather_sync_prefs"
        private const val KEY_INTERVAL_MINUTES = "refresh_interval_minutes"
        const val DEFAULT_INTERVAL_MINUTES = 60L

        val INTERVAL_OPTIONS: List<Pair<Long, String>> = listOf(
            15L to "15 minutos",
            30L to "30 minutos",
            60L to "1 hora (padrão)",
            120L to "2 horas",
            360L to "6 horas",
            0L to "Somente manual"
        )

        fun getRefreshIntervalMinutes(context: Context): Long {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return prefs.getLong(KEY_INTERVAL_MINUTES, DEFAULT_INTERVAL_MINUTES)
        }

        fun setRefreshIntervalMinutes(context: Context, minutes: Long) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putLong(KEY_INTERVAL_MINUTES, minutes).apply()
            schedulePeriodic(context, forceUpdate = true)
        }

        fun formatShortInterval(minutes: Long): String = when (minutes) {
            0L -> "Manual"
            15L -> "15 min"
            30L -> "30 min"
            60L -> "1 hora"
            120L -> "2 horas"
            360L -> "6 horas"
            else -> "${minutes} min"
        }

        fun schedulePeriodic(context: Context, forceUpdate: Boolean = false) {
            val minutes = getRefreshIntervalMinutes(context)
            val wm = WorkManager.getInstance(context)
            if (minutes <= 0L) {
                wm.cancelUniqueWork(PERIODIC_WORK_NAME)
                return
            }
            val safeMinutes = minutes.coerceAtLeast(15L)
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<WeatherWorker>(safeMinutes, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()
            val policy = if (forceUpdate) {
                ExistingPeriodicWorkPolicy.UPDATE
            } else {
                ExistingPeriodicWorkPolicy.KEEP
            }
            wm.enqueueUniquePeriodicWork(PERIODIC_WORK_NAME, policy, request)
        }

        fun enqueueRefreshNow(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = OneTimeWorkRequestBuilder<WeatherWorker>()
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                ONETIME_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }
}
