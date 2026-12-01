package com.vezcerta.saudedigital.screens.unidades.componentes

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import org.maplibre.android.maps.Style
import kotlin.math.roundToInt

/**
 * Registra no [Style.Builder] os ícones de categorias de POIs e setas de mão única
 * usados pelas camadas de símbolo do estilo offline.
 */
internal fun Style.Builder.registrarIconesMapa(context: Context): Style.Builder {
    val density = context.resources.displayMetrics.density
    return this
        .withImage("oneway-arrow", criarSetaMaoUnica(density))
        .withImage("poi-hospital", criarBadgeCruz(density, 0xFFDC2626.toInt(), circular = true))
        .withImage("poi-pharmacy", criarBadgeCruz(density, 0xFFDC2626.toInt(), circular = false))
        .withImage("poi-shop", criarBadgeSimples(density, 0xFFAC39AC.toInt(), IconeForma.LOJA))
        .withImage("poi-bank", criarBadgeSimples(density, 0xFF734A08.toInt(), IconeForma.BANCO))
        .withImage("poi-school", criarBadgeSimples(density, 0xFF6B7014.toInt(), IconeForma.ESCOLA))
        .withImage("poi-church", criarIconeIgreja(density))
        .withImage("poi-food", criarBadgeSimples(density, 0xFFC77400.toInt(), IconeForma.COMIDA))
        .withImage("poi-transport", criarBadgeSimples(density, 0xFF0092DA.toInt(), IconeForma.TRANSPORTE))
        .withImage("poi-park", criarBadgeSimples(density, 0xFF2F7A32.toInt(), IconeForma.PARQUE))
        .withImage("poi-dot", criarPontoSimples(density, 0xFF7C3AED.toInt()))
}

private enum class IconeForma {
    LOJA,
    BANCO,
    ESCOLA,
    COMIDA,
    TRANSPORTE,
    PARQUE,
}

private fun criarSetaMaoUnica(density: Float): Bitmap {
    val w = (16f * density).roundToInt().coerceAtLeast(16)
    val h = (10f * density).roundToInt().coerceAtLeast(10)
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF4B5563.toInt()
        style = Paint.Style.FILL
    }
    val path = Path().apply {
        val cy = h / 2f
        val shaftHalf = h * 0.14f
        val headStartX = w * 0.56f
        moveTo(w * 0.08f, cy - shaftHalf)
        lineTo(headStartX, cy - shaftHalf)
        lineTo(headStartX, h * 0.14f)
        lineTo(w * 0.94f, cy)
        lineTo(headStartX, h * 0.86f)
        lineTo(headStartX, cy + shaftHalf)
        lineTo(w * 0.08f, cy + shaftHalf)
        close()
    }
    canvas.drawPath(path, paint)
    return bitmap
}

private fun criarBadgeCruz(
    density: Float,
    bgColor: Int,
    circular: Boolean,
): Bitmap {
    val size = (18f * density).roundToInt().coerceAtLeast(18)
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    desenharFundoBadge(canvas, size, density, bgColor, circular)

    val crossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }
    val c = size / 2f
    val armLen = size * 0.30f
    val armHalf = size * 0.10f
    canvas.drawRect(c - armLen, c - armHalf, c + armLen, c + armHalf, crossPaint)
    canvas.drawRect(c - armHalf, c - armLen, c + armHalf, c + armLen, crossPaint)
    return bitmap
}

