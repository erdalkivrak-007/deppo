package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.BatteryPackCalculator
import com.example.domain.BmsSolderStep
import com.example.domain.PackFace
import com.example.ui.BatteryArchitectUiState
import com.example.ui.components.NickelStripFaceCanvas
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.WorkbenchCard
import com.example.ui.theme.LocalWorkbenchColors
import com.example.ui.theme.MonoMetricMedium

@Composable
fun SchematicBmsTabScreen(
    uiState: BatteryArchitectUiState,
    onHighlightSolderStep: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    val calc = uiState.calculation
    val topology = uiState.topology
    val wb = LocalWorkbenchColors.current

    val highlightedPad = uiState.highlightedSolderStep?.let { stepNum ->
        calc.solderSteps.firstOrNull { it.stepNumber == stepNum }?.padLabel
    }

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
            // 1. Topology Rule Banner
            item(key = "topology_rule") {
                WorkbenchCard(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                ) {
                    SectionHeaderRow(
                        icon = Icons.Filled.AccountTree,
                        title = "${calc.configCode} Hücre Dizilim Kuralı",
                        subtitle = "Önce Paralel Grup (${calc.parallelCount}P), Sonra Seri Bağlantı (${calc.seriesCount}S)",
                        trailing = {
                            StatusPillBadge(
                                text = "${calc.totalCells} Hücre",
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    )
                    Text(
                        text = topology.orientationRuleSummaryTr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    LegendRow()
                }
            }

            // 2. Top Surface Nickel Strip Card
            item(key = "top_view_card") {
                WorkbenchCard(modifier = Modifier.testTag("top_view_nickel_card")) {
                    SectionHeaderRow(
                        icon = Icons.Filled.Layers,
                        title = PackFace.TOP.titleTr,
                        subtitle = PackFace.TOP.subtitleTr,
                        accentColor = MaterialTheme.colorScheme.primary
                    )
                    NickelStripFaceCanvas(
                        topology = topology,
                        face = PackFace.TOP,
                        highlightedPadLabel = highlightedPad
                    )
                    StripSummaryList(
                        strips = topology.topStrips.map { it.labelTr }
                    )
                }
            }

            // 3. Bottom Surface Nickel Strip Card
            item(key = "bottom_view_card") {
                WorkbenchCard(modifier = Modifier.testTag("bottom_view_nickel_card")) {
                    SectionHeaderRow(
                        icon = Icons.Filled.SwapVert,
                        title = PackFace.BOTTOM.titleTr,
                        subtitle = PackFace.BOTTOM.subtitleTr,
                        accentColor = MaterialTheme.colorScheme.secondary
                    )
                    NickelStripFaceCanvas(
                        topology = topology,
                        face = PackFace.BOTTOM,
                        highlightedPadLabel = highlightedPad
                    )
                    StripSummaryList(
                        strips = topology.bottomStrips.map { it.labelTr }
                    )
                }
            }

            // 4. Step-by-Step BMS Soldering Sequence & Color Codes
            item(key = "bms_solder_sequence") {
                WorkbenchCard(modifier = Modifier.testTag("bms_solder_card")) {
                    SectionHeaderRow(
                        icon = Icons.Filled.Cable,
                        title = "Adım Adım BMS Lehim Sırası",
                        subtitle = "B- (0V) ile başlayıp en son B+ (Tam Voltaj) bağlayın • Şemada vurgulamak için dokunun"
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        calc.solderSteps.forEach { step ->
                            val isSelected = uiState.highlightedSolderStep == step.stepNumber
                            SolderStepRow(
                                step = step,
                                isSelected = isSelected,
                                onClick = { onHighlightSolderStep(step.stepNumber) }
                            )
                        }
                    }

                    // Reference color legend
                    Surface(
                        color = wb.surfaceElevated,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, wb.hairlineBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Standart Kablo Renk Kodları",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Siyah: B- (0V)  •  Sarı: B1/BM (3.7V)  •  Yeşil: B2 (7.4V)  •  Mavi: B3 (11.1V)  •  Kırmızı: B+ (Tam Voltaj)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // 5. Common Port (P+/P-) vs Separate Port (C+/C-) Card
            item(key = "port_comparison_card") {
                WorkbenchCard(modifier = Modifier.testTag("port_comparison_card")) {
                    SectionHeaderRow(
                        icon = Icons.Filled.CompareArrows,
                        title = "Ortak Port (P+/P-) vs Ayrı Port (C+/C-)",
                        subtitle = "BMS çıkış terminal mimarisi özeti",
                        accentColor = wb.successAccent
                    )

                    PortArchitectureTile(
                        title = "Ortak Port (Common Port — P+ / P-)",
                        badge = "YAYGIN",
                        description = "Hem yük deşarjı hem de CC/CV şarj işlemi aynı P+ ve P- uçlarından yapılır. Kablolama sadedir, tek soketle şarj/deşarj destekler ve genellikle rejeneratif frenleme veya yüksek şarj akımına uygundur.",
                        isHighlighted = true
                    )

                    PortArchitectureTile(
                        title = "Ayrı Port (Separate Port — P+/P- & C+/C-)",
                        badge = "AYRI ŞARJ",
                        description = "Yük bağlantısı P+/P- uçlarına, CC/CV şarj cihazı ise yalnızca C+/C- (bazı kartlarda ortak B+ ile C-) uçlarına bağlanır. Şarj kanalı genelde daha düşük akım (ör. 5A) sınırına sahiptir; şarj cihazını yanlışlıkla P- ucuna bağlamak aşırı şarj korumasını devre dışı bırakabilir!",
                        isHighlighted = false
                    )
                }
            }

            item(key = "schematic_bottom_spacer") {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun LegendRow() {
    val wb = LocalWorkbenchColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LegendDot(color = wb.positiveAccent, label = "(+) İzolasyonlu")
        LegendDot(color = wb.negativeAccent, label = "(-) Düz Gövde")
        LegendDot(color = wb.spotWeldDot, label = "Punta Noktası")
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun StripSummaryList(strips: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        strips.forEach { stripLabel ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
                Text(
                    text = stripLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SolderStepRow(
    step: BmsSolderStep,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val wb = LocalWorkbenchColors.current
    val wireColor = Color(step.wireColorHex)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("solder_step_${step.stepNumber}"),
        shape = MaterialTheme.shapes.medium,
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else wb.surfaceElevated,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else wb.hairlineBorder
        )
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Step number + Wire color badge
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(wireColor)
                    .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${step.stepNumber}",
                    style = MonoMetricMedium,
                    color = if (step.colorNameTr == "Sarı") Color(0xFF111827) else Color.White
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${step.padLabel}  •  ${step.colorNameTr} Kablo",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    StatusPillBadge(
                        text = "${BatteryPackCalculator.formatVolt(step.nominalVolts)} / ${BatteryPackCalculator.formatVolt(step.fullChargeVolts)}",
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = step.instructionTr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PortArchitectureTile(
    title: String,
    badge: String,
    description: String,
    isHighlighted: Boolean
) {
    val wb = LocalWorkbenchColors.current
    Surface(
        color = if (isHighlighted) wb.successContainer.copy(alpha = 0.45f) else wb.surfaceElevated,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(
            1.dp,
            if (isHighlighted) wb.successAccent.copy(alpha = 0.4f) else wb.hairlineBorder
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                StatusPillBadge(
                    text = badge,
                    containerColor = if (isHighlighted) wb.successAccent else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (isHighlighted) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
