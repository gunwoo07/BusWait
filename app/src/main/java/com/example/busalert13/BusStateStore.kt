package com.example.busalert13

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import java.time.LocalTime
import java.time.format.DateTimeFormatter

data class Fleet(val positions: List<Bus> = emptyList(), val time: String? = null, val failed: Boolean = false) {
    // 회차 직후 위치는 종점 통과 판정에만 이용한다.
    val buses = positions.filter { it.outbound }
}
data class Watch(
    val mode: BusWatchMode = BusWatchMode.IDLE,
    val targetId: String? = null,
    val plate: String? = null,
    val alarm: String? = null
)

// Activity와 Service는 같은 프로세스에서 실행되며 서비스 종료 시 감시 상태도 초기화한다.
object BusStateStore {
    val fleet = MutableStateFlow(Fleet())
    val watch = MutableStateFlow(Watch())
    private val client = BusApiClient()
    val stopOrder = MutableStateFlow(BusConfig.DEFAULT_STOP)

    private fun prefs(context: Context) =
        context.getSharedPreferences("alarm_range", Context.MODE_PRIVATE)

    fun loadStop(context: Context) {
        val settings = prefs(context)
        // 기존 사용자는 마지막 구간의 시작 정류장을 이어서 사용한다.
        val previous = settings.getInt("start", BusConfig.DEFAULT_STOP)
        stopOrder.value = settings.getInt("stop", previous)
            .takeIf { it in 1..BusConfig.TURN_ORD } ?: BusConfig.DEFAULT_STOP
    }

    fun saveStop(context: Context, order: Int) {
        require(order in 1..BusConfig.TURN_ORD)
        prefs(context).edit { putInt("stop", order) }
        stopOrder.value = order
        if (watch.value.mode == BusWatchMode.MONITORING) requestRefresh()
    }

    private val requests = Channel<Unit>(Channel.CONFLATED)
    val refreshing = MutableStateFlow(false)

    fun requestRefresh() {
        if (!refreshing.value) requests.trySend(Unit)
    }

    suspend fun waitForRefresh(interval: Long) {
        withTimeoutOrNull(interval) { requests.receive() }
    }

    suspend fun refresh(): Fleet {
        refreshing.value = true
        return try {
            fetch().also { fleet.value = it }
        } finally {
            refreshing.value = false
        }
    }

    private suspend fun fetch(): Fleet {
        val snapshot = withContext(Dispatchers.IO) {
            try {
                val buses = client.positions()
                Fleet(buses, LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")))
            } catch (_: Exception) {
                Fleet(failed = true)
            }
        }

        return snapshot
    }
}



