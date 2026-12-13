package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.PackFace
import com.example.domain.PackTopology
import com.example.domain.TerminalPolarity
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalWorkbenchColors
import kotlin.math.min

@Composable
fun NickelStripFaceCanvas(
    topology: PackTopology,
    face: PackFace,
    highlightedPadLabel: String? = null,
    modifier: Modifier = Modifier
) {
    val wb = LocalWorkbenchColors.current
    val surfaceBg = wb.surfaceElevated
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val textMeasurer = rememberTextMeasurer()

    val canvasHeight = when (topology.parallelCount) {
        1 -> 170.dp
        2 -> 215.dp
        3 -> 265.dp
        else -> 315.dp
    }

    val strips = if (face == PackFace.TOP) topology.topStrips else topology.bottomStrips
    val taps = if (face == PackFace.TOP) topology.topTaps else topology.bottomTaps

    val accessibilityText = "${topology.seriesCount}S${topology.parallelCount}P ${face.titleTr} nikel şerit çizimi"

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(canvasHeight)
            .background(surfaceBg, MaterialTheme.shapes.medium)
            .border(1.dp, wb.hairlineBorder, MaterialTheme.shapes.medium)
            .semantics { contentDescription = accessibilityText }
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawBlueprintGrid(wb.blueprintGrid)

            val cols = topology.seriesCount
            val rows = topology.parallelCount

            val topMargin = 34.dp.toPx()
            val bottomMargin = 34.dp.toPx()
            val sideMargin = 28.dp.toPx()

            val usableW = (size.width - sideMargin * 2f).coerceAtLeast(100f)
            val usableH = (size.height - topMargin - bottomMargin).coerceAtLeast(80f)

            val cellSpacingX = usableW / cols.toFloat()
            val cellSpacingY = usableH / rows.toFloat()
            val radius = (min(cellSpacingX, cellSpacingY) * 0.36f).coerceIn(16.dp.toPx(), 28.dp.toPx())

            fun cellCenter(col: Int, row: Int): Offset {
                val cx = sideMargin + cellSpacingX * (col + 0.5f)
                val cy = topMargin + cellSpacingY * (row + 0.5f)
                return Offset(cx, cy)
            }

            // Column headers: P1, P2, ...
            for (c in 0 until cols) {
                val topPol = topology.cells.first { it.seriesIndex == c }.let {
                    if (face == PackFace.TOP) it.topPolarity else it.bottomPolarity
                }
                val headerText = "P${c + 1} (${topPol.symbol})"
                val style = TextStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = if (topPol == TerminalPolarity.POSITIVE) wb.positiveAccent else onSurfaceVariant
                )
                val measured = textMeasurer.measure(headerText, style)
                val cx = sideMargin + cellSpacingX * (c + 0.5f)
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(cx - measured.size.width / 2f, 8.dp.toPx())
                )
            }

            // 1. Draw 18650 cylindrical cells (top or bottom cap view)
            topology.cells.forEach { cell ->
                val center = cellCenter(cell.seriesIndex, cell.parallelIndex)
                val pol = if (face == PackFace.TOP) cell.topPolarity else cell.bottomPolarity

                // Outer shrink wrap ring
                drawCircle(
                    color = wb.cellBody,
                    radius = radius,
                    center = center
                )
                // Inner metal can / insulator ring
                if (pol == TerminalPolarity.POSITIVE) {
                    // Insulator ring (barley/fish paper representation)
                    drawCircle(
                        color = Color(0xFFDCFCE7),
                        radius = radius * 0.78f,
                        center = center
                    )
                    // Positive raised button cap
                    drawCircle(
                        color = wb.positiveAccent.copy(alpha = 0.18f),
                        radius = radius * 0.52f,
                        center = center
                    )
                    drawCircle(
                        color = wb.positiveAccent,
                        radius = radius * 0.52f,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )
                } else {
                    // Flat negative steel can bottom
                    drawCircle(
                        color = wb.negativeAccent.copy(alpha = 0.85f),
                        radius = radius * 0.80f,
                        center = center
                    )
                    drawCircle(
                        color = onSurfaceVariant.copy(alpha = 0.5f),
                        radius = radius * 0.80f,
                        center = center,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }
            }

            // 2. Draw Pure Nickel Strips overlaid on top of terminals
            strips.forEach { strip ->
                val startCenter = cellCenter(strip.fromSeriesCol, strip.parallelRows.first)
                val endCenter = cellCenter(strip.toSeriesCol, strip.parallelRows.last)
                val stripHalfW = radius * 0.44f
                val left = startCenter.x - stripHalfW
                val right = endCenter.x + stripHalfW
                val top = startCenter.y - stripHalfW
                val bottom = endCenter.y + stripHalfW

                drawRoundRect(
                    color = wb.nickelStripFill.copy(alpha = 0.86f),
                    topLeft = Offset(left, top),
                    size = Size(right - left, bottom - top),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
                drawRoundRect(
                    color = if (strip.isSeriesBridge) primaryColor else wb.nickelStripBorder,
                    topLeft = Offset(left, top),
                    size = Size(right - left, bottom - top),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                    style = Stroke(width = if (strip.isSeriesBridge) 2.dp.toPx() else 1.4.dp.toPx())
                )

                // Draw 4-dot spot welds & polarity symbols on each covered cell
                for (c in strip.fromSeriesCol..strip.toSeriesCol) {
                    for (r in strip.parallelRows) {
                        val center = cellCenter(c, r)
                        val dotOffset = radius * 0.22f
                        val dotRadius = 2.1.dp.toPx()
                        listOf(
                            Offset(-dotOffset, -dotOffset),
                            Offset(dotOffset, -dotOffset),
                            Offset(-dotOffset, dotOffset),
                            Offset(dotOffset, dotOffset)
                        ).forEach { delta ->
                            drawCircle(
                                color = wb.spotWeldDot,
                                radius = dotRadius,
                                center = center + delta
                            )
                        }
                    }
                }
            }

            // 3. Polarity symbols cleanly centered over each cell
            topology.cells.forEach { cell ->
                val center = cellCenter(cell.seriesIndex, cell.parallelIndex)
                val pol = if (face == PackFace.TOP) cell.topPolarity else cell.bottomPolarity
                val symStyle = TextStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = if (pol == TerminalPolarity.POSITIVE) wb.positiveAccent else Color(0xFF0F172A)
                )
                val measured = textMeasurer.measure(pol.symbol, symStyle)
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(
                        center.x - measured.size.width / 2f,
                        center.y - measured.size.height / 2f
                    )
                )
            }

            // 4. Draw BMS / Output Tap Callout Flags (B-, B1/BM, B2, B3, B+)
            taps.forEach { tap ->
                val isHighlighted = highlightedPadLabel != null &&
                    (highlightedPadLabel.startsWith(tap.label) || tap.label.startsWith(highlightedPadLabel.substringBefore(" ")))

                val anchorColX = if (!tap.isMainOutput && tap.seriesCol + 1 < cols) {
                    // Midpoint between bridged columns
                    (cellCenter(tap.seriesCol, tap.parallelRow).x + cellCenter(tap.seriesCol + 1, tap.parallelRow).x) / 2f
                } else {
                    cellCenter(tap.seriesCol, tap.parallelRow).x
                }
                val anchorY = cellCenter(tap.seriesCol, tap.parallelRow).y
                val isBottomRow = tap.parallelRow == rows - 1 && (face == PackFace.BOTTOM || rows > 1 && tap.label == "B-")
                val badgeY = if (face == PackFace.BOTTOM || isBottomRow) {
                    size.height - 24.dp.toPx()
                } else {
                    size.height - 24.dp.toPx()
                }

                val tapColor = Color(tap.wireColorHex)
                val labelText = "${tap.label} ${tap.voltageText}"
                val pillStyle = TextStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = if (tap.label == "B1/BM") Color(0xFF111827) else Color.White
                )
                val measured = textMeasurer.measure(labelText, pillStyle)
                val padH = 7.dp.toPx()
                val padV = 3.dp.toPx()
                val pillW = measured.size.width + padH * 2f
                val pillH = measured.size.height + padV * 2f

                // For 1S2P+ diagonal visual clarity: place B+ near top-left and B- near bottom-right
                val (pillX, finalPillY, lineStart) = if (cols == 1 && rows > 1) {
                    if (face == PackFace.TOP) {
                        val x = (anchorColX - radius - pillW - 10.dp.toPx()).coerceAtLeast(8.dp.toPx())
                        val y = (anchorY - pillH / 2f).coerceAtLeast(28.dp.toPx())
                        Triple(x, y, Offset(anchorColX - radius * 0.44f, anchorY))
                    } else {
                        val x = (anchorColX + radius + 10.dp.toPx()).coerceAtMost(size.width - pillW - 8.dp.toPx())
                        val y = (anchorY - pillH / 2f).coerceAtMost(size.height - pillH - 8.dp.toPx())
                        Triple(x, y, Offset(anchorColX + radius * 0.44f, anchorY))
                    }
                } else {
                    val x = (anchorColX - pillW / 2f).coerceIn(6.dp.toPx(), size.width - pillW - 6.dp.toPx())
                    Triple(x, badgeY, Offset(anchorColX, anchorY + radius * 0.44f))
                }

                val lineEnd = if (cols == 1 && rows > 1) {
                    if (face == PackFace.TOP) Offset(pillX + pillW, finalPillY + pillH / 2f)
                    else Offset(pillX, finalPillY + pillH / 2f)
                } else {
                    Offset(pillX + pillW / 2f, finalPillY)
                }

                // Orthogonal lead wire line
                drawLine(
                    color = tapColor,
                    start = lineStart,
                    end = Offset(lineStart.x, lineEnd.y),
                    strokeWidth = if (isHighlighted) 3.5.dp.toPx() else 2.dp.toPx()
                )
                drawLine(
                    color = tapColor,
                    start = Offset(lineStart.x, lineEnd.y),
                    end = lineEnd,
                    strokeWidth = if (isHighlighted) 3.5.dp.toPx() else 2.dp.toPx()
                )

                // Terminal pill badge
                drawRoundRect(
                    color = tapColor,
                    topLeft = Offset(pillX, finalPillY),
                    size = Size(pillW, pillH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
                if (isHighlighted) {
                    drawRoundRect(
                        color = onSurface,
                        topLeft = Offset(pillX - 2.dp.toPx(), finalPillY - 2.dp.toPx()),
                        size = Size(pillW + 4.dp.toPx(), pillH + 4.dp.toPx()),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(pillX + padH, finalPillY + padV)
                )
            }
        }
    }
}

private fun DrawScope.drawBlueprintGrid(gridColor: Color) {
    val step = 18.dp.toPx()
    var x = step
    while (x < size.width) {
        drawLine(
            color = gridColor.copy(alpha = 0.55f),
            start = Offset(x, 0f),
            end = Offset(x, size.height),
            strokeWidth = 0.75.dp.toPx()
        )
        x += step
    }
    var y = step
    while (y < size.height) {
        drawLine(
            color = gridColor.copy(alpha = 0.55f),
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 0.75.dp.toPx()
        )
        y += step
    }
}
