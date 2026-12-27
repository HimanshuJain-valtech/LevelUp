package com.levelup2027.ui.more

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.levelup2027.data.AppContainer
import com.levelup2027.data.BodyMetric
import com.levelup2027.domain.MetricType
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HealthAccess(val available: Boolean, val granted: Int, val wanted: Int)

class HealthViewModel(private val container: AppContainer) : ViewModel() {
    private val health = container.health
    private val dao = container.db.lifeDao()

    val permissions: Set<String> = health.reader.permissions
    val lastResult = health.lastResult

    private val accessState = MutableStateFlow<HealthAccess?>(null)
    val access: StateFlow<HealthAccess?> = accessState.asStateFlow()

    val weights: StateFlow<List<BodyMetric>> = dao.bodyMetrics()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun refresh() {
        viewModelScope.launch {
            val available = health.reader.isAvailable()
            val granted = if (available) {
                try {
                    health.reader.granted().intersect(permissions).size
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    0
                }
            } else {
                0
            }
            accessState.value = HealthAccess(available, granted, permissions.size)
        }
    }

    fun sync() {
        health.syncInBackground()
    }

    fun addWeight(date: Long, kg: Double) {
        viewModelScope.launch { container.life.addMetric(date, MetricType.WEIGHT_KG, kg) }
    }

    fun delete(metric: BodyMetric) {
        viewModelScope.launch { container.life.deleteMetric(metric) }
    }
}
