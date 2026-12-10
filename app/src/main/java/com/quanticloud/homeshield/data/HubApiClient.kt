package com.quanticloud.homeshield.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class HubApiClient {

    suspend fun discoverHubUdp(timeoutMs: Int = 2500): Pair<String, Int>? = withContext(Dispatchers.IO) {
        var socket: DatagramSocket? = null
        try {
            socket = DatagramSocket(47911).apply {
                soTimeout = timeoutMs
                reuseAddress = true
            }
            val buf = ByteArray(512)
            val packet = DatagramPacket(buf, buf.size)
            socket.receive(packet)
            val msg = String(packet.data, 0, packet.length, Charsets.UTF_8).trim()
            if (msg.startsWith("QC_HUB|")) {
                val parts = msg.split("|")
                val port = parts.getOrNull(2)?.toIntOrNull() ?: 47910
                val ip = packet.address?.hostAddress ?: return@withContext null
                return@withContext ip to port
            }
        } catch (_: Exception) {
        } finally {
            try { socket?.close() } catch (_: Exception) {}
        }
        null
    }

    suspend fun fetchOverview(cfg: HubConfig): Result<HubOverview> = withContext(Dispatchers.IO) {
        runCatching {
            val json = getJson("${cfg.baseUrl}/api/v1/android/overview", cfg.token)
            val obj = JSONObject(json)
            val policy = obj.optJSONObject("policy")
            val speed = obj.optJSONObject("internetSpeed")

            val devicesList = mutableListOf<PairedDeviceItem>()
            val devArr = obj.optJSONArray("devices")
            if (devArr != null) {
                for (i in 0 until devArr.length()) {
                    val d = devArr.getJSONObject(i)
                    devicesList.add(
                        PairedDeviceItem(
                            id = d.optString("id"),
                            displayName = d.optString("displayName"),
                            edition = d.optString("edition"),
                            deviceProfile = d.optString("deviceProfile", "Family"),
                            ownerName = d.optString("ownerName", ""),
                            ipAddress = d.optString("ipAddress"),
                            isOnline = d.optBoolean("isOnline"),
                            healthScore = d.optInt("healthScore", 100),
                            connectionType = d.optString("connectionType"),
                            lanSpeedMbps = d.optDouble("lanSpeedMbps", 0.0),
                            lanUploadSpeedMbps = d.optDouble("lanUploadSpeedMbps", 0.0),
                            lanPingMs = d.optInt("lanPingMs", 0),
                            dataUsedTodayGb = d.optDouble("dataUsedTodayGb", 0.0),
                            dataUsedMonthGb = d.optDouble("dataUsedMonthGb", 0.0),
                            dnsBlockedToday = d.optInt("dnsBlockedToday", 0),
                            screenTimeBadge = d.optString("screenTimeBadge"),
                            role = d.optString("role", "Agent"),
                            osVersion = d.optString("osVersion"),
                            cpuModel = d.optString("cpuModel"),
                            ramSummary = d.optString("ramSummary"),
                            motherboardModel = d.optString("motherboardModel"),
                            gpuModel = d.optString("gpuModel"),
                            storageHealthSummary = d.optString("storageHealthSummary"),
                            systemUptimeLabel = d.optString("systemUptimeLabel"),
                            freeDiskGb = d.optDouble("freeDiskGb", 0.0),
                            totalDiskGb = d.optDouble("totalDiskGb", 0.0),
                            ramPct = d.optDouble("ramPct", 0.0),
                            defenderOk = d.optBoolean("defenderOk", true),
                            firewallOk = d.optBoolean("firewallOk", true),
                            pendingUpdates = d.optInt("pendingUpdates", 0)
                        )
                    )
                }
            }


            val ownersList = mutableListOf<OwnerGroupSummary>()
            val ownersArr = obj.optJSONArray("owners")
            if (ownersArr != null) {
                for (i in 0 until ownersArr.length()) {
                    val o = ownersArr.getJSONObject(i)
                    ownersList.add(
                        OwnerGroupSummary(
                            ownerName = o.optString("ownerName"),
                            deviceCount = o.optInt("deviceCount", 0),
                            onlineCount = o.optInt("onlineCount", 0),
                            totalDataGb = o.optDouble("totalDataGb", 0.0),
                            blockedToday = o.optInt("blockedToday", 0),
                            screenMinutes = o.optInt("screenMinutes", 0),
                            deviceNames = o.optString("deviceNames")
                        )
                    )
                }
            }

            val reqList = mutableListOf<AccessRequestItem>()
            val reqArr = obj.optJSONArray("pendingAccessRequests")
            if (reqArr != null) {
                for (i in 0 until reqArr.length()) {
                    val r = reqArr.getJSONObject(i)
                    reqList.add(
                        AccessRequestItem(
                            deviceId = r.optString("deviceId"),
                            deviceName = r.optString("deviceName"),
                            domain = r.optString("domain"),
                            reason = r.optString("reason")
                        )
                    )
                }
            }

            HubOverview(
                hubMachine = obj.optString("hubMachine", "QC Home Hub"),
                onlineCount = obj.optInt("onlineCount"),
                totalDevices = obj.optInt("totalDevices"),
                avgHealthScore = obj.optInt("avgHealthScore", 100),
                blockedToday = obj.optInt("blockedToday"),
                blockSocialMedia = policy?.optBoolean("blockSocialMedia") ?: false,
                safeWebEnabled = policy?.optBoolean("safeWebEnabled") ?: true,
                routerDnsModeEnabled = policy?.optBoolean("routerDnsModeEnabled") ?: false,
                internetDownMbps = speed?.optDouble("downloadMbps", 0.0) ?: 0.0,
                internetUpMbps = speed?.optDouble("uploadMbps", 0.0) ?: 0.0,
                internetPingMs = speed?.optInt("pingMs", 0) ?: 0,
                internetVerdict = speed?.optString("verdict", "") ?: "",
                devices = devicesList,
                owners = ownersList,
                pendingRequests = reqList
            )
        }
    }

    suspend fun fetchNetworkBlocks(cfg: HubConfig): Result<List<NetworkBlockGroup>> = withContext(Dispatchers.IO) {
        runCatching {
            val json = getJson("${cfg.baseUrl}/api/v1/android/network", cfg.token)
            val obj = JSONObject(json)
            val blocksArr = obj.optJSONArray("blocks")
            val out = mutableListOf<NetworkBlockGroup>()
            if (blocksArr != null) {
                for (i in 0 until blocksArr.length()) {
                    val b = blocksArr.getJSONObject(i)
                    val devs = mutableListOf<NetworkHostRow>()
                    val dArr = b.optJSONArray("devices")
                    if (dArr != null) {
                        for (j in 0 until dArr.length()) {
                            val h = dArr.getJSONObject(j)
                            devs.add(
                                NetworkHostRow(
                                    ipAddress = h.optString("ipAddress"),
                                    macAddress = h.optString("macAddress"),
                                    displayTitle = h.optString("displayTitle"),
                                    vendor = h.optString("vendor"),
                                    isOnline = h.optBoolean("isOnline"),
                                    isManagedAgent = h.optBoolean("isManagedAgent")
                                )
                            )
                        }
                    }
                    out.add(
                        NetworkBlockGroup(
                            blockName = b.optString("block"),
                            total = b.optInt("total"),
                            online = b.optInt("online"),
                            devices = devs
                        )
                    )
                }
            }
            out
        }
    }

    suspend fun sendMobileAction(
        cfg: HubConfig,
        action: String,
        deviceId: String = "",
        domain: String = ""
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val body = JSONObject().apply {
                put("action", action)
                put("deviceId", deviceId)
                put("domain", domain)
            }.toString()
            val resp = postJson("${cfg.baseUrl}/api/mobile/action", cfg.token, body)
            JSONObject(resp).optString("message", "Done!")
        }
    }

    suspend fun registerDevice(cfg: HubConfig, osVersion: String, localIp: String, specs: AndroidHardwareSpecs): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = JSONObject().apply {
                    put("deviceId", cfg.deviceId)
                    put("deviceName", cfg.deviceName)
                    put("formFactor", cfg.formFactor)
                    put("osVersion", osVersion)
                    put("appVersion", "0.9.7")
                    put("ipAddress", localIp)
                    put("deviceProfile", "Family")
                    put("cpuModel", specs.cpuModel)
                    put("ramSummary", specs.ramSummary)
                    put("motherboardModel", specs.motherboardModel)
                    put("gpuModel", specs.gpuModel)
                    put("storageHealthSummary", specs.storageHealthSummary)
                    put("systemUptimeLabel", specs.systemUptimeLabel)
                    put("freeDiskGb", specs.freeDiskGb)
                    put("totalDiskGb", specs.totalDiskGb)
                    put("ramPct", specs.ramPct)
                }.toString()
                val resp = postJson("${cfg.baseUrl}/api/v1/android/register", cfg.token, body)
                val obj = JSONObject(resp)
                obj.optString("deviceId", cfg.deviceId)
            }
        }

    suspend fun sendHeartbeat(
        cfg: HubConfig,
        osVersion: String,
        localIp: String,
        connType: String,
        linkMbps: Int,
        specs: AndroidHardwareSpecs
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            val body = JSONObject().apply {
                put("deviceId", cfg.deviceId)
                put("deviceName", cfg.deviceName)
                put("formFactor", cfg.formFactor)
                put("osVersion", osVersion)
                put("appVersion", "0.9.7")
                put("ipAddress", localIp)
                put("connectionType", connType)
                put("linkSpeedMbps", linkMbps)
                put("wifiSignalPct", 0)
                put("safeDnsActive", false)
                put("cpuModel", specs.cpuModel)
                put("ramSummary", specs.ramSummary)
                put("motherboardModel", specs.motherboardModel)
                put("gpuModel", specs.gpuModel)
                put("storageHealthSummary", specs.storageHealthSummary)
                put("systemUptimeLabel", specs.systemUptimeLabel)
                put("freeDiskGb", specs.freeDiskGb)
                put("totalDiskGb", specs.totalDiskGb)
                put("ramPct", specs.ramPct)
            }.toString()
            val resp = postJson("${cfg.baseUrl}/api/v1/android/heartbeat", cfg.token, body)
            JSONObject(resp).optBoolean("accepted", false)
        }
    }

    suspend fun runTwoWayLanSpeedTest(cfg: HubConfig): Result<LanSpeedResult> = withContext(Dispatchers.IO) {
        runCatching {
            val tPingStart = System.nanoTime()
            getJson("${cfg.baseUrl}/api/hub/ping", cfg.token)
            val pingMs = ((System.nanoTime() - tPingStart) / 1_000_000L).toInt().coerceAtLeast(1)

            // Download 4 MB
            val tDownStart = System.nanoTime()
            val downConn = (URL("${cfg.baseUrl}/api/hub/speedtest-payload").openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 15000
            }
            var downBytes = 0L
            downConn.inputStream.use { inp ->
                val buf = ByteArray(65536)
                while (true) {
                    val r = inp.read(buf)
                    if (r <= 0) break
                    downBytes += r
                }
            }
            downConn.disconnect()
            val downSec = ((System.nanoTime() - tDownStart) / 1_000_000_000.0).coerceAtLeast(0.005)
            val downMbps = (downBytes * 8.0 / 1_000_000.0) / downSec

            // Upload 2 MB
            val upBuf = ByteArray(2 * 1024 * 1024)
            val tUpStart = System.nanoTime()
            val upConn = (URL("${cfg.baseUrl}/api/hub/speedtest-upload").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 5000
                readTimeout = 15000
                setRequestProperty("Content-Type", "application/octet-stream")
                setFixedLengthStreamingMode(upBuf.size)
            }
            upConn.outputStream.use { it.write(upBuf) }
            val code = upConn.responseCode
            upConn.disconnect()
            val upSec = ((System.nanoTime() - tUpStart) / 1_000_000_000.0).coerceAtLeast(0.005)
            val upMbps = if (code in 200..299) (upBuf.size * 8.0 / 1_000_000.0) / upSec else 0.0

            LanSpeedResult(
                downMbps = kotlin.math.round(downMbps * 10.0) / 10.0,
                upMbps = kotlin.math.round(upMbps * 10.0) / 10.0,
                pingMs = pingMs,
                summary = String.format(java.util.Locale.US, "%.1f↓ / %.1f↑ Mbps (%d ms ping)", downMbps, upMbps, pingMs)
            )
        }
    }

    suspend fun listenSse(cfg: HubConfig, isActive: () -> Boolean, onEvent: (String) -> Unit) =
        withContext(Dispatchers.IO) {
            var conn: HttpURLConnection? = null
            try {
                val enc = URLEncoder.encode(cfg.token, "UTF-8")
                conn = (URL("${cfg.baseUrl}/api/events/stream?token=$enc").openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 45000
                    setRequestProperty("Accept", "text/event-stream")
                }
                if (conn.responseCode !in 200..299) return@withContext
                BufferedReader(InputStreamReader(conn.inputStream)).use { reader ->
                    var currentEvent = ""
                    while (isActive()) {
                        val line = reader.readLine() ?: break
                        if (line.startsWith("event:")) {
                            currentEvent = line.removePrefix("event:").trim()
                        } else if (line.isBlank() && currentEvent.isNotEmpty()) {
                            if (currentEvent != "connected") onEvent(currentEvent)
                            currentEvent = ""
                        }
                    }
                }
            } catch (_: Exception) {
            } finally {
                try { conn?.disconnect() } catch (_: Exception) {}
            }
        }


    suspend fun checkAndroidUpdate(cfg: HubConfig): Result<AndroidUpdateInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val json = getJson("${cfg.baseUrl}/api/v1/android/update-info", cfg.token)
            val obj = JSONObject(json)
            AndroidUpdateInfo(
                latestVersion = obj.optString("latestVersion", "0.0.0"),
                available = obj.optBoolean("available", false),
                downloadPath = obj.optString("downloadPath", "/updates/android-latest.apk")
            )
        }
    }

    suspend fun downloadApkUpdate(cfg: HubConfig, downloadPath: String, destFile: java.io.File): Result<java.io.File> =
        withContext(Dispatchers.IO) {
            runCatching {
                destFile.parentFile?.mkdirs()
                val conn = (URL("${cfg.baseUrl}$downloadPath").openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8000
                    readTimeout = 60000
                    setRequestProperty("X-QC-Pairing-Token", cfg.token)
                }
                try {
                    val code = conn.responseCode
                    if (code !in 200..299) throw IllegalStateException("HTTP $code")
                    conn.inputStream.use { inp ->
                        destFile.outputStream().use { out ->
                            inp.copyTo(out)
                        }
                    }
                    destFile
                } finally {
                    conn.disconnect()
                }
            }
        }


    suspend fun updateDeviceMeta(cfg: HubConfig, deviceId: String, friendlyName: String, profile: String, ownerName: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = JSONObject().apply {
                    put("deviceId", deviceId)
                    put("friendlyName", friendlyName)
                    put("deviceProfile", profile)
                    put("ownerName", ownerName)
                }.toString()
                val resp = postJson("${cfg.baseUrl}/api/v1/android/device/meta", cfg.token, body)
                JSONObject(resp).optString("message", "Saved.")
            }
        }

    suspend fun deleteDevice(cfg: HubConfig, deviceId: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = JSONObject().apply { put("deviceId", deviceId) }.toString()
                val resp = postJson("${cfg.baseUrl}/api/v1/android/device/delete", cfg.token, body)
                JSONObject(resp).optString("message", "Removed.")
            }
        }

    suspend fun moveNetworkDevice(cfg: HubConfig, macAddress: String, targetBlock: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = JSONObject().apply {
                    put("macAddress", macAddress)
                    put("targetBlock", targetBlock)
                }.toString()
                val resp = postJson("${cfg.baseUrl}/api/v1/android/network/move", cfg.token, body)
                JSONObject(resp).optString("message", "Moved.")
            }
        }

    suspend fun runHubInternetSpeedTest(cfg: HubConfig): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val resp = postJson("${cfg.baseUrl}/api/v1/android/speedtest-internet", cfg.token, "{}")
                JSONObject(resp).optString("verdict", "Fibre speed test complete.")
            }
        }

    private fun getJson(urlStr: String, token: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 5000
            readTimeout = 8000
            setRequestProperty("X-QC-Pairing-Token", token)
        }
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() } ?: ""
            if (code !in 200..299) throw IllegalStateException("HTTP $code: $body")
            return body
        } finally {
            conn.disconnect()
        }
    }

    private fun postJson(urlStr: String, token: String, jsonBody: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 5000
            readTimeout = 8000
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("X-QC-Pairing-Token", token)
        }
        try {
            conn.outputStream.use { it.write(jsonBody.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() } ?: ""
            if (code !in 200..299) throw IllegalStateException("HTTP $code: $body")
            return body
        } finally {
            conn.disconnect()
        }
    }
}
