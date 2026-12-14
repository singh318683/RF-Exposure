package com.ikshana.vikiran

import com.ikshana.vikiran.domain.RadioFrequency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RadioFrequencyTest {
    @Test
    fun lteEarfcn_band3AndBand1() {
        val band3 = RadioFrequency.lteDownlink(1300)!!
        assertEquals(1815e6, band3.frequencyHz, 1.0)
        assertEquals("LTE band 3", band3.bandLabel)
        val band1 = RadioFrequency.lteDownlink(300)!!
        assertEquals(2140e6, band1.frequencyHz, 1.0)
        assertEquals("LTE band 1", band1.bandLabel)
        assertNull(RadioFrequency.lteDownlink(-1))
    }

    @Test
    fun nrArfcn_globalRaster() {
        val n78 = RadioFrequency.nrDownlink(633333)!!
        assertEquals(3499.995e6, n78.frequencyHz, 1.0)
        val n1 = RadioFrequency.nrDownlink(428000)!!
        assertEquals(2140e6, n1.frequencyHz, 1.0)
        assertNull(RadioFrequency.nrDownlink(4_000_000))
    }

    @Test
    fun wcdmaAndGsm_downlink() {
        val umts = RadioFrequency.wcdmaDownlink(10562)!!
        assertEquals(2112.4e6, umts.frequencyHz, 1.0)
        val gsm900 = RadioFrequency.gsmDownlink(50, 404)!!
        assertEquals(945e6, gsm900.frequencyHz, 1.0)
        val pcs = RadioFrequency.gsmDownlink(600, 310)!!
        assertEquals(1947.8e6, pcs.frequencyHz, 1.0)
        val dcs = RadioFrequency.gsmDownlink(600, 262)!!
        assertEquals(1822.8e6, dcs.frequencyHz, 1.0)
    }

    @Test
    fun lteBands14And30_areMapped() {
        assertEquals(763e6, RadioFrequency.lteDownlink(5330)!!.frequencyHz, 1.0)
        assertEquals(2355e6, RadioFrequency.lteDownlink(9820)!!.frequencyHz, 1.0)
    }

    @Test
    fun wifiBandLabels() {
        assertEquals("2.4 GHz", RadioFrequency.wifiBandLabel(2437))
        assertEquals("5 GHz", RadioFrequency.wifiBandLabel(5180))
        assertEquals("6 GHz", RadioFrequency.wifiBandLabel(6275))
    }
}
