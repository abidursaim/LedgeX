package com.example.ui.components

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AppThemeStyle
import com.example.model.EquityChartStyle
import com.example.model.EquityPoint
import com.example.ui.FormatUtils
import com.example.ui.theme.LocalDesignTokens
import com.example.ui.theme.StockFolioThemeTokens
import com.example.ui.theme.tabularMono
import com.example.widget.LedgexWidgetsUpdater
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private const val EQUITY_CHART_PREF_KEY = "equity_chart_style"

private fun downsampleEquityPoints(points: List<EquityPoint>, maxCount: Int): List<EquityPoint> {
  if (points.size <= maxCount || maxCount < 2) return points
  val last = points.lastIndex
  return (0 until maxCount).map { slot ->
    val idx = ((slot.toFloat() / (maxCount - 1)) * last).roundToInt().coerceIn(0, last)
    points[idx]
  }
}

@Composable
fun EquityCurveChart(
  points: List<EquityPoint>,
  currencySymbol: String,
  lineColor: Color,
  baselineColor: Color,
  labelColor: Color,
  modifier: Modifier = Modifier,
  showBaseline: Boolean = true,
) {
  val context = LocalContext.current
  val tokens = LocalDesignTokens.current
  val prefs = remember(context) {
    context.applicationContext.getSharedPreferences("stockfolio_prefs", Context.MODE_PRIVATE)
  }
  var chartStyle by remember {
    mutableStateOf(
      EquityChartStyle.fromRaw(
        prefs.getString(EQUITY_CHART_PREF_KEY, EquityChartStyle.LINE.name)
          ?: EquityChartStyle.LINE.name
      )
    )
  }

  DisposableEffect(prefs) {
    val listener =
      SharedPreferences.OnSharedPreferenceChangeListener { shared, key ->
        if (key == EQUITY_CHART_PREF_KEY) {
          chartStyle =
            EquityChartStyle.fromRaw(
              shared.getString(EQUITY_CHART_PREF_KEY, EquityChartStyle.LINE.name)
                ?: EquityChartStyle.LINE.name
            )
        }
      }
    prefs.registerOnSharedPreferenceChangeListener(listener)
    onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
  }

  if (points.isEmpty()) {
    Box(
      modifier = modifier.fillMaxWidth().height(140.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = "Add a deposit or trade to plot your equity curve",
        style = MaterialTheme.typography.bodySmall,
        color = labelColor.copy(alpha = 0.75f),
      )
    }
    return
  }

  val displayPoints =
    remember(points) {
      if (points.size == 1) {
        val p = points.first()
        listOf(p.copy(equity = 0.0, netDeposits = 0.0, cashBalance = 0.0), p)
      } else {
        points
      }
    }
  val barPoints = remember(displayPoints) { downsampleEquityPoints(displayPoints, maxCount = 12) }
  val activeSeries = if (chartStyle == EquityChartStyle.BAR) barPoints else displayPoints

  var selectedIndex by remember(activeSeries) { mutableIntStateOf(activeSeries.lastIndex) }
  val safeIndex = selectedIndex.coerceIn(0, activeSeries.lastIndex)
  val activePoint = activeSeries.getOrElse(safeIndex) { activeSeries.last() }

  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Equity • ${FormatUtils.formatDate(activePoint.timestampMillis)}",
          style = MaterialTheme.typography.labelSmall,
          color = labelColor.copy(alpha = 0.8f),
        )
        Text(
          text = FormatUtils.formatCurrency(activePoint.equity, currencySymbol),
          style = MaterialTheme.typography.titleMedium.tabularMono(),
          fontWeight = FontWeight.Bold,
          color = labelColor,
        )
      }
      if (showBaseline) {
        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = "Net Deposits",
            style = MaterialTheme.typography.labelSmall,
            color = labelColor.copy(alpha = 0.8f),
          )
          Text(
            text = FormatUtils.formatCurrency(activePoint.netDeposits, currencySymbol),
            style = MaterialTheme.typography.labelLarge.tabularMono(),
            color = baselineColor,
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(8.dp))

    // Color legend + Line/Bar chart mode switcher
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.weight(1f),
      ) {
        ChartColorLegendChip(
          color = lineColor,
          label = "Equity",
          textColor = labelColor,
          isDashed = false,
        )
        if (showBaseline) {
          ChartColorLegendChip(
            color = baselineColor,
            label = "Deposits",
            textColor = labelColor,
            isDashed = chartStyle == EquityChartStyle.LINE,
          )
        }
      }

      val toggleShape = adaptiveShape(materialCorner = 12.dp, fluentCorner = 6.dp)
      Surface(
        color = labelColor.copy(alpha = 0.10f),
        shape = toggleShape,
        border = BorderStroke(1.dp, labelColor.copy(alpha = 0.16f)),
      ) {
        Row(
          modifier = Modifier.padding(2.dp),
          horizontalArrangement = Arrangement.spacedBy(2.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          EquityChartStyle.entries.forEach { mode ->
            val selected = chartStyle == mode
            val itemShape = adaptiveShape(materialCorner = 10.dp, fluentCorner = 4.dp)
            Surface(
              color = if (selected) lineColor.copy(alpha = 0.24f) else Color.Transparent,
              shape = itemShape,
              border =
                if (selected) BorderStroke(1.dp, lineColor.copy(alpha = 0.65f)) else null,
              modifier =
                Modifier.heightIn(min = 32.dp)
                  .clip(itemShape)
                  .adaptiveClickable {
                    chartStyle = mode
                    prefs.edit().putString(EQUITY_CHART_PREF_KEY, mode.name).commit()
                    runCatching {
                      LedgexWidgetsUpdater.refreshAllWidgets(context, notifyListData = false)
                    }
                  }
                  .testTag("equity_chart_mode_${mode.name.lowercase()}"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector =
                    if (mode == EquityChartStyle.LINE) Icons.AutoMirrored.Rounded.ShowChart
                    else Icons.Rounded.BarChart,
                  contentDescription = "${mode.label} chart",
                  tint = if (selected) labelColor else labelColor.copy(alpha = 0.68f),
                  modifier = Modifier.size(14.dp),
                )
                Text(
                  text = mode.label,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  color = if (selected) labelColor else labelColor.copy(alpha = 0.72f),
                  maxLines = 1,
                )
              }
            }
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(8.dp))

    Canvas(
      modifier =
        Modifier.fillMaxWidth()
          .height(132.dp)
          .pointerInput(activeSeries) {
            detectTapGestures { offset ->
              val idx =
                ((offset.x / size.width.coerceAtLeast(1)) * (activeSeries.size - 1))
                  .roundToInt()
                  .coerceIn(0, activeSeries.lastIndex)
              selectedIndex = idx
            }
          }
          .pointerInput(activeSeries) {
            detectDragGestures { change, _ ->
              change.consume()
              val idx =
                ((change.position.x / size.width.coerceAtLeast(1)) * (activeSeries.size - 1))
                  .roundToInt()
                  .coerceIn(0, activeSeries.lastIndex)
              selectedIndex = idx
            }
          }
    ) {
      if (chartStyle == EquityChartStyle.BAR) {
        val values =
          if (showBaseline) {
            barPoints.flatMap { listOf(it.equity, it.netDeposits) }
          } else {
            barPoints.map { it.equity }
          }
        val minVal = min(0.0, values.minOrNull() ?: 0.0)
        val maxVal = max(0.0, values.maxOrNull() ?: 1.0)
        val range = (maxVal - minVal).takeIf { it > 0.001 } ?: 1.0
        val padV = 10.dp.toPx()
        val usableHeight = (size.height - padV * 2).coerceAtLeast(1f)

        fun yFor(value: Double): Float {
          val norm = ((value - minVal) / range).toFloat().coerceIn(0f, 1f)
          return size.height - padV - (norm * usableHeight)
        }

        // Faint horizontal guide lines
        listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
          val gy = padV + usableHeight * frac
          drawLine(
            color = labelColor.copy(alpha = 0.12f),
            start = Offset(0f, gy),
            end = Offset(size.width, gy),
            strokeWidth = 1.dp.toPx(),
          )
        }

        val zeroY = yFor(0.0)
        drawLine(
          color = labelColor.copy(alpha = 0.25f),
          start = Offset(0f, zeroY),
          end = Offset(size.width, zeroY),
          strokeWidth = 1.2.dp.toPx(),
        )

        val count = barPoints.size.coerceAtLeast(1)
        val groupWidth = size.width / count.toFloat()
        val cornerPx =
          when (tokens.style) {
            AppThemeStyle.KOMI -> 1.dp.toPx()
            AppThemeStyle.FLUENT -> 3.dp.toPx()
            AppThemeStyle.MATERIAL -> 5.dp.toPx()
          }

        barPoints.forEachIndexed { idx, pt ->
          val isSelected = idx == safeIndex
          val groupLeft = idx * groupWidth
          if (isSelected) {
            drawRoundRect(
              color = labelColor.copy(alpha = 0.10f),
              topLeft = Offset(groupLeft + 1.dp.toPx(), 0f),
              size = Size((groupWidth - 2.dp.toPx()).coerceAtLeast(2f), size.height),
              cornerRadius = CornerRadius(cornerPx, cornerPx),
            )
          }

          val alpha = if (isSelected) 1f else 0.74f
          val innerWidth = (groupWidth * 0.74f).coerceAtLeast(4f)
          val innerLeft = groupLeft + (groupWidth - innerWidth) / 2f

          if (showBaseline) {
            val gap = (innerWidth * 0.12f).coerceIn(2f, 5.dp.toPx())
            val singleBarW = ((innerWidth - gap) / 2f).coerceAtLeast(2f)
            val eqTop = yFor(pt.equity)
            val depTop = yFor(pt.netDeposits)

            val eqY = min(eqTop, zeroY)
            val eqH = kotlin.math.abs(zeroY - eqTop).coerceAtLeast(2.dp.toPx())
            drawRoundRect(
              color = lineColor.copy(alpha = alpha),
              topLeft = Offset(innerLeft, eqY),
              size = Size(singleBarW, eqH),
              cornerRadius = CornerRadius(cornerPx, cornerPx),
            )

            val depY = min(depTop, zeroY)
            val depH = kotlin.math.abs(zeroY - depTop).coerceAtLeast(2.dp.toPx())
            drawRoundRect(
              color = baselineColor.copy(alpha = alpha),
              topLeft = Offset(innerLeft + singleBarW + gap, depY),
              size = Size(singleBarW, depH),
              cornerRadius = CornerRadius(cornerPx, cornerPx),
            )
          } else {
            val eqTop = yFor(pt.equity)
            val eqY = min(eqTop, zeroY)
            val eqH = kotlin.math.abs(zeroY - eqTop).coerceAtLeast(2.dp.toPx())
            drawRoundRect(
              color = lineColor.copy(alpha = alpha),
              topLeft = Offset(innerLeft, eqY),
              size = Size(innerWidth, eqH),
              cornerRadius = CornerRadius(cornerPx, cornerPx),
            )
          }
        }
      } else {
        val values =
          if (showBaseline) {
            displayPoints.flatMap { listOf(it.equity, it.netDeposits) }
          } else {
            displayPoints.map { it.equity }
          }
        val minVal = (values.minOrNull() ?: 0.0)
        val maxVal = (values.maxOrNull() ?: 1.0)
        val range = (maxVal - minVal).takeIf { it > 0.001 } ?: 1.0
        val padV = 12.dp.toPx()
        val usableHeight = (size.height - padV * 2).coerceAtLeast(1f)
        val stepX =
          if (displayPoints.size > 1) size.width / (displayPoints.size - 1).toFloat() else size.width

        fun yFor(value: Double): Float {
          val norm = ((value - minVal) / range).toFloat().coerceIn(0f, 1f)
          return size.height - padV - (norm * usableHeight)
        }

        if (showBaseline) {
          val basePath = Path()
          displayPoints.forEachIndexed { idx, pt ->
            val x = idx * stepX
            val y = yFor(pt.netDeposits)
            if (idx == 0) basePath.moveTo(x, y) else basePath.lineTo(x, y)
          }
          drawPath(
            path = basePath,
            color = baselineColor.copy(alpha = 0.78f),
            style =
              Stroke(
                width = 2.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)),
              ),
          )
        }

        val linePath = Path()
        val fillPath = Path()
        displayPoints.forEachIndexed { idx, pt ->
          val x = idx * stepX
          val y = yFor(pt.equity)
          if (idx == 0) {
            linePath.moveTo(x, y)
            fillPath.moveTo(x, size.height)
            fillPath.lineTo(x, y)
          } else {
            val prevX = (idx - 1) * stepX
            val prevY = yFor(displayPoints[idx - 1].equity)
            val midX = (prevX + x) / 2f
            linePath.cubicTo(midX, prevY, midX, y, x, y)
            fillPath.cubicTo(midX, prevY, midX, y, x, y)
          }
          if (idx == displayPoints.lastIndex) {
            fillPath.lineTo(x, size.height)
            fillPath.close()
          }
        }

        drawPath(
          path = fillPath,
          brush =
            Brush.verticalGradient(
              colors = listOf(lineColor.copy(alpha = 0.34f), lineColor.copy(alpha = 0.0f))
            ),
        )

        drawPath(
          path = linePath,
          color = lineColor,
          style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )

        val activeX = safeIndex * stepX
        val activeY = yFor(activePoint.equity)
        drawLine(
          color = labelColor.copy(alpha = 0.28f),
          start = Offset(activeX, 0f),
          end = Offset(activeX, size.height),
          strokeWidth = 1.5.dp.toPx(),
        )
        drawCircle(
          color = lineColor.copy(alpha = 0.25f),
          radius = 10.dp.toPx(),
          center = Offset(activeX, activeY),
        )
        drawCircle(
          color = lineColor,
          radius = 5.dp.toPx(),
          center = Offset(activeX, activeY),
        )
      }
    }
  }
}

