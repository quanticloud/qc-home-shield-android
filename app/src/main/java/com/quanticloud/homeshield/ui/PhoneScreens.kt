package com.quanticloud.homeshield.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quanticloud.homeshield.data.PairedDeviceItem
import com.quanticloud.homeshield.viewmodel.HubUiState
import com.quanticloud.homeshield.viewmodel.HubViewModel

val QcBg = Color(0xFF141619)
val QcCard = Color(0xFF1C1F24)
val QcCardAlt = Color(0xFF23272E)
val QcBorder = Color(0xFF2F3540)
val QcOrange = Color(0xFFED6915)
val QcGreen = Color(0xFF10B981)
val QcBlue = Color(0xFF38BDF8)
val QcRed = Color(0xFFF43F5E)
val QcMuted = Color(0xFF94A3B8)
val QcCorner = RoundedCornerShape(4.dp)

val CanonicalBlocks = listOf(
    "Windows PCs",
    "Routers & Network Gear",
    "Phones & Tablets",
    "TVs & Media",
    "Cameras & Smart Home"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhoneTabletApp(vm: HubViewModel, state: HubUiState) {
    var tab by remember { mutableIntStateOf(if (state.isConnected) 0 else 3) }
    val selectedDev = state.overview.devices.firstOrNull { it.id == state.selectedDeviceId }

    if (selectedDev != null) {
        DeviceDetailScreen(vm, state, selectedDev)
        return
    }

    Scaffold(
        containerColor = QcBg,
        topBar = {
            Surface(color = QcCard, shadowElevation = 0.dp) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(QcCorner)
                                    .background(Color(0xFF261A12)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Shield, contentDescription = null, tint = QcOrange, modifier = Modifier.size(19.dp))
                            }
                            Column {
                                Text("QC Home Shield", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(if (state.isConnected) QcGreen else QcRed)
                                    )
                                    Text(
                                        text = if (state.isConnected) {
                                            "${state.overview.hubMachine} · ${if (state.isSseLive) "Live" else "Synced"}"
                                        } else {
                                            "Not Connected"
                                        },
                                        color = if (state.isConnected) QcGreen else QcMuted,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                        IconButton(onClick = { vm.refreshAll() }) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Refresh", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }
                    HorizontalDivider(color = QcBorder, thickness = 1.dp)
                }
            }
        },
        bottomBar = {
            Surface(color = QcCard) {
                Column(Modifier.navigationBarsPadding()) {
                    HorizontalDivider(color = QcBorder, thickness = 1.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SlimNavTab("Overview", Icons.Filled.Home, tab == 0, { tab = 0 }, Modifier.weight(1f))
                        SlimNavTab("Network", Icons.Filled.Router, tab == 1, { tab = 1 }, Modifier.weight(1f))
                        SlimNavTab("Speed", Icons.Filled.Speed, tab == 2, { tab = 2 }, Modifier.weight(1f))
                        SlimNavTab("Connect", Icons.Filled.Settings, tab == 3, { tab = 3 }, Modifier.weight(1f))
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            if (state.updateAvailableVersion != null) {
                Surface(
                    color = Color(0xFF281D15),
                    shape = QcCorner,
                    border = BorderStroke(1.dp, QcOrange),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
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
                            shape = QcCorner,
                            colors = ButtonDefaults.buttonColors(containerColor = QcOrange, contentColor = Color.White),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(if (state.isDownloadingUpdate) "Downloading..." else "Install", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }

            if (state.statusMessage.isNotBlank()) {
                Surface(
                    color = QcCardAlt,
                    shape = QcCorner,
                    border = BorderStroke(1.dp, QcBorder),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = state.statusMessage,
                            color = Color(0xFFE2E8F0),
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { vm.clearStatusMessage() }, modifier = Modifier.size(20.dp)) {
                            Icon(Icons.Filled.Close, contentDescription = "Dismiss", tint = QcMuted, modifier = Modifier.size(14.dp))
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
private fun SlimNavTab(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(if (selected) QcOrange else Color.Transparent)
        )
        Spacer(Modifier.weight(1f))
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) QcOrange else QcMuted,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            color = if (selected) QcOrange else QcMuted,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
        Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun OverviewTab(vm: HubViewModel, state: HubUiState) {
    val ov = state.overview
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                KpiCard("HEALTH", "${ov.avgHealthScore}%", QcGreen, Modifier.weight(1f))
                KpiCard("ONLINE", "${ov.onlineCount}/${ov.totalDevices}", QcBlue, Modifier.weight(1f))
                KpiCard("BLOCKED", "${ov.blockedToday}", QcOrange, Modifier.weight(1f))
            }
        }

        if (ov.internetDownMbps > 0) {
            item {
                Surface(
                    color = QcCard,
                    shape = QcCorner,
                    border = BorderStroke(1.dp, QcBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("FIBRE / INTERNET", color = QcMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "${ov.internetDownMbps}↓ / ${ov.internetUpMbps}↑ Mbps",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                        Text("${ov.internetPingMs} ms ping", color = QcGreen, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        item {
            Surface(
                color = QcCard,
                shape = QcCorner,
                border = BorderStroke(1.dp, QcBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("QUICK FAMILY CONTROLS", color = QcMuted, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { vm.sendAction("homework_2h") },
                            shape = QcCorner,
                            colors = ButtonDefaults.buttonColors(containerColor = QcOrange, contentColor = Color.White),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Homework 2h", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        OutlinedButton(
                            onClick = { vm.sendAction("resume_social") },
                            shape = QcCorner,
                            border = BorderStroke(1.dp, QcBorder),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Resume Social", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    OutlinedButton(
                        onClick = { vm.sendAction("scan_all") },
                        shape = QcCorner,
                        border = BorderStroke(1.dp, QcBorder),
                        contentPadding = PaddingValues(vertical = 10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Scan All Family PCs", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                }
            }
        }

        if (ov.pendingRequests.isNotEmpty()) {
            item {
                Text("SITE ACCESS REQUESTS", color = QcOrange, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }
            items(ov.pendingRequests) { req ->
                Surface(
                    color = QcCard,
                    shape = QcCorner,
                    border = BorderStroke(1.dp, QcOrange.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${req.deviceName} requested ${req.domain}", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        if (req.reason.isNotBlank()) Text(req.reason, color = QcMuted, fontSize = 11.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { vm.sendAction("approve_1h", req.deviceId, req.domain) },
                                shape = QcCorner,
                                colors = ButtonDefaults.buttonColors(containerColor = QcGreen, contentColor = Color.White),
                                modifier = Modifier.weight(1f)
                            ) { Text("Approve 1h", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                            OutlinedButton(
                                onClick = { vm.sendAction("deny_request", req.deviceId, req.domain) },
                                shape = QcCorner,
                                border = BorderStroke(1.dp, QcBorder),
                                modifier = Modifier.weight(1f)
                            ) { Text("Deny", color = Color.White, fontSize = 12.sp) }
                        }
                    }
                }
            }
        }


        if (ov.owners.isNotEmpty()) {
            item {
                Text("HOUSEHOLD MEMBERS (${ov.owners.size})", color = QcMuted, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }
            items(ov.owners) { owner ->
                Surface(
                    color = QcCard,
                    shape = QcCorner,
                    border = BorderStroke(1.dp, QcBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(owner.ownerName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(
                                "${owner.onlineCount}/${owner.deviceCount} online",
                                color = if (owner.onlineCount > 0) QcGreen else QcMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (owner.deviceNames.isNotBlank()) {
                            Text(owner.deviceNames, color = QcMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(
                            "${String.format(java.util.Locale.US, "%.2f", owner.totalDataGb)} GB today · ${owner.screenMinutes}m screen · ${owner.blockedToday} blocked",
                            color = QcBlue,
                            fontSize = 11.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { vm.sendAction("pause_owner_2h", "", owner.ownerName) },
                                shape = QcCorner,
                                colors = ButtonDefaults.buttonColors(containerColor = QcOrange, contentColor = Color.White),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f)
                            ) { Text("Pause Social 2h", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1) }

                            OutlinedButton(
                                onClick = { vm.sendAction("scan_owner", "", owner.ownerName) },
                                shape = QcCorner,
                                border = BorderStroke(1.dp, QcBorder),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f)
                            ) { Text("Scan All", color = Color.White, fontSize = 11.sp, maxLines = 1) }
                        }
                    }
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("PAIRED DEVICES (${ov.devices.size})", color = QcMuted, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                Text("Tap for specs", color = QcBlue, fontSize = 11.sp)
            }
        }
        items(ov.devices) { d ->
            val lanText = when {
                d.role.equals("MainConsole", ignoreCase = true) -> "Hub Server"
                d.lanSpeedMbps > 0 -> "${d.lanSpeedMbps.toInt()} Mbps LAN"
                else -> "LAN untested"
            }
            Surface(
                color = QcCard,
                shape = QcCorner,
                border = BorderStroke(1.dp, QcBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { vm.openDeviceDetail(d.id) }
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(d.displayName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(
                            "${if (d.ownerName.isNotBlank()) "${d.ownerName} · " else ""}${d.deviceProfile} · ${d.ipAddress} · ${d.connectionType.ifBlank { d.edition }}",
                            color = QcMuted,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${String.format(java.util.Locale.US, "%.2f", d.dataUsedTodayGb)} GB today · $lanText",
                            color = QcBlue,
                            fontSize = 11.sp
                        )
                    }
                    Surface(
                        color = if (d.isOnline) Color(0xFF0F291E) else QcCardAlt,
                        shape = QcCorner,
                        border = BorderStroke(1.dp, if (d.isOnline) QcGreen.copy(alpha = 0.5f) else QcBorder)
                    ) {
                        Text(
                            text = if (d.isOnline) "ONLINE" else "OFFLINE",
                            color = if (d.isOnline) QcGreen else QcMuted,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun DeviceDetailScreen(vm: HubViewModel, state: HubUiState, d: PairedDeviceItem) {
    var editName by remember(d.id) { mutableStateOf(d.displayName) }
    var editOwner by remember(d.id) { mutableStateOf(d.ownerName) }
    var editProfile by remember(d.id) { mutableStateOf(d.deviceProfile) }
    var confirmRemove by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = QcBg,
        topBar = {
            Surface(color = QcCard) {
                Column {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { vm.openDeviceDetail(null) }) {
                                Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                            }
                            Column {
                                Text(d.displayName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Text("${d.ipAddress} · ${d.edition}", color = QcMuted, fontSize = 11.sp)
                            }
                        }
                        Text(
                            text = "${d.healthScore}/100",
                            color = QcGreen,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(end = 12.dp)
                        )
                    }
                    HorizontalDivider(color = QcBorder, thickness = 1.dp)
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(color = QcCard, shape = QcCorner, border = BorderStroke(1.dp, QcBorder)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("HARDWARE & SYSTEM SPECS", color = QcMuted, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                        SpecRow("Processor", d.cpuModel.ifBlank { "Waiting for next check-in..." })
                        SpecRow("Memory (RAM)", d.ramSummary.ifBlank { "${d.ramPct.toInt()}% used" })
                        SpecRow("Graphics / Display", d.gpuModel.ifBlank { "—" })
                        SpecRow("System / Board", d.motherboardModel.ifBlank { d.displayName })
                        SpecRow("Storage & Health", d.storageHealthSummary.ifBlank { "${d.freeDiskGb} / ${d.totalDiskGb} GB free" })
                        SpecRow("OS & Uptime", "${d.osVersion.ifBlank { d.edition }} ${if (d.systemUptimeLabel.isNotBlank()) "· ${d.systemUptimeLabel}" else ""}".trim())
                    }
                }
            }

            item {
                Surface(color = QcCard, shape = QcCorner, border = BorderStroke(1.dp, QcBorder)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("RENAME & FAMILY PROFILE", color = QcMuted, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                        OutlinedTextField(
                            value = editName,
                            onValueChange = { editName = it },
                            label = { Text("Friendly Name") },
                            singleLine = true,
                            shape = QcCorner,
                            colors = fieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editOwner,
                            onValueChange = { editOwner = it },
                            label = { Text("Owner / Person (e.g. Ettienne, Liam)") },
                            singleLine = true,
                            shape = QcCorner,
                            colors = fieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf("Parent", "Family", "Kids").forEach { prof ->
                                val isSel = editProfile.equals(prof, ignoreCase = true)
                                OutlinedButton(
                                    onClick = { editProfile = prof },
                                    shape = QcCorner,
                                    border = BorderStroke(1.dp, if (isSel) QcOrange else QcBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (isSel) Color(0xFF281D15) else Color.Transparent
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(prof, color = if (isSel) QcOrange else Color.White, fontSize = 12.sp)
                                }
                            }
                        }
                        Button(
                            onClick = { vm.saveDeviceMeta(d.id, editName, editProfile, editOwner) },
                            shape = QcCorner,
                            colors = ButtonDefaults.buttonColors(containerColor = QcGreen, contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Save Name, Owner & Profile", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item {
                Surface(color = QcCard, shape = QcCorner, border = BorderStroke(1.dp, QcBorder)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("REMOTE ACTIONS", color = QcMuted, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { vm.sendAction("scan_pc", d.id) },
                                shape = QcCorner,
                                colors = ButtonDefaults.buttonColors(containerColor = QcOrange, contentColor = Color.White),
                                modifier = Modifier.weight(1f)
                            ) { Text("Quick Scan", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp) }

                            OutlinedButton(
                                onClick = { vm.sendAction("sync_policy_pc", d.id) },
                                shape = QcCorner,
                                border = BorderStroke(1.dp, QcBorder),
                                modifier = Modifier.weight(1f)
                            ) { Text("Sync Policy", color = Color.White, fontSize = 12.sp) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { vm.sendAction("pause_social_1h", d.id) },
                                shape = QcCorner,
                                border = BorderStroke(1.dp, QcBorder),
                                modifier = Modifier.weight(1f)
                            ) { Text("Pause Social 1h", color = Color.White, fontSize = 12.sp) }

                            OutlinedButton(
                                onClick = { vm.sendAction("lock_pc", d.id) },
                                shape = QcCorner,
                                border = BorderStroke(1.dp, QcRed.copy(alpha = 0.7f)),
                                modifier = Modifier.weight(1f)
                            ) { Text("Lock Screen", color = QcRed, fontSize = 12.sp) }
                        }

                        Spacer(Modifier.height(4.dp))
                        if (!confirmRemove) {
                            OutlinedButton(
                                onClick = { confirmRemove = true },
                                shape = QcCorner,
                                border = BorderStroke(1.dp, QcBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Remove Device from Hub", color = QcMuted, fontSize = 12.sp) }
                        } else {
                            Button(
                                onClick = { vm.deleteDevice(d.id) },
                                shape = QcCorner,
                                colors = ButtonDefaults.buttonColors(containerColor = QcRed, contentColor = Color.White),
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Confirm Remove '${d.displayName}'", color = Color.White, fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpecRow(label: String, value: String) {
    Column(Modifier.fillMaxWidth()) {
        Text(label.uppercase(), color = QcMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Text(value, color = Color.White, fontSize = 13.sp)
    }
}

@Composable
private fun KpiCard(title: String, value: String, accent: Color, modifier: Modifier) {
    Surface(
        color = QcCard,
        shape = QcCorner,
        border = BorderStroke(1.dp, QcBorder),
        modifier = modifier
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(title, color = QcMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(value, color = accent, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        }
    }
}

@Composable
private fun NetworkTab(vm: HubViewModel, state: HubUiState) {
    val selected = state.networkBlocks.firstOrNull { it.blockName == state.selectedBlockName }
    val q = state.networkSearchQuery.trim().lowercase()
    val rows = remember(selected, q) {
        val list = selected?.devices ?: emptyList()
        if (q.isBlank()) list else list.filter {
            it.displayTitle.lowercase().contains(q) ||
                it.ipAddress.lowercase().contains(q) ||
                it.vendor.lowercase().contains(q)
        }
    }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Compact 2-column grid of all 5 Home Network blocks (nothing cut off!)
        val chunked = state.networkBlocks.chunked(2)
        chunked.forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                pair.forEach { blk ->
                    val isSel = blk.blockName == state.selectedBlockName
                    Surface(
                        color = if (isSel) Color(0xFF281D15) else QcCard,
                        shape = QcCorner,
                        border = BorderStroke(1.dp, if (isSel) QcOrange else QcBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { vm.selectNetworkBlock(blk.blockName) }
                    ) {
                        Column(Modifier.padding(10.dp)) {
                            Text(
                                blk.blockName,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text("${blk.online}/${blk.total} online", color = if (isSel) QcOrange else QcMuted, fontSize = 11.sp)
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        OutlinedTextField(
            value = state.networkSearchQuery,
            onValueChange = { vm.setNetworkSearch(it) },
            placeholder = { Text("Search name, IP, or vendor...", color = QcMuted, fontSize = 12.sp, maxLines = 1) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = QcMuted, modifier = Modifier.size(18.dp)) },
            singleLine = true,
            shape = QcCorner,
            colors = fieldColors(),
            modifier = Modifier.fillMaxWidth()
        )

        if (selected == null) {
            Text("No Home Network devices loaded yet. Connect to Hub and refresh.", color = QcMuted, fontSize = 13.sp)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
                items(rows) { host ->
                    var showMoveMenu by remember(host.macAddress) { mutableStateOf(false) }
                    Surface(
                        color = QcCard,
                        shape = QcCorner,
                        border = BorderStroke(1.dp, QcBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(host.displayTitle, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(
                                    "${host.ipAddress} · ${host.vendor}",
                                    color = QcMuted,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (host.macAddress.isNotBlank()) {
                                    Box {
                                        OutlinedButton(
                                            onClick = { showMoveMenu = true },
                                            shape = QcCorner,
                                            border = BorderStroke(1.dp, QcBorder),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                        ) { Text("Move", color = QcMuted, fontSize = 11.sp) }

                                        DropdownMenu(expanded = showMoveMenu, onDismissRequest = { showMoveMenu = false }) {
                                            CanonicalBlocks.forEach { target ->
                                                DropdownMenuItem(
                                                    text = { Text(target, fontSize = 13.sp) },
                                                    onClick = {
                                                        showMoveMenu = false
                                                        vm.moveNetworkDevice(host.macAddress, target)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = if (host.isOnline) "Online" else "Offline",
                                    color = if (host.isOnline) QcGreen else QcMuted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeedDeviceTab(vm: HubViewModel, state: HubUiState) {
    val ov = state.overview
    val verdict = remember(ov.internetDownMbps, state.lanSpeed.downMbps) {
        when {
            ov.internetDownMbps <= 0 || state.lanSpeed.downMbps <= 0 ->
                "Run both tests below to compare your Fibre speed vs. your phone's Wi-Fi speed."
            state.lanSpeed.downMbps >= ov.internetDownMbps ->
                "Wi-Fi to Hub (${state.lanSpeed.downMbps} Mbps) is faster than Fibre (${ov.internetDownMbps} Mbps) — no Wi-Fi bottleneck."
            else ->
                "Wi-Fi to Hub (${state.lanSpeed.downMbps} Mbps) is slower than Fibre (${ov.internetDownMbps} Mbps) — moving closer to the router may help."
        }
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Surface(color = QcCard, shape = QcCorner, border = BorderStroke(1.dp, QcBorder), modifier = Modifier.weight(1f)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("FIBRE / INTERNET", color = QcMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(
                            if (ov.internetDownMbps > 0) "${ov.internetDownMbps}↓ / ${ov.internetUpMbps}↑" else "Not tested",
                            color = QcGreen,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Text(if (ov.internetPingMs > 0) "${ov.internetPingMs} ms ping" else "Mbps", color = QcMuted, fontSize = 11.sp)
                    }
                }
                Surface(color = QcCard, shape = QcCorner, border = BorderStroke(1.dp, QcBorder), modifier = Modifier.weight(1f)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("THIS DEVICE → HUB", color = QcMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(
                            if (state.lanSpeed.downMbps > 0) "${state.lanSpeed.downMbps}↓ / ${state.lanSpeed.upMbps}↑" else "Not tested",
                            color = QcBlue,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Text(if (state.lanSpeed.pingMs > 0) "${state.lanSpeed.pingMs} ms ping" else "Mbps", color = QcMuted, fontSize = 11.sp)
                    }
                }
            }
        }

        item {
            Surface(color = QcCard, shape = QcCorner, border = BorderStroke(1.dp, QcBorder), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("SPEED DIAGNOSTIC", color = QcMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(verdict, color = Color.White, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { vm.runLanSpeedTest() },
                            enabled = !state.isTestingSpeed,
                            shape = QcCorner,
                            colors = ButtonDefaults.buttonColors(containerColor = QcOrange, contentColor = Color.White),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (state.isTestingSpeed) "Testing..." else "Test Wi-Fi to Hub", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { vm.runHubInternetSpeedTest() },
                            enabled = !state.isTestingInternetSpeed,
                            shape = QcCorner,
                            border = BorderStroke(1.dp, QcBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (state.isTestingInternetSpeed) "Testing..." else "Test Fibre on Hub", color = Color.White, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        item {
            Surface(color = QcCard, shape = QcCorner, border = BorderStroke(1.dp, QcBorder), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("THIS DEVICE SPECS & SYNC", color = QcMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    SpecRow("Device", state.localSpecs.motherboardModel)
                    SpecRow("Processor", state.localSpecs.cpuModel)
                    SpecRow("Memory", "${state.localSpecs.ramSummary} (${state.localSpecs.ramPct.toInt()}% used)")
                    SpecRow("Storage & Battery", state.localSpecs.storageHealthSummary)
                    SpecRow("Display & Uptime", "${state.localSpecs.gpuModel} · ${state.localSpecs.systemUptimeLabel}")
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { vm.registerAndHeartbeat() },
                            shape = QcCorner,
                            border = BorderStroke(1.dp, QcBorder),
                            modifier = Modifier.weight(1f)
                        ) { Text("Sync Device", color = Color.White, fontSize = 12.sp) }

                        OutlinedButton(
                            onClick = { vm.checkForUpdates(silent = false) },
                            shape = QcCorner,
                            border = BorderStroke(1.dp, QcBorder),
                            modifier = Modifier.weight(1f)
                        ) { Text("App Update (v${state.currentAppVersion})", color = Color.White, fontSize = 12.sp) }
                    }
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
            shape = QcCorner,
            border = BorderStroke(1.dp, QcOrange),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Auto-Find Hub on Home Wi-Fi", color = QcOrange, fontWeight = FontWeight.Bold)
        }

        OutlinedTextField(
            value = host,
            onValueChange = { host = it },
            label = { Text("Hub IP Address") },
            singleLine = true,
            shape = QcCorner,
            colors = fieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = port,
            onValueChange = { port = it },
            label = { Text("Hub Port (default 47910)") },
            singleLine = true,
            shape = QcCorner,
            colors = fieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = token,
            onValueChange = { token = it },
            label = { Text("Pairing or Mobile Remote PIN") },
            singleLine = true,
            shape = QcCorner,
            visualTransformation = PasswordVisualTransformation(),
            colors = fieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = deviceName,
            onValueChange = { deviceName = it },
            label = { Text("This Device Name") },
            singleLine = true,
            shape = QcCorner,
            colors = fieldColors(),
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = { vm.updateConnection(host, port, token, deviceName) },
            shape = QcCorner,
            colors = ButtonDefaults.buttonColors(containerColor = QcOrange, contentColor = Color.White),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Save & Connect", color = Color.White, fontWeight = FontWeight.Bold)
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
