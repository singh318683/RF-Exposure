package com.ikshana.vikiran.ui

import com.ikshana.vikiran.domain.ExposureZone
import com.ikshana.vikiran.domain.RfSource
import com.ikshana.vikiran.domain.SourceCategory
import com.ikshana.vikiran.ui.format.fccOutsideLimitMilliwattsPerSquareCm
import com.ikshana.vikiran.ui.format.formatMilliwattsPerSquareCm
import com.ikshana.vikiran.ui.format.formatPlainPercent
import com.ikshana.vikiran.ui.format.formatSar
import com.ikshana.vikiran.ui.format.wattsPerSquareMeterToMilliwattsPerSquareCm
import com.ikshana.vikiran.ui.format.zoneLabel

const val FCC_COMPLAINT_URL = "https://consumercomplaints.fcc.gov/hc/en-us"
const val FCC_RF_SAFETY_URL = "https://www.fcc.gov/general/radio-frequency-safety-0"
const val FCC_REPORT_FOOTER = "Measured with Vikiran: EMF Body Exposure (calculated, not lab-grade)"

fun sourceReportLine(source: RfSource): String {
    val kind = when (source.category) {
        SourceCategory.CELLULAR -> "Mobile tower"
        SourceCategory.WIFI -> "Wi-Fi"
        SourceCategory.BLUETOOTH -> "Bluetooth"
    }
    val named = source.name.trim().takeIf { name ->
        name.isNotEmpty() && !name.equals("Cell tower", ignoreCase = true)
    }
    val title = if (named == null) "$kind, ${source.band}" else "$kind, $named, ${source.band}"
    val density = source.powerDensityWm2
    val limit = source.frequencyHz?.let { fccOutsideLimitMilliwattsPerSquareCm(it) }
    return if (density != null && limit != null) {
        val value = formatMilliwattsPerSquareCm(wattsPerSquareMeterToMilliwattsPerSquareCm(density))
        val limitText = formatMilliwattsPerSquareCm(limit)
        "$title: $value vs FCC limit $limitText"
    } else {
        "$title: no FCC limit for this frequency"
    }
}

fun phoneReportLine(sarWkg: Double): String =
    "Your phone: ${formatSar(sarWkg)} vs FCC limit 1.6 W/kg"

fun buildFccReport(
    dateTime: String,
    zone: ExposureZone,
    percent: Double,
    sourceLines: List<String>,
    note: String,
): String = buildString {
    appendLine("Date and time: $dateTime")
    appendLine("Zone: ${zoneLabel(zone)} (${formatPlainPercent(percent)} of the FCC limit)")
    appendLine()
    appendLine("Top sources:")
    if (sourceLines.isEmpty()) {
        appendLine("None listed.")
    } else {
        sourceLines.forEach { appendLine(it) }
    }
    val place = note.trim()
    if (place.isNotEmpty()) {
        appendLine()
        appendLine("Place: $place")
    }
    appendLine()
    append(FCC_REPORT_FOOTER)
}
