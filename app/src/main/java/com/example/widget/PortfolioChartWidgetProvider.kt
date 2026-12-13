package com.example.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.widget.RemoteViews
import com.example.R
import com.example.model.AppThemeStyle
import com.example.model.EquityChartStyle
import com.example.model.EquityPoint
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class PortfolioChartWidgetProvider : BaseLedgexWidgetProvider() {
  override val layoutResId: Int = R.layout.widget_portfolio_chart
  override val destinationRoute: String = "overview"

  override fun bindMaskedState(
    context: Context,
    views: RemoteViews,
    appWidgetId: Int,
    globalLocked: Boolean,
  ) {
    val textPrimary = WidgetThemeHelper.resolveTextPrimaryColor(context)
    val textSecondary = WidgetThemeHelper.resolveTextSecondaryColor(context)
    val pillRes = WidgetThemeHelper.resolvePillDrawableRes(context)

    views.setTextViewText(R.id.widget_primary_value, WidgetPrivacyPolicy.MASKED_VALUE)
    views.setTextColor(R.id.widget_primary_value, textPrimary)
    views.setTextViewText(
      R.id.widget_subtitle,
      if (globalLocked) "Global privacy active" else "Tap eye to view graph",
    )
    views.setTextColor(R.id.widget_subtitle, textSecondary)
    views.setTextViewText(R.id.widget_chart_badge, if (globalLocked) "LOCKED" else "MASKED")
    views.setTextColor(R.id.widget_chart_badge, textSecondary)
    views.setInt(R.id.widget_chart_badge, "setBackgroundResource", pillRes)

    val maskedBitmap = renderMaskedPlaceholderBitmap(textSecondary)
    views.setImageViewBitmap(R.id.widget_chart_image, maskedBitmap)
  }

  override fun bindRevealedState(
    context: Context,
    views: RemoteViews,
    appWidgetId: Int,
    snapshot: WidgetSnapshot,
  ) {
    val analytics = snapshot.analytics
    val sym = snapshot.currencySymbol
    val textPrimary = WidgetThemeHelper.resolveTextPrimaryColor(context)
    val textSecondary = WidgetThemeHelper.resolveTextSecondaryColor(context)
    val gainColor = WidgetThemeHelper.resolveGainColor(context)
    val lossColor = WidgetThemeHelper.resolveLossColor(context)
    val baselineColor = WidgetThemeHelper.resolveBaselineColor(context)
    val pillRes = WidgetThemeHelper.resolvePillDrawableRes(context)
    val themeStyle = WidgetThemeHelper.resolveThemeStyle(context)

    val prefs =
      context.applicationContext.getSharedPreferences("stockfolio_prefs", Context.MODE_PRIVATE)
    val chartStyle =
      EquityChartStyle.fromRaw(
        prefs.getString("equity_chart_style", EquityChartStyle.LINE.name)
          ?: EquityChartStyle.LINE.name
      )

    val netPnL = analytics.totalNetPnL
    val returnPct = analytics.netReturnPct
    val isPositive = netPnL >= 0.0
    val lineColor = if (isPositive) gainColor else lossColor

    views.setTextViewText(
      R.id.widget_primary_value,
      WidgetDataProvider.formatMoney(analytics.totalEquity, sym),
    )
    views.setTextColor(R.id.widget_primary_value, textPrimary)

    views.setInt(R.id.widget_chart_badge, "setBackgroundResource", pillRes)
    if (analytics.equityCurve.isEmpty()) {
      views.setTextViewText(R.id.widget_subtitle, "Add deposit or trade for graph")
      views.setTextColor(R.id.widget_subtitle, textSecondary)
      views.setTextViewText(R.id.widget_chart_badge, "EMPTY")
      views.setTextColor(R.id.widget_chart_badge, textSecondary)
    } else {
      val cachedTag = if (snapshot.isOfflineOrUnpriced) " • cached" else ""
      views.setTextViewText(
        R.id.widget_subtitle,
        "P/L ${WidgetDataProvider.formatSignedMoney(netPnL, sym)}$cachedTag",
      )
      views.setTextColor(R.id.widget_subtitle, lineColor)
      views.setTextViewText(R.id.widget_chart_badge, WidgetDataProvider.formatSignedPct(returnPct))
      views.setTextColor(R.id.widget_chart_badge, lineColor)
    }

    val chartBitmap =
      renderEquityChartBitmap(
        points = analytics.equityCurve,
        lineColor = lineColor,
        baselineColor = baselineColor,
        guideColor = textSecondary,
        legendTextColor = textPrimary,
        chartStyle = chartStyle,
        themeStyle = themeStyle,
      )
    views.setImageViewBitmap(R.id.widget_chart_image, chartBitmap)
  }

  companion object {
    private const val BITMAP_WIDTH = 480
    private const val BITMAP_HEIGHT = 160

    fun renderMaskedPlaceholderBitmap(mutedColor: Int): Bitmap {
      val bitmap = Bitmap.createBitmap(BITMAP_WIDTH, BITMAP_HEIGHT, Bitmap.Config.ARGB_8888)
      val canvas = Canvas(bitmap)
      val y = BITMAP_HEIGHT * 0.55f

      val dashPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = mutedColor
          alpha = 70
          style = Paint.Style.STROKE
          strokeWidth = 3f
          strokeCap = Paint.Cap.ROUND
          pathEffect = DashPathEffect(floatArrayOf(12f, 10f), 0f)
        }
      canvas.drawLine(14f, y, BITMAP_WIDTH - 14f, y, dashPaint)

      val dotPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = mutedColor
          alpha = 110
          style = Paint.Style.FILL
        }
      val midX = BITMAP_WIDTH / 2f
      canvas.drawCircle(midX - 18f, y, 4.5f, dotPaint)
      canvas.drawCircle(midX, y, 4.5f, dotPaint)
      canvas.drawCircle(midX + 18f, y, 4.5f, dotPaint)
      return bitmap
    }

    private fun downsample(points: List<EquityPoint>, maxCount: Int): List<EquityPoint> {
      if (points.size <= maxCount || maxCount < 2) return points
      val last = points.lastIndex
      return (0 until maxCount).map { slot ->
        val idx = ((slot.toFloat() / (maxCount - 1)) * last).roundToInt().coerceIn(0, last)
        points[idx]
      }
    }

    fun renderEquityChartBitmap(
      points: List<EquityPoint>,
      lineColor: Int,
      baselineColor: Int,
      guideColor: Int,
      legendTextColor: Int = guideColor,
      chartStyle: EquityChartStyle = EquityChartStyle.LINE,
      themeStyle: AppThemeStyle = AppThemeStyle.MATERIAL,
    ): Bitmap {
      val bitmap = Bitmap.createBitmap(BITMAP_WIDTH, BITMAP_HEIGHT, Bitmap.Config.ARGB_8888)
      val canvas = Canvas(bitmap)
      val width = BITMAP_WIDTH.toFloat()
      val height = BITMAP_HEIGHT.toFloat()

      if (points.isEmpty()) {
        val emptyPaint =
          Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = guideColor
            alpha = 80
            style = Paint.Style.STROKE
            strokeWidth = 3f
            strokeCap = Paint.Cap.ROUND
            pathEffect = DashPathEffect(floatArrayOf(10f, 10f), 0f)
          }
        canvas.drawLine(12f, height * 0.6f, width - 12f, height * 0.6f, emptyPaint)
        return bitmap
      }

      // Draw compact color legend strip at top of chart canvas
      val swatchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
      val legendPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = legendTextColor
          alpha = 215
          textSize = 19f
          isFakeBoldText = true
        }
      val legendTop = 4f
      val swatchSize = 12f
      swatchPaint.color = lineColor
      canvas.drawRoundRect(
        RectF(8f, legendTop + 3f, 8f + swatchSize, legendTop + 3f + swatchSize),
        3f,
        3f,
        swatchPaint,
      )
      canvas.drawText("Equity", 26f, legendTop + 16f, legendPaint)

      val equityLabelWidth = legendPaint.measureText("Equity")
      val depStartX = 26f + equityLabelWidth + 18f
      swatchPaint.color = baselineColor
      canvas.drawRoundRect(
        RectF(depStartX, legendTop + 3f, depStartX + swatchSize, legendTop + 3f + swatchSize),
        3f,
        3f,
        swatchPaint,
      )
      canvas.drawText("Deposits", depStartX + 18f, legendTop + 16f, legendPaint)

      val displayPoints =
        if (points.size == 1) {
          val p = points.first()
          listOf(p.copy(equity = 0.0, netDeposits = 0.0, cashBalance = 0.0), p)
        } else {
          points
        }

      val padH = 10f
      val topOffset = 28f
      val bottomPad = 10f
      val usableW = (width - padH * 2f).coerceAtLeast(1f)
      val usableH = (height - topOffset - bottomPad).coerceAtLeast(1f)

      val guidePaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = guideColor
          alpha = 28
          style = Paint.Style.STROKE
          strokeWidth = 1.5f
        }
      canvas.drawLine(padH, topOffset + usableH * 0.30f, width - padH, topOffset + usableH * 0.30f, guidePaint)
      canvas.drawLine(padH, topOffset + usableH * 0.70f, width - padH, topOffset + usableH * 0.70f, guidePaint)

      if (chartStyle == EquityChartStyle.BAR) {
        val barPoints = downsample(displayPoints, maxCount = 10)
        val allValues = barPoints.flatMap { listOf(it.equity, it.netDeposits) }
        val minVal = min(0.0, allValues.minOrNull() ?: 0.0)
        val maxVal = max(0.0, allValues.maxOrNull() ?: 1.0)
        val range = (maxVal - minVal).takeIf { it > 0.001 } ?: 1.0

        fun yFor(value: Double): Float {
          val norm = ((value - minVal) / range).toFloat().coerceIn(0f, 1f)
          return height - bottomPad - (norm * usableH)
        }

        val zeroY = yFor(0.0)
        val axisPaint =
          Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = guideColor
            alpha = 90
            style = Paint.Style.STROKE
            strokeWidth = 2f
          }
        canvas.drawLine(padH, zeroY, width - padH, zeroY, axisPaint)

        val count = barPoints.size.coerceAtLeast(1)
        val groupW = usableW / count.toFloat()
        val radius =
          when (themeStyle) {
            AppThemeStyle.KOMI -> 2f
            AppThemeStyle.FLUENT -> 4f
            AppThemeStyle.MATERIAL -> 6f
          }
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

        barPoints.forEachIndexed { idx, pt ->
          val innerW = (groupW * 0.72f).coerceAtLeast(6f)
          val innerLeft = padH + idx * groupW + (groupW - innerW) / 2f
          val gap = (innerW * 0.14f).coerceIn(2f, 6f)
          val barW = ((innerW - gap) / 2f).coerceAtLeast(3f)

          val eqTop = yFor(pt.equity)
          val depTop = yFor(pt.netDeposits)

          barPaint.color = lineColor
          val eqRect = RectF(innerLeft, min(eqTop, zeroY), innerLeft + barW, max(eqTop, zeroY).coerceAtLeast(min(eqTop, zeroY) + 3f))
          if (abs(zeroY - eqTop) < 3f) eqRect.top = zeroY - 3f
          canvas.drawRoundRect(eqRect, radius, radius, barPaint)

          barPaint.color = baselineColor
          val depLeft = innerLeft + barW + gap
          val depRect = RectF(depLeft, min(depTop, zeroY), depLeft + barW, max(depTop, zeroY).coerceAtLeast(min(depTop, zeroY) + 3f))
          if (abs(zeroY - depTop) < 3f) depRect.top = zeroY - 3f
          canvas.drawRoundRect(depRect, radius, radius, barPaint)
        }
        return bitmap
      }

      val allValues = displayPoints.flatMap { listOf(it.equity, it.netDeposits) }
      val minVal = allValues.minOrNull() ?: 0.0
      val maxVal = allValues.maxOrNull() ?: 1.0
      val range = (maxVal - minVal).takeIf { it > 0.001 } ?: 1.0
      val stepX = usableW / (displayPoints.size - 1).coerceAtLeast(1).toFloat()

      fun xFor(index: Int): Float = padH + index * stepX
      fun yFor(value: Double): Float {
        val norm = ((value - minVal) / range).toFloat().coerceIn(0f, 1f)
        return height - bottomPad - (norm * usableH)
      }

      // Dashed net-deposits baseline matching dashboard EquityCurveChart
      val basePath = Path()
      displayPoints.forEachIndexed { idx, pt ->
        val x = xFor(idx)
        val y = yFor(pt.netDeposits)
        if (idx == 0) basePath.moveTo(x, y) else basePath.lineTo(x, y)
      }
      val basePaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = baselineColor
          alpha = 195
          style = Paint.Style.STROKE
          strokeWidth = 3f
          strokeCap = Paint.Cap.ROUND
          pathEffect = DashPathEffect(floatArrayOf(12f, 10f), 0f)
        }
      canvas.drawPath(basePath, basePaint)

      // Smooth cubic Bezier equity curve + gradient fill
      val linePath = Path()
      val fillPath = Path()
      displayPoints.forEachIndexed { idx, pt ->
        val x = xFor(idx)
        val y = yFor(pt.equity)
        if (idx == 0) {
          linePath.moveTo(x, y)
          fillPath.moveTo(x, height - bottomPad)
          fillPath.lineTo(x, y)
        } else {
          val prevX = xFor(idx - 1)
          val prevY = yFor(displayPoints[idx - 1].equity)
          val midX = (prevX + x) / 2f
          linePath.cubicTo(midX, prevY, midX, y, x, y)
          fillPath.cubicTo(midX, prevY, midX, y, x, y)
        }
        if (idx == displayPoints.lastIndex) {
          fillPath.lineTo(x, height - bottomPad)
          fillPath.close()
        }
      }

      val topFillColor = (lineColor and 0x00FFFFFF) or (90 shl 24)
      val bottomFillColor = lineColor and 0x00FFFFFF
      val fillPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          style = Paint.Style.FILL
          shader =
            LinearGradient(
              0f,
              topOffset,
              0f,
              height - bottomPad,
              topFillColor,
              bottomFillColor,
              Shader.TileMode.CLAMP,
            )
        }
      canvas.drawPath(fillPath, fillPaint)

      val linePaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = lineColor
          style = Paint.Style.STROKE
          strokeWidth = 5f
          strokeCap = Paint.Cap.ROUND
          strokeJoin = Paint.Join.ROUND
        }
      canvas.drawPath(linePath, linePaint)

      // Endpoint highlight dot
      val lastX = xFor(displayPoints.lastIndex)
      val lastY = yFor(displayPoints.last().equity)
      val haloPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = lineColor
          alpha = 64
          style = Paint.Style.FILL
        }
      val dotPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = lineColor
          style = Paint.Style.FILL
        }
      canvas.drawCircle(lastX, lastY, 12f, haloPaint)
      canvas.drawCircle(lastX, lastY, 6f, dotPaint)

      return bitmap
    }
  }
}
