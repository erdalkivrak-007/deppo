package com.example.domain

import kotlin.math.ceil

object BatteryPackCalculator {

    const val DEFAULT_CELL_CAPACITY_MAH = 2500
    const val DEFAULT_CELL_CDR_AMPS = 10.0
    const val CELL_NOMINAL_VOLTS = 3.7
    const val CELL_FULL_VOLTS = 4.2
    const val CELL_CUTOFF_MIN_VOLTS = 2.8
    const val CELL_CUTOFF_MAX_VOLTS = 3.0

    fun parsePositiveDouble(raw: String): Double? {
        val cleaned = raw.trim().replace(',', '.')
        if (cleaned.isEmpty()) return null
        val value = cleaned.toDoubleOrNull() ?: return null
        return if (value > 0.0 && value.isFinite()) value else null
    }

    fun parsePositiveInt(raw: String): Int? {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return null
        val value = cleaned.toIntOrNull() ?: return null
        return if (value > 0) value else null
    }

    fun validate(input: PackConfigInput): InputValidationState {
        val capacityError = if (input.capacityInput.isBlank()) {
            null
        } else {
            val parsed = parsePositiveInt(input.capacityInput)
            when {
                parsed == null -> "Geçerli ve 0'dan büyük bir kapasite (mAh) girin."
                parsed < 500 || parsed > 5000 -> "18650 hücresi için 500–5000 mAh aralığında bir değer girin."
                else -> null
            }
        }

        val cdrError = if (input.cdrInput.isBlank()) {
            null
        } else {
            val parsed = parsePositiveDouble(input.cdrInput)
            when {
                parsed == null -> "Geçerli ve 0'dan büyük bir deşarj akımı (CDR - A) girin."
                parsed > 45.0 -> "Tek 18650 hücresi için 45A üzeri sürekli CDR gerçekçi değildir."
                else -> null
            }
        }

        val targetLoadError = if (input.targetLoadInput.isBlank()) {
            "Hedef yük akımı (A) boş bırakılamaz; 0'dan büyük bir değer girin."
        } else {
            val parsed = parsePositiveDouble(input.targetLoadInput)
            when {
                parsed == null -> "Hedef yük akımı 0'dan büyük geçerli bir sayı olmalıdır."
                parsed > 200.0 -> "1S–4S 18650 paketleri için 200A altı bir hedef akım girin."
                else -> null
            }
        }

        return InputValidationState(
            capacityError = capacityError,
            cdrError = cdrError,
            targetLoadError = targetLoadError
        )
    }

    fun calculate(input: PackConfigInput): PackCalculationResult {
        val s = input.seriesCount.coerceIn(1, 4)
        val p = input.parallelCount.coerceIn(1, 4)

        val parsedCapacity = parsePositiveInt(input.capacityInput)
        val isCapacityAssumed = input.capacityInput.isBlank() || parsedCapacity == null
        val cellCapacityMah = if (isCapacityAssumed) DEFAULT_CELL_CAPACITY_MAH else parsedCapacity!!

        val parsedCdr = parsePositiveDouble(input.cdrInput)
        val isCdrAssumed = input.cdrInput.isBlank() || parsedCdr == null
        val cellCdrAmps = if (isCdrAssumed) DEFAULT_CELL_CDR_AMPS else parsedCdr!!

        val targetLoadAmps = parsePositiveDouble(input.targetLoadInput) ?: 5.0

        val nominalVoltage = s * CELL_NOMINAL_VOLTS
        val fullChargeVoltage = s * CELL_FULL_VOLTS
        val cutoffMin = s * CELL_CUTOFF_MIN_VOLTS
        val cutoffMax = s * CELL_CUTOFF_MAX_VOLTS

        val totalCells = s * p
        val totalCapacityMah = cellCapacityMah * p
        val totalCapacityAh = totalCapacityMah / 1000.0
        val totalEnergyWh = nominalVoltage * totalCapacityAh
        val safeChargeCurrentAmps = (cellCapacityMah / 1000.0) * 0.5 * p
        val maxPackCdrAmps = cellCdrAmps * p
        val isOverCdrLimit = targetLoadAmps > maxPackCdrAmps

        return PackCalculationResult(
            seriesCount = s,
            parallelCount = p,
            configCode = "${s}S${p}P",
            cellCapacityMah = cellCapacityMah,
            cellCdrAmps = cellCdrAmps,
            targetLoadAmps = targetLoadAmps,
            isCapacityAssumed = isCapacityAssumed,
            isCdrAssumed = isCdrAssumed,
            nominalVoltage = nominalVoltage,
            fullChargeVoltage = fullChargeVoltage,
            cutoffVoltageMin = cutoffMin,
            cutoffVoltageMax = cutoffMax,
            totalCells = totalCells,
            totalCapacityMah = totalCapacityMah,
            totalCapacityAh = totalCapacityAh,
            totalEnergyWh = totalEnergyWh,
            safeChargeCurrentAmps = safeChargeCurrentAmps,
            maxPackCdrAmps = maxPackCdrAmps,
            isOverCdrLimit = isOverCdrLimit,
            nickelAdvice = buildNickelAdvice(s, p, targetLoadAmps),
            bmsCharger = buildBmsChargerRecommendation(s, p, targetLoadAmps, safeChargeCurrentAmps),
            solderSteps = buildSolderSteps(s),
            multimeterSteps = buildMultimeterSteps(s)
        )
    }

