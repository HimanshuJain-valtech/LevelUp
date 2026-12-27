package com.levelup2027

import android.app.Application
import androidx.work.ExistingWorkPolicy
import com.levelup2027.data.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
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
}
