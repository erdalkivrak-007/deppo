package com.example.domain

object NanoBananaPromptGenerator {

    fun supportsExtendedLayouts(result: PackCalculationResult): Boolean {
        return result.seriesCount == 4 && result.parallelCount >= 2
    }

    fun generate(
        result: PackCalculationResult,
        topology: PackTopology,
        requestedMode: NanoBananaLayoutMode
    ): GeneratedPromptBundle {
        val effectiveMode = if (supportsExtendedLayouts(result)) {
            requestedMode
        } else {
            NanoBananaLayoutMode.AUTO_STANDARD
        }

        val s = result.seriesCount
        val p = result.parallelCount
        val isSingleParallel = p == 1

        val cellSpecTr = "${result.cellCapacityMah}mAh / ${BatteryPackCalculator.formatAmp(result.cellCdrAmps)} CDR"
        val packHeaderTr = "${result.configCode} 18650 LİTYUM-İYON BATARYA PAKETİ (${BatteryPackCalculator.formatVolt(result.nominalVoltage)} Nominal / ${BatteryPackCalculator.formatVolt(result.fullChargeVoltage)} Tam Şarj)"
        val nickelSpecLine = buildNickelDirective(result)
        val wireRoutingLine = buildWireRoutingDirective(result)
        val cellLayoutLine = buildCellArrangementDirective(result, topology)
        val bmsChargerLine = buildBmsAndChargerDirective(result)

        val coreCadStyle =
            "Create a flat 2D technical CAD wiring diagram on a pure white (#FFFFFF) background. High-contrast crisp vector linework, completely shadowless, no 3D perspective, no photorealistic lighting, strict orthogonal 90-degree wire routing, no overlapping wires, generous whitespace between callouts, clear bold sans-serif labels."

        if (isSingleParallel) {
            val singlePanelPrompt = buildString {
                appendLine(coreCadStyle)
                appendLine("Aspect ratio: 16:9 single-panel engineering schematic.")
                appendLine("Top title block centered: '$packHeaderTr'.")
                appendLine("Subtitle badge: '${result.totalCells}x 18650 ($cellSpecTr) | Yük: ${BatteryPackCalculator.formatAmp(result.targetLoadAmps)} | Şarj: ${result.bmsCharger.chargerExactVoltage}'.")
                appendLine()
                appendLine("MAIN SCHEMATIC LAYOUT (Single Panel):")
                appendLine("- Left-center area: $cellLayoutLine")
                appendLine("- Nickel strip specification callout: $nickelSpecLine")
                appendLine("- Right area: $bmsChargerLine")
                appendLine("- Wire routing and color coding: $wireRoutingLine")
                appendLine("- Bottom safety callout box with crisp red border: 'GÜVENLİK: BMS ŞARJ CİHAZI DEĞİLDİR — YALNIZCA ${result.bmsCharger.chargerExactVoltage.uppercase()} KULLANIN | PUNTA ÖNCESİ MAX 0.05V EŞİTLEME | (+) KUTUP İZOLASYON HALKASI'.")
            }.trim()

            return GeneratedPromptBundle(
                aspectRatioLabel = "Tek Panel • 16:9",
                layoutSummaryTr = "Tekil ${result.configCode} (1P) konfigürasyonu için tüm hücre, nikel şerit ve BMS bağlantılarını tek 16:9 CAD çiziminde toplar.",
                primaryTitleTr = "Nano Banana 3 — Tek Panel CAD İstemi (16:9)",
                primaryPrompt = singlePanelPrompt
            )
        }

        if (effectiveMode == NanoBananaLayoutMode.SPLIT_A_B) {
            val promptA = buildString {
                appendLine(coreCadStyle)
                appendLine("Aspect ratio: 16:9 two-column technical blueprint (Image A of 2: Cell Array & Nickel Strip Map).")
                appendLine("Top title block: '$packHeaderTr — GÖRSEL A: NİKEL ŞERİT HARİTASI'.")
                appendLine()
                appendLine("LEFT PANEL (50% width), header label: 'ÜST YÜZEY NİKEL ŞERİT (Top View)'.")
                appendLine("- Show ${s} columns (${(1..s).joinToString(", ") { "'P$it'" }}) x $p rows of circular 18650 top terminals with explicit '+' (red ring) and '-' (dark gray) polarity markings.")
                appendLine("- $cellLayoutLine")
                appendLine("- Draw metallic gray spot-welded pure nickel strips with tiny 4-dot spot weld marks on each cell: ${describeFaceStrips(topology, PackFace.TOP)}.")
                appendLine("- Mark exact tap points on top face: ${describeFaceTaps(topology, PackFace.TOP)}.")
                appendLine()
                appendLine("RIGHT PANEL (50% width), header label: 'ALT YÜZEY NİKEL ŞERİT (Bottom View)'.")
                appendLine("- Keep identical column alignment (${(1..s).joinToString(", ") { "'P$it'" }}) labeled 'Aynı P1–P$s Hizası' for foolproof technician reference.")
                appendLine("- Draw bottom pure nickel strips with 4-dot spot weld marks: ${describeFaceStrips(topology, PackFace.BOTTOM)}.")
                appendLine("- Mark exact tap points on bottom face: ${describeFaceTaps(topology, PackFace.BOTTOM)}.")
                appendLine()
                appendLine("BOTTOM LEGEND BAR:")
                appendLine("- $nickelSpecLine")
                appendLine("- Note box: 'ÖNCE PARALEL GRUP (${p}P), SONRA SERİ BAĞLANTI (${s}S) | PARALEL PUNTA ÖNCESİ MAX 0.05V FARK | (+) KUTUP ARPA KAĞIDI İZOLASYON'.")
            }.trim()

            val promptB = buildString {
                appendLine(coreCadStyle)
                appendLine("Aspect ratio: 16:9 dedicated wiring schematic (Image B of 2: BMS & CC/CV Charger Connections).")
                appendLine("Top title block: '$packHeaderTr — GÖRSEL B: BMS & ŞARJ BAĞLANTISI'.")
                appendLine()
                appendLine("MAIN PANEL, header label: 'BMS & ŞARJ BAĞLANTISI'.")
                appendLine("- Left side: Simplified ${result.configCode} battery block showing clear terminal busbars ${result.solderSteps.joinToString(", ") { "'${it.padLabel} (${BatteryPackCalculator.formatVolt(it.nominalVolts)})'" }}.")
                appendLine("- Center: $bmsChargerLine")
                appendLine("- Right side: Clearly labeled output port 'ORTAK PORT: P+ / P- (YÜK & ŞARJ)' with small inset note 'Ayrı Port BMS: Yük P+/P-, Şarj C+/C-'.")
                appendLine("- Orthogonal 90-degree color-coded wires with zero crossings: $wireRoutingLine")
                appendLine("- Numbered soldering order box: 'LEHİM SIRASI: ${result.solderSteps.joinToString(" -> ") { "${it.stepNumber}. ${it.padLabel} (${it.colorNameTr})" }}'.")
                appendLine("- Red safety warning bar at bottom: 'UYARI: BMS ŞARJ CİHAZI DEĞİLDİR — ${result.bmsCharger.chargerExactVoltage.uppercase()} ŞARJ MODÜLÜ ZORUNLUDUR'.")
            }.trim()

            return GeneratedPromptBundle(
                aspectRatioLabel = "Bölünmüş Çift Görsel • 2 × 16:9",
                layoutSummaryTr = "${result.configCode} yoğun kablolamasında üst üste binmeyi sıfırlamak için Nikel Şerit Haritası (Görsel A) ve BMS & Şarj Bağlantısı (Görsel B) iki ayrı 16:9 CAD istemine bölündü.",
                primaryTitleTr = "Görsel A — Üst & Alt Yüzey Nikel Şerit Haritası (16:9)",
                primaryPrompt = promptA,
                secondaryTitleTr = "Görsel B — BMS & Şarj Bağlantı Şeması (16:9)",
                secondaryPrompt = promptB
            )
        }

        val ratioText = if (effectiveMode == NanoBananaLayoutMode.WIDE_21_9) "21:9 ultra-wide" else "16:9"
        val ratioBadge = if (effectiveMode == NanoBananaLayoutMode.WIDE_21_9) "3 Panel • 21:9 Geniş" else "3 Panel • 16:9"

        val threePanelPrompt = buildString {
            appendLine(coreCadStyle)
            appendLine("Aspect ratio: $ratioText structured 3-panel technical CAD datasheet layout with clean thin dark-gray panel borders.")
            appendLine("Top title strip: '$packHeaderTr | ${result.totalCells} Hücre ($cellSpecTr) | Hedef Yük: ${BatteryPackCalculator.formatAmp(result.targetLoadAmps)}'.")
            appendLine()
            appendLine("PANEL 1 (Top-Left, 50% width x 52% height) — Header: 'ÜST YÜZEY NİKEL ŞERİT (Top View)'.")
            appendLine("- $cellLayoutLine")
            appendLine("- Draw metallic pure nickel strips (%99.6) with neat spot-weld dots: ${describeFaceStrips(topology, PackFace.TOP)}.")
            appendLine("- Label top-face tap terminals cleanly: ${describeFaceTaps(topology, PackFace.TOP)}.")
            appendLine()
            appendLine("PANEL 2 (Top-Right, 50% width x 52% height) — Header: 'ALT YÜZEY NİKEL ŞERİT (Bottom View)'.")
            appendLine("- Maintain matching column labels (${(1..s).joinToString(", ") { "'P$it'" }}) with reversed terminal polarities and explicit '+'/'-' symbols.")
            appendLine("- Draw bottom pure nickel strips with spot-weld dots: ${describeFaceStrips(topology, PackFace.BOTTOM)}.")
            appendLine("- Label bottom-face tap terminals cleanly: ${describeFaceTaps(topology, PackFace.BOTTOM)}.")
            appendLine()
            appendLine("PANEL 3 (Bottom, 100% width x 42% height) — Header: 'BMS & ŞARJ BAĞLANTISI'.")
            appendLine("- $bmsChargerLine")
            appendLine("- Strict orthogonal 90-degree wire routing from pack taps to BMS pads with no overlapping lines: $wireRoutingLine")
            appendLine("- Include nickel specification badge: $nickelSpecLine")
            appendLine("- Include soldering sequence callout: 'LEHİM SIRASI: ${result.solderSteps.joinToString(" -> ") { "${it.padLabel} (${it.colorNameTr})" }}'.")
            appendLine("- Include crisp red bottom warning strip: 'GÜVENLİK: BMS ŞARJ CİHAZI DEĞİLDİR — ${result.bmsCharger.chargerExactVoltage.uppercase()} GEREKLİDİR | SABİT ADAPTÖR YASAKTIR'.")
        }.trim()

        return GeneratedPromptBundle(
            aspectRatioLabel = ratioBadge,
            layoutSummaryTr = "${result.configCode} paralel paketi için 3 panelli CAD düzeni (Sol Üst: Üst Yüzey, Sağ Üst: Alt Yüzey, Alt: BMS & Şarj).",
            primaryTitleTr = "Nano Banana 3 — 3 Panelli Teknik CAD İstemi ($ratioBadge)",
            primaryPrompt = threePanelPrompt
        )
    }

