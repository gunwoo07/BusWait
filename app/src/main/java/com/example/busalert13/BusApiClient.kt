package com.example.busalert13

import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class BusApiClient {
    fun positions(): List<Bus> {
        val url = Uri.parse("http://ws.bus.go.kr/api/rest/buspos/getBusPosByRtid")
            .buildUpon()
            .appendQueryParameter("ServiceKey", BusConfig.SERVICE_KEY)
            .appendQueryParameter("busRouteId", BusConfig.ROUTE_ID)
            .appendQueryParameter("resultType", BusConfig.RESULT_TYPE)
            .build()
        val connection = URL(url.toString()).openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = 7000
            connection.readTimeout = 7000
            connection.useCaches = false
            check(connection.responseCode in 200..299)
            parse(connection.inputStream.bufferedReader().use { it.readText() })
        } finally {
            connection.disconnect()
        }
    }

    internal fun parse(text: String): List<Bus> {
        val root = JSONObject(text)
        val result = root.optJSONObject("ServiceResult") ?: root
        val code = result.getJSONObject("msgHeader").getString("headerCd")
        if (code == "4") return emptyList()
        check(code == "0")
        val items = when (val raw = result.getJSONObject("msgBody").opt("itemList")) {
            null, JSONObject.NULL -> return emptyList()
            is JSONObject -> listOf(raw)
            is JSONArray -> List(raw.length()) { raw.getJSONObject(it) }
            else -> error("차량 목록 형식 오류")
        }
        return items.mapNotNull { item ->
            if (item.optString("isrunyn") == "0") return@mapNotNull null
            val id = item.optString("vehId").trim()
            val order = item.optInt("sectOrd")
            if (id.isBlank() || id == "null" || id == "0" || order !in BusConfig.stops)
                return@mapNotNull null
            val plate = item.optString("plainNo").takeUnless { it.isBlank() || it == "null" }
            val stopped = when (item.optString("stopFlag")) {
                "1" -> true
                "0" -> false
                else -> return@mapNotNull null
            }
            Bus(id, plate ?: "차량 $id", order, stopped)
        }.distinctBy { it.id }.sortedBy { it.order }
            .also { check(it.isNotEmpty() || items.all { row -> row.optString("isrunyn") == "0" }) }
    }
}