private fun criarBadgeSimples(
    density: Float,
    bgColor: Int,
    forma: IconeForma,
): Bitmap {
    val size = (17f * density).roundToInt().coerceAtLeast(17)
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val isCircular = forma == IconeForma.COMIDA || forma == IconeForma.PARQUE
    desenharFundoBadge(canvas, size, density, bgColor, isCircular)

    val fgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }
    val c = size / 2f
    when (forma) {
        IconeForma.LOJA -> {
            // Sacola de compras simples
            val bag = RectF(size * 0.28f, size * 0.38f, size * 0.72f, size * 0.76f)
            canvas.drawRoundRect(bag, density, density, fgPaint)
            val handlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                style = Paint.Style.STROKE
                strokeWidth = 1.4f * density
            }
            canvas.drawArc(
                RectF(size * 0.37f, size * 0.23f, size * 0.63f, size * 0.45f),
                180f,
                180f,
                false,
                handlePaint,
            )
        }
        IconeForma.BANCO -> {
            // Cédula/edifício bancário
            val rect = RectF(size * 0.22f, size * 0.33f, size * 0.78f, size * 0.67f)
            canvas.drawRoundRect(rect, 1.5f * density, 1.5f * density, fgPaint)
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = bgColor
                style = Paint.Style.FILL
            }
            canvas.drawCircle(c, c, size * 0.11f, dotPaint)
        }
        IconeForma.ESCOLA -> {
            // Capelo acadêmico
            val diamond = Path().apply {
                moveTo(c, size * 0.26f)
                lineTo(size * 0.80f, size * 0.46f)
                lineTo(c, size * 0.64f)
                lineTo(size * 0.20f, size * 0.46f)
                close()
            }
            canvas.drawPath(diamond, fgPaint)
            canvas.drawRect(size * 0.34f, size * 0.58f, size * 0.66f, size * 0.72f, fgPaint)
        }
        IconeForma.COMIDA -> {
            canvas.drawCircle(c, c, size * 0.20f, fgPaint)
        }
        IconeForma.TRANSPORTE -> {
            val body = RectF(size * 0.28f, size * 0.24f, size * 0.72f, size * 0.72f)
            canvas.drawRoundRect(body, 2f * density, 2f * density, fgPaint)
            val winPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = bgColor
                style = Paint.Style.FILL
            }
            canvas.drawRect(size * 0.34f, size * 0.31f, size * 0.66f, size * 0.49f, winPaint)
        }
        IconeForma.PARQUE -> {
            val tree = Path().apply {
                moveTo(c, size * 0.22f)
                lineTo(size * 0.74f, size * 0.64f)
                lineTo(size * 0.26f, size * 0.64f)
                close()
            }
            canvas.drawPath(tree, fgPaint)
            canvas.drawRect(c - size * 0.06f, size * 0.64f, c + size * 0.06f, size * 0.78f, fgPaint)
        }
    }
    return bitmap
}

private fun criarIconeIgreja(density: Float): Bitmap {
    val size = (16f * density).roundToInt().coerceAtLeast(16)
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 2.6f * density
        strokeJoin = Paint.Join.ROUND
    }
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF374151.toInt()
        style = Paint.Style.FILL
    }
    val c = size / 2f
    val vHalf = size * 0.09f
    val hBar = RectF(size * 0.26f, size * 0.32f, size * 0.74f, size * 0.32f + vHalf * 2f)
    val vBar = RectF(c - vHalf, size * 0.14f, c + vHalf, size * 0.86f)
    canvas.drawRect(hBar, haloPaint)
    canvas.drawRect(vBar, haloPaint)
    canvas.drawRect(hBar, fillPaint)
    canvas.drawRect(vBar, fillPaint)
    return bitmap
}

private fun criarPontoSimples(density: Float, color: Int): Bitmap {
    val size = (8f * density).roundToInt().coerceAtLeast(8)
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val c = size / 2f
    val radius = size * 0.36f
    val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }
    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.FILL
    }
    canvas.drawCircle(c, c, radius + 0.9f * density, border)
    canvas.drawCircle(c, c, radius, fill)
    return bitmap
}

private fun desenharFundoBadge(
    canvas: Canvas,
    size: Int,
    density: Float,
    bgColor: Int,
    circular: Boolean,
) {
    val pad = 1.2f * density
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = bgColor
        style = Paint.Style.FILL
    }
    if (circular) {
        val c = size / 2f
        val r = (size / 2f) - pad
        canvas.drawCircle(c, c, r + 0.8f * density, borderPaint)
        canvas.drawCircle(c, c, r, fillPaint)
    } else {
        val outer = RectF(pad * 0.5f, pad * 0.5f, size - pad * 0.5f, size - pad * 0.5f)
        val inner = RectF(pad, pad, size - pad, size - pad)
        val corner = 3.5f * density
        canvas.drawRoundRect(outer, corner + 0.5f * density, corner + 0.5f * density, borderPaint)
        canvas.drawRoundRect(inner, corner, corner, fillPaint)
    }
}
