package com.example.busalert13

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.zIndex

private val Blue = Color(0xFF165EDF)
internal fun routeColumn(width: Dp, scale: Float) = maxOf(width / 3, 100.dp * scale.coerceAtLeast(1f))

internal fun stopLabel(order: Int, column: Dp, scale: Float): String {
    if ((column - 38.dp).value / scale < 78f) {
        if (order == 15) return "상도브라운"
        if (order == 27) return "수산시장"
    }
    return names[order - 1]
}

private val names = listOf(
    "봉현초교①", "봉현초교②", "드림115동", "드림북문", "구암중학교",
    "적십자센터", "벽산아파트", "국사봉중", "방범초소", "경향렉스빌",
    "약수맨션", "밤골", "동원베네스트", "부강탕", "상도브라운스톤",
    "동작구청", "동작구보건소", "새소망교회", "신동아701동", "신동아관리소",
    "신동아상가", "건영아파트", "우성아파트", "강남교회", "한국법학원",
    "노량진역", "노량진수산시장", "현대아파트", "대방역"
)

@Composable
fun RouteMap(buses: List<Bus>, selected: String?, alarm: Boolean, track: (Bus) -> Unit, stop: () -> Unit,
             stationOrder: Int, picking: Boolean, onStation: (Int) -> Unit) {
    val measurer = rememberTextMeasurer()
    var choices by remember { mutableStateOf(emptyList<String>()) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val scale = LocalDensity.current.fontScale
        val column = routeColumn(maxWidth, scale)
        val step = ((maxHeight - 136.dp) / 9).coerceIn(40.dp, 54.dp)
        val labelWidth = column - 38.dp
        val height = step * 9 + 136.dp
        val groups = groupBuses(buses, step.value)
        fun x(p: RoutePoint) = 24.dp + column * p.column
        fun y(p: RoutePoint) = when (p.row) {
            -0.5f -> 24.dp
            9.5f -> height - 32.dp
            else -> 64.dp + step * p.row
        }
        // 손잡이가 이동해도 좌표계와 제스처는 그대로 유지한다.
        val currentStation by rememberUpdatedState(stationOrder)
        val update by rememberUpdatedState(onStation)
        var dragged by remember { mutableIntStateOf(0) }
        val gesture = if (!picking) Modifier else Modifier.pointerInput(column, step) {
            val grid = StopGrid(column.toPx(), step.toPx())
            val origin = Offset(24.dp.toPx(), 64.dp.toPx())
            awaitEachGesture {
                val down = awaitFirstDown()
                val touch = down.position - origin
                val initial = currentStation
                val start = routePoint(initial)
                val center = Offset(column.toPx() * start.column, step.toPx() * start.row)
                if ((touch - center).getDistance() > 20.dp.toPx()) return@awaitEachGesture
                down.consume()
                dragged = initial
                try {
                    val complete = drag(down.id) { change ->
                        change.consume()
                        val p = center + (change.position - down.position)
                        val next = grid.nearest(p.x, p.y)
                        if (next != dragged) {
                            dragged = next
                            update(next)
                        }
                    }
                    if (!complete) update(initial)
                } finally {
                    dragged = 0
                }
            }
        }
        Box(Modifier.align(Alignment.Center).verticalScroll(rememberScrollState()).horizontalScroll(rememberScrollState())
            .size(column * 3, height).then(gesture)) {
            Canvas(Modifier.fillMaxSize()) {
                fun pos(p: RoutePoint) = Offset(x(p).toPx(), y(p).toPx())
                fun station(i: Int) = pos(routePoint(i))
                val bend = 40.dp.toPx()
                for (i in 1 until BusConfig.TURN_ORD) {
                    val from = station(i)
                    val to = station(i + 1)
                    val tint = Green
                    val stroke = 4.dp.toPx()
                    if (from.x == to.x) {
                        drawLine(tint, from, to, stroke, cap = StrokeCap.Round)
                    } else {
                        val turnY = pos(routePoint(i, true)).y
                        val path = Path().apply {
                            moveTo(from.x, from.y)
                            quadraticTo(from.x, turnY, from.x + bend, turnY)
                            lineTo(to.x - bend, turnY)
                            quadraticTo(to.x, turnY, to.x, to.y)
                        }
                        drawPath(path, tint, style = Stroke(stroke, cap = StrokeCap.Round))
                    }
                }
                for (order in 1..BusConfig.TURN_ORD) {
                    val p = station(order)
                    val tint = if (order == stationOrder) Orange else Green
                    val terminal = order == 1 || order == BusConfig.TURN_ORD || order == stationOrder
                    drawCircle(tint, if (terminal) 9.dp.toPx() else 6.dp.toPx(), p)
                    drawCircle(Color.White, if (terminal) 6.dp.toPx() else 3.5.dp.toPx(), p)
                    if (terminal) drawCircle(tint, 3.dp.toPx(), p)
                }
                for (order in listOf(10, 20)) {
                    val p = pos(routePoint(order, true))
                    val r = 6.dp.toPx()
                    for (sign in listOf(-1, 1)) {
                        drawLine(Green, p + Offset(-r, sign * r), p + Offset(r * 0.3f, 0f),
                            3.5.dp.toPx(), cap = StrokeCap.Round)
                    }
                }
            }
            for (order in 1..BusConfig.TURN_ORD) {
                val point = routePoint(order)
                val highlight = order == stationOrder
                val terminal = order == 1 || order == BusConfig.TURN_ORD || order == stationOrder
                Box(Modifier.offset(x(point) - 20.dp, y(point) - step / 2)
                    .size(column, step)
                    .then(if (picking) Modifier.zIndex(2f).clickable(
                        interactionSource = null, indication = null, onClickLabel = "알람 역 선택"
                    ) {
                        onStation(order)
                    } else Modifier)

                    .semantics {
                        contentDescription = "${order}번째 정류장, ${BusConfig.stops[order]}"
                        if (picking) this.selected = highlight
                    }
                    .padding(start = 38.dp), contentAlignment = Alignment.CenterStart) {
                    val label = stopLabel(order, column, scale)
                    val style = LocalTextStyle.current.copy(
                        fontSize = 13.sp, lineHeight = 16.sp, letterSpacing = 0.sp,
                        fontWeight = if (highlight || terminal) FontWeight.ExtraBold else FontWeight.Medium
                    )
                    val density = LocalDensity.current
                    val spacing = remember(label, style, labelWidth, density, measurer) {
                        val width = measurer.measure(label, style, softWrap = false).size.width
                        with(density) {
                            val spare = labelWidth.toPx() - width - 1f
                            (spare / (label.length - 1).coerceAtLeast(1)).toSp()
                                .value.coerceIn(-1.4f, 0f).sp
                        }
                    }
                    Text(label, style = style, letterSpacing = spacing, maxLines = 2,
                        color = if (highlight) Orange else Ink)
                }
            }
            if (picking) {
                val point = routePoint(stationOrder)
                val held = dragged == stationOrder
                val pop = remember { Animatable(1f) }
                LaunchedEffect(stationOrder) {
                    if (!held) {
                        pop.snapTo(0.78f)
                        pop.animateTo(1f, spring(dampingRatio = 0.48f, stiffness = 490f))
                    } else pop.snapTo(1f)
                }
                Box(Modifier.offset(x(point) - 20.dp, y(point) - 20.dp).size(40.dp).zIndex(3f),
                    contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(if (held) 38.dp else 32.dp).scale(pop.value)) {
                        drawCircle(Orange.copy(alpha = 0.2f))
                        drawCircle(Color.White, size.minDimension * 0.44f)
                        drawCircle(Orange, size.minDimension * 0.38f)
                        val mid = center
                        val r = size.minDimension / 5
                        drawPath(Path().apply {
                            moveTo(mid.x - r, mid.y)
                            lineTo(mid.x - r * 0.3f, mid.y + r * 0.65f)
                            lineTo(mid.x + r, mid.y - r * 0.65f)
                        }, Color.White, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                }
            }
            for (group in groups) {
                val active = group.buses.any { it.id == selected }
                val first = group.buses.first()
                val count = group.buses.size
                val action = when {
                    active && alarm -> "알람 끄기"
                    active -> "추적 중지"
                    count > 1 -> "차량 선택"
                    else -> "추적 시작"
                }
                val interaction = remember(first.id) { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                Box(Modifier.offset(x(group.point) - 24.dp, y(group.point) - 24.dp).size(48.dp)
                    .zIndex(1f).clickable(
                        interactionSource = interaction,
                        indication = ripple(bounded = false, radius = 21.dp, color = Blue),
                        enabled = !picking && (active || !alarm), onClickLabel = action
                    ) {
                        when {
                            active -> stop()
                            count > 1 -> choices = group.buses.map { it.id }
                            else -> track(first)
                        }
                    }.semantics { contentDescription = "${first.location}, 버스 ${count}대, $action" },
                    contentAlignment = Alignment.Center) {
                    key(first.id) { BusIcon(active, active && alarm, pressed) }
                    if (count > 1) {
                        Box(Modifier.align(Alignment.TopStart).zIndex(2f).size(21.dp)
                            .background(Ink, CircleShape).border(1.5.dp, Color.White, CircleShape),
                            contentAlignment = Alignment.Center) {
                            Text("$count", color = Color.White, fontWeight = FontWeight.Bold,
                                fontSize = ((if (count >= 10) 10f else 12f) / scale).sp,
                                lineHeight = (14f / scale).sp, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
    if (choices.isNotEmpty() && !alarm) {
        val available = buses.filter { it.id in choices }
        AlertDialog(onDismissRequest = { choices = emptyList() }, title = { Text("추적할 버스 선택") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    if (available.isEmpty()) Text("이 위치의 버스가 이동했어요.")
                    for (bus in available) {
                        TextButton(onClick = { choices = emptyList(); track(bus) }) {
                            Text("${bus.location} · ${bus.plate.takeLast(4)}")
                        }
                    }
                }
            }, confirmButton = { TextButton(onClick = { choices = emptyList() }) { Text("닫기") } })
    }
}

@Composable
private fun BusIcon(active: Boolean, alarm: Boolean, pressed: Boolean) {
    val zoom by animateFloatAsState(
        targetValue = when { pressed -> 0.9f; active -> 1.12f; else -> 1f },
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 550f), label = "버스 선택"
    )
    val color = when { alarm -> Red; active -> Blue; else -> Green }
    val halo = if (alarm) {
        val pulse = rememberInfiniteTransition(label = "알람")
        pulse.animateFloat(0.15f, 0.55f, infiniteRepeatable(tween(650), RepeatMode.Reverse),
            label = "테두리").value
    } else 0.16f
    Canvas(Modifier.size(32.dp).scale(zoom)) {
        val unit = size.width / 40f
        fun rect(c: Color, x: Float, y: Float, w: Float, h: Float, r: Float) =
            drawRoundRect(c, Offset(x * unit, y * unit), Size(w * unit, h * unit), CornerRadius(r * unit))
        drawCircle(Color.White)
        if (active) {
            drawCircle(color.copy(alpha = halo))
            drawCircle(color, 19 * unit, style = Stroke(1.5f * unit))
        }
        for (side in listOf(10f, 25f)) rect(Ink, side, 28f, 5f, 7f, 2f)
        rect(color, 7f, 5f, 26f, 27f, 6f)
        rect(Ink, 9f, 11f, 22f, 12f, 3f)
        rect(Color(0xFFCBF2FA), 10f, 12f, 20f, 9f, 2f)
        rect(Ink, 19.4f, 12f, 1.2f, 9f, 0f)
        rect(Color.White, 14f, 7f, 12f, 2f, 1f)
        for (side in listOf(4f, 33f)) rect(color, side, 14f, 3f, 7f, 1f)
        for (side in listOf(12f, 28f)) drawCircle(Color.White, 2f * unit, Offset(side * unit, 26f * unit))
        rect(Color(0xFFFFD459), 16f, 28f, 8f, 2f, 1f)
    }
}








