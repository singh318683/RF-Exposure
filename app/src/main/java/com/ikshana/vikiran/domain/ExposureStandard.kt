package com.ikshana.vikiran.domain

import java.util.Locale

enum class ExposureStandard {
    FCC,
    INDIA_DOT,
}

enum class StandardChoice {
    AUTO,
    FCC,
    INDIA_DOT,
}

object ExposureStandardRules {
    /**
     * Network country first, then the SIM country, then the device locale.
     * "in" selects India DoT. Anything else, including a blank country, selects FCC.
     */
    fun fromCountryCodes(
        networkIso: String?,
        simIso: String?,
        localeCountry: String?,
    ): ExposureStandard {
        val code = sequenceOf(networkIso, simIso, localeCountry)
            .map { it?.trim()?.lowercase(Locale.US).orEmpty() }
            .firstOrNull { it.isNotEmpty() }
        return if (code == "in") ExposureStandard.INDIA_DOT else ExposureStandard.FCC
    }

    fun resolve(
        choice: StandardChoice,
        networkIso: String?,
        simIso: String?,
        localeCountry: String?,
    ): ExposureStandard = when (choice) {
        StandardChoice.FCC -> ExposureStandard.FCC
        StandardChoice.INDIA_DOT -> ExposureStandard.INDIA_DOT
        StandardChoice.AUTO -> fromCountryCodes(networkIso, simIso, localeCountry)
    }
}

fun ExposureStandard.authorityName(): String = when (this) {
    ExposureStandard.FCC -> "FCC"
    ExposureStandard.INDIA_DOT -> "India DoT"
}
