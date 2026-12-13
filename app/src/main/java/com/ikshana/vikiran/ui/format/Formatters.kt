package com.ikshana.vikiran.ui.format

import com.ikshana.vikiran.domain.ExposureMath
import com.ikshana.vikiran.domain.ExposureZone
import com.ikshana.vikiran.domain.OwnPhoneEstimate
import com.ikshana.vikiran.domain.RadioActivity
import com.ikshana.vikiran.domain.SourceCategory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** "2% of the FCC safe limit" for the headline under the zone word. */
fun formatFccSafeLimitLine(percent: Double): String =
    formatSafeLimitLine(percent, "FCC")

fun formatSafeLimitLine(percent: Double, authority: String): String =
    "${formatPlainPercent(percent)} of the $authority safe limit"

/**
 * A short percent for FCC comparisons. Whole numbers stay whole (2% not 2.0%).
 * Values under 1% keep two decimals so a small reading is not shown as 0%.
 */
fun formatPlainPercent(percent: Double): String {
    val value = if (percent.isNaN()) 0.0 else percent.coerceAtLeast(0.0)
    val nearest = value.roundToInt().toDouble()
    val almostWhole = abs(value - nearest) < 0.05
    return when {
        value >= 10 && almostWhole -> "${nearest.toInt()}%"
        value >= 10 -> String.format(Locale.US, "%.1f%%", value)
        value >= 1 && almostWhole -> "${nearest.toInt()}%"
        value >= 1 -> String.format(Locale.US, "%.1f%%", value)
        value == 0.0 -> "0%"
        value >= 0.01 -> String.format(Locale.US, "%.2f%%", value)
        else -> String.format(Locale.US, "%.2e%%", value)
    }
}

/** W/m² to the mW/cm² unit used in 47 CFR 1.1310. 1 mW/cm² = 10 W/m². */
fun wattsPerSquareMeterToMilliwattsPerSquareCm(wattsPerSquareMeter: Double): Double =
    wattsPerSquareMeter / 10.0

fun formatMilliwattsPerSquareCm(milliwattsPerSquareCm: Double): String {
    val magnitude = abs(milliwattsPerSquareCm)
    val number = when {
        magnitude >= 10 -> String.format(Locale.US, "%.1f", milliwattsPerSquareCm)
        magnitude >= 0.01 -> String.format(Locale.US, "%.2f", milliwattsPerSquareCm)
        magnitude >= 0.0001 -> String.format(Locale.US, "%.4f", milliwattsPerSquareCm)
        magnitude == 0.0 -> "0"
        else -> String.format(Locale.US, "%.2e", milliwattsPerSquareCm)
    }
    return "$number mW/cm²"
}

/** Phone calculated value next to the 1.6 W/kg limit, plus the percent. */
fun formatPhoneFccComparison(
    sarWkg: Double,
    percentOfLimit: Double,
    authority: String = "FCC",
): String = "${formatSar(sarWkg)} of 1.6 W/kg $authority limit · ${formatPlainPercent(percentOfLimit)}"

/**
 * Outside signal in mW/cm² next to the FCC general-population limit for that
 * frequency, the percent, and the band used for the limit.
 */
fun formatOutsideFccComparison(
    powerDensityWattsPerSquareMeter: Double,
    limitMilliwattsPerSquareCm: Double,
    percentOfLimit: Double,
    band: String,
    authority: String = "FCC",
): String {
    val value = formatMilliwattsPerSquareCm(
        wattsPerSquareMeterToMilliwattsPerSquareCm(powerDensityWattsPerSquareMeter),
    )
    val limit = formatMilliwattsPerSquareCm(limitMilliwattsPerSquareCm)
    return "$value of $limit $authority limit · ${formatPlainPercent(percentOfLimit)} · $band"
}

fun fccOutsideLimitMilliwattsPerSquareCm(frequencyHz: Double): Double? =
    ExposureMath.fccGeneralPopulationPowerDensityMwPerCm2(frequencyHz)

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

fun formatOfficialSar(wkg: Double): String {
    val raw = String.format(Locale.US, "%.3f", wkg).trimEnd('0').trimEnd('.')
    return "$raw W/kg"
}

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
