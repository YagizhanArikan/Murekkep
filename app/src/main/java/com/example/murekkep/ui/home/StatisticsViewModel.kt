package com.example.murekkep.ui.home

import android.database.sqlite.SQLiteException
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.murekkep.data.repository.StatisticsRepository
import com.example.murekkep.data.repository.StatisticsSnapshot
import com.example.murekkep.logic.WeekStatistics
import com.example.murekkep.logic.calculateWeek
import com.example.murekkep.logic.localStudyDay
import com.example.murekkep.logic.localStudyMinute
import com.example.murekkep.logic.mondayOf
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn

internal data class StatisticsClock(val today: Long, val minuteOfDay: Int)

internal sealed interface StatisticsState {
    val selectedDay: Long
    val clock: StatisticsClock

    data class Loading(override val selectedDay: Long, override val clock: StatisticsClock) : StatisticsState
    data class Error(override val selectedDay: Long, override val clock: StatisticsClock) : StatisticsState
    data class Ready(
        override val selectedDay: Long,
        override val clock: StatisticsClock,
        val week: WeekStatistics
    ) : StatisticsState
}

private sealed interface WeekLoad {
    data object Loading : WeekLoad
    data class Failed(val monday: Long) : WeekLoad
    data class Loaded(val monday: Long, val snapshot: StatisticsSnapshot) : WeekLoad
}

private const val SELECTED_DAY = "statistics_selected_day"

@OptIn(ExperimentalCoroutinesApi::class)
internal class StatisticsViewModel(
    repository: StatisticsRepository,
    private val savedState: SavedStateHandle
) : ViewModel() {
    private val clock = MutableStateFlow(readClock())
    private val selected = savedState.getStateFlow<Long?>(SELECTED_DAY, savedState.get<Long>("day"))
    private val retries = MutableStateFlow(0)
    private val selection = combine(selected, clock) { requested, current ->
        requested?.coerceAtMost(current.today) ?: current.today
    }
    private val weekLoad = combine(selection.map(::mondayOf).distinctUntilChanged(), retries) { monday, _ -> monday }
        .flatMapLatest { monday ->
            repository.observeWeek(monday)
                .map<StatisticsSnapshot, WeekLoad> { WeekLoad.Loaded(monday, it) }
                .onStart { emit(WeekLoad.Loading) }
                .catch { error ->
                    if (error !is SQLiteException && error !is IOException) throw error
                    emit(WeekLoad.Failed(monday))
                }
        }

    val state = combine(selection, clock, weekLoad) { day, current, loaded ->
        val monday = mondayOf(day)
        when {
            loaded is WeekLoad.Loaded && loaded.monday == monday -> StatisticsState.Ready(
                day, current, calculateWeek(monday, current.today, loaded.snapshot.blocks, loaded.snapshot.records)
            )
            loaded is WeekLoad.Failed && loaded.monday == monday -> StatisticsState.Error(day, current)
            else -> StatisticsState.Loading(day, current)
        }
    }.flowOn(Dispatchers.Default).stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        StatisticsState.Loading(selected.value?.coerceAtMost(clock.value.today) ?: clock.value.today, clock.value)
    )

    fun selectDay(day: Long) {
        val today = clock.value.today
        savedState[SELECTED_DAY] = day.coerceAtMost(today).takeUnless { it == today }
    }

    fun refreshClock() {
        clock.value = readClock()
    }

    fun retry() {
        retries.value++
    }
}

internal fun readClock(): StatisticsClock {
    val now = System.currentTimeMillis()
    return StatisticsClock(localStudyDay(now), localStudyMinute(now))
}