    private fun buildCellArrangementDirective(
        result: PackCalculationResult,
        topology: PackTopology
    ): String {
        val s = result.seriesCount
        val p = result.parallelCount
        return if (s == 1) {
            if (p == 1) {
                "Single cylindrical 18650 cell labeled 'P1', positive '+' terminal at top with insulator ring, negative '-' terminal at bottom."
            } else {
                "Grid of $p parallel 18650 cells in group 'P1', all facing the exact same direction ('+' on Top View with green/white insulator rings, '-' on Bottom View). Place main 'B+ (3.7V)' output tap at the top-left corner and 'B- (0V)' output tap at the diagonal opposite bottom-right corner for even current distribution."
            }
        } else {
            val polarityOrder = (1..s).joinToString(", ") { idx ->
                if (idx % 2 == 1) "'P$idx' (+ yukarı)" else "'P$idx' (- yukarı)"
            }
            "Matrix of $s parallel groups ($p cells per group = ${result.totalCells} cells total) following 'Önce Paralel Grup (${p}P), Sonra Seri Bağlantı (${s}S)'. Alternate cell polarity column by column: $polarityOrder."
        }
    }

    private fun buildNickelDirective(result: PackCalculationResult): String {
        val advice = result.nickelAdvice
        return when (advice.bottleneckLevel) {
            NickelBottleneckLevel.BOTTLENECK ->
                "'AKIM DARBOĞAZI UYARISI (${BatteryPackCalculator.formatAmp(result.targetLoadAmps)}): ${advice.recommendedSpec} — NİKEL KAPLI ÇELİK KULLANMAYIN'"
            NickelBottleneckLevel.CAUTION ->
                "'${advice.recommendedSpec} (${advice.singleLayerRating}) — Saf Nikel %99.6'"
            NickelBottleneckLevel.SAFE ->
                "'${advice.recommendedSpec} (${advice.singleLayerRating}) — Saf Nikel %99.6'"
        }
    }

