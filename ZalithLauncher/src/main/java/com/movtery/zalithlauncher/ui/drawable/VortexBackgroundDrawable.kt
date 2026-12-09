package com.movtery.zalithlauncher.ui.drawable

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.view.animation.LinearInterpolator
import androidx.core.content.ContextCompat
import com.movtery.zalithlauncher.R
import kotlin.math.sin
import kotlin.math.min

/**
 * Vortex's signature midnight wallpaper: two soft neon light sources, a slow
 * orbital sweep and a very light star field. It is drawn locally, so the
 * launcher does not need to download a background image.
 */
class VortexBackgroundDrawable(context: Context) : Drawable() {
    private data class Particle(
        val x: Float,
        val y: Float,
        val radius: Float,
        val phase: Float,
        val cyan: Boolean
    )

    private val density = context.resources.displayMetrics.density
    private val startColor = ContextCompat.getColor(context, R.color.vortex_bg_start)
    private val centerColor = ContextCompat.getColor(context, R.color.vortex_bg_center)
    private val endColor = ContextCompat.getColor(context, R.color.vortex_bg_end)
    private val violetColor = ContextCompat.getColor(context, R.color.vortex_glow_violet)
    private val cyanColor = ContextCompat.getColor(context, R.color.vortex_glow_cyan)

    private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val violetGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val cyanGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = density
    }
    private val violetArcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.4f * density
    }
    private val cyanArcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.1f * density
    }
    private val fineArcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 0.8f * density
    }
    private val particlePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val orbitRect = RectF()
    private val gridPath = android.graphics.Path()

    private var alpha = 255
    private var phase = 0f
    private var animator: ValueAnimator? = null
    private var shadersReady = false

    private val particles = List(30) { index ->
        val seed = (index * 47 + 17) % 101 / 101f
        val seedY = (index * 71 + 29) % 103 / 103f
        Particle(
            x = seed,
            y = seedY,
            radius = (0.7f + (index % 4) * 0.35f) * density,
            phase = index * 0.73f,
            cyan = index % 3 == 0
        )
    }

    init {
        updatePaintColors()
    }

    override fun onBoundsChange(bounds: Rect) {
        super.onBoundsChange(bounds)
        shadersReady = false
        invalidateSelf()
    }

    override fun draw(canvas: Canvas) {
        if (bounds.isEmpty || alpha == 0) return

        updateShaders()
        canvas.drawRect(bounds, backgroundPaint)
        canvas.drawRect(bounds, cyanGlowPaint)
        canvas.drawRect(bounds, violetGlowPaint)

        val width = bounds.width().toFloat()
        val height = bounds.height().toFloat()

        // Quiet diagonal geometry gives the wallpaper depth without competing
        // with the launcher cards.
        gridPath.reset()
        for (index in 0..9) {
            val x = width * (0.42f + index * 0.075f)
            gridPath.moveTo(x, 0f)
            gridPath.lineTo(x - height * 0.42f, height)
        }
        canvas.drawPath(gridPath, gridPaint)

        canvas.save()
        canvas.translate(width * 0.34f, height * 0.48f)
        canvas.rotate(phase * 360f)
        val radius = min(width, height) * 0.72f
        orbitRect.set(-radius, -radius, radius, radius)
        canvas.drawArc(orbitRect, 16f, 66f, false, violetArcPaint)
        canvas.drawArc(orbitRect, 118f, 48f, false, cyanArcPaint)
        canvas.drawArc(orbitRect, 214f, 82f, false, fineArcPaint)
        orbitRect.set(-radius * 0.78f, -radius * 0.78f, radius * 0.78f, radius * 0.78f)
        canvas.drawArc(orbitRect, 42f, 104f, false, fineArcPaint)
        canvas.restore()

        particles.forEach { particle ->
            val twinkle = 0.5f + 0.5f * sin(phase * Math.PI.toFloat() * 2f + particle.phase)
            particlePaint.color = if (particle.cyan) cyanColor else Color.WHITE
            particlePaint.alpha = ((20f + twinkle * 52f) * alpha / 255f).toInt()
            canvas.drawCircle(
                bounds.left + particle.x * width,
                bounds.top + particle.y * height,
                particle.radius,
                particlePaint
            )
        }

        startAnimation()
    }

    private fun updateShaders() {
        if (shadersReady || bounds.isEmpty) return
        shadersReady = true

        val width = bounds.width().toFloat()
        val height = bounds.height().toFloat()
        val maxSide = maxOf(width, height)

        backgroundPaint.shader = LinearGradient(
            0f, 0f, width, height,
            intArrayOf(startColor, centerColor, endColor),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP
        )

        cyanGlowPaint.shader = RadialGradient(
            width * 0.88f, height * 0.12f, maxSide * 0.72f,
            intArrayOf(withAlpha(cyanColor, 42), Color.TRANSPARENT),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )

        violetGlowPaint.shader = RadialGradient(
            width * 0.08f, height * 0.94f, maxSide * 0.78f,
            intArrayOf(withAlpha(violetColor, 66), Color.TRANSPARENT),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
    }

    private fun updatePaintColors() {
        backgroundPaint.alpha = alpha
        violetGlowPaint.alpha = alpha
        cyanGlowPaint.alpha = alpha
        gridPaint.color = Color.WHITE
        gridPaint.alpha = (12 * alpha / 255)
        violetArcPaint.color = violetColor
        violetArcPaint.alpha = (86 * alpha / 255)
        cyanArcPaint.color = cyanColor
        cyanArcPaint.alpha = (74 * alpha / 255)
        fineArcPaint.color = Color.WHITE
        fineArcPaint.alpha = (24 * alpha / 255)
    }

    private fun withAlpha(color: Int, requestedAlpha: Int): Int =
        (requestedAlpha shl 24) or (color and 0x00FFFFFF)

    private fun startAnimation() {
        if (!isVisible || animator?.isStarted == true) return
        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 24_000L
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
        updatePaintColors()
        invalidateSelf()
    }

    override fun getAlpha(): Int = alpha

    override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {
        // The wallpaper uses fixed brand colors and does not need tinting.
    }

    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    override fun setVisible(visible: Boolean, restart: Boolean): Boolean {
        val changed = super.setVisible(visible, restart)
        if (visible) startAnimation() else stopAnimation()
        return changed
    }

    override fun setCallback(callback: Drawable.Callback?) {
        super.setCallback(callback)
        if (callback == null) stopAnimation()
    }
}
