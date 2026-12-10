package com.quanticloud.homeshield.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quanticloud.homeshield.viewmodel.HubUiState
import com.quanticloud.homeshield.viewmodel.HubViewModel

val QcBg = Color(0xFF171717)
val QcCard = Color(0xFF242424)
val QcBorder = Color(0xFF363636)
val QcOrange = Color(0xFFED6915)
val QcGreen = Color(0xFF10B981)
val QcBlue = Color(0xFF38BDF8)
val QcMuted = Color(0xFF94A3B8)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhoneTabletApp(vm: HubViewModel, state: HubUiState) {
    var tab by remember { mutableIntStateOf(if (state.isConnected) 0 else 3) }

    Scaffold(
        containerColor = QcBg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = QcBg),
                title = {
                    Column {
                        Text("QC Home Shield", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(
                            text = if (state.isConnected) {
                                "${state.overview.hubMachine} · ${if (state.isSseLive) "Live Push" else "Polling"}"
                            } else {
                                "Not Connected"
                            },
                            color = if (state.isConnected) QcGreen else QcMuted,
                            fontSize = 12.sp
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { vm.refreshAll() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh", tint = Color.White)
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF1E1E1E)) {
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    icon = { Icon(Icons.Filled.Home, contentDescription = "Overview") },
                    label = { Text("Overview") },
                    colors = navColors()
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    icon = { Icon(Icons.Filled.Router, contentDescription = "Network") },
                    label = { Text("Network") },
                    colors = navColors()
                )
                NavigationBarItem(
                    selected = tab == 2,
                    onClick = { tab = 2 },
                    icon = { Icon(Icons.Filled.Speed, contentDescription = "Speed") },
                    label = { Text("Speed") },
                    colors = navColors()
                )
                NavigationBarItem(
                    selected = tab == 3,
                    onClick = { tab = 3 },
                    icon = { Icon(Icons.Filled.Settings, contentDescription = "Connect") },
                    label = { Text("Connect") },
                    colors = navColors()
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            if (state.statusMessage.isNotBlank()) {
                Surface(
                    color = QcCard,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, QcBorder),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                ) {
                    Text(
                        text = state.statusMessage,
                        color = Color(0xFFE2E8F0),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            if (state.updateAvailableVersion != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF2D221B)),
                    border = BorderStroke(1.dp, QcOrange),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Update Ready: v${state.updateAvailableVersion}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("Downloads directly over home Wi-Fi", color = QcMuted, fontSize = 11.sp)
                        }
                        Button(
                            onClick = { vm.downloadAndInstallUpdate() },
                            enabled = !state.isDownloadingUpdate,
                            colors = ButtonDefaults.buttonColors(containerColor = QcOrange)
                        ) {
                            Text(if (state.isDownloadingUpdate) "Downloading..." else "Install", fontSize = 12.sp)
                        }
                    }
                }
            }

            when (tab) {
                0 -> OverviewTab(vm, state)
                1 -> NetworkTab(vm, state)
                2 -> SpeedDeviceTab(vm, state)
                3 -> ConnectTab(vm, state)
            }
        }
    }
}

@Composable
private fun navColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = QcOrange,
    selectedTextColor = QcOrange,
    unselectedIconColor = QcMuted,
    unselectedTextColor = QcMuted,
    indicatorColor = Color(0xFF2D221B)
)

