package com.ledger.app

import android.Manifest
import android.app.*
import android.appwidget.*
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.*
import com.ledger.app.data.*
import com.ledger.app.util.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.HiltAndroidApp
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.*
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object StorageModule {
    @Provides @Singleton
    fun database(@ApplicationContext context: Context) = LedgerDatabase.open(context)
}

@HiltAndroidApp
class LedgerApp : Application() {
    @Inject lateinit var repository: dagger.Lazy<LedgerRepository>
    override fun onCreate() {
        super.onCreate()
        val task = PeriodicWorkRequestBuilder<LedgerWorker>(24,TimeUnit.HOURS)
            .setInitialDelay(1, TimeUnit.HOURS).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork("daily", ExistingPeriodicWorkPolicy.KEEP,task)
    }
}

class LedgerWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context,params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val context = applicationContext
            val repo = (context as LedgerApp).repository.get()
            val settings = UserPreferences(context)
            repo.repeatDue(System.currentTimeMillis())
            val totals = repo.people.totals()
            LedgerWidget.render(context, totals)
            if(settings.reminders && totals.any { it.balance != 0L && it.due != null && it.due <= System.currentTimeMillis() }) {
                notifyDue(context,settings.hindi)
            }
            if(settings.backup) BackupUtil.saveLocal(context, BackupUtil.snapshot(repo.db))
            Result.success()
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { if(runAttemptCount < 3) Result.retry() else Result.failure() }
    }
    private fun notifyDue(context: Context, hindi: Boolean) {
        if(Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context,Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED) return
        val manager = context.getSystemService(NotificationManager::class.java)
        if(Build.VERSION.SDK_INT >= 26) manager.createNotificationChannel(
            NotificationChannel("dues","Payment reminders",NotificationManager.IMPORTANCE_DEFAULT))
        manager.notify(20,NotificationCompat.Builder(context,"dues").setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Ledger").setContentText(if(hindi) "भुगतान की तारीख आ गई है" else "You have payments due")
            .setAutoCancel(true).setContentIntent(launchIntent(context)).build())
    }
}

private fun launchIntent(context: Context) = PendingIntent.getActivity(context,0,
    Intent(context,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

class LedgerWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val result = goAsync()
        val app = context.applicationContext as LedgerApp
        CoroutineScope(Dispatchers.IO).launch {
            try { render(app,app.repository.get().people.totals()) }
            catch (e: Exception) { render(app,emptyList()) }
            finally { result.finish() }
        }
    }
    companion object {
        fun render(context: Context, totals: List<PersonWithBalance>) {
            val settings = UserPreferences(context)
            val views = RemoteViews(context.packageName,R.layout.widget)
            val caption = if(settings.lock || settings.hidden || totals.isEmpty()) {
                if(settings.hindi) "लेजर खोलें" else "Open Ledger"
            } else {
                val label = if(settings.hindi) "शुद्ध शेष" else "Net balance"
                "$label   ${Formatting.amount(totals.sumOf { it.balance })}"
            }
            views.setTextViewText(R.id.summary,caption)
            views.setOnClickPendingIntent(R.id.summary,launchIntent(context))
            AppWidgetManager.getInstance(context).updateAppWidget(ComponentName(context, LedgerWidget::class.java),views)
        }
    }
}
