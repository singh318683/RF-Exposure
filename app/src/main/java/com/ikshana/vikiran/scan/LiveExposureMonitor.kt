package com.ikshana.vikiran.scan

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.ScanResult as WifiScanResult
import android.net.wifi.WifiManager
import android.os.Build
import android.os.SystemClock
import android.telephony.CellIdentity
import android.telephony.CellIdentityGsm
import android.telephony.CellIdentityLte
import android.telephony.CellIdentityNr
import android.telephony.CellInfo
import android.telephony.CellInfoGsm
import android.telephony.CellInfoLte
import android.telephony.CellInfoNr
import android.telephony.CellInfoTdscdma
import android.telephony.CellInfoWcdma
import android.telephony.CellSignalStrengthLte
import android.telephony.CellSignalStrengthNr
import android.telephony.PhoneStateListener
import android.telephony.ServiceState
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import com.ikshana.vikiran.domain.ExposureMath
import com.ikshana.vikiran.domain.RadioFrequency
import com.ikshana.vikiran.domain.RawScan
import com.ikshana.vikiran.domain.RfSource
import com.ikshana.vikiran.domain.SourceCategory
import com.ikshana.vikiran.domain.SourceEvaluation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.roundToInt

/**
 * Foreground-only scans. Wi-Fi is started about every 30 seconds because
 * Android throttles scans. Bluetooth and cell info are read on the shorter
 * loop that drives the on-screen number.
 */
class LiveExposureMonitor(private val context: Context) {
    private val _scans = kotlinx.coroutines.flow.MutableStateFlow(baseline())
    val scans: kotlinx.coroutines.flow.StateFlow<RawScan> = _scans

    private var job: Job? = null
    private var lastWifiScanAt = 0L
    private var bleStarted = false
    private var bleFailed = false
    private var callCallback: TelephonyCallback? = null

    private val callState = AtomicInteger(TelephonyManager.CALL_STATE_IDLE)
    private val callKnown = AtomicBoolean(false)
    private val freshCells = AtomicReference<List<CellInfo>?>(null)
    private val bleDevices = ConcurrentHashMap<String, BleSight>()