@Composable
private fun OverviewTab(vm: HubViewModel, state: HubUiState) {
    val ov = state.overview
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                KpiCard("Health", "${ov.avgHealthScore}%", QcGreen, Modifier.weight(1f))
                KpiCard("Online", "${ov.onlineCount}/${ov.totalDevices}", QcBlue, Modifier.weight(1f))
                KpiCard("Blocked", "${ov.blockedToday}", QcOrange, Modifier.weight(1f))
            }
        }

        if (ov.internetDownMbps > 0) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = QcCard),
                    border = BorderStroke(1.dp, QcBorder)
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text("Fibre / Internet Speed", color = QcMuted, fontSize = 12.sp)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${ov.internetDownMbps} Mbps down · ${ov.internetUpMbps} Mbps up · ${ov.internetPingMs} ms",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = QcCard),
                border = BorderStroke(1.dp, QcBorder)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Quick Family Controls", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { vm.sendAction("homework_2h") },
                            colors = ButtonDefaults.buttonColors(containerColor = QcOrange),
                            modifier = Modifier.weight(1f)
                        ) { Text("Homework (2h)", fontSize = 12.sp) }

                        OutlinedButton(
                            onClick = { vm.sendAction("resume_social") },
                            border = BorderStroke(1.dp, QcBorder),
                            modifier = Modifier.weight(1f)
                        ) { Text("Resume Social", color = Color.White, fontSize = 12.sp) }
                    }
                    OutlinedButton(
                        onClick = { vm.sendAction("scan_all") },
                        border = BorderStroke(1.dp, QcBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Scan All Family PCs", color = Color.White) }
                }
            }
        }

        if (ov.pendingRequests.isNotEmpty()) {
            item {
                Text("Site Access Requests", color = QcOrange, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            items(ov.pendingRequests) { req ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = QcCard),
                    border = BorderStroke(1.dp, QcOrange.copy(alpha = 0.5f))
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${req.deviceName} requested ${req.domain}", color = Color.White, fontWeight = FontWeight.SemiBold)
                        if (req.reason.isNotBlank()) Text(req.reason, color = QcMuted, fontSize = 12.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { vm.sendAction("approve_1h", req.deviceId, req.domain) },
                                colors = ButtonDefaults.buttonColors(containerColor = QcGreen),
                                modifier = Modifier.weight(1f)
                            ) { Text("Approve 1h") }
                            OutlinedButton(
                                onClick = { vm.sendAction("deny_request", req.deviceId, req.domain) },
                                border = BorderStroke(1.dp, QcBorder),
                                modifier = Modifier.weight(1f)
                            ) { Text("Deny", color = Color.White) }
                        }
                    }
                }
            }
        }

        item {
            Text("Paired Devices (${ov.devices.size})", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
        items(ov.devices) { d ->
            Card(
                colors = CardDefaults.cardColors(containerColor = QcCard),
                border = BorderStroke(1.dp, QcBorder)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(d.displayName, color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${d.deviceProfile} · ${d.ipAddress} · ${if (d.connectionType.isNotBlank()) d.connectionType else d.edition}",
                            color = QcMuted,
                            fontSize = 12.sp
                        )
                        if (d.dataUsedTodayGb > 0 || d.lanSpeedMbps > 0) {
                            Text(
                                "${String.format(java.util.Locale.US, "%.2f", d.dataUsedTodayGb)} GB today · ${if (d.lanSpeedMbps > 0) "${d.lanSpeedMbps.toInt()} Mbps LAN" else "LAN untested"}",
                                color = QcBlue,
                                fontSize = 11.sp
                            )
                        }
                    }
                    Text(
                        text = if (d.isOnline) "Online" else "Offline",
                        color = if (d.isOnline) QcGreen else QcMuted,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun KpiCard(title: String, value: String, accent: Color, modifier: Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = QcCard),
        border = BorderStroke(1.dp, QcBorder),
        modifier = modifier
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(title, color = QcMuted, fontSize = 11.sp)
            Spacer(Modifier.height(4.dp))
            Text(value, color = accent, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        }
    }
}

@Composable
private fun NetworkTab(vm: HubViewModel, state: HubUiState) {
    val selected = state.networkBlocks.firstOrNull { it.blockName == state.selectedBlockName }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.networkBlocks) { blk ->
                val isSel = blk.blockName == state.selectedBlockName
                Card(
                    colors = CardDefaults.cardColors(containerColor = if (isSel) Color(0xFF2D221B) else QcCard),
                    border = BorderStroke(1.dp, if (isSel) QcOrange else QcBorder),
                    modifier = Modifier.clickable { vm.selectNetworkBlock(blk.blockName) }
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(blk.blockName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("${blk.online}/${blk.total} online", color = if (isSel) QcOrange else QcMuted, fontSize = 11.sp)
                    }
                }
            }
        }

        if (selected == null) {
            Text("No Home Network devices loaded yet. Connect to Hub and refresh.", color = QcMuted)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
                items(selected.devices) { host ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = QcCard),
                        border = BorderStroke(1.dp, QcBorder)
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(host.displayTitle, color = Color.White, fontWeight = FontWeight.SemiBold)
                                Text("${host.ipAddress} · ${host.vendor}", color = QcMuted, fontSize = 12.sp)
                            }
                            Text(
                                text = if (host.isOnline) "Online" else "Offline",
                                color = if (host.isOnline) QcGreen else QcMuted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeedDeviceTab(vm: HubViewModel, state: HubUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        Card(
            colors = CardDefaults.cardColors(containerColor = QcCard),
            border = BorderStroke(1.dp, QcBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Two-Way Wi-Fi / LAN Speed to Hub", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(state.lanSpeed.summary, color = QcBlue, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                Button(
                    onClick = { vm.runLanSpeedTest() },
                    enabled = !state.isTestingSpeed,
                    colors = ButtonDefaults.buttonColors(containerColor = QcOrange),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (state.isTestingSpeed) "Testing..." else "Run Two-Way Speed Test")
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = QcCard),
            border = BorderStroke(1.dp, QcBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Register This Device on Hub", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(
                    "Name: ${state.config.deviceName} (${state.config.formFactor})",
                    color = QcMuted,
                    fontSize = 13.sp
                )
                OutlinedButton(
                    onClick = { vm.registerAndHeartbeat() },
                    border = BorderStroke(1.dp, QcBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Register & Send Heartbeat", color = Color.White)
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = QcCard),
            border = BorderStroke(1.dp, QcBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("This Device Hardware Specs", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text("Device: ${state.localSpecs.motherboardModel}", color = QcMuted, fontSize = 12.sp)
                Text("Chip: ${state.localSpecs.cpuModel}", color = QcMuted, fontSize = 12.sp)
                Text("Memory: ${state.localSpecs.ramSummary} (${state.localSpecs.ramPct.toInt()}% used)", color = QcMuted, fontSize = 12.sp)
                Text("Storage: ${state.localSpecs.storageHealthSummary}", color = QcMuted, fontSize = 12.sp)
                Text("Display: ${state.localSpecs.gpuModel} · ${state.localSpecs.systemUptimeLabel}", color = QcMuted, fontSize = 12.sp)
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = { vm.checkForUpdates(silent = false) },
                    border = BorderStroke(1.dp, QcBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Check for App Update (v${state.currentAppVersion})", color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun ConnectTab(vm: HubViewModel, state: HubUiState) {
    var host by remember(state.config.host) { mutableStateOf(state.config.host) }
    var port by remember(state.config.port) { mutableStateOf(state.config.port.toString()) }
    var token by remember(state.config.token) { mutableStateOf(state.config.token) }
    var deviceName by remember(state.config.deviceName) { mutableStateOf(state.config.deviceName) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
        OutlinedButton(
            onClick = { vm.discoverHub() },
            border = BorderStroke(1.dp, QcOrange),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Auto-Find Hub on Home Wi-Fi", color = QcOrange)
        }

        OutlinedTextField(
            value = host,
            onValueChange = { host = it },
            label = { Text("Hub IP Address") },
            singleLine = true,
            colors = fieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = port,
            onValueChange = { port = it },
            label = { Text("Hub Port (default 47910)") },
            singleLine = true,
            colors = fieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = token,
            onValueChange = { token = it },
            label = { Text("Pairing or Mobile Remote PIN") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            colors = fieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = deviceName,
            onValueChange = { deviceName = it },
            label = { Text("This Device Name") },
            singleLine = true,
            colors = fieldColors(),
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = { vm.updateConnection(host, port, token, deviceName) },
            colors = ButtonDefaults.buttonColors(containerColor = QcOrange),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Save & Connect")
        }
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedBorderColor = QcOrange,
    unfocusedBorderColor = QcBorder,
    focusedLabelColor = QcOrange,
    unfocusedLabelColor = QcMuted
)
