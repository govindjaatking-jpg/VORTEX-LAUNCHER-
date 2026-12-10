package com.movtery.zalithlauncher.ui.drawable

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.drawable.Drawable
import androidx.core.content.ContextCompat
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.setting.AllSettings
import kotlin.math.sin

/**
 * Original static VORTEX wallpapers. No animation loop: this stays cheap behind
 * the launcher and does not compete with Minecraft for GPU or battery time.
 */
class VortexBackgroundDrawable(context: Context) : Drawable() {
    private val mode = AllSettings.launcherBackground.getValue()
    private val density = context.resources.displayMetrics.density
    private val accent = ContextCompat.getColor(context, R.color.vortex_accent)
    private val skyTop = ContextCompat.getColor(context, R.color.vortex_sky_top)
    private val skyHorizon = ContextCompat.getColor(context, R.color.vortex_sky_horizon)
    private val hillFar = ContextCompat.getColor(context, R.color.vortex_hill_far)
    private val hillNear = ContextCompat.getColor(context, R.color.vortex_hill_near)
    private val blockPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var alpha = 255

    override fun draw(canvas: Canvas) {
        if (bounds.isEmpty || alpha == 0) return
        val w = bounds.width().toFloat()
        val h = bounds.height().toFloat()
        when (mode) {
            "solid" -> drawSolid(canvas, w, h)
            "grid" -> drawGrid(canvas, w, h)
            else -> drawVortex(canvas, w, h)
        }
    }

    private fun drawSolid(canvas: Canvas, w: Float, h: Float) {
        paint.shader = LinearGradient(0f, 0f, 0f, h, skyTop, skyHorizon, Shader.TileMode.CLAMP)
        canvas.drawRect(bounds, paint)
    }

    private fun drawGrid(canvas: Canvas, w: Float, h: Float) {
        paint.shader = LinearGradient(0f, 0f, w, h, skyTop, skyHorizon, Shader.TileMode.CLAMP)
        canvas.drawRect(bounds, paint)
        val step = 42f * density
        paint.color = Color.argb(alpha / 5, Color.red(accent), Color.green(accent), Color.blue(accent))
        paint.strokeWidth = density
        var x = 0f
        while (x < w) {
            canvas.drawLine(x, 0f, x, h, paint)
            x += step
        }
        var y = 0f
        while (y < h) {
            canvas.drawLine(0f, y, w, y, paint)
            y += step
        }
        // One restrained lime horizon glow, not an animated effect.
        paint.shader = LinearGradient(0f, h * 0.5f, 0f, h,
            Color.TRANSPARENT, Color.argb(alpha / 7, Color.red(accent), Color.green(accent), Color.blue(accent)),
            Shader.TileMode.CLAMP)
        canvas.drawRect(0f, h * 0.5f, w, h, paint)
    }

    private fun drawVortex(canvas: Canvas, w: Float, h: Float) {
        paint.shader = LinearGradient(0f, 0f, w * 0.8f, h,
            intArrayOf(skyTop, skyHorizon, skyTop), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
        canvas.drawRect(bounds, paint)
        val block = 20f * density

        // Distant stepped ridgeline.
        blockPaint.color = hillFar
        var x = 0f
        var column = 0
        while (x < w) {
            val wave = sin(column * 0.17f) + sin(column * 0.051f + 1.7f)
            val steps = ((wave + 2f) * 2.2f).toInt().coerceAtLeast(1)
            canvas.drawRect(x, h * 0.70f - steps * block, x + block + 0.5f, h, blockPaint)
            x += block
            column++
        }
        // Foreground terrain fades into black so cards and text remain legible.
        blockPaint.color = hillNear
        x = 0f
        column = 0
        while (x < w) {
            val steps = (2 + ((column * 7) % 4))
            canvas.drawRect(x, h * 0.86f - steps * block, x + block + 0.5f, h, blockPaint)
            x += block
            column++
        }
        paint.shader = LinearGradient(0f, h * 0.48f, 0f, h,
            Color.TRANSPARENT, Color.argb((alpha * 0.88f).toInt(), Color.red(skyTop), Color.green(skyTop), Color.blue(skyTop)),
            Shader.TileMode.CLAMP)
        canvas.drawRect(0f, h * 0.48f, w, h, paint)
    }

    override fun onBoundsChange(bounds: Rect) {
        super.onBoundsChange(bounds)
        invalidateSelf()
    }

    override fun setAlpha(newAlpha: Int) {
        alpha = newAlpha.coerceIn(0, 255)
        invalidateSelf()
    }

    override fun getAlpha(): Int = alpha

    override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {}

    override fun getOpacity(): Int = PixelFormat.OPAQUE
}
