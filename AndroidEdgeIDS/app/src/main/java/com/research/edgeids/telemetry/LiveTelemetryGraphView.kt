package com.research.edgeids.telemetry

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

/**
 * Real-time hardware-accelerated sparkline graph view for isolated Model CPU and RAM metrics.
 * Uses zero external charting libraries for minimal footprint and maximum FPS.
 */
class LiveTelemetryGraphView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val maxPoints = 40
    private val dataPoints = ArrayList<Float>(maxPoints)

    var lineColor: Int = Color.parseColor("#2D88FF")
        set(value) {
            field = value
            linePaint.color = value
            updateShader()
        }

    var graphTitle: String = "Metric"
    var unit: String = ""
    var maxCeiling: Float = 100f
    var autoScale: Boolean = true

    private var currentDisplayVal: Float = 0f

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 4f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#3A3B3C")
        style = Paint.Style.STROKE
        strokeWidth = 1.5f
        pathEffect = DashPathEffect(floatArrayOf(8f, 8f), 0f)
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#E4E6EB")
        textSize = 28f
        isFakeBoldText = true
    }

    private val subTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#B0B3B8")
        textSize = 22f
    }

    private val path = Path()
    private val fillPath = Path()

    init {
        linePaint.color = lineColor
        dotPaint.color = Color.WHITE
        // Seed with zeroes
        repeat(maxPoints) {
            dataPoints.add(0f)
        }
    }

    fun addDataPoint(value: Float) {
        currentDisplayVal = value
        if (dataPoints.size >= maxPoints) {
            dataPoints.removeAt(0)
        }
        dataPoints.add(value)
        postInvalidate()
    }

    private fun updateShader() {
        val height = if (height > 0) height.toFloat() else 200f
        val r = Color.red(lineColor)
        val g = Color.green(lineColor)
        val b = Color.blue(lineColor)
        fillPaint.shader = LinearGradient(
            0f, 0f, 0f, height,
            Color.argb(80, r, g, b),
            Color.argb(5, r, g, b),
            Shader.TileMode.CLAMP
        )
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        updateShader()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0 || h <= 0 || dataPoints.isEmpty()) return

        // 1. Draw horizontal grid lines (25%, 50%, 75%)
        val topPadding = 48f
        val bottomPadding = 16f
        val usableHeight = h - topPadding - bottomPadding

        for (i in 1..3) {
            val y = topPadding + (usableHeight * (i / 4f))
            canvas.drawLine(0f, y, w, y, gridPaint)
        }

        // 2. Compute scale
        var effectiveMax = maxCeiling
        if (autoScale) {
            val observedMax = dataPoints.maxOrNull() ?: 1f
            if (observedMax > effectiveMax) {
                effectiveMax = observedMax * 1.15f
            }
        }
        if (effectiveMax <= 0f) effectiveMax = 1f

        // 3. Build smooth curve path
        path.reset()
        fillPath.reset()

        val stepX = w / (maxPoints - 1)
        var lastX = 0f
        var lastY = h - bottomPadding

        dataPoints.forEachIndexed { i, value ->
            val x = i * stepX
            val ratio = (value / effectiveMax).coerceIn(0f, 1f)
            val y = (topPadding + usableHeight) - (ratio * usableHeight)

            if (i == 0) {
                path.moveTo(x, y)
                fillPath.moveTo(x, h - bottomPadding)
                fillPath.lineTo(x, y)
            } else {
                path.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
            lastX = x
            lastY = y
        }

        // Close fill area
        fillPath.lineTo(lastX, h - bottomPadding)
        fillPath.close()

        // 4. Draw fill and line
        canvas.drawPath(fillPath, fillPaint)
        canvas.drawPath(path, linePaint)

        // 5. Draw pulse dot at the latest point
        canvas.drawCircle(lastX, lastY, 6f, linePaint)
        canvas.drawCircle(lastX, lastY, 3.5f, dotPaint)

        // 6. Draw header text overlay
        val valText = if (unit == "%") String.format("%.1f%%", currentDisplayVal) else String.format("%.2f %s", currentDisplayVal, unit)
        canvas.drawString("$graphTitle: $valText", 12f, 32f, textPaint)
        canvas.drawString("Peak: " + String.format("%.1f", effectiveMax) + " " + unit, w - 140f, 32f, subTextPaint)
    }

    private fun Canvas.drawString(text: String, x: Float, y: Float, paint: Paint) {
        drawText(text, x, y, paint)
    }
}