    private fun buildNickelAdvice(s: Int, p: Int, targetLoadAmps: Double): NickelStripRecommendation {
        val steelWarning =
            "Nikel kaplı çelik (nickel-plated steel) şeritlerden kesinlikle kaçının: saf nikele (%99.6) göre ~2–3 kat yüksek iç dirence sahiptir, yük altında aşırı ısınır, voltaj düşümü yaratır ve nemde paslanır."

        return when {
            targetLoadAmps <= 7.0 -> NickelStripRecommendation(
                recommendedSpec = "0.15 × 7 mm Saf Nikel (%99.6)",
                singleLayerRating = "~5–7 A sürekli",
                bottleneckLevel = NickelBottleneckLevel.SAFE,
                bottleneckHeadline = null,
                detailExplanation =
                    "Hedef yük (${formatAmp(targetLoadAmps)}) tek kat 0.15×7mm saf nikel kapasitesi içindedir. Daha serin çalışma ve düşük direnç için 0.20×8mm (~10–12A) tercih edebilirsiniz.",
                mitigationSteps = listOf(
                    "Her hücre terminalinde en az 4 punta noktası uygulayın.",
                    "Seri geçiş köprülerini (S>1) mümkün olan en kısa mesafede tutun."
                ),
                nickelPlatedSteelWarning = steelWarning
            )

            targetLoadAmps <= 12.0 -> NickelStripRecommendation(
                recommendedSpec = "0.20 × 8 mm Saf Nikel (%99.6)",
                singleLayerRating = "~10–12 A sürekli",
                bottleneckLevel = NickelBottleneckLevel.CAUTION,
                bottleneckHeadline = if (targetLoadAmps > 10.0) {
                    "Tek Kat Üst Sınırına Yakın (${formatAmp(targetLoadAmps)})"
                } else null,
                detailExplanation =
                    "0.15×7mm (~5–7A) şerit bu yükte ısınır. Tek kat 0.20×8mm saf nikel (%99.6) kullanın; seri köprülerde (özellikle ${s}S${p}P bağlantısında) en az ${p.coerceAtLeast(2)} köprü noktasıyla akımı paylaşın.",
                mitigationSteps = listOf(
                    "0.15×7mm yerine en az 0.20×8mm saf nikel (%99.6) şerit seçin.",
                    "10A–12A sürekli akımda seri geçişleri çift katla desteklemek sıcaklık artışını ciddi oranda düşürür."
                ),
                nickelPlatedSteelWarning = steelWarning
            )

            else -> {
                val recommendedLayers = ceil(targetLoadAmps / 11.0).toInt().coerceAtLeast(2)
                val useCopperSandwich = targetLoadAmps >= 20.0
                val spec = if (useCopperSandwich) {
                    "Bakır-Nikel Sandviç (0.10 mm Bakır + 0.15 mm Saf Nikel) veya ${recommendedLayers} Kat 0.20×8 mm"
                } else {
                    "Çift Kat 0.20 × 8 mm Saf Nikel (%99.6) + Çoklu Seri Köprü"
                }
                NickelStripRecommendation(
                    recommendedSpec = spec,
                    singleLayerRating = "Tek kat sınırı (12A) aşıldı!",
                    bottleneckLevel = NickelBottleneckLevel.BOTTLENECK,
                    bottleneckHeadline = "AKIM DARBOĞAZI: ${formatAmp(targetLoadAmps)} tek kat saf nikel kapasitesini aşıyor!",
                    detailExplanation =
                        "Tek kat 0.15×7mm (~5–7A) veya 0.20×8mm (~10–12A) saf nikel şerit ${formatAmp(targetLoadAmps)} akımında yüksek I²R ısı kaybına ve erime/yanma riskine yol açar.",
                    mitigationSteps = buildList {
                        add("Çift kat (veya en az $recommendedLayers kat) 0.20×8mm %99.6 saf nikel şerit üst üste puntalayın.")
                        if (s > 1) {
                            add("Ardışık seri gruplar arasında tek köprü bırakmayın; her paralel hücre hizasında çoklu seri köprü oluşturun.")
                        }
                        add("Yüksek akımlı (20A+) uygulamalarda 0.10mm saf bakır şerit + üzerine 0.15mm saf nikel sandviç tekniği kullanın.")
                        add("Ana B+ ve B- çıkış kablolarını paralel grubun birden fazla noktasına paylaştırarak lehimleyin (şeridi hücre üzerinde ısıtmadan).")
                    },
                    nickelPlatedSteelWarning = steelWarning
                )
            }
        }
    }

