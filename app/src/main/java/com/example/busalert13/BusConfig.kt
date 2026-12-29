package com.example.busalert13

object BusConfig {
    val SERVICE_KEY = BuildConfig.BUS_SERVICE_KEY

    const val ROUTE_ID = "120900001"
    const val RESULT_TYPE = "json"

    const val DEFAULT_STOP = 13
    const val TURN_ORD = 29
    const val POLLING_INTERVAL_MS = 5_000L
    const val BUS_LABEL = "동작13"

    // 동작13 왕복 정류소 순서. https://info.koreacharts.com/citybus/seoul/route/120900001/contents.html
    val stops = mapOf(
        1 to "봉현초등학교",
        2 to "봉현초등학교",
        3 to "관악드림타운115동",
        4 to "관악드림타운북문",
        5 to "구암중학교",
        6 to "벽산아파트501동.적십자센터",
        7 to "벽산아파트",
        8 to "국사봉중학교",
        9 to "방범초소",
        10 to "경향렉스빌.롯데캐슬비엔",
        11 to "상도4동약수맨션",
        12 to "밤골.상도역롯데캐슬파크엘",
        13 to "동원베네스트",
        14 to "부강탕",
        15 to "상도브라운스톤",
        16 to "동작구청.동작보건소건강관리청",
        17 to "동작구건강관리청(동작구보건소)",
        18 to "새소망교회",
        19 to "신동아아파트701동앞",
        20 to "신동아관리사무소.영어마루도서관",
        21 to "신동아상가",
        22 to "건영아파트",
        23 to "우성아파트",
        24 to "강남교회.오거리",
        25 to "노량진한국법학교육원",
        26 to "노량진역",
        27 to "노량진수산시장.CTS기독교TV",
        28 to "현대아파트.유한양행",
        29 to "대방역2번출구앞",
        30 to "현대아파트",
        31 to "노량진수산시장.CTS기독교TV",
        32 to "노량진역",
        33 to "노량진신한은행",
        34 to "강남교회.오거리",
        35 to "우성아파트",
        36 to "건영아파트",
        37 to "신동아상가",
        38 to "신동아관리사무소.영어마루도서관",
        39 to "신동아아파트701동앞",
        40 to "새소망교회",
        41 to "상도감리교회.보건소",
        42 to "상도2동주민센터",
        43 to "도시가스.두산아파트",
        44 to "부강탕",
        45 to "동원베네스트",
        46 to "밤골.상도역롯데캐슬파크엘",
        47 to "약수맨션.약수당약국",
        48 to "빌라삼거리.영도교회.약수터",
        49 to "방범초소",
        50 to "국사봉중학교",
        51 to "벽산아파트",
        52 to "적십자센터",
        53 to "구암중학교",
        54 to "관악드림타운북문",
        55 to "관악드림타운115동",
        56 to "동아아파트105동앞",
        57 to "봉천고개.관악현대아파트"
    )

    fun stopName(order: Int) = when (order) {
        1 -> "봉현초등학교①"
        2 -> "봉현초등학교②"
        else -> stops.getValue(order)
    }
}
