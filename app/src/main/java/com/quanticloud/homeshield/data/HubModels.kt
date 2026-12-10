package com.quanticloud.homeshield.data

data class HubConfig(
    val host: String = "192.168.0.99",
    val port: Int = 47910,
    val token: String = "",
    val deviceId: String = "",
    val deviceName: String = "",
    val formFactor: String = "Phone"
) {
    val baseUrl: String
        get() = "http://${host.trim()}:$port"
}

data class HubOverview(
    val hubMachine: String = "QC Home Hub",
    val onlineCount: Int = 0,
    val totalDevices: Int = 0,
    val avgHealthScore: Int = 100,
    val blockedToday: Int = 0,
    val blockSocialMedia: Boolean = false,
    val safeWebEnabled: Boolean = true,
    val routerDnsModeEnabled: Boolean = false,
    val internetDownMbps: Double = 0.0,
    val internetUpMbps: Double = 0.0,
    val internetPingMs: Int = 0,
    val internetVerdict: String = "",
    val devices: List<PairedDeviceItem> = emptyList(),
    val owners: List<OwnerGroupSummary> = emptyList(),
    val pendingRequests: List<AccessRequestItem> = emptyList()
)

data class PairedDeviceItem(
    val id: String,
    val displayName: String,
    val edition: String,
    val deviceProfile: String,
    val ownerName: String = "",
    val ipAddress: String,
    val isOnline: Boolean,
    val healthScore: Int,
    val connectionType: String,
    val lanSpeedMbps: Double,
    val lanUploadSpeedMbps: Double,
    val lanPingMs: Int,
    val dataUsedTodayGb: Double,
    val dataUsedMonthGb: Double,
    val dnsBlockedToday: Int,
    val screenTimeBadge: String,
    val role: String = "Agent",
    val osVersion: String = "",
    val cpuModel: String = "",
    val ramSummary: String = "",
    val motherboardModel: String = "",
    val gpuModel: String = "",
    val storageHealthSummary: String = "",
    val systemUptimeLabel: String = "",
    val freeDiskGb: Double = 0.0,
    val totalDiskGb: Double = 0.0,
    val ramPct: Double = 0.0,
    val defenderOk: Boolean = true,
    val firewallOk: Boolean = true,
    val pendingUpdates: Int = 0
)


data class OwnerGroupSummary(
    val ownerName: String,
    val deviceCount: Int,
    val onlineCount: Int,
    val totalDataGb: Double,
    val blockedToday: Int,
    val screenMinutes: Int,
    val deviceNames: String
)

data class AccessRequestItem(
    val deviceId: String,
    val deviceName: String,
    val domain: String,
    val reason: String
)

data class NetworkBlockGroup(
    val blockName: String,
    val total: Int,
    val online: Int,
    val devices: List<NetworkHostRow>
)

data class NetworkHostRow(
    val ipAddress: String,
    val macAddress: String,
    val displayTitle: String,
    val vendor: String,
    val isOnline: Boolean,
    val isManagedAgent: Boolean
)

data class LanSpeedResult(
    val downMbps: Double = 0.0,
    val upMbps: Double = 0.0,
    val pingMs: Int = 0,
    val summary: String = "Not tested yet"
)

data class AndroidHardwareSpecs(
    val cpuModel: String = "",
    val ramSummary: String = "",
    val motherboardModel: String = "",
    val gpuModel: String = "",
    val storageHealthSummary: String = "",
    val systemUptimeLabel: String = "",
    val freeDiskGb: Double = 0.0,
    val totalDiskGb: Double = 0.0,
    val ramPct: Double = 0.0
)

data class AndroidUpdateInfo(
    val latestVersion: String = "0.0.0",
    val available: Boolean = false,
    val downloadPath: String = "/updates/android-latest.apk"
)
