package com.example.domain

enum class TerminalPolarity(val symbol: String) {
    POSITIVE("+"),
    NEGATIVE("-")
}

enum class PackFace(val titleTr: String, val subtitleTr: String) {
    TOP(
        titleTr = "ÜST YÜZEY NİKEL ŞERİT (Top View)",
        subtitleTr = "Hücrelerin üstten görünümü, paralel gruplar ve üst seri köprüler"
    ),
    BOTTOM(
        titleTr = "ALT YÜZEY NİKEL ŞERİT (Bottom View)",
        subtitleTr = "Aynı P1–PS hizasında alt yüzey nikel şeritleri ve alt seri köprüler"
    )
}

data class CellNode(
    val seriesIndex: Int, // 0 until S (P1..PS)
    val parallelIndex: Int, // 0 until P
    val groupLabel: String, // "P1", "P2", ...
    val topPolarity: TerminalPolarity,
    val bottomPolarity: TerminalPolarity
)

data class NickelStripSegment(
    val face: PackFace,
    val fromSeriesCol: Int,
    val toSeriesCol: Int,
    val parallelRows: IntRange,
    val isSeriesBridge: Boolean,
    val labelTr: String
)

data class TerminalTapPoint(
    val face: PackFace,
    val seriesCol: Int,
    val parallelRow: Int,
    val label: String,
    val voltageText: String,
    val wireColorHex: Long,
    val isMainOutput: Boolean
)

data class PackTopology(
    val seriesCount: Int,
    val parallelCount: Int,
    val cells: List<CellNode>,
    val topStrips: List<NickelStripSegment>,
    val bottomStrips: List<NickelStripSegment>,
    val topTaps: List<TerminalTapPoint>,
    val bottomTaps: List<TerminalTapPoint>,
    val orientationRuleSummaryTr: String
)

object NickelTopologyBuilder {

