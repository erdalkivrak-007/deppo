package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.BatteryPackCalculator
import com.example.domain.ChecklistItemDefinition
import com.example.domain.ChecklistSection
import com.example.domain.MultimeterVoltageStep
import com.example.ui.BatteryArchitectUiState
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.WorkbenchCard
import com.example.ui.theme.LocalWorkbenchColors
import com.example.ui.theme.MonoMetricMedium

@Composable
fun ChecklistTabScreen(
    uiState: BatteryArchitectUiState,
    onToggleItem: (String) -> Unit,
    onResetChecklist: () -> Unit,
    modifier: Modifier = Modifier
) {
    val items = uiState.checklistItems
    val checkedIds = uiState.checkedIds
    val totalCount = items.size
    val completedCount = items.count { it.id in checkedIds }
    val progress = if (totalCount == 0) 0f else completedCount.toFloat() / totalCount.toFloat()
    val allDone = totalCount > 0 && completedCount == totalCount

    val preAssemblyItems = items.filter { it.section == ChecklistSection.PRE_ASSEMBLY }
    val firstPowerItems = items.filter { it.section == ChecklistSection.FIRST_POWER_UP }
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
            // 1. Progress & Reset Header Card
            item(key = "checklist_progress") {
                WorkbenchCard {
                    SectionHeaderRow(
                        icon = Icons.Filled.FactCheck,
                        title = "Güvenlik & Multimetre Kontrolü",
                        subtitle = "İşaretler cihazda otomatik kaydedilir",
                        accentColor = if (allDone) wb.successAccent else MaterialTheme.colorScheme.primary,
                        trailing = {
                            StatusPillBadge(
                                text = "$completedCount / $totalCount",
                                containerColor = if (allDone) wb.successContainer else MaterialTheme.colorScheme.primaryContainer,
                                contentColor = if (allDone) wb.onSuccessContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.testTag("checklist_progress_badge")
                            )
                        }
                    )

                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(MaterialTheme.shapes.small),
                        color = if (allDone) wb.successAccent else MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )

                    AnimatedVisibility(
                        visible = allDone,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Surface(
                            color = wb.successContainer,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, wb.successAccent.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Tüm kontroller tamamlandı",
                                    tint = wb.successAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "${uiState.calculation.configCode} paketi için tüm zorunlu montaj ve multimetre doğrulamaları tamamlandı.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = wb.onSuccessContainer
                                )
                            }
                        }
                    }

                    if (completedCount > 0) {
                        OutlinedButton(
                            onClick = onResetChecklist,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("reset_checklist_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.RestartAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = stringResource(R.string.action_reset_checklist))
                        }
                    }
                }
            }

            // 2. Section 1: Pre-Assembly Mandatory Checklist
            item(key = "pre_assembly_card") {
                WorkbenchCard {
                    SectionHeaderRow(
                        icon = Icons.Filled.Build,
                        title = ChecklistSection.PRE_ASSEMBLY.titleTr,
                        subtitle = "Punta kaynağı öncesinde mutlaka doğrulayın",
                        accentColor = MaterialTheme.colorScheme.secondary
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        preAssemblyItems.forEach { item ->
                            ChecklistItemRow(
                                item = item,
                                checked = item.id in checkedIds,
                                onToggle = { onToggleItem(item.id) }
                            )
                        }
                    }
                }
            }

            // 3. Dynamic Multimeter Reference Table for Selected S
            item(key = "multimeter_reference_table") {
                MultimeterReferenceCard(
                    configCode = uiState.calculation.configCode,
                    steps = uiState.calculation.multimeterSteps
                )
            }

            // 4. Section 2: First Power-Up Multimeter Checklist
            item(key = "first_powerup_card") {
                WorkbenchCard {
                    SectionHeaderRow(
                        icon = Icons.Filled.VerifiedUser,
                        title = ChecklistSection.FIRST_POWER_UP.titleTr,
                        subtitle = "BMS bağlantısı sonrası ölçüm ve uyandırma adımları",
                        accentColor = MaterialTheme.colorScheme.primary
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        firstPowerItems.forEach { item ->
                            ChecklistItemRow(
                                item = item,
                                checked = item.id in checkedIds,
                                onToggle = { onToggleItem(item.id) }
                            )
                        }
                    }
                }
            }

            item(key = "checklist_bottom_spacer") {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun ChecklistItemRow(
    item: ChecklistItemDefinition,
    checked: Boolean,
    onToggle: () -> Unit
) {
    val wb = LocalWorkbenchColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(role = Role.Checkbox, onClick = onToggle)
            .testTag("checklist_item_${item.id}"),
        shape = MaterialTheme.shapes.medium,
        color = if (checked) wb.successContainer.copy(alpha = 0.42f) else wb.surfaceElevated,
        border = BorderStroke(
            1.dp,
            if (checked) wb.successAccent.copy(alpha = 0.45f) else wb.hairlineBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = null,
                modifier = Modifier.padding(top = 2.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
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
                        text = item.titleTr,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (checked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None,
                        modifier = Modifier.weight(1f)
                    )
                    if (item.criticalTag != null) {
                        Spacer(modifier = Modifier.width(6.dp))
                        StatusPillBadge(
                            text = item.criticalTag,
                            containerColor = if (checked) wb.successContainer else wb.cautionContainer,
                            contentColor = if (checked) wb.onSuccessContainer else wb.onCautionContainer
                        )
                    }
                }
                Text(
                    text = item.detailTr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MultimeterReferenceCard(
    configCode: String,
    steps: List<MultimeterVoltageStep>
) {
    val wb = LocalWorkbenchColors.current
    WorkbenchCard {
        SectionHeaderRow(
            icon = Icons.Filled.Speed,
            title = "$configCode Beklenen Multimetre Adım Voltajları",
            subtitle = "Siyah prob B- (0V) üzerinde sabit tutularak kademeli ölçüm",
            accentColor = wb.successAccent
        )

        Surface(
            color = wb.surfaceElevated,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, wb.hairlineBorder)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Ölçüm Noktası",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1.3f)
                    )
                    Text(
                        text = "Nominal",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(0.7f)
                    )
                    Text(
                        text = "Tam Şarj",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(0.7f)
                    )
                }
                steps.forEachIndexed { idx, step ->
                    HorizontalDivider(color = wb.hairlineBorder)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = step.probeLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1.3f)
                        )
                        Text(
                            text = BatteryPackCalculator.formatVolt(step.expectedNominal),
                            style = MonoMetricMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(0.7f)
                        )
                        Text(
                            text = BatteryPackCalculator.formatVolt(step.expectedFullCharge),
                            style = MonoMetricMedium,
                            color = wb.successAccent,
                            modifier = Modifier.weight(0.7f)
                        )
                    }
                }
            }
        }
    }
}
