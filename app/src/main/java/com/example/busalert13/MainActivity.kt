package com.example.busalert13

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        BusStateStore.loadStop(this)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                BusStateStore.watch.collectLatest { watch ->
                    // 감시 중에는 서비스가 조회한 결과를 함께 사용한다.
                    while (watch.mode == BusWatchMode.IDLE) {
                        BusStateStore.refresh()
                        BusStateStore.waitForRefresh(20_000L)
                    }
                }
            }
        }
        setContent {
            val watch by BusStateStore.watch.collectAsState()
            val fleet by BusStateStore.fleet.collectAsState()
            var id by rememberSaveable { mutableStateOf<String?>(null) }
            var plate by rememberSaveable { mutableStateOf<String?>(null) }
            fun start() {
                startForegroundService(Intent(this, BusMonitorService::class.java).apply {
                    action = BusActions.ACTION_START
                    putExtra(BusActions.EXTRA_ID, id)
                    putExtra(BusActions.EXTRA_PLATE, plate)
                })
            }
            val permission = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { start() }
            MaterialTheme(colorScheme = lightColorScheme(primary = Green)) {
                val refreshing by BusStateStore.refreshing.collectAsState()
                BusScreen(fleet, watch, refreshing, onTrack = { bus ->
                    id = bus.id
                    plate = bus.plate
                    if (Build.VERSION.SDK_INT >= 33 &&
                        checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    ) {
                        permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else start()
                }, onStop = {
                    startService(Intent(this, BusMonitorService::class.java).apply {
                        action = BusActions.ACTION_STOP
                    })
                })
            }
        }
    }
}



