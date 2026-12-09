package com.quanticloud.homeshield.viewmodel

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.quanticloud.homeshield.data.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.UUID

data class HubUiState(
    val config: HubConfig = HubConfig(),
    val isConnected: Boolean = false,
    val isSseLive: Boolean = false,
    val isLoading: Boolean = false,
    val isTestingSpeed: Boolean = false,
    val statusMessage: String = "Enter your Hub IP and PIN to connect.",
    val overview: HubOverview = HubOverview(),
    val networkBlocks: List<NetworkBlockGroup> = emptyList(),
    val selectedBlockName: String = "Windows PCs",
    val lanSpeed: LanSpeedResult = LanSpeedResult()
)

class HubViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = app.getSharedPreferences("qc_home_shield_prefs", Context.MODE_PRIVATE)
    private val api = HubApiClient()

    private val isTvDevice: Boolean = (app.resources.configuration.uiMode and Configuration.UI_MODE_TYPE_MASK) == Configuration.UI_MODE_TYPE_TELEVISION

    private val _uiState = MutableStateFlow(HubUiState(config = loadSavedConfig()))
    val uiState: StateFlow<HubUiState> = _uiState.asStateFlow()

    private var sseJob: Job? = null

    init {
        if (_uiState.value.config.token.isNotBlank()) {
            refreshAll()
            startSseLoop()
        }
    }

    private fun loadSavedConfig(): HubConfig {
        var devId = prefs.getString("device_id", "") ?: ""
        if (devId.isBlank()) {
            devId = "android-${UUID.randomUUID().toString().replace("-", "").take(12)}"
            prefs.edit().putString("device_id", devId).apply()
        }
        val defaultName = Build.MODEL ?: if (isTvDevice) "Android TV" else "Android Device"
        return HubConfig(
            host = prefs.getString("hub_host", "192.168.0.99") ?: "192.168.0.99",
            port = prefs.getInt("hub_port", 47910),
            token = prefs.getString("hub_token", "") ?: "",
            deviceId = devId,
            deviceName = prefs.getString("device_name", defaultName) ?: defaultName,
            formFactor = if (isTvDevice) "AndroidTV" else "Phone"
        )
    }

    fun updateConnection(host: String, portStr: String, token: String, deviceName: String) {
        val port = portStr.toIntOrNull() ?: 47910
        val cleanHost = host.trim()
        val cleanToken = token.trim()
        val cleanName = deviceName.trim().ifBlank { Build.MODEL ?: "Android Device" }

        prefs.edit()
            .putString("hub_host", cleanHost)
            .putInt("hub_port", port)
            .putString("hub_token", cleanToken)
            .putString("device_name", cleanName)
            .apply()

        val updated = _uiState.value.config.copy(
            host = cleanHost,
            port = port,
            token = cleanToken,
            deviceName = cleanName
        )
        _uiState.value = _uiState.value.copy(config = updated)
        refreshAll()
        startSseLoop()
    }

    fun discoverHub() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, statusMessage = "Listening for Hub on home Wi-Fi...")
            val found = api.discoverHubUdp(3000)
            if (found != null) {
                val (ip, port) = found
                val updated = _uiState.value.config.copy(host = ip, port = port)
                prefs.edit().putString("hub_host", ip).putInt("hub_port", port).apply()
                _uiState.value = _uiState.value.copy(
                    config = updated,
                    isLoading = false,
                    statusMessage = "Found Hub at $ip:$port! Enter your Pairing/Mobile PIN and tap Connect."
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    statusMessage = "No Hub beacon heard — enter your Hub IP (e.g. 192.168.0.99) manually."
                )
            }
        }
    }

    fun refreshAll() {
        val cfg = _uiState.value.config
        if (cfg.host.isBlank() || cfg.token.isBlank()) {
            _uiState.value = _uiState.value.copy(statusMessage = "Enter your Hub IP and Pairing/Mobile PIN.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            val ovRes = api.fetchOverview(cfg)
            val netRes = api.fetchNetworkBlocks(cfg)
            ovRes.onSuccess { ov ->
                val blocks = netRes.getOrDefault(_uiState.value.networkBlocks)
                val sel = if (blocks.any { it.blockName == _uiState.value.selectedBlockName }) {
                    _uiState.value.selectedBlockName
                } else {
                    blocks.firstOrNull()?.blockName ?: "Windows PCs"
                }
                _uiState.value = _uiState.value.copy(
                    isConnected = true,
                    isLoading = false,
                    overview = ov,
                    networkBlocks = blocks,
                    selectedBlockName = sel,
                    statusMessage = "Connected to ${ov.hubMachine}"
                )
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isConnected = false,
                    isLoading = false,
                    statusMessage = "Connection failed: ${err.message}"
                )
            }
        }
    }

    fun selectNetworkBlock(name: String) {
        _uiState.value = _uiState.value.copy(selectedBlockName = name)
    }

    fun sendAction(action: String, deviceId: String = "", domain: String = "") {
        val cfg = _uiState.value.config
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            api.sendMobileAction(cfg, action, deviceId, domain)
                .onSuccess { msg ->
                    _uiState.value = _uiState.value.copy(statusMessage = msg)
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.value = _uiState.value.copy(isLoading = false, statusMessage = "Action failed: ${err.message}")
                }
        }
    }

    fun registerAndHeartbeat() {
        val cfg = _uiState.value.config
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, statusMessage = "Registering device with Hub...")
            val osVer = "${if (isTvDevice) "Android TV" else "Android"} ${Build.VERSION.RELEASE}"
            val localIp = getLocalIpAddress()
            val (connType, linkMbps) = getNetworkSummary()

            api.registerDevice(cfg, osVer, localIp)
                .onSuccess {
                    api.sendHeartbeat(cfg, osVer, localIp, connType, linkMbps)
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        statusMessage = "Registered '${cfg.deviceName}' (${cfg.formFactor}) with Hub!"
                    )
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.value = _uiState.value.copy(isLoading = false, statusMessage = "Register failed: ${err.message}")
                }
        }
    }

    fun runLanSpeedTest() {
        val cfg = _uiState.value.config
        if (_uiState.value.isTestingSpeed) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isTestingSpeed = true, statusMessage = "Testing download & upload speed to Hub...")
            api.runTwoWayLanSpeedTest(cfg)
                .onSuccess { res ->
                    _uiState.value = _uiState.value.copy(
                        isTestingSpeed = false,
                        lanSpeed = res,
                        statusMessage = "LAN Speed: ${res.summary}"
                    )
                }
                .onFailure { err ->
                    _uiState.value = _uiState.value.copy(
                        isTestingSpeed = false,
                        statusMessage = "Speed test failed: ${err.message}"
                    )
                }
        }
    }

    private fun startSseLoop() {
        sseJob?.cancel()
        val cfg = _uiState.value.config
        if (cfg.host.isBlank() || cfg.token.isBlank()) return

        sseJob = viewModelScope.launch {
            while (isActive) {
                _uiState.value = _uiState.value.copy(isSseLive = true)
                api.listenSse(
                    cfg = cfg,
                    isActive = { isActive },
                    onEvent = { refreshAll() }
                )
                _uiState.value = _uiState.value.copy(isSseLive = false)
                delay(5000)
            }
        }
    }

    private fun getLocalIpAddress(): String {
        return try {
            NetworkInterface.getNetworkInterfaces().toList()
                .flatMap { it.inetAddresses.toList() }
                .firstOrNull { !it.isLoopbackAddress && it is Inet4Address }
                ?.hostAddress ?: ""
        } catch (_: Exception) { "" }
    }

    private fun getNetworkSummary(): Pair<String, Int> {
        return try {
            val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val net = cm.activeNetwork ?: return "Wi-Fi" to 0
            val caps = cm.getNetworkCapabilities(net) ?: return "Wi-Fi" to 0
            val type = when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                else -> "Cellular"
            }
            val kbps = caps.linkDownstreamBandwidthKbps
            type to (kbps / 1000)
        } catch (_: Exception) { "Wi-Fi" to 0 }
    }
}
