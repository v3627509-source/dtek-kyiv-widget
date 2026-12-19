package com.example.dtekwidget.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.dtekwidget.notify.AlertScheduler
import com.example.dtekwidget.widget.DtekWidget
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL

class SyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun doWork(): Result {
        val urlStr = "http://10.0.2.2:8080/api/schedule"
        return try {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val parsed = json.decodeFromString<ScheduleResponse>(body)
            applicationContext.getSharedPreferences("dtek_cache", Context.MODE_PRIVATE)
                .edit()
                .putString("schedule_json", body)
                .putString("updated_at", parsed.updated_at)
                .apply()

            AlertScheduler.scheduleNext15mAlert(applicationContext, parsed)
            DtekWidget.refreshAll(applicationContext)
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