@Composable
private fun ChartColorLegendChip(
  color: Color,
  label: String,
  textColor: Color,
  isDashed: Boolean,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    if (isDashed) {
      Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        Box(modifier = Modifier.width(5.dp).height(3.dp).clip(RoundedCornerShape(1.dp)).background(color))
        Box(modifier = Modifier.width(5.dp).height(3.dp).clip(RoundedCornerShape(1.dp)).background(color))
      }
    } else {
      Box(
        modifier =
          Modifier.size(9.dp)
            .clip(RoundedCornerShape(2.5.dp))
            .background(color)
      )
    }
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = textColor.copy(alpha = 0.85f),
      fontWeight = FontWeight.Medium,
      maxLines = 1,
    )
  }
}

data class DonutSlice(
  val label: String,
  val value: Double,
  val percentage: Float,
  val subtitle: String = "",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AllocationDonutChart(
  slices: List<DonutSlice>,
  centerTitle: String,
  centerValue: String,
  currencySymbol: String,
  modifier: Modifier = Modifier,
) {
  val palette = StockFolioThemeTokens.financial.chartPalette

  if (slices.isEmpty() || slices.sumOf { it.value } <= 0.0) {
    Box(
      modifier = modifier.fillMaxWidth().height(160.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = "No active allocation data yet",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    return
  }

  val total = slices.sumOf { it.value }.coerceAtLeast(0.0001)

  Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
    Box(
      modifier = Modifier.size(196.dp),
      contentAlignment = Alignment.Center,
    ) {
      val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
      Canvas(modifier = Modifier.size(196.dp).padding(12.dp)) {
        val strokeWidth = 24.dp.toPx()
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

        drawArc(
          color = trackColor,
          startAngle = 0f,
          sweepAngle = 360f,
          useCenter = false,
          topLeft = topLeft,
          size = arcSize,
          style = Stroke(width = strokeWidth),
        )

        var startAngle = -90f
        val gap = if (slices.size > 1) 3f else 0f
        slices.forEachIndexed { idx, slice ->
          val sweep = ((slice.value / total) * 360.0).toFloat()
          if (sweep > 0.5f) {
            drawArc(
              color = palette[idx % palette.size],
              startAngle = startAngle,
              sweepAngle = (sweep - gap).coerceAtLeast(1f),
              useCenter = false,
              topLeft = topLeft,
              size = arcSize,
              style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
            )
            startAngle += sweep
          }
        }
      }

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(horizontal = 30.dp),
      ) {
        Text(
          text = centerTitle,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = centerValue,
          style = MaterialTheme.typography.titleMedium.tabularMono(),
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    Spacer(modifier = Modifier.height(16.dp))

    FlowRow(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      slices.forEachIndexed { idx, slice ->
        val color = palette[idx % palette.size]
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          shape = adaptiveShape(14.dp, fluentCorner = 6.dp),
          border = adaptiveContainerBorder(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
            Text(
              text = slice.label,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text =
                "${FormatUtils.formatPercent(slice.percentage.toDouble(), showSign = false)} • ${
                  FormatUtils.formatCompactCurrency(slice.value, currencySymbol)
                }",
              style = MaterialTheme.typography.labelSmall.tabularMono(),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@Composable
fun CashVsInvestedBar(
  cashBalance: Double,
  investedValue: Double,
  currencySymbol: String,
  modifier: Modifier = Modifier,
) {
  val safeCash = cashBalance.coerceAtLeast(0.0)
  val safeInv = investedValue.coerceAtLeast(0.0)
  val total = (safeCash + safeInv)
  val cashRatio = if (total > 0.0) (safeCash / total).toFloat() else 0.5f
  val invRatio = if (total > 0.0) (safeInv / total).toFloat() else 0.5f

  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = "Invested ${FormatUtils.formatPercent(invRatio * 100.0, showSign = false)}",
        style = MaterialTheme.typography.labelMedium.tabularMono(),
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
      )
      Text(
        text = "Cash ${FormatUtils.formatPercent(cashRatio * 100.0, showSign = false)}",
        style = MaterialTheme.typography.labelMedium.tabularMono(),
        color = MaterialTheme.colorScheme.secondary,
        fontWeight = FontWeight.SemiBold,
      )
    }

    Spacer(modifier = Modifier.height(8.dp))

    Row(
      modifier =
        Modifier.fillMaxWidth()
          .height(14.dp)
          .clip(RoundedCornerShape(100.dp))
          .background(MaterialTheme.colorScheme.surfaceContainerHighest),
      horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      if (invRatio > 0.01f) {
        Box(
          modifier =
            Modifier.weight(invRatio)
              .height(14.dp)
              .background(MaterialTheme.colorScheme.primary)
        )
      }
      if (cashRatio > 0.01f) {
        Box(
          modifier =
            Modifier.weight(cashRatio)
              .height(14.dp)
              .background(MaterialTheme.colorScheme.secondary)
        )
      }
    }

    Spacer(modifier = Modifier.height(6.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = FormatUtils.formatCurrency(safeInv, currencySymbol),
        style = MaterialTheme.typography.bodySmall.tabularMono(),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = FormatUtils.formatCurrency(safeCash, currencySymbol),
        style = MaterialTheme.typography.bodySmall.tabularMono(),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
