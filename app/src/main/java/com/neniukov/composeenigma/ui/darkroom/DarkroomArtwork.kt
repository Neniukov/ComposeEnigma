package com.neniukov.composeenigma.ui.darkroom

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withClip
import androidx.core.graphics.withRotation
import androidx.core.graphics.withTranslation
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

internal class DarkroomArtwork(private val photo: Bitmap) {
    private val bench = makeBench()
    private val brush = Paint(Paint.ANTI_ALIAS_FLAG)
    private val filtered = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val alphaMask = Paint(Paint.FILTER_BITMAP_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
    }
    private val maskBitmap = createBitmap(EMULSION_COLUMNS, EMULSION_ROWS)
    private val maskPixels = IntArray(EMULSION_COLUMNS * EMULSION_ROWS)
    private val innerTray = Path().apply { addRoundRect(LiquidBounds, 20f, 20f, Path.Direction.CW) }
    private val liquidReflection = RadialGradient(
        75f, 44f, 290f,
        intArrayOf(0x2ce67754, 0x08e67754, 0x0d0c0614),
        floatArrayOf(0f, 0.48f, 1f),
        Shader.TileMode.CLAMP,
    )
    private val stockShade = LinearGradient(
        72f, 62f, 288f, 326f, 0xffedcdb4.toInt(), 0xffbda096.toInt(), Shader.TileMode.CLAMP,
    )
    private val wave = Path()
    private val curlEdge = Path()
    private val vertices = FloatArray((MeshColumns + 1) * (MeshRows + 1) * 2)
    private val paperGrain = makePaperGrain()
    private var maskFrame = -1
    private val trayTexture = createBitmap(360, 404).also {
        drawTray(Canvas(it))
    }
    private val liftShine = LinearGradient(
        70f, 330f, 269f, 85f, intArrayOf(0x54052b33, 0x00000000, 0x58ffe6c2), null, Shader.TileMode.CLAMP,
    )

    fun draw(canvas: Canvas, motion: DarkroomMotion, frame: Int) {
        canvas.drawBitmap(bench, 0f, 0f, filtered)
        canvas.withRotation(motion.tilt.x * 2.5f, 180f, 202f) {
            scale(1f, 1f - abs(motion.tilt.y) * 0.021f, 180f, 202f)
            drawBitmap(trayTexture, 0f, 0f, filtered)
            if (motion.lift == 0f) drawUnderwaterPrint(this, motion, frame)
            drawLiquid(this, motion)
        }
        if (motion.lift > 0f) {
            drawDrips(canvas, motion)
            drawLiftedPrint(canvas, motion.lift)
        }
    }

    private fun drawTray(canvas: Canvas) {
        for (index in 0 until 7) {
            val expansion = 2f + index * 2.4f
            brush.color = 0x18050004
            canvas.drawRoundRect(
                22f - expansion, 22f + expansion, 338f + expansion, 373f + expansion,
                33f + expansion, 33f + expansion, brush,
            )
        }

        val outer = RectF(18f, 19f, 342f, 374f)
        gradient(canvas, outer, 32f, 0xff6e4137.toInt(), 0xff200e16.toInt())
        rounded(canvas, RectF(19f, 20f, 341f, 369f), 31f, 0xff34151b.toInt())
        gradient(canvas, RectF(21f, 21f, 339f, 363f), 29f, 0xffac7663.toInt(), 0xff592830.toInt())
        gradient(canvas, RectF(24f, 24f, 336f, 359f), 27f, 0xff53272b.toInt(), 0xff7d443d.toInt())

        val ridge = RectF(32f, 32f, 328f, 351f)
        gradient(canvas, ridge, 25f, 0xffc18b70.toInt(), 0xff482027.toInt())
        gradient(canvas, RectF(34f, 34f, 326f, 348f), 23f, 0xff3e191f.toInt(), 0xff9f6251.toInt())
        gradient(canvas, LiquidBounds, 20f, 0xff190d14.toInt(), 0xff461c24.toInt())

        brush.color = 0x55e9ad82
        brush.strokeWidth = 1f
        canvas.drawLine(61f, 22f, 292f, 22f, brush)
        brush.color = 0x66440e20
        brush.strokeWidth = 1.5f
        canvas.drawLine(77f, 366f, 282f, 366f, brush)
        for (index in 0 until 10) {
            val x = 124f + index * 12f
            brush.color = 0xff3d1d24.toInt()
            canvas.drawLine(x, 356f, x + 1.5f, 361f, brush)
            brush.color = 0xffa05d4f.toInt()
            canvas.drawLine(x + 1.5f, 356f, x + 3f, 361f, brush)
        }
    }