    private fun buildBmsAndChargerDirective(result: PackCalculationResult): String {
        val s = result.seriesCount
        return if (s == 1) {
            "Show external BMS block labeled '${result.bmsCharger.bmsTitle}' and CC/CV USB charger block labeled '${result.bmsCharger.chargerTitle} (4.2V CC/CV)'. Include note '${if (result.bmsCharger.chargerTitle.contains("TP4056")) "TP4056 Yük Paylaşımı Kısıtına Dikkat" else "IP2312 2A-3A USB-C Hızlı Şarj"}'."
        } else {
            "Show rectangular green PCB BMS block labeled '${result.bmsCharger.bmsTitle}' with clean pads (${result.solderSteps.joinToString(", ") { "'${it.padLabel}'" }}) on left and 'P+ / P- (Ortak Port)' on right, connected to an external charger block labeled '${result.bmsCharger.chargerTitle} (${result.bmsCharger.chargerExactVoltage})'."
        }
    }

    private fun buildWireRoutingDirective(result: PackCalculationResult): String {
        return result.solderSteps.joinToString("; ") { step ->
            val colorEn = when (step.colorNameTr) {
                "Siyah" -> "Black"
                "Sarı" -> "Yellow"
                "Yeşil" -> "Green"
                "Mavi" -> "Blue"
                else -> "Red"
            }
            "$colorEn wire labeled '${step.padLabel} (${BatteryPackCalculator.formatVolt(step.nominalVolts)})'"
        }
    }

    private fun describeFaceStrips(topology: PackTopology, face: PackFace): String {
        val strips = if (face == PackFace.TOP) topology.topStrips else topology.bottomStrips
        return strips.joinToString("; ") { seg ->
            if (seg.isSeriesBridge) {
                "wide series-bridge nickel sheet joining columns 'P${seg.fromSeriesCol + 1}' and 'P${seg.toSeriesCol + 1}' across all ${topology.parallelCount} rows ('${seg.labelTr}')"
            } else {
                "parallel nickel bus strip along column 'P${seg.fromSeriesCol + 1}' ('${seg.labelTr}')"
            }
        }
    }

    private fun describeFaceTaps(topology: PackTopology, face: PackFace): String {
        val taps = if (face == PackFace.TOP) topology.topTaps else topology.bottomTaps
        if (taps.isEmpty()) return "no balance taps on this face"
        return taps.joinToString(", ") { tap ->
            "'${tap.label} (${tap.voltageText})' at P${tap.seriesCol + 1}"
        }
    }
}
