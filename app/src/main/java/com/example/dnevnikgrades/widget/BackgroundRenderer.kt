package com.example.dnevnikgrades.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import com.example.dnevnikgrades.data.settings.ResolvedStyle

/**
 * Фон виджета рисуется один раз в статичный Bitmap (скругление, градиент, прозрачность),
 * потому что cornerRadius в Glance/RemoteViews работает только на Android 12+.
 */
object BackgroundRenderer {
    private const val W = 480
    private const val H = 320

    private fun withAlpha(color: Int, pct: Int): Int {
        val a = (pct.coerceIn(0, 100) * 255 / 100)
        return (color and 0x00FFFFFF) or (a shl 24)
    }

    fun render(st: ResolvedStyle, cornerDp: Int, density: Float): Bitmap {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val c1 = withAlpha(st.bg1, st.alphaPct)
        val c2 = withAlpha(st.bg2, st.alphaPct)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = if (st.gradient) LinearGradient(0f, 0f, W.toFloat(), H.toFloat(), c1, c2, Shader.TileMode.CLAMP) else null
        paint.color = c1
        val r = (cornerDp * density).coerceAtMost(H / 2f)
        canvas.drawRoundRect(RectF(0f, 0f, W.toFloat(), H.toFloat()), r, r, paint)
        return bmp
    }
}
