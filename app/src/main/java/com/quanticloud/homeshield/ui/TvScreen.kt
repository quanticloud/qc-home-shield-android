package com.quanticloud.homeshield.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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

@Composable
fun TvDashboardApp(vm: HubViewModel, state: HubUiState) {
    var showSetup by remember { mutableStateOf(!state.isConnected) }
    var host by remember(state.config.host) { mutableStateOf(state.config.host) }
    var token by remember(state.config.token) { mutableStateOf(state.config.token) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(QcBg)
            .padding(horizontal = 40.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("QC Home Shield · Android TV", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 26.sp)
                Text(
                    state.statusMessage,
                    color = if (state.isConnected) QcGreen else QcMuted,
                    fontSize = 14.sp
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(shape = QcCorner, 
                    onClick = { vm.refreshAll() },
                    colors = ButtonDefaults.buttonColors(containerColor = QcCard)
                ) { Text("Refresh", color = Color.White) }
                Button(shape = QcCorner, 
                    onClick = { showSetup = !showSetup },
                    colors = ButtonDefaults.buttonColors(containerColor = QcOrange, contentColor = Color.White)
                ) { Text(if (showSetup) "Hide Setup" else "Hub Setup") }
            }
        }

        if (showSetup) {
            Card(
                colors = CardDefaults.cardColors(containerColor = QcCard),
                border = BorderStroke(1.dp, QcBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = host,
                        onValueChange = { host = it },
                        label = { Text("Hub IP") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = token,
                        onValueChange = { token = it },
                        label = { Text("Pairing / Mobile PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.weight(1f)
                    )
                    Button(shape = QcCorner, 
                        onClick = { vm.discoverHub() },
                        colors = ButtonDefaults.buttonColors(containerColor = QcCard)
                    ) { Text("Auto-Find", color = QcOrange) }
                    Button(shape = QcCorner, 
                        onClick = {
                            vm.updateConnection(host, "47910", token, state.config.deviceName)
                            showSetup = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = QcOrange, contentColor = Color.White)
                    ) { Text("Connect") }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
            TvStatBox("Household Health", "${state.overview.avgHealthScore}%", QcGreen, Modifier.weight(1f))
            TvStatBox("Devices Online", "${state.overview.onlineCount} / ${state.overview.totalDevices}", QcBlue, Modifier.weight(1f))
            TvStatBox("Ads & Risks Blocked", "${state.overview.blockedToday}", QcOrange, Modifier.weight(1f))
            TvStatBox("TV LAN Speed", state.lanSpeed.summary, Color.White, Modifier.weight(1.4f))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            Button(shape = QcCorner, 
                onClick = { vm.runLanSpeedTest() },
                enabled = !state.isTestingSpeed,
                colors = ButtonDefaults.buttonColors(containerColor = QcOrange, contentColor = Color.White)
            ) { Text(if (state.isTestingSpeed) "Testing Speed..." else "Test TV Speed to Hub") }

            Button(shape = QcCorner, 
                onClick = { vm.registerAndHeartbeat() },
                colors = ButtonDefaults.buttonColors(containerColor = QcCard)
            ) { Text("Register TV with Hub", color = Color.White) }

            Button(shape = QcCorner, 
                onClick = { vm.sendAction("homework_2h") },
                colors = ButtonDefaults.buttonColors(containerColor = QcCard)
            ) { Text("Homework Mode (2h)", color = Color.White) }

            Button(shape = QcCorner, 
                onClick = { vm.sendAction("resume_social") },
                colors = ButtonDefaults.buttonColors(containerColor = QcCard)
            ) { Text("Resume Social", color = Color.White) }

            if (state.updateAvailableVersion != null) {
                Button(shape = QcCorner, 
                    onClick = { vm.downloadAndInstallUpdate() },
                    enabled = !state.isDownloadingUpdate,
                    colors = ButtonDefaults.buttonColors(containerColor = QcOrange, contentColor = Color.White)
                ) { Text(if (state.isDownloadingUpdate) "Downloading..." else "Install v${state.updateAvailableVersion}") }
            }
        }

        Text("Home Network Groups", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
            items(state.networkBlocks) { blk ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = QcCard),
                    border = BorderStroke(1.dp, QcBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(blk.blockName, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                        Text("${blk.online} online · ${blk.total} total", color = QcBlue, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun TvStatBox(label: String, value: String, color: Color, modifier: Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = QcCard),
        border = BorderStroke(1.dp, QcBorder),
        modifier = modifier
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(label, color = QcMuted, fontSize = 12.sp)
            Spacer(Modifier.height(6.dp))
            Text(value, color = color, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        }
    }
}
