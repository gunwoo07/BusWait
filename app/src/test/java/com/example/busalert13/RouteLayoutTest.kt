package com.example.busalert13

import org.junit.Assert.*
import org.junit.Test

class RouteLayoutTest {
    @Test fun allOutboundStopsInTravelOrder() {
        assertEquals((1..29).toList(), routeColumns.flatMap { it.toList() })
        assertEquals(RoutePoint(0f, 0f), routePoint(1))
        assertEquals(RoutePoint(0f, 9f), routePoint(10))
        assertEquals(RoutePoint(1f, 9f), routePoint(11))
        assertEquals(RoutePoint(1f, 0f), routePoint(20))
        assertEquals(RoutePoint(2f, 0f), routePoint(21))
        assertEquals(RoutePoint(2f, 9f), routePoint(29))
        assertEquals(29, (1..29).map { routePoint(it) }.distinct().size)
    }

    @Test fun movingBusFollowsBends() {
        assertEquals(RoutePoint(0.5f, 9.5f), routePoint(10, true))
        assertEquals(RoutePoint(1.5f, -0.5f), routePoint(20, true))
        assertEquals(RoutePoint(1f, 5.5f), routePoint(14, true))
    }

    @Test fun sameStopKeepsEveryVehicleAndExcludesReturnTrip() {
        val buses = (1..4).map { Bus("$it", "test", 14, true) }
        val groups = groupBuses(buses + Bus("return", "test", 44, false), 48f)
        assertEquals(buses, groups.single().buses)
        val adjacent = buses + Bus("next", "test", 15, true)
        assertEquals(2, groupBuses(adjacent, 48f).size)
    }

    @Test fun snapAcrossColumnsAndAtRouteEnds() {
        val grid = StopGrid(110f, 48f)
        for (i in 1..29) {
            val point = routePoint(i)
            assertEquals(i, grid.nearest(point.column * 110 + 8, point.row * 48 - 5))
        }
        assertEquals(10, grid.nearest(40f, 470f))
        assertEquals(11, grid.nearest(70f, 470f))
        assertEquals(20, grid.nearest(140f, -30f))
        assertEquals(21, grid.nearest(190f, -30f))
    }
}