    private fun buildBmsChargerRecommendation(
        s: Int,
        p: Int,
        targetLoadAmps: Double,
        safeChargeCurrentAmps: Double
    ): BmsChargerRecommendation {
        val standardBmsAmps = pickStandardBmsAmps(targetLoadAmps)

        if (s == 1) {
            val preferIp2312 = targetLoadAmps > 1.5 || safeChargeCurrentAmps >= 2.0 || p >= 2
            val primaryTitle = if (preferIp2312) {
                "IP2312 (2A–3A USB-C CC/CV Şarj Modülü)"
            } else {
                "TP4056 (1A CC/CV Şarj Modülü)"
            }
            val primaryDetail = if (preferIp2312) {
                "1S${p}P paketin ${formatAmp(safeChargeCurrentAmps)} güvenli şarj kapasitesi ve ${formatAmp(targetLoadAmps)} yük profili için yüksek verimli senkron buck yapılı IP2312 (4.2V ayarı doğrulanmış) çok daha az ısınır ve 2A–3A hızlı şarj sunar."
            } else {
                "Düşük akımlı 1S1P uygulamalarda 4.2V 1A CC/CV şarj için uygundur. Şarj akımını gerekirse Rprog direnciyle düşürebilirsiniz."
            }
            val altTitle = if (preferIp2312) {
                "Alternatif: TP4056 (1A — Düşük Akımlı Paketler)"
            } else {
                "Alternatif: IP2312 (2A–3A USB-C Hızlı Şarj)"
            }
            val altDetail = if (preferIp2312) {
                "Yalnızca 1A yavaş şarj yeterliyse ve şarj sırasında yük bağlı olmayacaksa tercih edilebilir."
            } else {
                "Daha düşük ısınma ve USB-C üzerinden 2A–3A şarj için IP2312 modülüne geçebilirsiniz."
            }
            val bmsTitle = if (targetLoadAmps > 2.5) {
                "Harici 1S ${standardBmsAmps}A Li-Ion BMS (MOSFET Korumalı)"
            } else {
                "Harici 1S 5A–10A Li-Ion BMS (DW01A+8205A yerine yüksek akım destekli)"
            }

            return BmsChargerRecommendation(
                bmsTitle = bmsTitle,
                bmsRoleSummary =
                    "TP4056/IP2312 şarj kontrolü yapar; yüksek akımlı yüklerde (>${formatAmp(2.5)}) dahili DW01A koruması yetersiz kalacağından mutlaka yük akımına uygun harici 1S ${standardBmsAmps}A BMS ekleyin.",
                chargerTitle = primaryTitle,
                chargerDetail = primaryDetail,
                chargerExactVoltage = "4.2V CC/CV (5V USB Girişli)",
                alternativeChargerTitle = altTitle,
                alternativeChargerDetail = altDetail,
                loadSharingWarning =
                    "TP4056 Yük Paylaşımı (Load Sharing) Kısıtı: TP4056 şarj olurken aynı anda yüke akım çekilirse şarj sonlandırma (C/10 kesme) gerçekleşmez ve pil sürekli 4.2V'ta kalarak yıpranır/aşırı şarj olur. Şarj ederken yükü ayırın veya harici yük paylaşımı devresi kullanın.",
                mandatorySafetyWarning =
                    "GÜVENLİK UYARISI: 1S BMS tek başına şarj cihazı değildir! Hücreye asla doğrudan 5V adaptör bağlamayın; daima 4.2V kesmeli CC/CV şarj modülü (TP4056 / IP2312) kullanın."
            )
        }

        val exactChargerVoltage = when (s) {
            2 -> "8.4V"
            3 -> "12.6V"
            else -> "16.8V"
        }
        val unsafeAdapterExample = when (s) {
            2 -> "2S BMS + sabit 9V adaptör"
            3 -> "3S BMS + sabit 12V adaptör"
            else -> "4S BMS + sabit 15V/19V adaptör"
        }
        val recommendedChargerAmps = safeChargeCurrentAmps.coerceIn(1.0, 5.0)

        return BmsChargerRecommendation(
            bmsTitle = "${s}S ${standardBmsAmps}A Dengelemeli (Balance) Li-Ion BMS",
            bmsRoleSummary =
                "BMS yalnızca aşırı şarj, aşırı deşarj, kısa devre koruması ve seri hücre dengelemesi (balancing) yapar; akım ve voltaj regülasyonu sağlayan bir şarj devresi DEĞİLDİR.",
            chargerTitle = "${s}S $exactChargerVoltage CC/CV Lityum-İyon Şarj Cihazı / Modülü",
            chargerDetail =
                "Çıkış voltajı tam $exactChargerVoltage olan ve akımı sınırlayan (önerilen max ${formatAmp(recommendedChargerAmps)}, güvenli üst sınır 0.5C×${p}P = ${formatAmp(safeChargeCurrentAmps)}) gerçek bir CC/CV şarj adaptörü veya CC/CV buck/boost şarj modülü kullanın.",
            chargerExactVoltage = "$exactChargerVoltage CC/CV",
            mandatorySafetyWarning =
                "KRİTİK GÜVENLİK YASAĞI: \"$unsafeAdapterExample\" gibi BMS'i şarj cihazı yerine koyan bağlantılar kesinlikle güvensizdir! Sabit voltajlı standart adaptörlerde akım sınırlaması yoktur; BMS koruma MOSFET'leri aşırı ısınabilir ve hücrelerde termal kaçak riski doğar. Daima $exactChargerVoltage CC/CV Li-Ion şarj cihazı kullanın."
        )
    }

