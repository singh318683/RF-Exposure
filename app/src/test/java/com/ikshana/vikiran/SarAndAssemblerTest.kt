package com.ikshana.vikiran

import com.ikshana.vikiran.domain.CustomSar
import com.ikshana.vikiran.domain.ExposureAssembler
import com.ikshana.vikiran.domain.ExposureMath
import com.ikshana.vikiran.domain.ExposureZone
import com.ikshana.vikiran.domain.PhoneSarSource
import com.ikshana.vikiran.domain.RadioActivity
import com.ikshana.vikiran.domain.RawScan
import com.ikshana.vikiran.domain.SarCatalog
import com.ikshana.vikiran.domain.SarEntry
import com.ikshana.vikiran.domain.SarInput
import com.ikshana.vikiran.domain.SourceCategory
import com.ikshana.vikiran.domain.SourceEvaluation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SarAndAssemblerTest {
    private val catalog = SarCatalog.parse(File("src/main/assets/sar_database.json").readText())

    @Test
    fun catalog_coversRequestedBrandsAndPositiveSar() {
        val makers = catalog.flatMap { it.manufacturers }.map { it.lowercase() }.toSet()
        assertTrue(makers.containsAll(listOf("samsung", "google", "oneplus", "nothing")))
        assertTrue(catalog.size >= 40)
        catalog.forEach { entry ->
            assertTrue(entry.marketingName.isNotBlank())
            assertTrue(entry.modelPrefixes.isNotEmpty())
            assertTrue(entry.sarHeadWkg > 0.0 && entry.sarHeadWkg < 3.0)
            assertTrue(entry.sarBodyWkg > 0.0 && entry.sarBodyWkg < 3.0)
            assertTrue(entry.standard.isNotBlank())
            assertTrue(entry.source.isNotBlank())
            assertTrue(entry.note.isNotBlank())
        }
    }

    @Test
    fun match_prefersTheLongerExactNameAndTheRightVariant() {
        assertEquals("Pixel 8", SarCatalog.match(catalog, "Google", "Pixel 8")!!.marketingName)
        assertEquals(1.10, SarCatalog.match(catalog, "google", "Pixel 8")!!.sarHeadWkg, 0.0)
        assertEquals("Pixel 8 Pro", SarCatalog.match(catalog, "Google", "Pixel 8 Pro")!!.marketingName)
        assertNull(SarCatalog.match(catalog, "Google", "Pixel 8 Pro XL"))
        assertEquals("Galaxy S24 Ultra", SarCatalog.match(catalog, "samsung", "SM-S928U1")!!.marketingName)
        assertEquals(1.26, SarCatalog.match(catalog, "Samsung", "SM-S928U")!!.sarHeadWkg, 0.0)
        assertNull(SarCatalog.match(catalog, "samsung", "SM-S928B"))
        assertEquals("Galaxy S22", SarCatalog.match(catalog, "samsung", "SM-S901U1")!!.marketingName)
        assertNull(SarCatalog.match(catalog, "samsung", "SM-S901B"))
        assertEquals("OnePlus 12", SarCatalog.match(catalog, "OnePlus", "CPH2583")!!.marketingName)
        assertEquals("OnePlus 11", SarCatalog.match(catalog, "OnePlus", "OnePlus 11")!!.marketingName)
        assertNull(SarCatalog.match(catalog, "OnePlus", "OnePlus 11R"))
        assertNull(SarCatalog.match(catalog, "Fairphone", "FP5"))
    }

    @Test
    fun match_s10e_isCaseInsensitiveAndKeepsUsAndInternationalApart() {
        val us = SarCatalog.match(catalog, "samsung", "SM-G970U")!!
        assertEquals("Galaxy S10e", us.marketingName)
        assertEquals(0.68, us.sarHeadWkg, 0.0)
        assertEquals(0.92, us.sarBodyWkg, 0.0)
        assertEquals(0.68, SarCatalog.match(catalog, "Samsung", "sm-g970u1")!!.sarHeadWkg, 0.0)
        assertEquals(0.92, SarCatalog.match(catalog, "samsung", "SM-G970W")!!.sarBodyWkg, 0.0)
        val intl = SarCatalog.match(catalog, "SAMSUNG", "SM-G970F/DS")!!
        assertEquals(0.557, intl.sarHeadWkg, 0.0)
        assertEquals(0.703, intl.sarBodyWkg, 0.0)
    }

    @Test
    fun match_starFamilyLosesToALongerExactCode() {
        val family = entry("Family", listOf("SM-G970*"), 0.10)
        val us = entry("US", listOf("SM-G970U"), 0.68)
        val intl = entry("International", listOf("SM-G970F"), 0.557)
        val rows = listOf(family, us, intl)
        assertEquals("US", SarCatalog.match(rows, "samsung", "SM-G970U")!!.marketingName)
        assertEquals("US", SarCatalog.match(rows, "samsung", "SM-G970U1")!!.marketingName)
        assertEquals("International", SarCatalog.match(rows, "samsung", "sm-g970f")!!.marketingName)
        assertEquals("Family", SarCatalog.match(rows, "samsung", "SM-G970N")!!.marketingName)
        assertNull(SarCatalog.match(listOf(entry("Pixel 8", listOf("Pixel 8"), 1.1)), "Google", "Pixel 8 Pro"))
    }

    private fun entry(name: String, prefixes: List<String>, head: Double) = SarEntry(
        manufacturers = listOf("samsung", "google"),
        marketingName = name,
        modelPrefixes = prefixes,
        sarHeadWkg = head,
        sarBodyWkg = head,
        standard = "FCC 1g",
        source = "test",
        note = "test",
    )

    @Test
    fun sarInput_rejectsBlankZeroAndHugeValues() {
        assertNull(SarInput.parse(""))
        assertNull(SarInput.parse("0"))
        assertNull(SarInput.parse("-1"))
        assertNull(SarInput.parse("10.1"))
        assertEquals(1.2, SarInput.parse("1,2")!!, 0.0)
        assertEquals(0.99, SarInput.parse(" 0.99 ")!!, 0.0)
    }

    @Test
    fun assembler_sumsOutsideAndScalesAKnownPhone() {
        val wifi = SourceEvaluation.evaluate(
            id = "wifi:test",
            name = "Home",
            category = SourceCategory.WIFI,
            technology = "Wi-Fi",
            band = "2.4 GHz",
            frequencyHz = 2.4e9,
            frequencyAssumed = false,
            signalDbm = -40.0,
            signalKind = "RSSI",
        )!!
        val state = ExposureAssembler.assemble(
            raw = raw(
                sources = listOf(wifi),
                inCall = true,
                canReadCells = true,
                hasServingCell = true,
                servingSignalDbm = -110.0,
                manufacturer = "Google",
                model = "Pixel 8",
            ),
            catalog = catalog,
            custom = null,
        )
        val entry = SarCatalog.match(catalog, "Google", "Pixel 8")!!
        assertEquals(wifi.referencePercent!!, state.outsidePercent, 1e-9)
        assertEquals(entry.sarHeadWkg, state.ownPhone.estimatedSarWkg, 1e-12)
        assertEquals(entry.sarHeadWkg / ExposureMath.FCC_SAR_LIMIT_W_KG * 100.0, state.ownPhone.percentOfLimit, 1e-9)
        assertEquals(state.outsidePercent + state.ownPhone.percentOfLimit, state.combinedPercent, 1e-9)
        assertEquals(RadioActivity.IN_CALL, state.ownPhone.activity)
        assertEquals(ExposureZone.HIGH, state.zone)
        assertEquals(PhoneSarSource.CATALOG, state.ownPhone.sarSource)
        assertTrue(state.sources.first().id == "wifi:test")
    }

    @Test
    fun assembler_customSarOverridesTheTable_andUnknownModelIsIncomplete() {
        val overridden = ExposureAssembler.assemble(
            raw = raw(
                inCall = true,
                canReadCells = true,
                hasServingCell = true,
                servingSignalDbm = -110.0,
                manufacturer = "samsung",
                model = "SM-S928B",
            ),
            catalog = catalog,
            custom = CustomSar(headWkg = 1.5, bodyWkg = 0.4),
        )
        assertEquals(PhoneSarSource.USER, overridden.ownPhone.sarSource)
        assertEquals(1.5, overridden.ownPhone.estimatedSarWkg, 1e-12)
        assertEquals(1.5 / ExposureMath.FCC_SAR_LIMIT_W_KG * 100.0, overridden.ownPhone.percentOfLimit, 1e-9)

        val unknown = ExposureAssembler.assemble(
            raw = raw(manufacturer = "Fairphone", model = "FP5"),
            catalog = catalog,
            custom = null,
        )
        assertEquals(PhoneSarSource.FCC_LIMIT_STAND_IN, unknown.ownPhone.sarSource)
        assertEquals(ExposureMath.FCC_SAR_LIMIT_W_KG, unknown.ownPhone.sarHeadWkg, 0.0)
        assertEquals(ExposureZone.NORMAL, unknown.zone)
        assertTrue(unknown.combinedPercent > 0.0)
    }

    private fun raw(
        sources: List<com.ikshana.vikiran.domain.RfSource> = emptyList(),
        inCall: Boolean = false,
        canReadCells: Boolean = true,
        hasServingCell: Boolean = false,
        servingSignalDbm: Double? = null,
        manufacturer: String = "Google",
        model: String = "Pixel 8",
    ) = RawScan(
        sources = sources,
        inCall = inCall,
        callStateKnown = true,
        canReadCells = canReadCells,
        hasServingCell = hasServingCell,
        servingSignalDbm = servingSignalDbm,
        servingSignalKind = "RSRP",
        onCellularNetwork = false,
        onWifiNetwork = true,
        messages = listOf("status"),
        manufacturer = manufacturer,
        model = model,
        timeMillis = 1_700_000_000_000,
    )
}
