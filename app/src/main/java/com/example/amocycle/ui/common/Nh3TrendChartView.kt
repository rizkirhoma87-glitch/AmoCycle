package com.example.amocycle.ui.common

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import com.example.amocycle.data.model.SensorReadingDto
import kotlin.math.max

/**
 * Grafik tren NH3 ringan berbasis Canvas untuk riwayat pembacaan sensor dari backend.
 */
class Nh3TrendChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var readings: List<SensorReadingDto> = emptyList()
    private var dangerThreshold: Double = 0.05

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#2F7569")
        strokeWidth = 5f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#4F9E8E")
        style = Paint.Style.FILL
    }

    private val dangerLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#DC2626")
        strokeWidth = 2.5f
        style = Paint.Style.STROKE
        pathEffect = DashPathEffect(floatArrayOf(10f, 8f), 0f)
    }

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#E2E8F0")
        strokeWidth = 2f
    }

    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#64748B")
        textSize = 26f
    }

    private val linePath = Path()
    private val fillPath = Path()

    fun setData(items: List<SensorReadingDto>, dangerAt: Double?) {
        readings = items
        dangerThreshold = dangerAt ?: 0.05
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val leftPad = 86f
        val rightPad = 24f
        val topPad = 24f
        val bottomPad = 36f
        val chartW = (w - leftPad - rightPad).coerceAtLeast(1f)
        val chartH = (h - topPad - bottomPad).coerceAtLeast(1f)

        if (readings.isEmpty()) {
            labelPaint.textAlign = Paint.Align.CENTER
            canvas.drawText("Belum ada riwayat pembacaan", w / 2f, h / 2f, labelPaint)
            return
        }

        val maxReading = readings.maxOf { it.nh3 }
        val maxVal = max(maxReading, dangerThreshold) * 1.15
        val safeMax = if (maxVal <= 0.0) 0.1 else maxVal

        // Garis bantu horizontal & label sumbu Y
        labelPaint.textAlign = Paint.Align.RIGHT
        for (step in 0..2) {
            val ratio = step / 2f
            val y = topPad + chartH * (1f - ratio)
            canvas.drawLine(leftPad, y, w - rightPad, y, gridPaint)
            val valLabel = String.format("%.3f", safeMax * ratio)
            canvas.drawText(valLabel, leftPad - 10f, y + 9f, labelPaint)
        }

        // Garis batas bahaya
        val dangerRatio = (dangerThreshold / safeMax).toFloat().coerceIn(0f, 1f)
        val dangerY = topPad + chartH * (1f - dangerRatio)
        canvas.drawLine(leftPad, dangerY, w - rightPad, dangerY, dangerLinePaint)

        linePath.reset()
        fillPath.reset()

        val count = readings.size
        readings.forEachIndexed { index, item ->
            val x = if (count == 1) {
                leftPad + chartW / 2f
            } else {
                leftPad + (index.toFloat() / (count - 1)) * chartW
            }
            val yRatio = (item.nh3 / safeMax).toFloat().coerceIn(0f, 1f)
            val y = topPad + chartH * (1f - yRatio)

            if (index == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, topPad + chartH)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }

        val lastX = if (count == 1) leftPad + chartW / 2f else leftPad + chartW
        fillPath.lineTo(lastX, topPad + chartH)
        fillPath.close()

        fillPaint.shader = LinearGradient(
            0f, topPad, 0f, topPad + chartH,
            Color.parseColor("#556BBAA9"),
            Color.parseColor("#006BBAA9"),
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(fillPath, fillPaint)
        canvas.drawPath(linePath, linePaint)

        // Titik akhir sebagai penanda pembacaan terbaru
        val lastItem = readings.last()
        val lastYRatio = (lastItem.nh3 / safeMax).toFloat().coerceIn(0f, 1f)
        val lastY = topPad + chartH * (1f - lastYRatio)
        canvas.drawCircle(lastX, lastY, 9f, dotPaint)
    }
}
