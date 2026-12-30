package com.levelup2027

import android.app.Application
import androidx.work.ExistingWorkPolicy
import com.levelup2027.data.AppContainer
import com.levelup2027.widget.WidgetUpdater
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class LevelUpApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        keepWidgetsCurrent()
        scope.launch {
            container.seed.seedIfNeeded()
            var first = true
            // Books missing jobs at start, then follows every later edit, undo or restore.
            // KEEP at start so that a job which woke the app is not replaced before it runs.
            container.plans.plan
                .map { it.reminders }
                .distinctUntilChanged()
                .collect {
                    val policy = if (first) ExistingWorkPolicy.KEEP else ExistingWorkPolicy.REPLACE
                    first = false
                    container.scheduler.sync(it, policy)
                }
        }
    }

    /** Redraws home screen widgets after changes. The half-hour update covers a new day. */
    private fun keepWidgetsCurrent() {
        scope.launch(Dispatchers.Default) {
            combine(container.life.snapshot, container.settings.flow) { data, settings -> data to settings }
                // A widget fault must never crash the app.
                .catch { }
                .collectLatest {
                    // Several writes in a row lead to one redraw.
                    delay(500)
                    try {
                        WidgetUpdater.updateAll(this@LevelUpApplication, container)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        // The widget keeps what it showed before.
                    }
                }
        }
    }
}
