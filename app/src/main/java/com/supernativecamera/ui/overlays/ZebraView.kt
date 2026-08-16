package com.supernativecamera.ui.overlays

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import com.supernativecamera.settings.SettingsRepository

class ZebraView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val stripePaint = Paint().apply {
        color = Color.WHITE
        style = Paint.Style.FILL
        alpha = 128
    }

    private var threshold = 240
    private var zebraBitmap: Bitmap? = null
    private var zebraCanvas: Canvas? = null

    fun configure(settings: SettingsRepository) {
        threshold = settings.getZebraThreshold()
        stripePaint.alpha = (settings.getZebraThreshold() / 255f * 200).toInt().coerceIn(50, 200)
    }

    fun updateFrame(yuvData: ByteArray, width: Int, height: Int) {
        if (visibility != VISIBLE) return

        // Create/update zebra bitmap
        if (zebraBitmap == null || zebraBitmap?.width != width || zebraBitmap?.height != height) {
            zebraBitmap?.recycle()
            zebraBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            zebraCanvas = Canvas(zebraBitmap!!)
        }

        val bitmap = zebraBitmap ?: return
        val canvas = zebraCanvas ?: return

        bitmap.eraseColor(Color.TRANSPARENT)

        // Draw diagonal stripes on overexposed areas
        val stripeSpacing = 12
        val stripeWidth = 4

        for (y in 0 until height step stripeSpacing) {
            for (x in 0 until width step stripeSpacing) {
                val idx = y * width + x
                if (idx < yuvData.size) {
                    val luma = yuvData[idx].toInt() and 0xFF
                    if (luma >= threshold) {
                        // Draw stripe
                        canvas.drawLine(
                            x.toFloat(), y.toFloat(),
                            (x + stripeWidth).toFloat(), (y + stripeWidth).toFloat(),
                            stripePaint
                        )
                    }
                }
            }
        }

        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        zebraBitmap?.let { bitmap ->
            val scaleX = width.toFloat() / bitmap.width
            val scaleY = height.toFloat() / bitmap.height
            canvas.save()
            canvas.scale(scaleX, scaleY)
            canvas.drawBitmap(bitmap, 0f, 0f, null)
            canvas.restore()
        }
    }

    fun cleanup() {
        zebraBitmap?.recycle()
        zebraBitmap = null
        zebraCanvas = null
    }
}
