package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.NanoBananaLayoutMode
import com.example.domain.NanoBananaPromptGenerator
import com.example.ui.BatteryArchitectUiState
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.WorkbenchCard
import com.example.ui.theme.LocalWorkbenchColors
import com.example.ui.theme.MonoCodeBlock

@Composable
fun PromptGeneratorTabScreen(
    uiState: BatteryArchitectUiState,
    onLayoutModeSelected: (NanoBananaLayoutMode) -> Unit,
    onCopyPrompt: (label: String, promptText: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val calc = uiState.calculation
    val bundle = uiState.promptBundle
    val supportsExtended = NanoBananaPromptGenerator.supportsExtendedLayouts(calc)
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
            // 1. Prompt Architecture Summary & Layout Controls
            item(key = "prompt_overview_card") {
                WorkbenchCard {
                    SectionHeaderRow(
                        icon = Icons.Filled.Architecture,
                        title = "Nano Banana 3 Teknik Diyagram İstemi",
                        subtitle = "${calc.configCode} için çevrimdışı, kopyalamaya hazır CAD istemi",
                        trailing = {
                            StatusPillBadge(
                                text = bundle.aspectRatioLabel,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.testTag("prompt_aspect_badge")
                            )
                        }
                    )

                    Text(
                        text = bundle.layoutSummaryTr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPillBadge(
                            text = "Flat 2D CAD",
                            containerColor = wb.surfaceElevated,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                        StatusPillBadge(
                            text = "90° Ortogonal",
                            containerColor = wb.surfaceElevated,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                        StatusPillBadge(
                            text = "'Türkçe' Etiket",
                            containerColor = wb.surfaceElevated,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (supportsExtended) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AspectRatio,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${calc.configCode} Düzen Seçeneği (Geniş / Bölünmüş)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                NanoBananaLayoutMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = uiState.config.promptLayoutMode == mode,
                                        onClick = { onLayoutModeSelected(mode) },
                                        label = {
                                            Text(
                                                text = mode.labelTr,
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("layout_mode_${mode.id}")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Primary Prompt Preview & Copy Card
            item(key = "primary_prompt_card") {
                PromptCodeCard(
                    title = bundle.primaryTitleTr,
                    promptText = bundle.primaryPrompt,
                    copyButtonTag = "copy_primary_prompt_button",
                    onCopy = { onCopyPrompt(bundle.primaryTitleTr, bundle.primaryPrompt) }
                )
            }

            // 3. Secondary Prompt Card (only in 4S2P+ Split A/B mode)
            if (bundle.secondaryTitleTr != null && bundle.secondaryPrompt != null) {
                item(key = "secondary_prompt_card") {
                    PromptCodeCard(
                        title = bundle.secondaryTitleTr,
                        promptText = bundle.secondaryPrompt,
                        copyButtonTag = "copy_secondary_prompt_button",
                        onCopy = { onCopyPrompt(bundle.secondaryTitleTr, bundle.secondaryPrompt) }
                    )
                }
            }

            item(key = "prompt_bottom_spacer") {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun PromptCodeCard(
    title: String,
    promptText: String,
    copyButtonTag: String,
    onCopy: () -> Unit
) {
    val wb = LocalWorkbenchColors.current

    WorkbenchCard {
        SectionHeaderRow(
            icon = Icons.Filled.Description,
            title = title,
            subtitle = "İngilizce CAD direktifleri + tek tırnaklı Türkçe etiketler",
            accentColor = MaterialTheme.colorScheme.primary
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = wb.surfaceElevated,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, wb.hairlineBorder)
        ) {
            SelectionContainer {
                Text(
                    text = promptText,
                    style = MonoCodeBlock,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        Button(
            onClick = onCopy,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag(copyButtonTag),
            shape = MaterialTheme.shapes.medium
        ) {
            Icon(
                imageVector = Icons.Filled.ContentCopy,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.action_copy),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}
