package com.example

import com.example.domain.BatteryPackCalculator
import com.example.domain.NanoBananaLayoutMode
import com.example.domain.NanoBananaPromptGenerator
import com.example.domain.NickelBottleneckLevel
import com.example.domain.NickelTopologyBuilder
import com.example.domain.PackConfigInput
import com.example.domain.TerminalPolarity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BatteryPackCalculatorTest {

    @Test
    fun blankCapacityAndCdrTriggersDefaultAssumption() {
        val input = PackConfigInput(
            seriesCount = 3,
            parallelCount = 2,
            capacityInput = "",
            cdrInput = "",
            targetLoadInput = "8"
        )
        val validation = BatteryPackCalculator.validate(input)
        assertTrue(validation.isValid)

        val result = BatteryPackCalculator.calculate(input)
        assertTrue(result.isCapacityAssumed)
        assertTrue(result.isCdrAssumed)
        assertEquals(2500, result.cellCapacityMah)
        assertEquals(10.0, result.cellCdrAmps, 0.001)
        assertEquals(6, result.totalCells)
        assertEquals(5000, result.totalCapacityMah)
        assertEquals(11.1, result.nominalVoltage, 0.01)
        assertEquals(12.6, result.fullChargeVoltage, 0.01)
        assertEquals(2.5, result.safeChargeCurrentAmps, 0.01)
    }

    @Test
    fun highTargetLoadTriggersNickelBottleneckAndMitigations() {
        val input = PackConfigInput(
            seriesCount = 4,
            parallelCount = 2,
            capacityInput = "2500",
            cdrInput = "20",
            targetLoadInput = "22"
        )
        val result = BatteryPackCalculator.calculate(input)
        assertEquals(NickelBottleneckLevel.BOTTLENECK, result.nickelAdvice.bottleneckLevel)
        assertNotNull(result.nickelAdvice.bottleneckHeadline)
        assertTrue(result.nickelAdvice.nickelPlatedSteelWarning.contains("Nikel kaplı çelik"))
        assertTrue(result.bmsCharger.chargerExactVoltage.contains("16.8V"))
    }

    @Test
    fun invalidZeroAndNegativeInputsAreRejected() {
        val invalid = PackConfigInput(
            seriesCount = 2,
            parallelCount = 1,
            capacityInput = "0",
            cdrInput = "-5",
            targetLoadInput = "0"
        )
        val validation = BatteryPackCalculator.validate(invalid)
        assertFalse(validation.isValid)
        assertNotNull(validation.capacityError)
        assertNotNull(validation.cdrError)
        assertNotNull(validation.targetLoadError)
    }

    @Test
    fun topologyAlternatesPolarityForSeriesPacksAndUsesDiagonalTapsFor1SParallel() {
        val oneS3P = NickelTopologyBuilder.build(1, 3)
        assertTrue(oneS3P.cells.all { it.topPolarity == TerminalPolarity.POSITIVE })
        assertEquals(0, oneS3P.topTaps.first().parallelRow)
        assertEquals(2, oneS3P.bottomTaps.first().parallelRow)

        val fourS2P = NickelTopologyBuilder.build(4, 2)
        assertEquals(TerminalPolarity.POSITIVE, fourS2P.cells.first { it.seriesIndex == 0 }.topPolarity)
        assertEquals(TerminalPolarity.NEGATIVE, fourS2P.cells.first { it.seriesIndex == 1 }.topPolarity)
        assertEquals(TerminalPolarity.POSITIVE, fourS2P.cells.first { it.seriesIndex == 2 }.topPolarity)
        assertEquals(TerminalPolarity.NEGATIVE, fourS2P.cells.first { it.seriesIndex == 3 }.topPolarity)
    }

    @Test
    fun promptGeneratorAdaptsSinglePanelThreePanelAndSplitMode() {
        val singleInput = PackConfigInput(seriesCount = 3, parallelCount = 1, targetLoadInput = "6")
        val singleCalc = BatteryPackCalculator.calculate(singleInput)
        val singleBundle = NanoBananaPromptGenerator.generate(
            singleCalc,
            NickelTopologyBuilder.build(3, 1),
            NanoBananaLayoutMode.AUTO_STANDARD
        )
        assertTrue(singleBundle.aspectRatioLabel.contains("Tek Panel"))
        assertTrue(singleBundle.primaryPrompt.contains("flat 2D technical CAD wiring diagram"))

        val fourS2PInput = PackConfigInput(seriesCount = 4, parallelCount = 2, targetLoadInput = "15")
        val fourS2PCalc = BatteryPackCalculator.calculate(fourS2PInput)
        val splitBundle = NanoBananaPromptGenerator.generate(
            fourS2PCalc,
            NickelTopologyBuilder.build(4, 2),
            NanoBananaLayoutMode.SPLIT_A_B
        )
        assertNotNull(splitBundle.secondaryPrompt)
        assertTrue(splitBundle.primaryPrompt.contains("'ÜST YÜZEY NİKEL ŞERİT (Top View)'"))
        assertTrue(splitBundle.secondaryPrompt!!.contains("'BMS & ŞARJ BAĞLANTISI'"))
    }
}
