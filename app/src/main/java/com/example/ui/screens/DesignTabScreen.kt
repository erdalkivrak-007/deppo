package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.BatteryPackCalculator
import com.example.domain.CellPreset
import com.example.domain.NickelBottleneckLevel
import com.example.domain.PackCalculationResult
import com.example.ui.BatteryArchitectUiState
import com.example.ui.components.SafetyAlertBox
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.WorkbenchCard
import com.example.ui.theme.LocalWorkbenchColors
import com.example.ui.theme.MonoMetricLarge
import com.example.ui.theme.MonoMetricMedium

@Composable
fun DesignTabScreen(
    uiState: BatteryArchitectUiState,
    onSeriesSelected: (Int) -> Unit,
    onParallelSelected: (Int) -> Unit,
    onPresetSelected: (CellPreset?) -> Unit,
    onCapacityChanged: (String) -> Unit,
    onCdrChanged: (String) -> Unit,
    onTargetLoadChanged: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val calc = uiState.calculation
    val validation = uiState.validation
    val wb = LocalWorkbenchColors.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Live Pack Hero Readout Strip
            item(key = "hero_banner") {
                PackSummaryHeroCard(calc = calc)
            }

            // 2. Pack Configuration Matrix (S & P + Presets + Inputs)
            item(key = "config_card") {
                WorkbenchCard {
                    SectionHeaderRow(
                        icon = Icons.Filled.GridView,
                        title = "Paket Yapılandırması",
                        subtitle = "Seri (S) voltajı, Paralel (P) kapasite ve akımı artırır",
                        trailing = {
                            if (calc.isCapacityAssumed || calc.isCdrAssumed) {
                                val badgeText = when {
                                    calc.isCapacityAssumed && calc.isCdrAssumed -> stringResource(R.string.badge_assumption)
                                    calc.isCapacityAssumed -> stringResource(R.string.badge_assumption_capacity)
                                    else -> stringResource(R.string.badge_assumption_cdr)
                                }
                                StatusPillBadge(
                                    text = badgeText,
                                    containerColor = wb.cautionContainer,
                                    contentColor = wb.onCautionContainer,
                                    modifier = Modifier.testTag("assumption_badge")
                                )
                            }
                        }
                    )

                    // Series selector (1S..4S)
                    MatrixSelectorRow(
                        label = "Seri Sayısı (S — Voltaj)",
                        values = listOf(1, 2, 3, 4),
                        selectedValue = uiState.config.seriesCount,
                        suffix = "S",
                        tagPrefix = "series_btn_",
                        onSelect = onSeriesSelected
                    )

                    // Parallel selector (1P..4P)
                    MatrixSelectorRow(
                        label = "Paralel Sayısı (P — Kapasite & Akım)",
                        values = listOf(1, 2, 3, 4),
                        selectedValue = uiState.config.parallelCount,
                        suffix = "P",
                        tagPrefix = "parallel_btn_",
                        onSelect = onParallelSelected
                    )

                    HorizontalDivider(color = wb.hairlineBorder)

                    // Popular 18650 Quick Presets
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Popüler 18650 Hücre Profilleri (Tek Dokunuş)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val isDefaultActive = uiState.config.selectedPresetId == null &&
                                uiState.config.capacityInput.isBlank() &&
                                uiState.config.cdrInput.isBlank()
                            FilterChip(
                                selected = isDefaultActive,
                                onClick = { onPresetSelected(null) },
                                label = {
                                    Text(
                                        text = "Varsayılan (2500mAh / 10A)",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("preset_default"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = wb.cautionContainer,
                                    selectedLabelColor = wb.onCautionContainer
                                )
                            )
                            CellPreset.entries.forEach { preset ->
                                val selected = uiState.config.selectedPresetId == preset.id
                                FilterChip(
                                    selected = selected,
                                    onClick = { onPresetSelected(preset) },
                                    label = {
                                        Text(
                                            text = "${preset.displayName} (${preset.capacityMah}/${BatteryPackCalculator.formatAmp(preset.cdrAmps)})",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("preset_${preset.id}")
                                )
                            }
                        }
                    }

                    // Numeric Parameters
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = uiState.config.capacityInput,
                                onValueChange = onCapacityChanged,
                                label = { Text("Kapasite (mAh)") },
                                placeholder = { Text("Varsayılan: 2500") },
                                singleLine = true,
                                isError = validation.capacityError != null,
                                supportingText = {
                                    val msg = validation.capacityError ?: if (calc.isCapacityAssumed) {
                                        "Boş: 2500 mAh varsayımı aktif"
                                    } else {
                                        "Tek hücre nominal kapasitesi"
                                    }
                                    Text(msg)
                                },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Next
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("capacity_input")
                            )

                            OutlinedTextField(
                                value = uiState.config.cdrInput,
                                onValueChange = onCdrChanged,
                                label = { Text("Hücre CDR (A)") },
                                placeholder = { Text("Varsayılan: 10") },
                                singleLine = true,
                                isError = validation.cdrError != null,
                                supportingText = {
                                    val msg = validation.cdrError ?: if (calc.isCdrAssumed) {
                                        "Boş: 10A varsayımı aktif"
                                    } else {
                                        "Sürekli deşarj sınırı"
                                    }
                                    Text(msg)
                                },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Decimal,
                                    imeAction = ImeAction.Next
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("cdr_input")
                            )
                        }

                        OutlinedTextField(
                            value = uiState.config.targetLoadInput,
                            onValueChange = onTargetLoadChanged,
                            label = { Text("Hedef Yük Akımı (A)") },
                            placeholder = { Text("Örn. 8 veya 15") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.ElectricBolt,
                                    contentDescription = null
                                )
                            },
                            singleLine = true,
                            isError = validation.targetLoadError != null,
                            supportingText = {
                                Text(
                                    validation.targetLoadError
                                        ?: "Cihazın/motorun sürekli çekeceği akım — nikel şerit ve BMS bu değere göre boyutlandırılır"
                                )
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Done
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("target_load_input")
                        )
                    }

                    AnimatedVisibility(
                        visible = !validation.isValid,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        SafetyAlertBox(
                            title = "Geçersiz Sayısal Girdi",
                            body = stringResource(R.string.error_fix_inputs_banner),
                            isDanger = true,
                            icon = Icons.Filled.Error
                        )
                    }
                }
            }

            // 3. Electrical Calculation Summary Card
            item(key = "electrical_summary") {
                ElectricalCalculationCard(calc = calc)
            }

            // 4. Pure Nickel Strip & Bottleneck Card
            item(key = "nickel_card") {
                NickelStripAdviceCard(calc = calc)
            }

            // 5. BMS & CC/CV Charger Matching Card
            item(key = "bms_charger_card") {
                BmsAndChargerCard(calc = calc)
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun PackSummaryHeroCard(calc: PackCalculationResult) {
    val primary = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val onPrimaryContainer = MaterialTheme.colorScheme.onPrimaryContainer
    val wb = LocalWorkbenchColors.current

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pack_hero_card"),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, primary.copy(alpha = 0.35f)),
        color = MaterialTheme.colorScheme.surface
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            primaryContainer.copy(alpha = 0.65f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = calc.configCode,
                            style = MaterialTheme.typography.displaySmall,
                            color = onPrimaryContainer
                        )
                        StatusPillBadge(
                            text = "${calc.totalCells} Hücre",
                            containerColor = primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Text(
                        text = "${BatteryPackCalculator.formatVolt(calc.nominalVoltage)} Nominal  •  ${BatteryPackCalculator.formatVolt(calc.fullChargeVoltage)} Tam Şarj  •  ${BatteryPackCalculator.formatWh(calc.totalEnergyWh)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${calc.totalCapacityMah} mAh",
                        style = MonoMetricMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Yük: ${BatteryPackCalculator.formatAmp(calc.targetLoadAmps)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (calc.nickelAdvice.bottleneckLevel == NickelBottleneckLevel.BOTTLENECK || calc.isOverCdrLimit) {
                            MaterialTheme.colorScheme.error
                        } else {
                            wb.successAccent
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun MatrixSelectorRow(
    label: String,
    values: List<Int>,
    selectedValue: Int,
    suffix: String,
    tagPrefix: String,
    onSelect: (Int) -> Unit
) {
    val wb = LocalWorkbenchColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            values.forEach { value ->
                val isSelected = value == selectedValue
                Surface(
                    onClick = { onSelect(value) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("$tagPrefix$value"),
                    shape = MaterialTheme.shapes.medium,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else wb.surfaceElevated,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else wb.hairlineBorder
                    )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "$value$suffix",
                            style = MonoMetricMedium,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ElectricalCalculationCard(calc: PackCalculationResult) {
    val wb = LocalWorkbenchColors.current
    WorkbenchCard {
        SectionHeaderRow(
            icon = Icons.Filled.Tune,
            title = "Otomatik Elektriksel Hesaplama",
            subtitle = "18650 (3.7V Nominal / 4.2V Tam Şarj / 2.8–3.0V Kesme)"
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricTile(
                label = "Nominal Voltaj",
                value = BatteryPackCalculator.formatVolt(calc.nominalVoltage),
                sub = "${calc.seriesCount}S × 3.7V",
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                label = "Tam Şarj (CC/CV)",
                value = BatteryPackCalculator.formatVolt(calc.fullChargeVoltage),
                sub = "${calc.seriesCount}S × 4.2V",
                accent = true,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricTile(
                label = "Kesme Voltajı",
                value = "${BatteryPackCalculator.formatVolt(calc.cutoffVoltageMin)}–${BatteryPackCalculator.formatVolt(calc.cutoffVoltageMax)}",
                sub = "${calc.seriesCount}S × 2.8–3.0V",
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                label = "Toplam Kapasite",
                value = "${calc.totalCapacityMah} mAh",
                sub = "${BatteryPackCalculator.formatAh(calc.totalCapacityAh)} • ${BatteryPackCalculator.formatWh(calc.totalEnergyWh)}",
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricTile(
                label = "Güvenli Şarj (0.5C)",
                value = BatteryPackCalculator.formatAmp(calc.safeChargeCurrentAmps),
                sub = "0.5C × ${calc.parallelCount}P",
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                label = "Maks Paket CDR",
                value = BatteryPackCalculator.formatAmp(calc.maxPackCdrAmps),
                sub = "${BatteryPackCalculator.formatAmp(calc.cellCdrAmps)} × ${calc.parallelCount}P (${calc.totalCells} hücre)",
                isWarning = calc.isOverCdrLimit,
                modifier = Modifier.weight(1f)
            )
        }

        AnimatedVisibility(
            visible = calc.isOverCdrLimit,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            SafetyAlertBox(
                title = "HÜCRE CDR SINIRI AŞILDI!",
                body = "Hedef yük akımı (${BatteryPackCalculator.formatAmp(calc.targetLoadAmps)}) paketin sürekli deşarj kapasitesini (${BatteryPackCalculator.formatAmp(calc.maxPackCdrAmps)}) aşıyor! Paralel (P) sayısını artırın veya daha yüksek CDR'lı (ör. Samsung 25R / Molicel P28A) 18650 hücre seçin.",
                isDanger = true,
                icon = Icons.Filled.ReportProblem
            )
        }

        if (calc.isCapacityAssumed || calc.isCdrAssumed) {
            Surface(
                color = wb.cautionContainer.copy(alpha = 0.65f),
                shape = MaterialTheme.shapes.small
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = wb.cautionAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Varsayım Aktif: Boş bırakılan alanlar standart 2500 mAh / 10A 18650 hücresiyle hesaplandı.",
                        style = MaterialTheme.typography.bodySmall,
                        color = wb.onCautionContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    isWarning: Boolean = false
) {
    val wb = LocalWorkbenchColors.current
    val bg = when {
        isWarning -> MaterialTheme.colorScheme.errorContainer
        accent -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        else -> wb.surfaceElevated
    }
    val border = when {
        isWarning -> MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
        accent -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        else -> wb.hairlineBorder
    }

    Surface(
        modifier = modifier,
        color = bg,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, border)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (isWarning) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MonoMetricLarge,
                color = if (isWarning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = if (isWarning) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun NickelStripAdviceCard(calc: PackCalculationResult) {
    val advice = calc.nickelAdvice
    val wb = LocalWorkbenchColors.current
    val isBottleneck = advice.bottleneckLevel == NickelBottleneckLevel.BOTTLENECK

    WorkbenchCard(
        borderColor = if (isBottleneck) MaterialTheme.colorScheme.error.copy(alpha = 0.65f) else wb.hairlineBorder
    ) {
        SectionHeaderRow(
            icon = Icons.Filled.Bolt,
            title = "Saf Nikel (%99.6) Şerit Kesiti",
            subtitle = "0.15×7mm (~5–7A)  •  0.20×8mm (~10–12A)",
            accentColor = if (isBottleneck) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
            trailing = {
                StatusPillBadge(
                    text = when (advice.bottleneckLevel) {
                        NickelBottleneckLevel.SAFE -> "UYGUN"
                        NickelBottleneckLevel.CAUTION -> "SINIRA YAKIN"
                        NickelBottleneckLevel.BOTTLENECK -> "DARBOĞAZ!"
                    },
                    containerColor = when (advice.bottleneckLevel) {
                        NickelBottleneckLevel.SAFE -> wb.successContainer
                        NickelBottleneckLevel.CAUTION -> wb.cautionContainer
                        NickelBottleneckLevel.BOTTLENECK -> MaterialTheme.colorScheme.errorContainer
                    },
                    contentColor = when (advice.bottleneckLevel) {
                        NickelBottleneckLevel.SAFE -> wb.onSuccessContainer
                        NickelBottleneckLevel.CAUTION -> wb.onCautionContainer
                        NickelBottleneckLevel.BOTTLENECK -> MaterialTheme.colorScheme.onErrorContainer
                    },
                    modifier = Modifier.testTag("nickel_status_badge")
                )
            }
        )

        AnimatedVisibility(
            visible = advice.bottleneckHeadline != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            advice.bottleneckHeadline?.let { headline ->
                SafetyAlertBox(
                    title = headline,
                    body = advice.detailExplanation,
                    isDanger = isBottleneck,
                    icon = Icons.Filled.ReportProblem,
                    modifier = Modifier.testTag("nickel_bottleneck_alert")
                )
            }
        }

        Surface(
            color = wb.surfaceElevated,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, wb.hairlineBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Önerilen Kesit",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = advice.recommendedSpec,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Tek kat kapasitesi: ${advice.singleLayerRating}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                if (advice.bottleneckHeadline == null) {
                    Text(
                        text = advice.detailExplanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Uygulama Tavsiyeleri",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            advice.mitigationSteps.forEach { step ->
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = step,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        SafetyAlertBox(
            title = "Nikel Kaplı Çelik Isınma Riski",
            body = advice.nickelPlatedSteelWarning,
            isDanger = false
        )
    }
}

@Composable
private fun BmsAndChargerCard(calc: PackCalculationResult) {
    val rec = calc.bmsCharger
    val wb = LocalWorkbenchColors.current

    WorkbenchCard {
        SectionHeaderRow(
            icon = Icons.Filled.Memory,
            title = "BMS ve CC/CV Şarj Eşleştirmesi",
            subtitle = "Koruma, dengeleme ve doğru şarj gerilimi",
            accentColor = MaterialTheme.colorScheme.primary,
            trailing = {
                StatusPillBadge(
                    text = rec.chargerExactVoltage,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        )

        // BMS block
        Surface(
            color = wb.surfaceElevated,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, wb.hairlineBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Önerilen BMS",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = rec.bmsTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = rec.bmsRoleSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Primary Charger block
        Surface(
            color = wb.successContainer.copy(alpha = 0.5f),
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, wb.successAccent.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.BatteryChargingFull,
                        contentDescription = null,
                        tint = wb.successAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Önerilen CC/CV Şarj Modülü / Adaptörü",
                        style = MaterialTheme.typography.labelMedium,
                        color = wb.onSuccessContainer
                    )
                }
                Text(
                    text = rec.chargerTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = wb.onSuccessContainer
                )
                Text(
                    text = rec.chargerDetail,
                    style = MaterialTheme.typography.bodySmall,
                    color = wb.onSuccessContainer.copy(alpha = 0.9f)
                )
            }
        }

        // Alternative 1S Charger Comparison (TP4056 vs IP2312)
        if (rec.alternativeChargerTitle != null && rec.alternativeChargerDetail != null) {
            Surface(
                color = wb.surfaceElevated,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, wb.hairlineBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = rec.alternativeChargerTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = rec.alternativeChargerDetail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 1S TP4056 Load Sharing Restriction
        if (rec.loadSharingWarning != null) {
            SafetyAlertBox(
                title = "TP4056 Yük Paylaşımı (Load Sharing) Kısıtı",
                body = rec.loadSharingWarning,
                isDanger = false
            )
        }

        // Mandatory Permanent Safety Warning (Never use BMS as charger / 3S BMS + fixed 12V adapter)
        SafetyAlertBox(
            title = "Sabit Güvenlik Uyarısı — BMS Şarj Cihazı Değildir!",
            body = rec.mandatorySafetyWarning,
            isDanger = true,
            icon = Icons.Filled.ReportProblem,
            modifier = Modifier.testTag("mandatory_bms_safety_warning")
        )
    }
}
