package com.ikshana.vikiran.ui

import com.ikshana.vikiran.domain.ExposureMath
import com.ikshana.vikiran.domain.ExposureStandard
import com.ikshana.vikiran.domain.ExposureZone
import com.ikshana.vikiran.domain.RfSource
import com.ikshana.vikiran.domain.SourceCategory
import com.ikshana.vikiran.domain.authorityName
import com.ikshana.vikiran.ui.format.formatMilliwattsPerSquareCm
import com.ikshana.vikiran.ui.format.formatPlainPercent
import com.ikshana.vikiran.ui.format.formatSar
import com.ikshana.vikiran.ui.format.wattsPerSquareMeterToMilliwattsPerSquareCm
import com.ikshana.vikiran.ui.format.zoneLabel

const val PRIVACY_POLICY_URL = "https://ikshana-solutions.com/privacy-vikiran"
const val FCC_COMPLAINT_URL = "https://consumercomplaints.fcc.gov/hc/en-us"
const val FCC_RF_SAFETY_URL = "https://www.fcc.gov/general/radio-frequency-safety-0"

/** DoT's Tarang Sanchar portal for tower locations, compliance, and a paid site measurement. */
const val DOT_EMF_PORTAL_URL = "https://tarangsanchar.gov.in/EMFPortal/"

/**
 * Ministry of Communications press note that brought the 1/10 tower limits
 * and the 1.6 W/kg phone limit into force. Verified to load.
 */
const val DOT_NORMS_URL = "https://www.pib.gov.in/newsite/PrintRelease.aspx?relid=87152"
const val FCC_REPORT_FOOTER = "Measured with Vikiran: EMF Body Exposure (calculated, not lab-grade)"

fun sourceReportLine(
    source: RfSource,
    standard: ExposureStandard = ExposureStandard.FCC,
): String {
    val kind = when (source.category) {
        SourceCategory.CELLULAR -> "Mobile tower"
        SourceCategory.WIFI -> "Wi-Fi"
        SourceCategory.BLUETOOTH -> "Bluetooth"
    }
    val named = source.name.trim().takeIf { name ->
        name.isNotEmpty() && !name.equals("Cell tower", ignoreCase = true)
    }
    val title = if (named == null) "$kind, ${source.band}" else "$kind, $named, ${source.band}"
    val authority = standard.authorityName()
    val density = source.powerDensityWm2
    val limit = source.frequencyHz?.let { ExposureMath.powerDensityLimitMwPerCm2(it, standard) }
    return if (density != null && limit != null) {
        val value = formatMilliwattsPerSquareCm(wattsPerSquareMeterToMilliwattsPerSquareCm(density))
        val limitText = formatMilliwattsPerSquareCm(limit)
        "$title: $value vs $authority limit $limitText"
    } else {
        "$title: no $authority limit for this frequency"
    }
}

/**
 * A report is about sources outside the phone, so only they can offer it.
 * The phone's own share rests on assumed transmit power and duty cycle.
 */
fun shouldOfferReport(outsidePercent: Double): Boolean =
    outsidePercent >= ExposureMath.ZONE_NORMAL_UNDER_PERCENT

fun buildFccReport(
    dateTime: String,
    zone: ExposureZone,
    percent: Double,
    sourceLines: List<String>,
    note: String,
    standard: ExposureStandard = ExposureStandard.FCC,
): String = buildString {
    val authority = standard.authorityName()
    appendLine("Date and time: $dateTime")
    appendLine("Zone: ${zoneLabel(zone)} (${formatPlainPercent(percent)} of the $authority limit)")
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
