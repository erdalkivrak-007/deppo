package com.example.domain

enum class CellPreset(
    val id: String,
    val displayName: String,
    val capacityMah: Int,
    val cdrAmps: Double,
    val noteTr: String
) {
    SAMSUNG_25R(
        id = "samsung_25r",
        displayName = "Samsung 25R",
        capacityMah = 2500,
        cdrAmps = 20.0,
        noteTr = "Yüksek deşarj, elektrikli el aletleri"
    ),
    SONY_VTC6(
        id = "sony_vtc6",
        displayName = "Murata VTC6",
        capacityMah = 3000,
        cdrAmps = 15.0,
        noteTr = "Dengeli kapasite ve akım"
    ),
    LG_MJ1(
        id = "lg_mj1",
        displayName = "LG MJ1",
        capacityMah = 3500,
        cdrAmps = 10.0,
        noteTr = "Yüksek enerji yoğunluğu"
    ),
    MOLICEL_P28A(
        id = "molicel_p28a",
        displayName = "Molicel P28A",
        capacityMah = 2800,
        cdrAmps = 25.0,
        noteTr = "Ağır yük ve düşük iç direnç"
    ),
    PANASONIC_NCR18650B(
        id = "panasonic_ncr18650b",
        displayName = "NCR18650B",
        capacityMah = 3400,
        cdrAmps = 4.9,
        noteTr = "Düşük akım, uzun çalışma süresi"
    );

    companion object {
        fun fromId(id: String?): CellPreset? = entries.firstOrNull { it.id == id }
    }
}

enum class NanoBananaLayoutMode(val id: String, val labelTr: String) {
    AUTO_STANDARD("auto", "Standart 16:9"),
    WIDE_21_9("wide_21_9", "Geniş 21:9"),
    SPLIT_A_B("split_ab", "Görsel A / B Böl")
}

data class PackConfigInput(
    val seriesCount: Int = 3,
    val parallelCount: Int = 2,
    val capacityInput: String = "",
    val cdrInput: String = "",
    val targetLoadInput: String = "8",
    val selectedPresetId: String? = null,
    val promptLayoutMode: NanoBananaLayoutMode = NanoBananaLayoutMode.AUTO_STANDARD
)

data class InputValidationState(
    val capacityError: String? = null,
    val cdrError: String? = null,
    val targetLoadError: String? = null
) {
    val isValid: Boolean
        get() = capacityError == null && cdrError == null && targetLoadError == null
}

enum class NickelBottleneckLevel {
    SAFE,
    CAUTION,
    BOTTLENECK
}

data class NickelStripRecommendation(
    val recommendedSpec: String,
    val singleLayerRating: String,
    val bottleneckLevel: NickelBottleneckLevel,
    val bottleneckHeadline: String?,
    val detailExplanation: String,
    val mitigationSteps: List<String>,
    val nickelPlatedSteelWarning: String
)

data class BmsChargerRecommendation(
    val bmsTitle: String,
    val bmsRoleSummary: String,
    val chargerTitle: String,
    val chargerDetail: String,
    val chargerExactVoltage: String,
    val alternativeChargerTitle: String? = null,
    val alternativeChargerDetail: String? = null,
    val loadSharingWarning: String? = null,
    val mandatorySafetyWarning: String
)

data class BmsSolderStep(
    val stepNumber: Int,
    val padLabel: String,
    val nominalVolts: Double,
    val fullChargeVolts: Double,
    val colorNameTr: String,
    val wireColorHex: Long,
    val instructionTr: String
)

data class MultimeterVoltageStep(
    val probeLabel: String,
    val expectedNominal: Double,
    val expectedFullCharge: Double,
    val cutoffMin: Double,
    val cutoffMax: Double
)

data class PackCalculationResult(
    val seriesCount: Int,
    val parallelCount: Int,
    val configCode: String,
    val cellCapacityMah: Int,
    val cellCdrAmps: Double,
    val targetLoadAmps: Double,
    val isCapacityAssumed: Boolean,
    val isCdrAssumed: Boolean,
    val nominalVoltage: Double,
    val fullChargeVoltage: Double,
    val cutoffVoltageMin: Double,
    val cutoffVoltageMax: Double,
    val totalCells: Int,
    val totalCapacityMah: Int,
    val totalCapacityAh: Double,
    val totalEnergyWh: Double,
    val safeChargeCurrentAmps: Double,
    val maxPackCdrAmps: Double,
    val isOverCdrLimit: Boolean,
    val nickelAdvice: NickelStripRecommendation,
    val bmsCharger: BmsChargerRecommendation,
    val solderSteps: List<BmsSolderStep>,
    val multimeterSteps: List<MultimeterVoltageStep>
)

data class ChecklistItemDefinition(
    val id: String,
    val section: ChecklistSection,
    val titleTr: String,
    val detailTr: String,
    val criticalTag: String? = null
)

enum class ChecklistSection(val titleTr: String) {
    PRE_ASSEMBLY("Montaj Öncesi Zorunlu Liste"),
    FIRST_POWER_UP("İlk Çalıştırma Multimetre Listesi")
}

data class GeneratedPromptBundle(
    val aspectRatioLabel: String,
    val layoutSummaryTr: String,
    val primaryTitleTr: String,
    val primaryPrompt: String,
    val secondaryTitleTr: String? = null,
    val secondaryPrompt: String? = null
)
