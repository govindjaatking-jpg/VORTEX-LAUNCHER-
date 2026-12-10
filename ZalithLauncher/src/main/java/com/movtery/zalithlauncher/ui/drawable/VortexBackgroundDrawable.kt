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
import kotlin.math.sin

/**
 * Original VORTEX Volt-inspired wallpaper: a bright, static block sky with
 * soft clouds and stepped green hills. Night resources switch the same scene
 * to a restrained Horizon-style navy/cyan palette.
 *
 * The scene is drawn once per bounds change and has no animation loop.
 */
class VortexBackgroundDrawable(context: Context) : Drawable() {
    private val density = context.resources.displayMetrics.density
    private val skyTop = ContextCompat.getColor(context, R.color.vortex_sky_top)
    private val skyHorizon = ContextCompat.getColor(context, R.color.vortex_sky_horizon)
    private val hillFar = ContextCompat.getColor(context, R.color.vortex_hill_far)
    private val hillNear = ContextCompat.getColor(context, R.color.vortex_hill_near)
    private val grassTop = ContextCompat.getColor(context, R.color.vortex_grass_top)
    private val grassMid = ContextCompat.getColor(context, R.color.vortex_grass_mid)
    private val dirt = ContextCompat.getColor(context, R.color.vortex_dirt)
    private val stone = ContextCompat.getColor(context, R.color.vortex_stone)
    private val cloud = ContextCompat.getColor(context, R.color.vortex_cloud)
    private val sun = ContextCompat.getColor(context, R.color.vortex_sun)
    private val topScrim = ContextCompat.getColor(context, R.color.vortex_top_scrim)

    private val skyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val blockPaint = Paint().apply { isAntiAlias = false }
    private val cloudPaint = Paint().apply {
        isAntiAlias = false
        color = cloud
        alpha = 205
    }
    private val sunPaint = Paint().apply {
        isAntiAlias = false
        color = sun
        alpha = 235
    }
    private val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var alpha = 255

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
        val block = 18f * density

        skyPaint.shader = LinearGradient(
            0f, 0f, 0f, height,
            intArrayOf(skyTop, skyHorizon),
            floatArrayOf(0f, 0.78f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(bounds, skyPaint)

        drawSun(canvas, width, height, block)
        drawClouds(canvas, width, height, block)
        drawHills(canvas, width, height, block)
        drawGround(canvas, width, height, block)

        scrimPaint.shader = LinearGradient(
            0f, 0f, 0f, height * 0.32f,
            intArrayOf(topScrim, Color.TRANSPARENT),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width, height * 0.32f, scrimPaint)
    }

    private fun drawSun(canvas: Canvas, width: Float, height: Float, block: Float) {
        val size = block * 2.2f
        val x = width * 0.80f
        val y = height * 0.13f
        canvas.drawRect(x, y, x + size, y + size, sunPaint)
        blockPaint.color = Color.argb(55, 255, 255, 255)
        canvas.drawRect(x + size * 0.18f, y + size * 0.18f, x + size * 0.46f, y + size * 0.46f, blockPaint)
    }

    private fun drawClouds(canvas: Canvas, width: Float, height: Float, block: Float) {
        val baseY = height * 0.18f
        var x = width * 0.06f
        var index = 0
        while (x < width * 0.74f) {
            val cloudWidth = block * (3 + index % 3)
            canvas.drawRect(x, baseY, x + cloudWidth, baseY + block * 0.52f, cloudPaint)
            canvas.drawRect(
                x + block * 0.65f,
                baseY - block * 0.42f,
                x + cloudWidth - block * 0.55f,
                baseY + block * 0.52f,
                cloudPaint
            )
            x += cloudWidth + block * 2.4f
            index++
        }
    }

    private fun drawHills(canvas: Canvas, width: Float, height: Float, block: Float) {
        val farBase = height * 0.72f
        blockPaint.color = hillFar
        var x = 0f
        var column = 0
        while (x < width) {
            val wave = sin(column * 0.36f) + sin(column * 0.15f + 1.1f)
            val steps = ((wave + 2f) * 1.35f).toInt().coerceAtLeast(1)
            canvas.drawRect(x, farBase - steps * block, x + block, height, blockPaint)
            x += block
            column++
        }

        val nearBase = height * 0.82f
        blockPaint.color = hillNear
        x = 0f
        column = 0
        while (x < width) {
            val wave = sin(column * 0.29f + 2.4f) + sin(column * 0.63f)
            val steps = ((wave + 2f) * 1.05f).toInt().coerceAtLeast(1)
            canvas.drawRect(x, nearBase - steps * block, x + block, height, blockPaint)
            x += block
            column++
        }
    }

    private fun drawGround(canvas: Canvas, width: Float, height: Float, block: Float) {
        val groundTop = height * 0.91f
        blockPaint.color = grassTop
        canvas.drawRect(0f, groundTop, width, groundTop + block * 0.42f, blockPaint)
        blockPaint.color = grassMid
        canvas.drawRect(0f, groundTop + block * 0.42f, width, groundTop + block * 0.78f, blockPaint)

        var x = 0f
        var column = 0
        while (x < width) {
            blockPaint.color = if ((column * 37 + 11) % 6 == 0) stone else dirt
            canvas.drawRect(x, groundTop + block * 0.78f, x + block, height, blockPaint)
            x += block
            column++
        }
    }

    private fun updateAlpha() {
        skyPaint.alpha = alpha
        cloudPaint.alpha = 205 * alpha / 255
        sunPaint.alpha = 235 * alpha / 255
    }

    override fun setAlpha(newAlpha: Int) {
        alpha = newAlpha.coerceIn(0, 255)
        updateAlpha()
        invalidateSelf()
    }

    override fun getAlpha(): Int = alpha

    override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {
        // The wallpaper uses original VORTEX colors.
    }

    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
