package com.ikshana.vikiran.domain

/** Manual SAR entry from the phone's *#07# screen. Values are watts per kilogram. */
object SarInput {
    const val MAX_W_KG = 10.0

    fun parse(text: String): Double? {
        val value = text.trim().replace(',', '.').toDoubleOrNull() ?: return null
        if (!value.isFinite() || value <= 0.0 || value > MAX_W_KG) return null
        return value
    }
}
