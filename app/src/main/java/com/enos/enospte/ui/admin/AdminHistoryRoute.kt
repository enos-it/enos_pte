package com.enos.enospte.ui.admin

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import com.enos.enospte.ui.woodchips.WoodchipStore
import com.enos.enospte.data.source.MeterCatalog
import com.enos.enospte.viewmodel.MainViewModel

@Composable
fun AdminHistoryRoute(
    vm: MainViewModel,
    onBack: () -> Unit
) {
    val readings by vm.readings.collectAsState()
    val activityLogs by vm.activityLogs.collectAsState()
    val meters = MeterCatalog.getMeters()
    val chipDeliveries = WoodchipStore(LocalContext.current).all()

    AdminHistoryScreen(
        readings = readings,
        activityLogs = activityLogs,
        meters = meters,
        chipDeliveries = chipDeliveries,
        onBack = onBack,
        onDeleteAll = vm::deleteAllReadings
    )
}