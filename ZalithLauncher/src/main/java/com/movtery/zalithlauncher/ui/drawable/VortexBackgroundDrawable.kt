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
 * Original VORTEX Overworld wallpaper: a crisp, static voxel landscape.
 *
 * The scene is drawn with integer-aligned blocks instead of downloaded artwork.
 * It deliberately has no animation loop, keeping the launcher idle CPU cost low.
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
    private val sun = ContextCompat.getColor(context, R.color.vortex_accent_secondary)

    private val skyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val blockPaint = Paint().apply { isAntiAlias = false }
    private val cloudPaint = Paint().apply {
        isAntiAlias = false
        color = cloud
        alpha = 150
    }
    private val sunPaint = Paint().apply {
        isAntiAlias = false
        color = sun
        alpha = 225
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
        val block = 20f * density

        skyPaint.shader = LinearGradient(
            0f, 0f, 0f, height,
            intArrayOf(skyTop, skyHorizon),
            floatArrayOf(0f, 0.72f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(bounds, skyPaint)

        drawSun(canvas, width, height, block)
        drawClouds(canvas, width, height, block)
        drawHills(canvas, width, height, block)
        drawGround(canvas, width, height, block)

        // A restrained top scrim keeps status-bar and title text readable without
        // hiding the landscape behind the main content.
        scrimPaint.shader = LinearGradient(
            0f, 0f, 0f, height * 0.42f,
            intArrayOf(Color.argb(150, 4, 6, 14), Color.TRANSPARENT),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width, height * 0.42f, scrimPaint)
    }

    private fun drawSun(canvas: Canvas, width: Float, height: Float, block: Float) {
        val size = block * 2.4f
        val x = width * 0.78f
        val y = height * 0.14f
        canvas.drawRect(x, y, x + size, y + size, sunPaint)
        blockPaint.color = Color.argb(70, 255, 255, 255)
        canvas.drawRect(x + size * 0.18f, y + size * 0.18f, x + size * 0.48f, y + size * 0.48f, blockPaint)
    }

    private fun drawClouds(canvas: Canvas, width: Float, height: Float, block: Float) {
        val y = height * 0.19f
        var x = width * 0.08f
        while (x < width * 0.68f) {
            val cloudWidth = block * (3 + ((x / block).toInt() % 3))
            canvas.drawRect(x, y, x + cloudWidth, y + block * 0.55f, cloudPaint)
            canvas.drawRect(x + block, y - block * 0.45f, x + cloudWidth - block, y + block * 0.55f, cloudPaint)
            x += cloudWidth + block * 2.2f
        }
    }

    private fun drawHills(canvas: Canvas, width: Float, height: Float, block: Float) {
        val farBase = height * 0.66f
        blockPaint.color = hillFar
        var x = 0f
        var column = 0
        while (x < width) {
            val wave = sin(column * 0.43f) + sin(column * 0.17f + 1.4f)
            val steps = ((wave + 2f) * 1.6f).toInt().coerceAtLeast(1)
            val top = farBase - steps * block
            canvas.drawRect(x, top, x + block, height, blockPaint)
            x += block
            column++
        }

        val nearBase = height * 0.76f
        blockPaint.color = hillNear
        x = 0f
        column = 0
        while (x < width) {
            val wave = sin(column * 0.31f + 2.1f) + sin(column * 0.71f)
            val steps = ((wave + 2f) * 1.25f).toInt().coerceAtLeast(1)
            val top = nearBase - steps * block
            canvas.drawRect(x, top, x + block, height, blockPaint)
            x += block
            column++
        }
    }

    private fun drawGround(canvas: Canvas, width: Float, height: Float, block: Float) {
        val groundTop = height * 0.84f
        blockPaint.color = grassTop
        canvas.drawRect(0f, groundTop, width, groundTop + block * 0.55f, blockPaint)
        blockPaint.color = grassMid
        canvas.drawRect(0f, groundTop + block * 0.55f, width, groundTop + block * 1.05f, blockPaint)

        var x = 0f
        var column = 0
        while (x < width) {
            val variant = (column * 37 + 11) % 5
            blockPaint.color = when (variant) {
                0 -> stone
                1 -> grassMid
                else -> dirt
            }
            canvas.drawRect(x, groundTop + block * 1.05f, x + block, height, blockPaint)
            if (variant == 0) {
                blockPaint.color = Color.argb(90, 255, 255, 255)
                canvas.drawRect(x + block * 0.18f, groundTop + block * 1.35f, x + block * 0.52f, groundTop + block * 1.62f, blockPaint)
            }
            x += block
            column++
        }
    }

    private fun updateAlpha() {
        skyPaint.alpha = alpha
        cloudPaint.alpha = 150 * alpha / 255
        sunPaint.alpha = 225 * alpha / 255
    }

    override fun setAlpha(newAlpha: Int) {
        alpha = newAlpha.coerceIn(0, 255)
        updateAlpha()
        invalidateSelf()
    }

    override fun getAlpha(): Int = alpha

    override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {
        // The wallpaper uses fixed original VORTEX Overworld colors.
    }

    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    override fun setVisible(visible: Boolean, restart: Boolean): Boolean {
        return super.setVisible(visible, restart)
    }
}
