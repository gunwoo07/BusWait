package com.example.busalert13

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.activity.compose.BackHandler
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties

internal val Green = Color(0xFF00745C)
internal val Ink = Color(0xFF143146)
internal val Muted = Color(0xFF506778)
internal val Orange = Color(0xFFCD550B)
internal val Red = Color(0xFFB62F32)

@Composable
fun BusScreen(fleet: Fleet, watch: Watch, refreshing: Boolean,
              onTrack: (Bus) -> Unit, onStop: () -> Unit) {
    val missing = watch.mode == BusWatchMode.MONITORING && fleet.buses.none { it.id == watch.targetId }
    val alarm = watch.mode == BusWatchMode.ALARM

    val context = LocalContext.current
    val saved by BusStateStore.stopOrder.collectAsState()
    var editing by rememberSaveable { mutableStateOf(false) }
    var draft by rememberSaveable { mutableIntStateOf(saved) }
    val picking = editing && !alarm
    val preview = if (picking) draft else saved
    BackHandler(enabled = picking) { editing = false }
    LaunchedEffect(alarm) { if (alarm) editing = false }

    Column(Modifier.fillMaxSize().background(Color(0xFFF0F5F6)).safeDrawingPadding()
        .padding(horizontal = 8.dp)) {
        val scale = LocalDensity.current.fontScale
        Row(Modifier.fillMaxWidth().padding(top = 8.dp).height(48.dp * scale.coerceAtLeast(1f)),
            verticalAlignment = Alignment.CenterVertically) {
            if (picking) {
                TextButton(onClick = { editing = false }) { Text("취소") }
                Text("알람 역 선택", fontWeight = FontWeight.Bold, color = Ink,
                    modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                Button(onClick = {
                    BusStateStore.saveStop(context, preview)
                    editing = false
                }) { Text("저장") }
            } else {
                Text("동작13", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp,
                    modifier = Modifier.background(Green, RoundedCornerShape(12.dp)).padding(12.dp, 6.dp))
                Text("대방역 방면", color = Ink, fontSize = 23.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 8.dp).weight(1f))
                if (!alarm) FilledTonalButton(onClick = {
                    draft = saved
                    editing = true
                }, colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = Color(0xFFD9F2E9), contentColor = Green
                ), contentPadding = PaddingValues(horizontal = 12.dp)) { Text("역 선택") }
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val column = routeColumn(maxWidth, scale)
            val message = when {
                picking -> stopLabel(preview, column, scale)
                missing -> "추적 차량 위치 확인 중 · 누르면 중지"
                fleet.failed -> "조회 실패 · 새로고침을 눌러 주세요"
                fleet.time == null -> "차량 위치를 확인하고 있어요"
                fleet.buses.isEmpty() -> "운행 차량 없음  ·  ${fleet.time} 조회"
                else -> "운행 ${fleet.buses.size}대  ·  ${fleet.time} 조회"
            }
            Text(message, color = when { picking -> Orange; fleet.failed -> Red; else -> Muted },
                fontWeight = if (picking) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1, overflow = TextOverflow.Ellipsis, lineHeight = 24.sp,
                modifier = Modifier.fillMaxWidth()
                    .clickable(enabled = missing && !picking, onClickLabel = "추적 중지", onClick = onStop)
                    .padding(vertical = 8.dp))
        }
        Box(Modifier.weight(1f).fillMaxWidth().padding(bottom = 8.dp)) {
            Surface(Modifier.fillMaxSize(), shape = RoundedCornerShape(24.dp), color = Color.White) {
                RouteMap(fleet.buses, watch.targetId, alarm, onTrack, onStop, preview, picking) { updated ->
                    draft = updated
                }
            }
            if (!alarm) {
                Surface(onClick = BusStateStore::requestRefresh, enabled = !refreshing,
                    shape = CircleShape, color = Color.White, shadowElevation = 3.dp,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp).size(48.dp)
                        .semantics { contentDescription = "버스 위치 새로고침" }) {
                    Box(contentAlignment = Alignment.Center) {
                        if (refreshing) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                        else Icon(painterResource(R.drawable.ic_refresh), null, tint = Green)
                    }
                }
            }
        }
    }

    if (alarm) {
        AlertDialog(
            onDismissRequest = {},
            properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
            containerColor = Color.White,
            icon = {
                Icon(painterResource(R.drawable.ic_bus_notification), contentDescription = null,
                    tint = Red, modifier = Modifier.background(Color(0xFFFFECEA), CircleShape)
                        .padding(12.dp).size(32.dp))
            },
            title = { Text("동작13 도착 알림", fontWeight = FontWeight.Bold, color = Ink) },
            text = {
                Text(watch.alarm.orEmpty(), modifier = Modifier.fillMaxWidth(),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    color = Ink, fontSize = 17.sp, lineHeight = 26.sp)
            },
            confirmButton = {
                Button(onClick = onStop, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Red)) {
                    Text("알람 끄기", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            }
        )
    }
}



