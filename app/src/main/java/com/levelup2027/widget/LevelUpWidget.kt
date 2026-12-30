package com.levelup2027.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import com.levelup2027.LevelUpApplication
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** The home screen widget. The system calls it when one is added and every half hour. */
class LevelUpWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val app = context.applicationContext as LevelUpApplication
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try {
                WidgetUpdater.updateAll(app, app.container)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // The widget keeps what it showed before.
            } finally {
                pending.finish()
            }
        }
    }
}