    private fun drawUnderwaterPrint(canvas: Canvas, motion: DarkroomMotion, frame: Int) {
        rounded(canvas, RectF(73f, 67f, 288f, 331f), 4f, 0x580d0508)
        brush.alpha = 255
        brush.shader = stockShade
        canvas.drawRoundRect(PaperBounds, 1.5f, 1.5f, brush)
        brush.shader = null
        canvas.drawBitmap(paperGrain, null, PaperBounds, filtered)

        if (motion.stage == PrintStage.Ready || motion.stage == PrintStage.Lifted) {
            canvas.drawBitmap(photo, null, ImageBounds, filtered)
        } else if (motion.stage == PrintStage.Developing) {
            if (maskFrame != frame) {
                maskFrame = frame
                motion.copyEmulsionMask(maskPixels)
                maskBitmap.setPixels(maskPixels, 0, EMULSION_COLUMNS, 0, 0, EMULSION_COLUMNS, EMULSION_ROWS)
            }
            val saved = canvas.saveLayer(ImageBounds, null)
            canvas.drawBitmap(photo, null, ImageBounds, filtered)
            canvas.drawBitmap(maskBitmap, null, ImageBounds, alphaMask)
            canvas.restoreToCount(saved)
        }
    }

    private fun drawLiquid(canvas: Canvas, motion: DarkroomMotion) {
        canvas.withClip(innerTray) {
            brush.color = 0x15b62e34
            canvas.drawRect(LiquidBounds, brush)
            brush.alpha = 255
            brush.shader = liquidReflection
            canvas.drawRect(LiquidBounds, brush)
            brush.shader = null
            brush.color = 0x24ffc791
            brush.strokeWidth = 0.8f
            canvas.drawLine(58f, 42f, 179f, 42f, brush)
            canvas.drawLine(48f, 61f, 48f, 164f, brush)
            canvas.drawLine(205f, 338f, 300f, 338f, brush)
            if (motion.waveStrength > 0f) drawWave(canvas, motion)
        }
    }

    private fun drawWave(canvas: Canvas, motion: DarkroomMotion) {
        val heading = motion.direction
        for (ripple in 0 until 5) {
            wave.rewind()
            for (index in 0..48) {
                val across = (index - 24) * 0.11f
                val baseX = across * heading.y
                val baseY = -across * heading.x
                val along = -motion.waveDistance(baseX, baseY) - ripple * 0.066f
                val x = 180f + (baseX + along * heading.x) * 93f
                val y = 194f + (baseY + along * heading.y) * 117f
                if (index == 0) wave.moveTo(x, y) else wave.lineTo(x, y)
            }
            brush.style = Paint.Style.STROKE
            if (ripple == 0) {
                brush.color = 0xff74252d.toInt()
                brush.alpha = (21 * motion.waveStrength).toInt()
                brush.strokeWidth = 22f
                canvas.drawPath(wave, brush)
            }
            brush.color = 0xffffceb0.toInt()
            brush.alpha = ((113 - 20 * ripple) * motion.waveStrength).toInt()
            brush.strokeWidth = if (ripple == 0) 1.6f else 0.75f
            canvas.drawPath(wave, brush)
            brush.style = Paint.Style.FILL
        }
    }

    private fun drawLiftedPrint(canvas: Canvas, lift: Float) {
        val amount = lift.coerceIn(0f, 1f)
        canvas.withTranslation(-8f * amount, -29f * amount) {
            canvas.rotate(-7f * amount, 180f, 270f)
            for (index in 0 until 4) {
                val spread = index * 2.2f
                val shadow = RectF(
                    PaperBounds.left + 6f * amount - spread, PaperBounds.top + 21f * amount - spread,
                    PaperBounds.right + 11f * amount + spread, PaperBounds.bottom + 14f * amount + spread,
                )
                rounded(canvas, shadow, 4f + spread, (23 * amount).toInt() shl 24)
            }

            curlEdge.rewind()
            for (index in 0..32) {
                val step = (index % 8) / 8f
                val u = when (index / 8) {
                    0 -> step
                    1 -> 1f
                    2 -> 1f - step
                    else -> 0f
                }
                val v = when (index / 8) {
                    0 -> 0f
                    1 -> step
                    2 -> 1f
                    3 -> 1f - step
                    else -> 0f
                }
                val x = curlX(u, v, amount)
                val y = curlY(u, v, amount)
                if (index == 0) curlEdge.moveTo(x, y) else curlEdge.lineTo(x, y)
            }
            curlEdge.close()
            brush.color = 0xffeddfc5.toInt()
            canvas.drawPath(curlEdge, brush)

            var vertex = 0
            for (row in 0..MeshRows) {
                val v = 0.036f + row.toFloat() / MeshRows * 0.928f
                for (column in 0..MeshColumns) {
                    val u = 0.045f + column.toFloat() / MeshColumns * 0.91f
                    vertices[vertex++] = curlX(u, v, amount)
                    vertices[vertex++] = curlY(u, v, amount)
                }
            }
            canvas.drawBitmapMesh(photo, MeshColumns, MeshRows, vertices, 0, null, 0, filtered)
            brush.shader = liftShine
            brush.alpha = (amount * 255).toInt()
            canvas.drawPath(curlEdge, brush)
            brush.shader = null
        }
    }

