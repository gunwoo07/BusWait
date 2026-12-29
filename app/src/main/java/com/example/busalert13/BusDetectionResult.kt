package com.example.busalert13

data class Bus(val id: String, val plate: String, val order: Int, val stopped: Boolean) {
    val outbound get() = order < BusConfig.TURN_ORD || (order == BusConfig.TURN_ORD && stopped)

    val location: String get() {
        val here = BusConfig.stops.getValue(order)
        val next = BusConfig.stops[order + 1]
        return when {
            stopped -> "$here 정차 중"
            next == null -> "$here 부근"
            else -> "$here → $next"
        }
    }
}

data class BusDetectionResult(val bus: Bus, val stop: Int) {
    val locationText get() = bus.location
    fun toAlarmMessage(): String {
        val name = BusConfig.stopName(stop)
        return if (bus.order == stop && bus.stopped) {
            "동작13이 $name 정류장에 정차했어요."
        } else {
            "동작13이 $name 정류장을 통과했어요.\n$locationText"
        }
    }
}

// 화면의 마지막 위치는 비교 기준으로만 쓰고, 새로 조회한 위치로 도착을 확인한다.
class PassageDetector(private val targetId: String, initial: List<Bus> = emptyList()) {
    private var previous = initial.find { it.id == targetId }
    private var alertedStop: Int? = null

    fun observe(positions: List<Bus>, stop: Int): BusDetectionResult? {
        val current = positions.find { it.id == targetId } ?: return null
        val before = previous
        previous = current
        if (current.order < stop || alertedStop != stop) alertedStop = null
        if (alertedStop == stop) return null

        val stoppedHere = current.order == stop && current.stopped
        val approaching = before != null && before.outbound &&
            (before.order < stop || (before.order == stop && before.stopped))
        if (!stoppedHere && !(approaching && current.order >= stop)) return null

        alertedStop = stop
        return BusDetectionResult(current, stop)
    }
}