    fun start(scope: CoroutineScope) {
        if (job?.isActive == true) return
        scope.launch(Dispatchers.Main) { registerCallListener() }
        job = scope.launch(Dispatchers.IO) {
            while (isActive) {
                startBleIfPossible()
                maybeStartWifiScan()
                requestFreshCells()
                _scans.value = readOnce()
                delay(REFRESH_MS)
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
        stopBle()
        unregisterCallListener()
    }

    private fun readOnce(): RawScan {
        val messages = mutableListOf<String>()
        val wifi = readWifi(messages)
        val ble = readBle(messages)
        val cells = readCells(messages)
        val (onCell, onWifi) = networkFlags()
        val serving = cells
            .filter { it.registered && it.controlDbm != null }
            .maxByOrNull { it.controlDbm ?: Double.NEGATIVE_INFINITY }
        val voiceUp = voiceInService()
        return RawScan(
            sources = (cells.map { it.source } + wifi + ble)
                .distinctBy { it.id },
            inCall = callKnown.get() && callState.get() != TelephonyManager.CALL_STATE_IDLE,
            callStateKnown = callKnown.get(),
            canReadCells = canReadCells(),
            hasServingCell = serving != null || voiceUp,
            servingSignalDbm = serving?.controlDbm,
            servingSignalKind = serving?.controlKind,
            onCellularNetwork = onCell,
            onWifiNetwork = onWifi,
            messages = messages,
            manufacturer = Build.MANUFACTURER.orEmpty(),
            model = Build.MODEL.orEmpty(),
            timeMillis = System.currentTimeMillis(),
        )
    }

    private fun baseline(): RawScan {
        val (onCell, onWifi) = networkFlags()
        return RawScan(
            sources = emptyList(),
            inCall = false,
            callStateKnown = false,
            canReadCells = false,
            hasServingCell = false,
            servingSignalDbm = null,
            servingSignalKind = null,
            onCellularNetwork = onCell,
            onWifiNetwork = onWifi,
            messages = emptyList(),
            manufacturer = Build.MANUFACTURER.orEmpty(),
            model = Build.MODEL.orEmpty(),
            timeMillis = System.currentTimeMillis(),
        )
    }

    @SuppressLint("MissingPermission")
    private fun readWifi(messages: MutableList<String>): List<RfSource> {
        val wifi = context.getSystemService(WifiManager::class.java) ?: return emptyList()
        if (!canReadWifi()) return emptyList()
        if (!wifi.isWifiEnabled) {
            messages += "Wi-Fi is off, so only older scan results may appear."
        } else if (needsLocationServices() && !locationEnabled()) {
            messages += "Location services are off, so Wi-Fi and cell scans cannot run."
        }
        val results = try {
            wifi.scanResults.orEmpty()
        } catch (error: SecurityException) {
            Log.w(TAG, "Wi-Fi scan results unavailable", error)
            emptyList()
        }
        return results
            .groupBy { it.BSSID ?: "${it.SSID}:${it.frequency}" }
            .mapNotNull { (_, group) -> toWifiSource(group.maxBy { it.level }) }
    }

    private fun toWifiSource(result: WifiScanResult): RfSource? {
        val mhz = result.frequency
        if (mhz <= 0) return null
        return SourceEvaluation.evaluate(
            id = "wifi:${result.BSSID ?: result.SSID}:${mhz}",
            name = ssidOf(result),
            category = SourceCategory.WIFI,
            technology = "Wi-Fi",
            band = bandText(RadioFrequency.wifiBandLabel(mhz), mhz * 1_000_000.0, assumed = false),
            frequencyHz = mhz * 1_000_000.0,
            frequencyAssumed = false,
            signalDbm = result.level.toDouble(),
            signalKind = "RSSI",
            detail = channelWidthLabel(result),
        )
    }

    @Suppress("DEPRECATION")
    private fun ssidOf(result: WifiScanResult): String {
        val raw = if (Build.VERSION.SDK_INT >= 33) {
            ssidFromWifiSsid(result)
        } else {
            result.SSID
        }.orEmpty().trim().removePrefix("\"").removeSuffix("\"")
        if (raw.isEmpty() || raw == WifiManager.UNKNOWN_SSID || raw == "<unknown ssid>") {
            return "Hidden network"
        }
        return raw
    }

    @RequiresApi(33)
    private fun ssidFromWifiSsid(result: WifiScanResult): String? = result.wifiSsid?.toString()

    private fun channelWidthLabel(result: WifiScanResult): String? {
        if (Build.VERSION.SDK_INT >= 33 && is320Mhz(result)) return "320 MHz channel"
        return when (result.channelWidth) {
            WifiScanResult.CHANNEL_WIDTH_20MHZ -> "20 MHz channel"
            WifiScanResult.CHANNEL_WIDTH_40MHZ -> "40 MHz channel"
            WifiScanResult.CHANNEL_WIDTH_80MHZ -> "80 MHz channel"
            WifiScanResult.CHANNEL_WIDTH_160MHZ -> "160 MHz channel"
            WifiScanResult.CHANNEL_WIDTH_80MHZ_PLUS_MHZ -> "80+80 MHz channel"
            else -> null
        }
    }

    @RequiresApi(33)
    private fun is320Mhz(result: WifiScanResult): Boolean =
        result.channelWidth == WifiScanResult.CHANNEL_WIDTH_320MHZ

    @SuppressLint("MissingPermission")
    private fun maybeStartWifiScan() {
        if (!canReadWifi()) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastWifiScanAt < WIFI_SCAN_MS) return
        lastWifiScanAt = now
        val wifi = context.getSystemService(WifiManager::class.java) ?: return
        try {
            @Suppress("DEPRECATION")
            wifi.startScan()
        } catch (error: SecurityException) {
            Log.w(TAG, "Wi-Fi startScan was denied", error)
        }
    }

    private fun readBle(messages: MutableList<String>): List<RfSource> {
        val adapter = bluetoothAdapter()
        if (adapter == null) {
            messages += "This phone has no Bluetooth radio."
            return emptyList()
        }
        if (!canScanBle()) return emptyList()
        if (!adapter.isEnabled) {
            messages += "Bluetooth is off."
            return emptyList()
        }
        if (bleFailed && bleDevices.isEmpty()) {
            messages += "Bluetooth scan did not start."
        }
        val now = SystemClock.elapsedRealtime()
        bleDevices.entries.removeIf { now - it.value.seenAt > BLE_STALE_MS }
        return bleDevices.mapNotNull { (address, sight) ->
            SourceEvaluation.evaluate(
                id = "ble:$address",
                name = sight.name,
                category = SourceCategory.BLUETOOTH,
                technology = "Bluetooth",
                band = bandText("2.4 GHz", RadioFrequency.BLUETOOTH_HZ, assumed = false),
                frequencyHz = RadioFrequency.BLUETOOTH_HZ,
                frequencyAssumed = false,
                signalDbm = sight.rssi.toDouble(),
                signalKind = "RSSI",
                detail = "Advertising channel. The exact hop is not reported.",
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun startBleIfPossible() {
        if (bleStarted || !canScanBle()) return
        val adapter = bluetoothAdapter() ?: return
        if (!adapter.isEnabled) return
        val scanner = adapter.bluetoothLeScanner ?: return
        try {
            scanner.startScan(
                null,
                ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(),
                bleCallback,
            )
            bleStarted = true
            bleFailed = false
        } catch (error: SecurityException) {
            bleFailed = true
            Log.w(TAG, "BLE scan was denied", error)
        }
    }

    @SuppressLint("MissingPermission")
    private fun stopBle() {
        if (!bleStarted) return
        try {
            bluetoothAdapter()?.bluetoothLeScanner?.stopScan(bleCallback)
        } catch (error: SecurityException) {
            Log.w(TAG, "BLE stop failed", error)
        }
        bleStarted = false
    }

    private val bleCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device ?: return
            val address = device.address ?: return
            if (address.isBlank()) return
            bleFailed = false
            val recordName = result.scanRecord?.deviceName?.takeIf { it.isNotBlank() }
            val alias = deviceAlias(result)
            val previous = bleDevices[address]?.name?.takeIf { it != "Bluetooth device" }
            val name = recordName ?: alias ?: previous ?: "Bluetooth device"
            bleDevices[address] = BleSight(name, result.rssi, SystemClock.elapsedRealtime())
        }

        override fun onBatchScanResults(results: MutableList<ScanResult>) {
            results.forEach { onScanResult(ScanSettings.CALLBACK_TYPE_ALL_MATCHES, it) }
        }

        override fun onScanFailed(errorCode: Int) {
            bleFailed = true
            Log.w(TAG, "BLE scan failed: $errorCode")
        }
    }

    private fun deviceAlias(result: ScanResult): String? {
        if (Build.VERSION.SDK_INT >= 31 && !granted(Manifest.permission.BLUETOOTH_CONNECT)) {
            return null
        }
        return try {
            result.device?.name?.takeIf { it.isNotBlank() }
        } catch (error: SecurityException) {
            null
        }
    }

    @SuppressLint("MissingPermission")
    private fun readCells(messages: MutableList<String>): List<HeardCell> {
        if (!canReadCells()) return emptyList()
        if (needsLocationServices() && !locationEnabled()) {
            if (messages.none { it.startsWith("Location services") }) {
                messages += "Location services are off, so Wi-Fi and cell scans cannot run."
            }
            return emptyList()
        }
        val telephony = telephony() ?: return emptyList()
        val infos = try {
            freshCells.get() ?: telephony.allCellInfo
        } catch (error: SecurityException) {
            Log.w(TAG, "Cell info was denied", error)
            null
        } ?: return emptyList()
        return infos.mapNotNull { info ->
            try {
                readCell(info, telephony.networkOperatorName)
            } catch (error: RuntimeException) {
                Log.w(TAG, "Skipping a cell record", error)
                null
            }
        }.distinctBy { it.source.id }
    }

    private fun readCell(info: CellInfo, networkName: String?): HeardCell? {
        return when (info) {
            is CellInfoLte -> readLte(info, networkName)
            is CellInfoGsm -> readGsm(info, networkName)
            is CellInfoWcdma -> readWcdma(info, networkName)
            else -> if (Build.VERSION.SDK_INT >= 29) readModern(info, networkName) else null
        }
    }

    @RequiresApi(29)
    private fun readModern(info: CellInfo, networkName: String?): HeardCell? {
        return when (info) {
            is CellInfoNr -> readNr(info, networkName)
            is CellInfoTdscdma -> readTdscdma(info, networkName)
            else -> null
        }
    }

    private fun readLte(info: CellInfoLte, networkName: String?): HeardCell? {
        val id = info.cellIdentity
        val ss = info.cellSignalStrength
        val earfcn = id.earfcn
        val downlink = if (earfcn != CellInfo.UNAVAILABLE) RadioFrequency.lteDownlink(earfcn) else null
        val frequency = downlink?.frequencyHz ?: RadioFrequency.ASSUMED_LTE_HZ
        val assumed = downlink == null
        val rssi = if (Build.VERSION.SDK_INT >= 29) lteRssi(ss) else null
        val rsrp = plausible(ss.rsrp) ?: plausible(ss.dbm)
        val bandwidthKhz = if (Build.VERSION.SDK_INT >= 28) lteBandwidthKhz(id) else CellInfo.UNAVAILABLE
        val resourceBlocks = ExposureMath.lteResourceBlocks(bandwidthKhz)
        val (densityDbm, kind, adjustNote) = when {
            rssi != null -> Triple(rssi, "RSSI", null)
            rsrp != null && resourceBlocks != null -> Triple(
                ExposureMath.lteChannelPowerDbm(rsrp, resourceBlocks),
                "Calculated channel power",
                "Calculated from RSRP plus 10 log10(12 × $resourceBlocks resource blocks).",
            )
            rsrp != null -> Triple(
                rsrp,
                "RSRP",
                "RSRP only. Total channel power is higher than one resource element.",
            )
            else -> return null
        }
        val control = rsrp ?: rssi
        val source = SourceEvaluation.evaluate(
            id = "lte:${id.ci}:${id.pci}:$earfcn",
            name = operatorName(id, networkName, info.isRegistered),
            category = SourceCategory.CELLULAR,
            technology = "LTE",
            band = bandText(downlink?.bandLabel ?: "LTE", frequency, assumed),
            frequencyHz = frequency,
            frequencyAssumed = assumed,
            signalDbm = densityDbm,
            signalKind = kind,
            registered = info.isRegistered,
            detail = listOfNotNull(
                adjustNote,
                assumedNote(assumed),
            ).joinToString(" ").ifBlank { null },
        ) ?: return null
        return HeardCell(source, control, if (rsrp != null) "RSRP" else "RSSI")
    }

    private fun readGsm(info: CellInfoGsm, networkName: String?): HeardCell? {
        val id = info.cellIdentity
        val dbm = plausible(info.cellSignalStrength.dbm) ?: return null
        val arfcn = id.arfcn
        val downlink = if (arfcn != CellInfo.UNAVAILABLE) {
            RadioFrequency.gsmDownlink(arfcn, gsmMcc(id))
        } else {
            null
        }
        return legacyCell(
            info = info,
            dbm = dbm,
            technology = "GSM",
            identity = id,
            networkName = networkName,
            downlink = downlink,
            assumedHz = RadioFrequency.ASSUMED_GSM_HZ,
            assumedLabel = "GSM",
            idKey = "gsm:${id.cid}:$arfcn",
        )
    }

    private fun readWcdma(info: CellInfoWcdma, networkName: String?): HeardCell? {
        val id = info.cellIdentity
        val dbm = plausible(info.cellSignalStrength.dbm) ?: return null
        val uarfcn = id.uarfcn
        val downlink = if (uarfcn != CellInfo.UNAVAILABLE) RadioFrequency.wcdmaDownlink(uarfcn) else null
        return legacyCell(
            info = info,
            dbm = dbm,
            technology = "UMTS",
            identity = id,
            networkName = networkName,
            downlink = downlink,
            assumedHz = RadioFrequency.ASSUMED_WCDMA_HZ,
            assumedLabel = "UMTS",
            idKey = "wcdma:${id.cid}:$uarfcn",
        )
    }

    @RequiresApi(29)
    private fun readNr(info: CellInfoNr, networkName: String?): HeardCell? {
        val id = info.cellIdentity as CellIdentityNr
        val ss = info.cellSignalStrength as CellSignalStrengthNr
        val dbm = plausible(ss.dbm) ?: return null
        val nrarfcn = id.nrarfcn
        val downlink = if (nrarfcn != CellInfo.UNAVAILABLE) RadioFrequency.nrDownlink(nrarfcn) else null
        val frequency = downlink?.frequencyHz ?: RadioFrequency.ASSUMED_NR_HZ
        val assumed = downlink == null
        val source = SourceEvaluation.evaluate(
            id = "nr:${id.nci}:${id.pci}:$nrarfcn",
            name = operatorName(id, networkName, info.isRegistered),
            category = SourceCategory.CELLULAR,
            technology = "5G NR",
            band = bandText(downlink?.bandLabel ?: "5G NR", frequency, assumed),
            frequencyHz = frequency,
            frequencyAssumed = assumed,
            signalDbm = dbm,
            signalKind = "SS-RSRP",
            registered = info.isRegistered,
            detail = listOfNotNull(
                "SS-RSRP is the synchronization signal, not total channel power.",
                assumedNote(assumed),
            ).joinToString(" "),
        ) ?: return null
        return HeardCell(source, dbm, "SS-RSRP")
    }

    @RequiresApi(29)
    private fun readTdscdma(info: CellInfoTdscdma, networkName: String?): HeardCell? {
        val id = info.cellIdentity
        val dbm = plausible(info.cellSignalStrength.dbm) ?: return null
        val uarfcn = id.uarfcn
        val downlink = if (uarfcn != CellInfo.UNAVAILABLE) RadioFrequency.wcdmaDownlink(uarfcn) else null
        return legacyCell(
            info = info,
            dbm = dbm,
            technology = "TD-SCDMA",
            identity = id,
            networkName = networkName,
            downlink = downlink,
            assumedHz = RadioFrequency.ASSUMED_TDSCDMA_HZ,
            assumedLabel = "TD-SCDMA",
            idKey = "tdscdma:${id.cid}:$uarfcn",
        )
    }

    private fun legacyCell(
        info: CellInfo,
        dbm: Double,
        technology: String,
        identity: CellIdentity,
        networkName: String?,
        downlink: RadioFrequency.Downlink?,
        assumedHz: Double,
        assumedLabel: String,
        idKey: String,
    ): HeardCell? {
        val frequency = downlink?.frequencyHz ?: assumedHz
        val assumed = downlink == null
        val source = SourceEvaluation.evaluate(
            id = idKey,
            name = operatorName(identity, networkName, info.isRegistered),
            category = SourceCategory.CELLULAR,
            technology = technology,
            band = bandText(downlink?.bandLabel ?: assumedLabel, frequency, assumed),
            frequencyHz = frequency,
            frequencyAssumed = assumed,
            signalDbm = dbm,
            signalKind = "RSSI",
            registered = info.isRegistered,
            detail = assumedNote(assumed),
        ) ?: return null
        return HeardCell(source, dbm, "RSSI")
    }

    @SuppressLint("MissingPermission")
    private fun requestFreshCells() {
        if (Build.VERSION.SDK_INT < 29 || !canReadCells()) return
        val telephony = telephony() ?: return
        requestFreshCells29(telephony)
    }

    @RequiresApi(29)
    @SuppressLint("MissingPermission")
    private fun requestFreshCells29(telephony: TelephonyManager) {
        try {
            telephony.requestCellInfoUpdate(
                ContextCompat.getMainExecutor(context),
                object : TelephonyManager.CellInfoCallback() {
                    override fun onCellInfo(cellInfo: MutableList<CellInfo>) {
                        freshCells.set(cellInfo)
                    }

                    override fun onError(errorCode: Int, detail: Throwable?) {
                        Log.w(TAG, "Cell info update error $errorCode")
                    }
                },
            )
        } catch (error: SecurityException) {
            Log.w(TAG, "Cell info update was denied", error)
        }
    }

    @SuppressLint("MissingPermission")
    private fun voiceInService(): Boolean {
        if (!canReadPhone()) return false
        val telephony = telephony() ?: return false
        return try {
            telephony.serviceState?.state == ServiceState.STATE_IN_SERVICE
        } catch (error: SecurityException) {
            false
        }
    }

    @SuppressLint("MissingPermission")
    private fun registerCallListener() {
        if (!canReadPhone()) {
            callKnown.set(false)
            return
        }
        val telephony = telephony() ?: return
        try {
            @Suppress("DEPRECATION")
            callState.set(telephony.callState)
            callKnown.set(true)
        } catch (error: SecurityException) {
            callKnown.set(false)
            return
        }
        if (Build.VERSION.SDK_INT >= 31) {
            registerCallCallback(telephony)
        } else {
            @Suppress("DEPRECATION")
            telephony.listen(phoneListener, PhoneStateListener.LISTEN_CALL_STATE)
        }
    }

    private fun unregisterCallListener() {
        val telephony = telephony() ?: return
        if (Build.VERSION.SDK_INT >= 31) {
            unregisterCallCallback(telephony)
        } else if (canReadPhone()) {
            @Suppress("DEPRECATION")
            telephony.listen(phoneListener, PhoneStateListener.LISTEN_NONE)
        }
    }

    @Suppress("DEPRECATION")
    private val phoneListener = object : PhoneStateListener() {
        override fun onCallStateChanged(state: Int, phoneNumber: String?) {
            callState.set(state)
            callKnown.set(true)
        }
    }

    private fun networkFlags(): Pair<Boolean, Boolean> {
        val connectivity = context.getSystemService(ConnectivityManager::class.java) ?: return false to false
        val active = connectivity.getNetworkCapabilities(connectivity.activeNetwork)
        if (active != null && !active.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) {
            return active.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) to
                active.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        }
        var cell = false
        var wifi = false
        for (network in connectivity.allNetworks) {
            val caps = connectivity.getNetworkCapabilities(network) ?: continue
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) continue
            if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) continue
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) cell = true
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) wifi = true
        }
        return cell to wifi
    }

    private fun operatorName(identity: CellIdentity, networkName: String?, registered: Boolean): String {
        if (Build.VERSION.SDK_INT >= 28) {
            val alpha = operatorAlpha(identity)
            if (alpha != null) return alpha
        }
        if (registered && !networkName.isNullOrBlank()) return networkName
        return "Cell tower"
    }

    @RequiresApi(28)
    private fun operatorAlpha(identity: CellIdentity): String? {
        val longName = identity.operatorAlphaLong?.toString()?.trim().orEmpty()
        if (longName.isNotEmpty()) return longName
        val shortName = identity.operatorAlphaShort?.toString()?.trim().orEmpty()
        if (shortName.isNotEmpty()) return shortName
        return null
    }

    private fun gsmMcc(identity: CellIdentityGsm): Int? {
        val fromString = if (Build.VERSION.SDK_INT >= 28) gsmMccString(identity) else null
        return fromString ?: identity.mcc.takeIf { it in 100..999 }
    }

    @RequiresApi(28)
    private fun gsmMccString(identity: CellIdentityGsm): Int? = identity.mccString?.toIntOrNull()

    @RequiresApi(29)
    private fun lteRssi(strength: CellSignalStrengthLte): Double? = plausible(strength.rssi)

    @RequiresApi(28)
    private fun lteBandwidthKhz(identity: CellIdentityLte): Int = identity.bandwidth

    private fun bandText(label: String, frequencyHz: Double, assumed: Boolean): String {
        val mhz = frequencyHz / 1_000_000.0
        val freq = if (mhz >= 100) "${mhz.roundToInt()} MHz" else String.format("%.1f MHz", mhz)
        val suffix = if (assumed) " (assumed)" else ""
        return "$label · $freq$suffix"
    }

    private fun assumedNote(assumed: Boolean): String? =
        if (assumed) "Frequency is assumed because the channel could not be mapped." else null

    private fun plausible(dbm: Int): Double? =
        dbm.toDouble().takeIf { it != CellInfo.UNAVAILABLE.toDouble() && ExposureMath.isPlausibleDbm(it) }

    private fun bluetoothAdapter() =
        context.getSystemService(BluetoothManager::class.java)?.adapter

    private fun telephony() = context.getSystemService(TelephonyManager::class.java)

    private fun canReadWifi(): Boolean {
        val fine = granted(Manifest.permission.ACCESS_FINE_LOCATION)
        val nearby = Build.VERSION.SDK_INT >= 33 && granted(Manifest.permission.NEARBY_WIFI_DEVICES)
        return fine || nearby
    }

    private fun canReadCells(): Boolean = granted(Manifest.permission.ACCESS_FINE_LOCATION)

    private fun canScanBle(): Boolean {
        return if (Build.VERSION.SDK_INT >= 31) {
            granted(Manifest.permission.BLUETOOTH_SCAN)
        } else {
            granted(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    private fun canReadPhone(): Boolean = granted(Manifest.permission.READ_PHONE_STATE)

    private fun needsLocationServices(): Boolean = granted(Manifest.permission.ACCESS_FINE_LOCATION)

    private fun granted(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    private fun locationEnabled(): Boolean {
        val manager = context.getSystemService(LocationManager::class.java) ?: return false
        return if (Build.VERSION.SDK_INT >= 28) {
            locationServicesEnabled(manager)
        } else {
            manager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }
    }

    @RequiresApi(28)
    private fun locationServicesEnabled(manager: LocationManager): Boolean = manager.isLocationEnabled

    @RequiresApi(31)
    private fun registerCallCallback(telephony: TelephonyManager) {
        val callback = CallCallback { state ->
            callState.set(state)
            callKnown.set(true)
        }
        callCallback = callback
        telephony.registerTelephonyCallback(ContextCompat.getMainExecutor(context), callback)
    }

    @RequiresApi(31)
    private fun unregisterCallCallback(telephony: TelephonyManager) {
        callCallback?.let { telephony.unregisterTelephonyCallback(it) }
        callCallback = null
    }

    private data class BleSight(val name: String, val rssi: Int, val seenAt: Long)

    private data class HeardCell(
        val source: RfSource,
        val controlDbm: Double?,
        val controlKind: String?,
        val registered: Boolean = source.registered,
    )

    @RequiresApi(31)
    private class CallCallback(
        private val onChange: (Int) -> Unit,
    ) : TelephonyCallback(), TelephonyCallback.CallStateListener {
        override fun onCallStateChanged(state: Int) = onChange(state)
    }

    companion object {
        private const val TAG = "Vikiran"
        const val REFRESH_MS = 3_000L
        const val WIFI_SCAN_MS = 30_000L
        const val BLE_STALE_MS = 12_000L
    }
}
