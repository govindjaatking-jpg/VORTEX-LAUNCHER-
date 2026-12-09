package com.movtery.zalithlauncher.ui.drawable

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.view.animation.LinearInterpolator
import androidx.core.content.ContextCompat
import com.movtery.zalithlauncher.R

/**
 * VORTEX's flat geometric wallpaper: matte black, deep-forest facets and a
 * restrained emerald/cyan scan. No bitmap downloads, gradients or glow.
 */
class VortexBackgroundDrawable(context: Context) : Drawable() {
    private val density = context.resources.displayMetrics.density
    private val emerald = ContextCompat.getColor(context, R.color.vortex_accent)
    private val cyan = ContextCompat.getColor(context, R.color.vortex_accent_secondary)
    private val forest = ContextCompat.getColor(context, R.color.vortex_icon_surface)
    private val black = ContextCompat.getColor(context, R.color.vortex_bg_start)

    private val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = black }
    private val facetPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = forest }
    private val darkFacetPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(7, 17, 11) }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = density
        color = emerald
        alpha = 48
    }
    private val cyanPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = density
        color = cyan
        alpha = 34
    }
    private val scanPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.2f * density
        color = emerald
        alpha = 22
    }
    private val facetPath = Path()
    private val darkFacetPath = Path()
    private val linePath = Path()

    private var alpha = 255
    private var phase = 0f
    private var animator: ValueAnimator? = null

    init {
        updateAlpha()
    }

    override fun onBoundsChange(bounds: Rect) {
        super.onBoundsChange(bounds)
        invalidateSelf()
    }

    override fun draw(canvas: Canvas) {
        if (bounds.isEmpty || alpha == 0) return
        val width = bounds.width().toFloat()
        val height = bounds.height().toFloat()

        canvas.drawRect(bounds, basePaint)

        facetPath.reset()
        facetPath.moveTo(width * 0.58f, 0f)
        facetPath.lineTo(width, 0f)
        facetPath.lineTo(width, height)
        facetPath.lineTo(width * 0.86f, height)
        facetPath.close()
        canvas.drawPath(facetPath, facetPaint)

        darkFacetPath.reset()
        darkFacetPath.moveTo(0f, height * 0.58f)
        darkFacetPath.lineTo(width * 0.30f, height)
        darkFacetPath.lineTo(0f, height)
        darkFacetPath.close()
        canvas.drawPath(darkFacetPath, darkFacetPaint)

        linePath.reset()
        linePath.moveTo(width * 0.58f, 0f)
        linePath.lineTo(width * 0.86f, height)
        linePath.moveTo(width * 0.70f, 0f)
        linePath.lineTo(width * 0.98f, height)
        linePath.moveTo(width * 0.30f, height)
        linePath.lineTo(0f, height * 0.58f)
        canvas.drawPath(linePath, linePaint)

        canvas.save()
        canvas.translate(width * 0.76f, height * 0.48f)
        canvas.rotate(-24f)
        val scanY = ((phase * 1.4f) % 1f) * height * 1.8f - height * 0.9f
        canvas.drawLine(-width * 0.55f, scanY, width * 0.55f, scanY, scanPaint)
        canvas.restore()

        canvas.save()
        canvas.translate(width * 0.12f, height * 0.18f)
        canvas.drawLine(0f, 0f, width * 0.12f, 0f, cyanPaint)
        canvas.drawLine(0f, 0f, 0f, height * 0.16f, cyanPaint)
        canvas.restore()

        startAnimation()
    }

    private fun updateAlpha() {
        basePaint.alpha = alpha
        facetPaint.alpha = alpha
        darkFacetPaint.alpha = alpha
        linePaint.alpha = (48 * alpha / 255)
        cyanPaint.alpha = (34 * alpha / 255)
        scanPaint.alpha = (22 * alpha / 255)
    }

    private fun startAnimation() {
        if (!isVisible || animator?.isStarted == true) return
        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 18_000L
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener { animation ->
                phase = animation.animatedValue as Float
                invalidateSelf()
            }
            animator = this
            start()
        }
    }

    private fun stopAnimation() {
        animator?.cancel()
        animator = null
    }

    override fun setAlpha(newAlpha: Int) {
        alpha = newAlpha.coerceIn(0, 255)
        updateAlpha()
        invalidateSelf()
    }

    override fun getAlpha(): Int = alpha

    override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {
        // Fixed brand colors; tinting is intentionally unsupported.
    }

    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    override fun setVisible(visible: Boolean, restart: Boolean): Boolean {
        val changed = super.setVisible(visible, restart)
        if (visible) startAnimation() else stopAnimation()
        return changed
    }
}
