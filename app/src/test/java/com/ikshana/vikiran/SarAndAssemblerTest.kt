package com.ikshana.vikiran

import com.ikshana.vikiran.domain.CustomSar
import com.ikshana.vikiran.domain.ExposureAssembler
import com.ikshana.vikiran.domain.ExposureMath
import com.ikshana.vikiran.domain.ExposureZone
import com.ikshana.vikiran.domain.PhoneSarSource
import com.ikshana.vikiran.domain.RadioActivity
import com.ikshana.vikiran.domain.RawScan
import com.ikshana.vikiran.domain.SarCatalog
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
        assertTrue(makers.containsAll(listOf("samsung", "google", "oneplus", "xiaomi", "motorola")))
        assertTrue(catalog.size >= 20)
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
    fun match_prefersTheLongerExactNameAndTheRightS22Variant() {
        assertEquals("Pixel 8", SarCatalog.match(catalog, "Google", "Pixel 8")!!.marketingName)
        assertEquals("Pixel 8 Pro", SarCatalog.match(catalog, "Google", "Pixel 8 Pro")!!.marketingName)
        assertNull(SarCatalog.match(catalog, "Google", "Pixel 8 Pro XL"))
        assertEquals("Galaxy S24 Ultra", SarCatalog.match(catalog, "samsung", "SM-S928B")!!.marketingName)
        assertEquals(1.26, SarCatalog.match(catalog, "Samsung", "SM-S928U")!!.sarHeadWkg, 0.0)
        assertEquals("Galaxy S22 (US)", SarCatalog.match(catalog, "samsung", "SM-S901U1")!!.marketingName)
        assertEquals("Galaxy S22 (international)", SarCatalog.match(catalog, "samsung", "SM-S901B")!!.marketingName)
        assertEquals("OnePlus 12", SarCatalog.match(catalog, "OnePlus", "CPH2583")!!.marketingName)
        assertEquals("OnePlus 9", SarCatalog.match(catalog, "OnePlus", "OnePlus 9")!!.marketingName)
        assertNull(SarCatalog.match(catalog, "OnePlus", "OnePlus 9R"))
        assertNull(SarCatalog.match(catalog, "Fairphone", "FP5"))
    }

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
