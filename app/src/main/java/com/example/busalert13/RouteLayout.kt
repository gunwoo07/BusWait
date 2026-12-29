package com.example.busalert13

// 열마다 진행 방향이 바뀐다. 마지막 열은 종점까지 간격을 균등하게 늘린다.
val routeColumns = listOf(1..10, 11..20, 21..BusConfig.TURN_ORD)

data class RoutePoint(val column: Float, val row: Float)

fun routePoint(order: Int, moving: Boolean = false): RoutePoint {
    val col = routeColumns.indexOfFirst { order in it }
    val range = routeColumns[col]
    if (moving && order == range.last && col < routeColumns.lastIndex) {
        return RoutePoint(col + 0.5f, if (col == 0) 9.5f else -0.5f)
    }
    val delta = if (moving && order < range.last) 0.5f else 0f
    val row = (order - range.first + delta) * 9f / (range.last - range.first)
    return RoutePoint(col.toFloat(), if (col == 1) 9f - row else row)
}

data class BusGroup(val point: RoutePoint, val buses: List<Bus>)

// 인접한 두 아이콘의 터치 영역이 겹치면 한 곳에서 차량을 선택하도록 한다.
fun groupBuses(buses: List<Bus>, rowHeight: Float): List<BusGroup> {
    val groups = mutableListOf<BusGroup>()
    for (bus in buses.filter { it.outbound }.sortedBy { it.order }) {
        val point = routePoint(bus.order, !bus.stopped)
        val index = groups.indexOfFirst {
            it.point.column == point.column && kotlin.math.abs(it.point.row - point.row) * rowHeight < 47.9f
        }
        if (index < 0) groups.add(BusGroup(point, listOf(bus)))
        else groups[index] = groups[index].copy(buses = groups[index].buses + bus)
    }
    return groups
}

// 노선 전체를 기준으로 드래그한 손잡이와 가장 가까운 정류장을 찾는다.
class StopGrid(private val columnWidth: Float, private val rowHeight: Float) {
    private val points = (1..BusConfig.TURN_ORD).associateWith { routePoint(it) }

    fun nearest(x: Float, y: Float): Int = points.minBy { (_, point) ->
        val dx = x - point.column * columnWidth
        val dy = y - point.row * rowHeight
        dx * dx + dy * dy
    }.key
}
