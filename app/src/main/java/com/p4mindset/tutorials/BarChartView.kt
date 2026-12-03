package com.p4mindset.tutorials

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat

/** Grouped bars (two series) per label; colours come from resources so dark mode works. */
class BarChartView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {

    private var labels: List<String> = emptyList()
    private var a: DoubleArray = DoubleArray(0)
    private var b: DoubleArray = DoubleArray(0)
    private val pa = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ContextCompat.getColor(context, R.color.success_green) }
    private val pb = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ContextCompat.getColor(context, R.color.error_red) }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.secondaryTextColor)
        textSize = 11f * resources.displayMetrics.scaledDensity
        textAlign = Paint.Align.CENTER
    }
    private val axis = Paint().apply { color = ContextCompat.getColor(context, R.color.divider); strokeWidth = 2f }

    fun setData(labels: List<String>, first: DoubleArray, second: DoubleArray) {
        this.labels = labels; a = first; b = second
        invalidate()
    }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        if (labels.isEmpty()) return
        val left = 8f; val bottom = height - text.textSize * 1.6f; val top = text.textSize * 1.6f
        val groupW = (width - 2 * left) / labels.size
        val barW = groupW * 0.34f
        val max = maxOf(a.maxOrNull() ?: 0.0, b.maxOrNull() ?: 0.0).takeIf { it > 0 } ?: 1.0
        c.drawText("max " + String.format(java.util.Locale("en", "IN"), "%,.0f", max), width / 2f, text.textSize, text)
        c.drawLine(left, bottom, width - left, bottom, axis)
        labels.forEachIndexed { i, l ->
            val x = left + i * groupW + groupW * 0.12f
            val ha = (a[i] / max * (bottom - top)).toFloat()
            val hb = (b[i] / max * (bottom - top)).toFloat()
            c.drawRect(x, bottom - ha, x + barW, bottom, pa)
            c.drawRect(x + barW, bottom - hb, x + 2 * barW, bottom, pb)
            c.drawText(l, left + i * groupW + groupW / 2, bottom + text.textSize * 1.2f, text)
        }
    }
}
