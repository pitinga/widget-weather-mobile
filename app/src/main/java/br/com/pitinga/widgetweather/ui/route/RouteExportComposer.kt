package br.com.pitinga.widgetweather.ui.route

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import br.com.pitinga.widgetweather.model.PlannedRoute
import br.com.pitinga.widgetweather.model.RouteConfig
import br.com.pitinga.widgetweather.route.RouteSummaryFormatter
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Composites a shareable high-contrast PNG card matching the reference road-map layout:
 * floating header card + map snapshot (including callout overlays) + footer summary/legend/OSM attribution.
 */
object RouteExportComposer {

    private const val MAX_EXPORT_WIDTH_PX = 1080
    private const val EXPORT_DIR = "shared_routes"
    private const val EXPORT_FILE = "rota_clima_export.png"

    fun composeAndSave(
        context: Context,
        mapBitmap: Bitmap,
        overlayBitmap: Bitmap?,
        route: PlannedRoute,
        config: RouteConfig,
        isBestWindow: Boolean
    ): Result<Uri> = runCatching {
        val scale = min(1f, MAX_EXPORT_WIDTH_PX.toFloat() / mapBitmap.width.coerceAtLeast(1))
        val outW = (mapBitmap.width * scale).roundToInt().coerceAtLeast(640)
        val mapH = (mapBitmap.height * scale).roundToInt().coerceAtLeast(640)
        val dp = outW / 390f

        val headerText = "MAPA RODOVIÁRIO: ${route.strategy.title.uppercase()}"
        val windowSuffix = if (isBestWindow) " - Melhor Janela" else ""
        val kmText = "~${route.geometry.distanceKm.roundToInt()} km"
        val subHeader = "$kmText • ${route.dayLabel}$windowSuffix • ${route.geometry.source.label}"

        val durationText = RouteSummaryFormatter.formatDuration(route.geometry.durationMinutes)
        val statsText = "$kmText • $durationText de viagem"
        val chainText = "Rota: ${RouteSummaryFormatter.formatRouteChain(route.stops, config.isRoundTrip)}"
        val summaryText = route.summaryText
        val warningText = buildWarningLine(route)
        val legendText = "Legenda: ━ Rota  •  📍 Parada  •  🟢 Origem/Retorno  •  © OpenStreetMap • OpenFreeMap"

        val pad = (16f * dp).roundToInt()
        val headerH = (74f * dp).roundToInt()

        val textAreaW = (outW - pad * 4).coerceAtLeast(240)
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 15.5f * dp
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = 11.5f * dp
        }
        val warnPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B45309")
            textSize = 10.5f * dp
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val legendPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 9.5f * dp
        }

        val statsLayout = staticLayout(statsText, titlePaint, textAreaW)
        val chainLayout = staticLayout(chainText, bodyPaint, textAreaW)
        val summaryLayout = staticLayout(summaryText, bodyPaint, textAreaW)
        val warningLayout = warningText?.let { staticLayout(it, warnPaint, textAreaW) }
        val legendLayout = staticLayout(legendText, legendPaint, textAreaW)

        val footerInnerH = statsLayout.height + chainLayout.height + summaryLayout.height +
            (warningLayout?.height ?: 0) + legendLayout.height + (34f * dp).roundToInt()
        val footerH = footerInnerH + pad * 2
        val totalH = headerH + mapH + footerH

        val output = Bitmap.createBitmap(outW, totalH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        try {
            canvas.drawColor(Color.parseColor("#E5E7EB"))

            // Header panel
            val headerCard = RectF(pad * 0.6f, pad * 0.6f, outW - pad * 0.6f, headerH - pad * 0.3f)
            drawWhiteCard(canvas, headerCard, 14f * dp)
            val hTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = 17f * dp
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val hSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#475569")
                textSize = 11.5f * dp
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(headerText, outW / 2f, headerCard.top + 26f * dp, hTitlePaint)
            canvas.drawText(subHeader, outW / 2f, headerCard.top + 46f * dp, hSubPaint)

            // Map snapshot + callout overlay
            val mapRect = RectF(0f, headerH.toFloat(), outW.toFloat(), (headerH + mapH).toFloat())
            canvas.drawBitmap(mapBitmap, null, mapRect, Paint(Paint.FILTER_BITMAP_FLAG))
            if (overlayBitmap != null && !overlayBitmap.isRecycled) {
                canvas.drawBitmap(overlayBitmap, null, mapRect, Paint(Paint.FILTER_BITMAP_FLAG))
            }

            // Footer panel
            val footerTop = (headerH + mapH).toFloat() + pad * 0.5f
            val footerCard = RectF(pad * 0.6f, footerTop, outW - pad * 0.6f, totalH - pad * 0.6f)
            drawWhiteCard(canvas, footerCard, 14f * dp)

            var y = footerCard.top + pad * 0.9f
            val x = footerCard.left + pad.toFloat()
            y = drawLayout(canvas, statsLayout, x, y) + 6f * dp
            y = drawLayout(canvas, chainLayout, x, y) + 5f * dp
            y = drawLayout(canvas, summaryLayout, x, y) + 5f * dp
            if (warningLayout != null) {
                y = drawLayout(canvas, warningLayout, x, y) + 5f * dp
            }
            drawLayout(canvas, legendLayout, x, y)

            val outDir = File(context.cacheDir, EXPORT_DIR).apply { mkdirs() }
            val outFile = File(outDir, EXPORT_FILE)
            FileOutputStream(outFile).use { fos ->
                output.compress(Bitmap.CompressFormat.PNG, 95, fos)
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        } finally {
            output.recycle()
        }
    }

    fun shareImage(context: Context, uri: Uri, title: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Compartilhar mapa da rota"))
    }

    private fun buildWarningLine(route: PlannedRoute): String? {
        val parts = mutableListOf<String>()
        if (!route.relaxedWeatherWarning.isNullOrBlank()) parts.add("⚠ ${route.relaxedWeatherWarning}")
        if (route.geometry.blockedProximityWarnings.isNotEmpty()) {
            parts.add("⚠ Traçado próximo de: ${route.geometry.blockedProximityWarnings.joinToString(", ")}")
        }
        return if (parts.isEmpty()) null else parts.joinToString(" • ")
    }

    private fun drawWhiteCard(canvas: Canvas, rect: RectF, radius: Float) {
        val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#22000000")
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(
            RectF(rect.left, rect.top + 2f, rect.right, rect.bottom + 3f),
            radius,
            radius,
            shadow
        )
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(rect, radius, radius, fill)
    }

    private fun staticLayout(text: String, paint: TextPaint, width: Int): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(2f, 1.05f)
            .build()

    private fun drawLayout(canvas: Canvas, layout: StaticLayout, x: Float, y: Float): Float {
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
        return y + layout.height
    }
}