    /**
     * Implements "Önce Paralel Grup (P), Sonra Seri Bağlantı (S)":
     * - 1S (1P..4P): All cells face + up / - down. B+ and B- exit from diagonal opposite ends.
     * - 2S..4S: Consecutive P groups alternate polarity (P1: + up, P2: - up, P3: + up, P4: - up).
     *   Series bridges alternate cleanly between Top and Bottom faces with zero shorts:
     *   * B- (0V): P1 Bottom (-)
     *   * B1/BM (3.7V): Top bridge P1(+) -- P2(-)
     *   * B2 (7.4V): Bottom bridge P2(+) -- P3(-)  [or B+ on P2 Bottom for 2S]
     *   * B3 (11.1V): Top bridge P3(+) -- P4(-)   [or B+ on P3 Top for 3S]
     *   * B+ (14.8V): P4 Bottom (+) for 4S
     */
    fun build(seriesCount: Int, parallelCount: Int): PackTopology {
        val s = seriesCount.coerceIn(1, 4)
        val p = parallelCount.coerceIn(1, 4)
        val rowsRange = 0 until p

        val cells = buildList {
            for (col in 0 until s) {
                val topIsPositive = if (s == 1) true else (col % 2 == 0)
                val topPol = if (topIsPositive) TerminalPolarity.POSITIVE else TerminalPolarity.NEGATIVE
                val bottomPol = if (topIsPositive) TerminalPolarity.NEGATIVE else TerminalPolarity.POSITIVE
                for (row in 0 until p) {
                    add(
                        CellNode(
                            seriesIndex = col,
                            parallelIndex = row,
                            groupLabel = "P${col + 1}",
                            topPolarity = topPol,
                            bottomPolarity = bottomPol
                        )
                    )
                }
            }
        }

        val topStrips = mutableListOf<NickelStripSegment>()
        val bottomStrips = mutableListOf<NickelStripSegment>()
        val topTaps = mutableListOf<TerminalTapPoint>()
        val bottomTaps = mutableListOf<TerminalTapPoint>()

        if (s == 1) {
            topStrips.add(
                NickelStripSegment(
                    face = PackFace.TOP,
                    fromSeriesCol = 0,
                    toSeriesCol = 0,
                    parallelRows = rowsRange,
                    isSeriesBridge = false,
                    labelTr = if (p == 1) "P1 (+)" else "P1 Paralel (+) Şerit"
                )
            )
            bottomStrips.add(
                NickelStripSegment(
                    face = PackFace.BOTTOM,
                    fromSeriesCol = 0,
                    toSeriesCol = 0,
                    parallelRows = rowsRange,
                    isSeriesBridge = false,
                    labelTr = if (p == 1) "P1 (-)" else "P1 Paralel (-) Şerit"
                )
            )
            // Diagonal opposite output taps for balanced current sharing in 1S2P/1S3P/1S4P
            topTaps.add(
                TerminalTapPoint(
                    face = PackFace.TOP,
                    seriesCol = 0,
                    parallelRow = 0,
                    label = "B+",
                    voltageText = "3.7V",
                    wireColorHex = 0xFFDC2626,
                    isMainOutput = true
                )
            )
            bottomTaps.add(
                TerminalTapPoint(
                    face = PackFace.BOTTOM,
                    seriesCol = 0,
                    parallelRow = p - 1,
                    label = "B-",
                    voltageText = "0V",
                    wireColorHex = 0xFF1F2937,
                    isMainOutput = true
                )
            )
        } else {
            // Top face bridges: pairs (0,1), (2,3); lone column if S is odd (col 2 for 3S)
            var col = 0
            while (col < s) {
                if (col + 1 < s) {
                    val tapLabel = if (col == 0) "B1/BM" else "B3"
                    val tapVolt = if (col == 0) "3.7V" else "11.1V"
                    val tapColor = if (col == 0) 0xFFEAB308 else 0xFF2563EB
                    topStrips.add(
                        NickelStripSegment(
                            face = PackFace.TOP,
                            fromSeriesCol = col,
                            toSeriesCol = col + 1,
                            parallelRows = rowsRange,
                            isSeriesBridge = true,
                            labelTr = "P${col + 1}(+)→P${col + 2}(-) Seri Köprü"
                        )
                    )
                    topTaps.add(
                        TerminalTapPoint(
                            face = PackFace.TOP,
                            seriesCol = col,
                            parallelRow = 0,
                            label = tapLabel,
                            voltageText = tapVolt,
                            wireColorHex = tapColor,
                            isMainOutput = false
                        )
                    )
                    col += 2
                } else {
                    // 3S: col == 2 (P3 top is B+ 11.1V)
                    topStrips.add(
                        NickelStripSegment(
                            face = PackFace.TOP,
                            fromSeriesCol = col,
                            toSeriesCol = col,
                            parallelRows = rowsRange,
                            isSeriesBridge = false,
                            labelTr = "P${col + 1} (+) Çıkış Şeridi"
                        )
                    )
                    topTaps.add(
                        TerminalTapPoint(
                            face = PackFace.TOP,
                            seriesCol = col,
                            parallelRow = 0,
                            label = "B+",
                            voltageText = BatteryPackCalculator.formatVolt(s * 3.7),
                            wireColorHex = 0xFFDC2626,
                            isMainOutput = true
                        )
                    )
                    col += 1
                }
            }

            // Bottom face: P1 (col 0) is always standalone B- (0V).
            bottomStrips.add(
                NickelStripSegment(
                    face = PackFace.BOTTOM,
                    fromSeriesCol = 0,
                    toSeriesCol = 0,
                    parallelRows = rowsRange,
                    isSeriesBridge = false,
                    labelTr = "P1 (-) Ana Eksi Şerit"
                )
            )
            bottomTaps.add(
                TerminalTapPoint(
                    face = PackFace.BOTTOM,
                    seriesCol = 0,
                    parallelRow = p - 1,
                    label = "B-",
                    voltageText = "0V",
                    wireColorHex = 0xFF1F2937,
                    isMainOutput = true
                )
            )

            // Remaining bottom columns: pairs (1,2) -> B2 (7.4V); lone end column (col 1 for 2S, col 3 for 4S) -> B+
            var bCol = 1
            while (bCol < s) {
                if (bCol + 1 < s) {
                    bottomStrips.add(
                        NickelStripSegment(
                            face = PackFace.BOTTOM,
                            fromSeriesCol = bCol,
                            toSeriesCol = bCol + 1,
                            parallelRows = rowsRange,
                            isSeriesBridge = true,
                            labelTr = "P${bCol + 1}(+)→P${bCol + 2}(-) Seri Köprü"
                        )
                    )
                    bottomTaps.add(
                        TerminalTapPoint(
                            face = PackFace.BOTTOM,
                            seriesCol = bCol,
                            parallelRow = p - 1,
                            label = "B2",
                            voltageText = "7.4V",
                            wireColorHex = 0xFF16A34A,
                            isMainOutput = false
                        )
                    )
                    bCol += 2
                } else {
                    bottomStrips.add(
                        NickelStripSegment(
                            face = PackFace.BOTTOM,
                            fromSeriesCol = bCol,
                            toSeriesCol = bCol,
                            parallelRows = rowsRange,
                            isSeriesBridge = false,
                            labelTr = "P${bCol + 1} (+) Çıkış Şeridi"
                        )
                    )
                    bottomTaps.add(
                        TerminalTapPoint(
                            face = PackFace.BOTTOM,
                            seriesCol = bCol,
                            parallelRow = p - 1,
                            label = "B+",
                            voltageText = BatteryPackCalculator.formatVolt(s * 3.7),
                            wireColorHex = 0xFFDC2626,
                            isMainOutput = true
                        )
                    )
                    bCol += 1
                }
            }
        }

        val ruleSummary = if (s == 1) {
            if (p == 1) {
                "Tekil 1S1P hücre: Pozitif (+) üstte, negatif (-) altta. B+ üstten, B- alttan çıkar."
            } else {
                "1S${p}P kuralı: Tüm hücreler aynı yöne (+ üstte, - altta) bakar. Akım dengesi için B+ üst sol uçtan, B- alt sağ uçtan diyagonal olarak çıkar."
            }
        } else {
            val sequence = (1..s).joinToString(", ") { idx ->
                if (idx % 2 == 1) "P$idx: + yukarı" else "P$idx: - yukarı"
            }
            "Önce Paralel Grup (${p}P), Sonra Seri Bağlantı (${s}S): Ardışık gruplar zıt kutup yönünde dizilir ($sequence). Seri geçişler Üst ve Alt yüzeyde dönüşümlü nikel köprülerle tamamlanır."
        }

        return PackTopology(
            seriesCount = s,
            parallelCount = p,
            cells = cells,
            topStrips = topStrips,
            bottomStrips = bottomStrips,
            topTaps = topTaps,
            bottomTaps = bottomTaps,
            orientationRuleSummaryTr = ruleSummary
        )
    }
}