    private fun drawDrips(canvas: Canvas, motion: DarkroomMotion) {
        for (index in 0 until 3) {
            val time = motion.dripTime - 0.13f - index * 0.16f
            if (time !in 0f..0.43f) continue
            val x = 270f - index * 21f + time * 15f
            val y = 293f + index * 5f + time * time * 278f
            val alpha = ((1f - time / 0.43f) * 181).toInt()
            brush.color = 0xffd9977d.toInt()
            brush.alpha = alpha
            canvas.drawOval(x - 1.4f, y - 2.8f, x + 1.4f, y + 2.8f, brush)
            brush.color = 0xffffe4c9.toInt()
            brush.alpha = alpha
            canvas.drawCircle(x - 0.45f, y - 1.05f, 0.55f, brush)
        }
    }

    private fun curlX(u: Float, v: Float, lift: Float): Float =
        PaperBounds.left + PaperBounds.width() * u - 23f * u * u * (1f - v) * lift

    private fun curlY(u: Float, v: Float, lift: Float): Float =
        PaperBounds.top + PaperBounds.height() * v + (27f - 46f * u * u) * (1f - v) * (1f - v) * lift

    private fun rounded(canvas: Canvas, rect: RectF, radius: Float, color: Int) {
        brush.color = color
        canvas.drawRoundRect(rect, radius, radius, brush)
    }

    private fun gradient(canvas: Canvas, rect: RectF, radius: Float, top: Int, bottom: Int) {
        brush.alpha = 255
        brush.shader = LinearGradient(rect.left, rect.top, rect.right, rect.bottom, top, bottom, Shader.TileMode.CLAMP)
        canvas.drawRoundRect(rect, radius, radius, brush)
        brush.shader = null
    }

    private companion object {
        const val MeshColumns = 12
        const val MeshRows = 12
        val LiquidBounds = RectF(39f, 40f, 321f, 344f)
        val PaperBounds = RectF(72f, 62f, 288f, 326f)
        val ImageBounds = RectF(82f, 72f, 278f, 316f)

        fun makeBench(): Bitmap {
            val bitmap = createBitmap(360, 404)
            val canvas = Canvas(bitmap)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            paint.shader = RadialGradient(
                144f, 124f, 290f, intArrayOf(0xff582c30.toInt(), 0xff291318.toInt(), 0xff170b11.toInt()),
                floatArrayOf(0f, 0.65f, 1f), Shader.TileMode.CLAMP,
            )
            canvas.drawRect(0f, 0f, 360f, 404f, paint)
            paint.shader = null

            val random = Random(834)
            for (index in 0 until 13_000) {
                val x = random.nextFloat() * 360f
                val y = random.nextFloat() * 404f
                paint.color = if (index % 2 == 0) 0xffecae92.toInt() else 0xff07030b.toInt()
                paint.alpha = random.nextInt(3, 24)
                canvas.drawRect(x, y, x + 0.35f + random.nextFloat() * 1.45f, y + 0.6f, paint)
            }
            for (index in 0 until 15) {
                val y = 24f + index * 26f + random.nextFloat() * 8f
                val glow = exp(-abs(y - 125f) / 142f)
                paint.color = 0xffc77a66.toInt()
                paint.alpha = (18f * glow).toInt()
                paint.strokeWidth = 0.65f
                canvas.drawLine(0f, y, 360f, y + 2f + sin(index.toFloat()) * 1.5f, paint)
            }
            return bitmap
        }

        fun makePaperGrain(): Bitmap {
            val random = Random(74)
            val pixels = IntArray(216 * 264) {
                val color = if (random.nextBoolean()) 0x00fff0d5 else 0x002f0f14
                color or (random.nextInt(2, 18) shl 24)
            }
            return Bitmap.createBitmap(pixels, 216, 264, Bitmap.Config.ARGB_8888)
        }
    }
}