    private fun pickStandardBmsAmps(targetLoadAmps: Double): Int {
        val needed = ceil(targetLoadAmps * 1.30).toInt()
        val ratings = listOf(10, 15, 20, 25, 30, 40, 50, 60, 80, 100)
        return ratings.firstOrNull { it >= needed } ?: (ceil(needed / 10.0).toInt() * 10)
    }

    private fun buildSolderSteps(s: Int): List<BmsSolderStep> {
        val steps = mutableListOf<BmsSolderStep>()
        var order = 1

        // 1. Always start with B- (0V) - Black
        steps.add(
            BmsSolderStep(
                stepNumber = order++,
                padLabel = "B-",
                nominalVolts = 0.0,
                fullChargeVolts = 0.0,
                colorNameTr = "Siyah",
                wireColorHex = 0xFF1F2937,
                instructionTr = "İlk olarak paketin ana eksi kutbunu (P1 eksi ucu, 0V) BMS üzerindeki B- pedine lehimleyin."
            )
        )

        if (s >= 2) {
            steps.add(
                BmsSolderStep(
                    stepNumber = order++,
                    padLabel = "B1 / BM",
                    nominalVolts = 3.7,
                    fullChargeVolts = 4.2,
                    colorNameTr = "Sarı",
                    wireColorHex = 0xFFEAB308,
                    instructionTr = "P1 (+) ile P2 (-) birleşimindeki üst yüzey seri nikel köprüsünden BMS B1/BM ucuna balans kablosunu bağlayın."
                )
            )
        }

        if (s >= 3) {
            steps.add(
                BmsSolderStep(
                    stepNumber = order++,
                    padLabel = "B2",
                    nominalVolts = 7.4,
                    fullChargeVolts = 8.4,
                    colorNameTr = "Yeşil",
                    wireColorHex = 0xFF16A34A,
                    instructionTr = "P2 (+) ile P3 (-) birleşimindeki alt yüzey seri nikel köprüsünden BMS B2 ucuna balans kablosunu bağlayın."
                )
            )
        }

        if (s >= 4) {
            steps.add(
                BmsSolderStep(
                    stepNumber = order++,
                    padLabel = "B3",
                    nominalVolts = 11.1,
                    fullChargeVolts = 12.6,
                    colorNameTr = "Mavi",
                    wireColorHex = 0xFF2563EB,
                    instructionTr = "P3 (+) ile P4 (-) birleşimindeki üst yüzey seri nikel köprüsünden BMS B3 ucuna balans kablosunu bağlayın."
                )
            )
        }

        // Last step: B+ (Full Voltage) - Red
        val bPlusLocation = when (s) {
            1 -> "P1 pozitif (+) üst yüzey diyagonal çıkışından"
            2 -> "P2 pozitif (+) alt yüzey nikel şeridinden"
            3 -> "P3 pozitif (+) üst yüzey nikel şeridinden"
            else -> "P4 pozitif (+) alt yüzey nikel şeridinden"
        }
        steps.add(
            BmsSolderStep(
                stepNumber = order,
                padLabel = "B+",
                nominalVolts = s * 3.7,
                fullChargeVolts = s * 4.2,
                colorNameTr = "Kırmızı",
                wireColorHex = 0xFFDC2626,
                instructionTr = "En son adımda $bPlusLocation BMS B+ (Tam Voltaj) pedine ana artı kabloyu lehimleyin."
            )
        )

        return steps
    }

