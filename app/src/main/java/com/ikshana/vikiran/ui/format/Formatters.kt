package com.ikshana.vikiran.ui.format

import com.ikshana.vikiran.domain.ExposureZone
import com.ikshana.vikiran.domain.OwnPhoneEstimate
import com.ikshana.vikiran.domain.RadioActivity
import com.ikshana.vikiran.domain.SourceCategory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

fun formatPercent(value: Double): String {
    val magnitude = abs(value)
    return when {
        magnitude >= 100 -> String.format(Locale.US, "%.0f%%", value)
        magnitude >= 10 -> String.format(Locale.US, "%.1f%%", value)
        magnitude >= 0.01 -> String.format(Locale.US, "%.2f%%", value)
        magnitude == 0.0 -> "0%"
        else -> String.format(Locale.US, "%.2e%%", value)
    }
}

fun formatDbm(value: Double): String = String.format(Locale.US, "%.0f dBm", value)

fun formatDensity(wattsPerM2: Double): String = when {
    wattsPerM2 >= 1 -> String.format(Locale.US, "%.2f W/m²", wattsPerM2)
    wattsPerM2 >= 0.001 -> String.format(Locale.US, "%.2f mW/m²", wattsPerM2 * 1e3)
    wattsPerM2 >= 1e-6 -> String.format(Locale.US, "%.2f µW/m²", wattsPerM2 * 1e6)
    else -> String.format(Locale.US, "%.2f nW/m²", wattsPerM2 * 1e9)
}

fun formatField(voltsPerMeter: Double): String = when {
    voltsPerMeter >= 1 -> String.format(Locale.US, "%.2f V/m", voltsPerMeter)
    voltsPerMeter >= 0.001 -> String.format(Locale.US, "%.1f mV/m", voltsPerMeter * 1e3)
    else -> String.format(Locale.US, "%.1f µV/m", voltsPerMeter * 1e6)
}

fun formatSar(wkg: Double): String = String.format(Locale.US, "%.2f W/kg", wkg)

fun formatClock(millis: Long): String =
    SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(millis))

fun zoneLabel(zone: ExposureZone): String = when (zone) {
    ExposureZone.NORMAL -> "Normal"
    ExposureZone.MODERATE -> "Moderate"
    ExposureZone.HIGH -> "High"
}

fun friendlyCategory(category: SourceCategory): String = when (category) {
    SourceCategory.CELLULAR -> "Cell towers"
    SourceCategory.WIFI -> "Wi-Fi nearby"
    SourceCategory.BLUETOOTH -> "Bluetooth nearby"
}

fun activityTitle(estimate: OwnPhoneEstimate): String = when (estimate.activity) {
    RadioActivity.IN_CALL -> "On a call"
    RadioActivity.CELLULAR_DATA -> "Using mobile data"
    RadioActivity.WIFI -> "On Wi-Fi"
    RadioActivity.IDLE -> "Idle"
}
