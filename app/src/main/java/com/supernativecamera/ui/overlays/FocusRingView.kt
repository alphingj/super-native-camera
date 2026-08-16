package com.supernativecamera.ui.overlays

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator

class FocusRingView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val ringPaint = Paint().apply {
        color = Color.WHITE
        strokeWidth = 3f
        style = Paint.Style.STROKE
        isAntiAlias = true
    }

    private val cornerPaint = Paint().apply {
        color = Color.WHITE
        strokeWidth = 4f
        style = Paint.Style.STROKE
        isAntiAlias = true
    }

    private val afAePaint = Paint().apply {
        color = Color.YELLOW
        textSize = 32f
        textAlign = Paint.Align.CENTER
        isAntiAlias = true
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }

    private var centerX = 0f
    private var centerY = 0f
    private var ringSize = 200f
    private var isLocked = false
    private var isVisible = false

    private var pulseAnimator: ValueAnimator? = null

    fun show(x: Float, y: Float, locked: Boolean) {
        centerX = x
        centerY = y
        isLocked = locked
        isVisible = true

        cornerPaint.color = if (locked) Color.YELLOW else Color.WHITE
        ringPaint.color = if (locked) Color.YELLOW else Color.WHITE

        animatePulse()
        invalidate()
    }

    fun hide() {
        isVisible = false
        pulseAnimator?.cancel()
        invalidate()
    }

    private fun animatePulse() {
        pulseAnimator?.cancel()
        pulseAnimator = ValueAnimator.ofFloat(0.8f, 1.0f, 0.8f).apply {
            duration = 1500
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener {
                ringSize = 80f * (it.animatedValue as Float)
                invalidate()
            }
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (!isVisible) return

        val halfSize = ringSize / 2

        // Draw corner brackets
        val cornerLength = ringSize * 0.25f

        // Top-left
        canvas.drawLine(
            centerX - halfSize, centerY - halfSize,
            centerX - halfSize + cornerLength, centerY - halfSize,
            cornerPaint
        )
        canvas.drawLine(
            centerX - halfSize, centerY - halfSize,
            centerX - halfSize, centerY - halfSize + cornerLength,
            cornerPaint
        )

        // Top-right
        canvas.drawLine(
            centerX + halfSize, centerY - halfSize,
            centerX + halfSize - cornerLength, centerY - halfSize,
            cornerPaint
        )
        canvas.drawLine(
            centerX + halfSize, centerY - halfSize,
            centerX + halfSize, centerY - halfSize + cornerLength,
            cornerPaint
        )

        // Bottom-left
        canvas.drawLine(
            centerX - halfSize, centerY + halfSize,
            centerX - halfSize + cornerLength, centerY + halfSize,
            cornerPaint
        )
        canvas.drawLine(
            centerX - halfSize, centerY + halfSize,
            centerX - halfSize, centerY + halfSize - cornerLength,
            cornerPaint
        )

        // Bottom-right
        canvas.drawLine(
            centerX + halfSize, centerY + halfSize,
            centerX + halfSize - cornerLength, centerY + halfSize,
            cornerPaint
        )
        canvas.drawLine(
            centerX + halfSize, centerY + halfSize,
            centerX + halfSize, centerY + halfSize - cornerLength,
            cornerPaint
        )

        // Center crosshair
        val crossSize = 8f
        canvas.drawLine(centerX - crossSize, centerY, centerX + crossSize, centerY, ringPaint)
        canvas.drawLine(centerX, centerY - crossSize, centerX, centerY + crossSize, ringPaint)

        // AF/AE lock indicator
        if (isLocked) {
            canvas.drawText("AF/AE", centerX, centerY - halfSize - 16f, afAePaint)
        }
    }
}
