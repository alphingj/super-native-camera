package com.supernativecamera.ui.overlays

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import com.supernativecamera.settings.SettingsRepository

class GridView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val paint = Paint().apply {
        color = Color.WHITE
        strokeWidth = 2f
        style = Paint.Style.STROKE
        alpha = 77 // 30% opacity
    }

    private var gridType = "NONE"
    private var opacity = 30

    fun configure(settings: SettingsRepository) {
        gridType = settings.getGridType()
        opacity = settings.getGridOpacity()
        paint.alpha = (opacity * 2.55f).toInt().coerceIn(0, 255)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        if (gridType == "NONE") return

        val w = width.toFloat()
        val h = height.toFloat()

        when (gridType) {
            "THIRDS" -> drawThirdsGrid(canvas, w, h)
            "FOURTHS" -> drawFourthsGrid(canvas, w, h)
            "GOLDEN" -> drawGoldenRatioGrid(canvas, w, h)
            "CROSS" -> drawCrosshair(canvas, w, h)
        }
    }

    private fun drawThirdsGrid(canvas: Canvas, w: Float, h: Float) {
        // Vertical lines
        canvas.drawLine(w / 3, 0f, w / 3, h, paint)
        canvas.drawLine(2 * w / 3, 0f, 2 * w / 3, h, paint)
        // Horizontal lines
        canvas.drawLine(0f, h / 3, w, h / 3, paint)
        canvas.drawLine(0f, 2 * h / 3, w, 2 * h / 3, paint)
    }

    private fun drawFourthsGrid(canvas: Canvas, w: Float, h: Float) {
        // Vertical lines
        for (i in 1..3) {
            canvas.drawLine(w * i / 4, 0f, w * i / 4, h, paint)
        }
        // Horizontal lines
        for (i in 1..3) {
            canvas.drawLine(0f, h * i / 4, w, h * i / 4, paint)
        }
    }

    private fun drawGoldenRatioGrid(canvas: Canvas, w: Float, h: Float) {
        val phi = 1.618033988749895f
        val ratio = 1f / phi

        // Vertical lines
        canvas.drawLine(w * ratio, 0f, w * ratio, h, paint)
        canvas.drawLine(w * (1f - ratio), 0f, w * (1f - ratio), h, paint)
        // Horizontal lines
        canvas.drawLine(0f, h * ratio, w, h * ratio, paint)
        canvas.drawLine(0f, h * (1f - ratio), w, h * (1f - ratio), paint)
    }

    private fun drawCrosshair(canvas: Canvas, w: Float, h: Float) {
        val cx = w / 2
        val cy = h / 2
        val lineLength = minOf(w, h) * 0.05f
        val gap = minOf(w, h) * 0.02f

        // Vertical crosshair
        canvas.drawLine(cx, cy - lineLength - gap, cx, cy - gap, paint)
        canvas.drawLine(cx, cy + gap, cx, cy + lineLength + gap, paint)
        // Horizontal crosshair
        canvas.drawLine(cx - lineLength - gap, cy, cx - gap, cy, paint)
        canvas.drawLine(cx + gap, cy, cx + lineLength + gap, cy, paint)

        // Center dot
        canvas.drawCircle(cx, cy, 3f, paint)
    }
}
