package com.ikshana.vikiran.data

import android.content.Context
import com.ikshana.vikiran.domain.SarCatalog
import com.ikshana.vikiran.domain.SarEntry

object SarLoader {
    fun load(context: Context): List<SarEntry> {
        val json = context.assets.open("sar_database.json").bufferedReader().use { it.readText() }
        return SarCatalog.parse(json)
    }
}