    private fun buildMultimeterSteps(s: Int): List<MultimeterVoltageStep> {
        val list = mutableListOf<MultimeterVoltageStep>()
        list.add(
            MultimeterVoltageStep(
                probeLabel = "B- Referans (Siyah Prob)",
                expectedNominal = 0.0,
                expectedFullCharge = 0.0,
                cutoffMin = 0.0,
                cutoffMax = 0.0
            )
        )
        for (i in 1..s) {
            val tapName = when {
                i == s -> "B- → B+ (Toplam ${s}S)"
                i == 1 -> "B- → B1/BM (1. Seri Adım)"
                else -> "B- → B$i ($i. Seri Adım)"
            }
            list.add(
                MultimeterVoltageStep(
                    probeLabel = tapName,
                    expectedNominal = i * CELL_NOMINAL_VOLTS,
                    expectedFullCharge = i * CELL_FULL_VOLTS,
                    cutoffMin = i * CELL_CUTOFF_MIN_VOLTS,
                    cutoffMax = i * CELL_CUTOFF_MAX_VOLTS
                )
            )
        }
        return list
    }

    fun buildChecklistDefinitions(result: PackCalculationResult): List<ChecklistItemDefinition> {
        val voltageProgression = result.multimeterSteps
            .joinToString(" → ") { formatVolt(it.expectedNominal) }
        val fullChargeProgression = result.multimeterSteps
            .joinToString(" → ") { formatVolt(it.expectedFullCharge) }

        return listOf(
            ChecklistItemDefinition(
                id = "pre_cell_matching",
                section = ChecklistSection.PRE_ASSEMBLY,
                titleTr = "Aynı Marka, Model, Yaş ve İç Direnç (IR) Eşleştirmesi",
                detailTr = "${result.totalCells} adet 18650 hücrenin tamamı aynı kimya, marka, üretim dönemi ve yakın iç dirençte (IR farkı minimal) seçildi.",
                criticalTag = "ZORUNLU"
            ),
            ChecklistItemDefinition(
                id = "pre_voltage_balance",
                section = ChecklistSection.PRE_ASSEMBLY,
                titleTr = "Paralel Punta Öncesi Max 0.05V (50 mV) Gerilim Eşitleme",
                detailTr = "Özellikle paralel bağlanacak her ${result.parallelCount}P grubundaki hücreler arası voltaj farkı 0.05V (50 mV) altında doğrulandı; aksi halde yüksek dengeleme akımı kıvılcım ve ısınmaya yol açar.",
                criticalTag = "MAX 50 mV"
            ),
            ChecklistItemDefinition(
                id = "pre_insulator_rings",
                section = ChecklistSection.PRE_ASSEMBLY,
                titleTr = "Pozitif (+) Kutuplara İzolasyon Halkası (Arpa / Balık Kağıdı)",
                detailTr = "Her 18650 hücresinin pozitif (+) başlığına kendinden yapışkanlı arpa/balık kağıdı izolasyon halkası takıldı; nikel şeridin dış eksi gövdeye temas ederek kısa devre yapması önlendi.",
                criticalTag = "KISA DEVRE KORUMA"
            ),
            ChecklistItemDefinition(
                id = "pre_spot_weld_only",
                section = ChecklistSection.PRE_ASSEMBLY,
                titleTr = "Doğrudan Lehim Yerine Punta Kaynağı Kullanımı",
                detailTr = "Hücre kutuplarına doğrudan havya ile uzun süreli ısı uygulanmadı; %99.6 saf nikel şerit punta kaynağı (spot welder) ile sabitlendi ve kablolar yalnızca boşta kalan şerit kulakçıklarına lehimlendi.",
                criticalTag = "ISI GÜVENLİĞİ"
            ),
            ChecklistItemDefinition(
                id = "post_multimeter_steps",
                section = ChecklistSection.FIRST_POWER_UP,
                titleTr = "Grup ve Seri Adım Voltajlarının Multimetre Ölçümü",
                detailTr = "Siyah prob B- üzerinde sabitken adım adım ölçümler doğrulandı. Beklenen nominal kademeler: $voltageProgression (Tam şarjda: $fullChargeProgression).",
                criticalTag = "MULTİMETRE"
            ),
            ChecklistItemDefinition(
                id = "post_bms_silkscreen",
                section = ChecklistSection.FIRST_POWER_UP,
                titleTr = "BMS PCB Baskı Yazılarının Şemayla Birebir Doğrulanması",
                detailTr = "BMS kartı üzerindeki B-, ${if (result.seriesCount > 1) "ara balans uçları (B1..), " else ""}B+, P+/P- (veya ayrı port C+/C-) baskı yazıları kablo renkleri ve lehim sırasıyla (önce B-, en son B+) doğrulandı.",
                criticalTag = "DOĞRULAMA"
            ),
            ChecklistItemDefinition(
                id = "post_bms_wakeup",
                section = ChecklistSection.FIRST_POWER_UP,
                titleTr = "Çıkışta Voltaj Yoksa CC/CV Şarj ile BMS Uyandırma",
                detailTr = "İlk montajda P+/P- uçlarında 0V veya düşük voltaj görülüyorsa, koruma kilidini açmak için P+/P- (ayrı portta C+/C-) uçlarına 1–2 saniye uygun ${result.bmsCharger.chargerExactVoltage} şarj kaynağı bağlanarak BMS uyandırıldı.",
                criticalTag = "UYANDIRMA"
            )
        )
    }

    fun formatVolt(v: Double): String = String.format(java.util.Locale.US, "%.1fV", v)
    fun formatAmp(a: Double): String = if (a % 1.0 == 0.0) "${a.toInt()}A" else String.format(java.util.Locale.US, "%.1fA", a)
    fun formatWh(wh: Double): String = String.format(java.util.Locale.US, "%.1f Wh", wh)
    fun formatAh(ah: Double): String = String.format(java.util.Locale.US, "%.2f Ah", ah)
}
