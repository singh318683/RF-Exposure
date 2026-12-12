package com.ikshana.vikiran.domain

import org.json.JSONObject
import java.util.Locale

/**
 * Matches [android.os.Build.MANUFACTURER] and [android.os.Build.MODEL] against
 * the bundled table. Comparison is case-insensitive. An exact model wins over a
 * shorter family prefix. A prefix ending in `*` matches that stem and anything
 * after it (SM-G970* matches SM-G970U and SM-G970F). A code with no spaces also
 * matches when the device starts with it, or when stripping the Samsung regional
 * suffix leaves that family code. Names that contain a space match only exactly,
 * so "Pixel 8" does not claim "Pixel 8 Pro". The longest matching prefix wins.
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
                val score = if (needle.endsWith("*")) needle.length - 1 else needle.length
                if (score > bestLength) {
                    best = entry
                    bestLength = score
                }
            }
        }
        return best
    }

    private fun manufacturersMatch(device: String, alias: String): Boolean {
        return device == alias || device.startsWith("$alias ")
    }

    private fun modelMatches(model: String, prefix: String): Boolean {
        if (prefix.endsWith("*")) {
            val stem = prefix.dropLast(1)
            if (stem.isEmpty() || stem.any { it.isWhitespace() }) return false
            return model.startsWith(stem) || familyEquals(model, stem)
        }
        if (model == prefix) return true
        if (prefix.any { it.isWhitespace() }) return false
        if (model.startsWith(prefix)) return true
        return familyEquals(model, prefix)
    }

    private fun familyEquals(model: String, prefix: String): Boolean {
        val family = Regex("""^(sm-[a-z]\d{3})[a-z0-9]*$""").matchEntire(model)?.groupValues?.get(1)
        return family != null && family == prefix
    }

    private fun normalize(value: String): String =
        value.trim().lowercase(Locale.US).replace(Regex("/ds\\w*"), "")

    private fun org.json.JSONArray.toStringList(): List<String> =
        List(length()) { index -> getString(index) }
}
