package com.quanticloud.homeshield.viewmodel

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.app.ActivityManager
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.net.Uri
import android.os.SystemClock
import androidx.core.content.FileProvider
import java.io.File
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
    val statusMessage: String = "",
    val overview: HubOverview = HubOverview(),
    val networkBlocks: List<NetworkBlockGroup> = emptyList(),
    val selectedBlockName: String = "Windows PCs",
    val lanSpeed: LanSpeedResult = LanSpeedResult(),
    val localSpecs: AndroidHardwareSpecs = AndroidHardwareSpecs(),
    val currentAppVersion: String = "0.9.7",
    val updateAvailableVersion: String? = null,
    val isDownloadingUpdate: Boolean = false,
    val isTestingInternetSpeed: Boolean = false,
    val selectedDeviceId: String? = null,
    val networkSearchQuery: String = ""
)

class HubViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = app.getSharedPreferences("qc_home_shield_prefs", Context.MODE_PRIVATE)
    private val api = HubApiClient()

    private val isTvDevice: Boolean = (app.resources.configuration.uiMode and Configuration.UI_MODE_TYPE_MASK) == Configuration.UI_MODE_TYPE_TELEVISION

    private val _uiState = MutableStateFlow(HubUiState(config = loadSavedConfig()))
    val uiState: StateFlow<HubUiState> = _uiState.asStateFlow()

    private var sseJob: Job? = null
    private var heartbeatJob: Job? = null

    init {
        _uiState.value = _uiState.value.copy(localSpecs = collectAndroidSpecs())
        if (_uiState.value.config.token.isNotBlank()) {
            refreshAll()
            startSseLoop()
            startHeartbeatLoop()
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
        startHeartbeatLoop()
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
                    statusMessage = ""
                )
                checkForUpdates(silent = true)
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

            val specs = collectAndroidSpecs()
            _uiState.value = _uiState.value.copy(localSpecs = specs)
            api.registerDevice(cfg, osVer, localIp, specs)
                .onSuccess {
                    api.sendHeartbeat(cfg, osVer, localIp, connType, linkMbps, specs)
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

    private fun collectAndroidSpecs(): AndroidHardwareSpecs {
        val app = getApplication<Application>()
        val cores = Runtime.getRuntime().availableProcessors()
        val soc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Build.SOC_MODEL.takeIf { it.isNotBlank() && it != "unknown" } ?: Build.HARDWARE
        } else {
            Build.HARDWARE
        }
        val cpuModel = "$soc ($cores cores · ${Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64"})"

        var ramSummary = ""
        var ramPct = 0.0
        try {
            val am = app.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val mi = ActivityManager.MemoryInfo()
            am.getMemoryInfo(mi)
            val totalGb = mi.totalMem / 1_073_741_824.0
            val usedGb = (mi.totalMem - mi.availMem) / 1_073_741_824.0
            ramPct = kotlin.math.round((usedGb / totalGb.coerceAtLeast(0.1)) * 100.0)
            ramSummary = String.format(java.util.Locale.US, "%.1f GB RAM", totalGb)
        } catch (_: Exception) {}

        var freeGb = 0.0
        var totalGb = 0.0
        try {
            val stat = StatFs(Environment.getDataDirectory().path)
            totalGb = kotlin.math.round((stat.totalBytes / 1_073_741_824.0) * 10.0) / 10.0
            freeGb = kotlin.math.round((stat.availableBytes / 1_073_741_824.0) * 10.0) / 10.0
        } catch (_: Exception) {}

        var batteryNote = ""
        try {
            val bat = app.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            if (bat != null) {
                val level = bat.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = bat.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                val temp = bat.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10.0
                if (level >= 0) {
                    val pct = (level * 100) / scale
                    batteryNote = if (temp > 5) {
                        String.format(java.util.Locale.US, " · Battery %d%% (%.0f°C)", pct, temp)
                    } else {
                        " · Battery $pct%"
                    }
                }
            }
        } catch (_: Exception) {}

        val storageSummary = String.format(java.util.Locale.US, "%.1f / %.1f GB free%s", freeGb, totalGb, batteryNote)
        val dm = app.resources.displayMetrics
        val gpuDisplay = "${dm.widthPixels}x${dm.heightPixels} (${if (isTvDevice) "Android TV" else "Mobile"} Display)"
        val mfg = Build.MANUFACTURER.replaceFirstChar { it.uppercase() }
        val boardModel = "$mfg ${Build.MODEL}".trim()

        val upSec = SystemClock.elapsedRealtime() / 1000L
        val days = upSec / 86400
        val hrs = (upSec % 86400) / 3600
        val mins = (upSec % 3600) / 60
        val uptimeLabel = when {
            days > 0 -> "Up ${days}d ${hrs}h"
            hrs > 0 -> "Up ${hrs}h ${mins}m"
            else -> "Up ${mins}m"
        }

        return AndroidHardwareSpecs(
            cpuModel = cpuModel,
            ramSummary = ramSummary,
            motherboardModel = boardModel,
            gpuModel = gpuDisplay,
            storageHealthSummary = storageSummary,
            systemUptimeLabel = uptimeLabel,
            freeDiskGb = freeGb,
            totalDiskGb = totalGb,
            ramPct = ramPct
        )
    }

    fun checkForUpdates(silent: Boolean = false) {
        val cfg = _uiState.value.config
        if (cfg.host.isBlank() || cfg.token.isBlank()) return
        viewModelScope.launch {
            api.checkAndroidUpdate(cfg)
                .onSuccess { info ->
                    if (info.available && isNewerVersion(info.latestVersion, _uiState.value.currentAppVersion)) {
                        _uiState.value = _uiState.value.copy(
                            updateAvailableVersion = info.latestVersion,
                            statusMessage = "Update v${info.latestVersion} is ready on your Hub!"
                        )
                    } else {
                        _uiState.value = _uiState.value.copy(updateAvailableVersion = null)
                        if (!silent) {
                            _uiState.value = _uiState.value.copy(statusMessage = "You're on the latest version (v${_uiState.value.currentAppVersion}).")
                        }
                    }
                }
                .onFailure { err ->
                    if (!silent) _uiState.value = _uiState.value.copy(statusMessage = "Update check failed: ${err.message}")
                }
        }
    }

    fun downloadAndInstallUpdate() {
        val cfg = _uiState.value.config
        if (_uiState.value.isDownloadingUpdate) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isDownloadingUpdate = true,
                statusMessage = "Downloading update over Wi-Fi from Hub..."
            )
            val app = getApplication<Application>()
            val dest = File(File(app.cacheDir, "updates"), "qc-home-shield-update.apk")
            api.downloadApkUpdate(cfg, "/updates/android-latest.apk", dest)
                .onSuccess { file ->
                    _uiState.value = _uiState.value.copy(
                        isDownloadingUpdate = false,
                        statusMessage = "Opening Android installer..."
                    )
                    val uri: Uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, "application/vnd.android.package-archive")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    app.startActivity(intent)
                }
                .onFailure { err ->
                    _uiState.value = _uiState.value.copy(
                        isDownloadingUpdate = false,
                        statusMessage = "Update download failed: ${err.message}"
                    )
                }
        }
    }

    private fun isNewerVersion(remote: String, current: String): Boolean {
        val rParts = remote.split(".").map { it.toIntOrNull() ?: 0 }
        val cParts = current.split(".").map { it.toIntOrNull() ?: 0 }
        val max = maxOf(rParts.size, cParts.size)
        for (i in 0 until max) {
            val r = rParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    fun openDeviceDetail(deviceId: String?) {
        _uiState.value = _uiState.value.copy(selectedDeviceId = deviceId)
    }

    fun setNetworkSearch(query: String) {
        _uiState.value = _uiState.value.copy(networkSearchQuery = query)
    }

    fun clearStatusMessage() {
        _uiState.value = _uiState.value.copy(statusMessage = "")
    }

    fun saveDeviceMeta(deviceId: String, friendlyName: String, profile: String, ownerName: String) {
        val cfg = _uiState.value.config
        viewModelScope.launch {
            api.updateDeviceMeta(cfg, deviceId, friendlyName, profile, ownerName)
                .onSuccess { msg ->
                    _uiState.value = _uiState.value.copy(statusMessage = msg)
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.value = _uiState.value.copy(statusMessage = "Save failed: ${err.message}")
                }
        }
    }

    fun deleteDevice(deviceId: String) {
        val cfg = _uiState.value.config
        viewModelScope.launch {
            api.deleteDevice(cfg, deviceId)
                .onSuccess { msg ->
                    _uiState.value = _uiState.value.copy(selectedDeviceId = null, statusMessage = msg)
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.value = _uiState.value.copy(statusMessage = "Remove failed: ${err.message}")
                }
        }
    }

    fun moveNetworkDevice(macAddress: String, targetBlock: String) {
        val cfg = _uiState.value.config
        viewModelScope.launch {
            api.moveNetworkDevice(cfg, macAddress, targetBlock)
                .onSuccess { msg ->
                    _uiState.value = _uiState.value.copy(statusMessage = msg)
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.value = _uiState.value.copy(statusMessage = "Move failed: ${err.message}")
                }
        }
    }

    fun runHubInternetSpeedTest() {
        val cfg = _uiState.value.config
        if (_uiState.value.isTestingInternetSpeed) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isTestingInternetSpeed = true, statusMessage = "Testing fibre speed on Hub...")
            api.runHubInternetSpeedTest(cfg)
                .onSuccess { verdict ->
                    _uiState.value = _uiState.value.copy(isTestingInternetSpeed = false, statusMessage = verdict)
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.value = _uiState.value.copy(isTestingInternetSpeed = false, statusMessage = "Fibre test failed: ${err.message}")
                }
        }
    }

    private fun startHeartbeatLoop() {
        heartbeatJob?.cancel()
        val cfg = _uiState.value.config
        if (cfg.host.isBlank() || cfg.token.isBlank()) return
        heartbeatJob = viewModelScope.launch {
            while (isActive) {
                try {
                    val cur = _uiState.value.config
                    val osVer = "${if (isTvDevice) "Android TV" else "Android"} ${Build.VERSION.RELEASE}"
                    val localIp = getLocalIpAddress()
                    val (connType, linkMbps) = getNetworkSummary()
                    val specs = collectAndroidSpecs()
                    _uiState.value = _uiState.value.copy(localSpecs = specs)
                    api.registerDevice(cur, osVer, localIp, specs)
                    api.sendHeartbeat(cur, osVer, localIp, connType, linkMbps, specs)
                } catch (_: Exception) {}
                delay(60_000)
            }
        }
    }
}
