package com.ikshana.vikiran.domain

import org.json.JSONObject
import java.util.Locale

/**
 * Matches [android.os.Build.MANUFACTURER] and [android.os.Build.MODEL] against
 * the bundled table. Model codes use a prefix match (SM-S928 matches SM-S928B).
 * Names that contain a space match only exactly, so "Pixel 8" does not claim
 * "Pixel 8 Pro". The longest matching prefix wins.
 */
object SarCatalog {
    fun parse(json: String): List<SarEntry> {
        val root = JSONObject(json)
        val array = root.getJSONArray("entries")
        return List(array.length()) { index ->
            val item = array.getJSONObject(index)
            SarEntry(
                manufacturers = item.getJSONArray("manufacturers").toStringList(),
                marketingName = item.getString("marketingName"),
                modelPrefixes = item.getJSONArray("modelPrefixes").toStringList(),
                sarHeadWkg = item.getDouble("sarHeadWkg"),
                sarBodyWkg = item.getDouble("sarBodyWkg"),
                standard = item.getString("standard"),
                source = item.getString("source"),
                note = item.optString("note"),
            )
        }
    }

    fun match(entries: List<SarEntry>, manufacturer: String, model: String): SarEntry? {
        val maker = normalize(manufacturer)
        val device = normalize(model)
        var best: SarEntry? = null
        var bestLength = -1
        for (entry in entries) {
            if (entry.manufacturers.none { alias -> manufacturersMatch(maker, normalize(alias)) }) {
                continue
            }
            for (prefix in entry.modelPrefixes) {
                val needle = normalize(prefix)
                if (!modelMatches(device, needle)) continue
                if (needle.length > bestLength) {
                    best = entry
                    bestLength = needle.length
                }
            }
        }
        return best
    }

    private fun manufacturersMatch(device: String, alias: String): Boolean {
        return device == alias || device.startsWith("$alias ")
    }

    private fun modelMatches(model: String, prefix: String): Boolean {
        if (model == prefix) return true
        if (prefix.any { it.isWhitespace() }) return false
        return model.startsWith(prefix)
    }

    private fun normalize(value: String): String = value.trim().lowercase(Locale.US)

    private fun org.json.JSONArray.toStringList(): List<String> =
        List(length()) { index -> getString(index) }
}
