package br.com.pitinga.widgetweather.ui.route

import android.annotation.SuppressLint
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.util.Base64
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import br.com.pitinga.widgetweather.R
import br.com.pitinga.widgetweather.data.RouteConfigStore
import br.com.pitinga.widgetweather.data.RouteRepository
import br.com.pitinga.widgetweather.model.CityDayWeather
import br.com.pitinga.widgetweather.model.DayRouteBundle
import br.com.pitinga.widgetweather.model.Municipality
import br.com.pitinga.widgetweather.model.PlannedRoute
import br.com.pitinga.widgetweather.model.RouteConfig
import br.com.pitinga.widgetweather.model.RouteGeometrySource
import br.com.pitinga.widgetweather.model.RoutePlanResult
import br.com.pitinga.widgetweather.route.LabelPlacementSolver
import br.com.pitinga.widgetweather.route.RouteSummaryFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

/**
 * Interactive vector road-route viewer powered by a hardened Android [WebView] hosting
 * bundled offline MapLibre GL JS 5.1.0 (BSD-3-Clause) and OpenFreeMap Liberty/Fiord styles.
 *
 * Floating white weather callout cards stay in native Android views driven by
 * [LabelPlacementSolver] so emojis stay razor-sharp, cards are tappable for details/blocking,
 * and PNG snapshot exports are WYSIWYG.
 */
class RouteMapActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var calloutOverlay: FrameLayout
    private lateinit var topOverlay: LinearLayout
    private lateinit var bottomOverlay: LinearLayout
    private lateinit var chipsContainer: LinearLayout
    private lateinit var loadingOverlay: LinearLayout
    private lateinit var tvLoading: TextView
    private lateinit var tvTitle: TextView
    private lateinit var tvSubtitle: TextView
    private lateinit var tvWarning: TextView
    private lateinit var tvFooterStats: TextView
    private lateinit var tvFooterChain: TextView
    private lateinit var tvFooterSummary: TextView
    private lateinit var btnToggleTheme: Button

    private lateinit var routeRepository: RouteRepository
    private lateinit var configStore: RouteConfigStore
    private lateinit var catalog: List<Municipality>
    private lateinit var currentConfig: RouteConfig

    private var planResult: RoutePlanResult? = null
    private var activeDayIndex: Int = 0
    private var activeRouteIndex: Int = 0
    private var isDarkTheme: Boolean = false
    private var mapReady: Boolean = false
    private var shouldRefitCamera: Boolean = true

    private val calloutViews = mutableMapOf<Int, Pair<View, CityDayWeather>>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_route_map)

        webView = findViewById(R.id.map_web_view)
        calloutOverlay = findViewById(R.id.callout_overlay)
        topOverlay = findViewById(R.id.map_top_overlay)
        bottomOverlay = findViewById(R.id.map_bottom_overlay)
        chipsContainer = findViewById(R.id.chips_container)
        loadingOverlay = findViewById(R.id.map_loading_overlay)
        tvLoading = findViewById(R.id.tv_map_loading)
        tvTitle = findViewById(R.id.tv_map_title)
        tvSubtitle = findViewById(R.id.tv_map_subtitle)
        tvWarning = findViewById(R.id.tv_map_warning)
        tvFooterStats = findViewById(R.id.tv_footer_stats)
        tvFooterChain = findViewById(R.id.tv_footer_chain)
        tvFooterSummary = findViewById(R.id.tv_footer_summary)
        btnToggleTheme = findViewById(R.id.btn_toggle_map_theme)

        val baseTopPad = topOverlay.paddingTop
        val baseBottomPad = bottomOverlay.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.route_map_root)) { _, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            topOverlay.setPadding(
                topOverlay.paddingLeft,
                baseTopPad + bars.top,
                topOverlay.paddingRight,
                topOverlay.paddingBottom
            )
            bottomOverlay.setPadding(
                bottomOverlay.paddingLeft,
                bottomOverlay.paddingTop,
                bottomOverlay.paddingRight,
                baseBottomPad + bars.bottom
            )
            insets
        }

        routeRepository = RouteRepository(this)
        configStore = RouteConfigStore(this)

        findViewById<ImageButton>(R.id.btn_map_back).setOnClickListener { finish() }
        btnToggleTheme.setOnClickListener { toggleBasemapStyle() }
        findViewById<Button>(R.id.btn_fit_bounds).setOnClickListener { fitCameraToActiveRoute() }
        findViewById<Button>(R.id.btn_open_maps).setOnClickListener {
            val route = currentRoute() ?: return@setOnClickListener
            ExternalNavigationLauncher.openRouteInMaps(this, route, currentConfig)
        }
        findViewById<Button>(R.id.btn_share_route).setOnClickListener {
            requestExportSnapshot()
        }

        setupHardenedWebView()
        webView.loadUrl(VIRTUAL_MAP_URL)

        lifecycleScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                val cat = routeRepository.loadCatalog()
                val cfg = configStore.loadConfig(cat)
                cat to cfg
            }
            catalog = loaded.first
            currentConfig = loaded.second
            generatePlanAndRender()
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupHardenedWebView() {
        webView.setLayerType(View.LAYER_TYPE_HARDWARE, null)
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            setSupportZoom(false)
            builtInZoomControls = false
            displayZoomControls = false
            userAgentString = "$userAgentString rota-clima-rs/1.1.0-dev"
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?
            ): WebResourceResponse? {
                val uri = request?.url ?: return null
                if (!uri.scheme.equals("https", ignoreCase = true)) return null
                if (!uri.host.equals(VIRTUAL_HOST, ignoreCase = true)) return null
                val path = uri.path.orEmpty()
                if (!path.startsWith(VIRTUAL_ASSET_PREFIX) || path.contains("..")) {
                    return WebResourceResponse("text/plain", "UTF-8", 403, "Forbidden", emptyMap(), null)
                }
                val fileName = path.removePrefix(VIRTUAL_ASSET_PREFIX)
                val mime = ALLOWED_LOCAL_ASSETS[fileName]
                    ?: return WebResourceResponse("text/plain", "UTF-8", 404, "Not Found", emptyMap(), null)
                return runCatching {
                    val stream = assets.open("maplibre/$fileName")
                    WebResourceResponse(mime, "UTF-8", stream)
                }.getOrNull()
            }

            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val host = request?.url?.host.orEmpty()
                // Block top-level navigation away from the bundled local map host.
                return !host.equals(VIRTUAL_HOST, ignoreCase = true)
            }
        }

        webView.addJavascriptInterface(MapBridge(), "AndroidBridge")
    }

    private inner class MapBridge {
        @JavascriptInterface
        fun onMapReady() {
            runOnUiThread {
                mapReady = true
                pushActiveRouteToWebView()
            }
        }

        @JavascriptInterface
        fun onProjectedPoints(json: String) {
            runOnUiThread {
                applyProjectedCalloutPositions(json)
            }
        }

        @JavascriptInterface
        fun onSnapshotReady(dataUrl: String) {
            val route = currentRoute() ?: return
            val bundle = currentBundle() ?: return
            runOnUiThread {
                handleSnapshotDataUrl(dataUrl, route, bundle)
            }
        }

        @JavascriptInterface
        fun onSnapshotError(message: String) {
            runOnUiThread {
                Toast.makeText(
                    this@RouteMapActivity,
                    "Erro ao capturar mapa: $message",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun toggleBasemapStyle() {
        isDarkTheme = !isDarkTheme
        btnToggleTheme.text = if (isDarkTheme) "Claro" else "Escuro"
        shouldRefitCamera = false
        val url = if (isDarkTheme) STYLE_FIORD else STYLE_LIBERTY
        webView.evaluateJavascript("window.setBasemapStyle(${JSONObject.quote(url)});", null)
    }

    private fun generatePlanAndRender() {
        loadingOverlay.visibility = View.VISIBLE
        tvLoading.text = "Analisando clima e rodovias..."
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                routeRepository.generatePlan(currentConfig)
            }
            loadingOverlay.visibility = View.GONE
            result.onSuccess { plan ->
                planResult = plan
                val bestDayIdx = plan.dayBundles.indexOfFirst { it.isBestWindow }.coerceAtLeast(0)
                activeDayIndex = bestDayIdx
                activeRouteIndex = 0
                shouldRefitCamera = true
                renderChips()
                renderActiveRoute()
            }.onFailure { err ->
                Toast.makeText(
                    this@RouteMapActivity,
                    err.message ?: "Falha ao calcular rotas",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun currentBundle(): DayRouteBundle? =
        planResult?.dayBundles?.getOrNull(activeDayIndex)

    private fun currentRoute(): PlannedRoute? =
        currentBundle()?.routes?.getOrNull(activeRouteIndex)

    private fun renderChips() {
        chipsContainer.removeAllViews()
        val plan = planResult ?: return

        plan.dayBundles.forEachIndexed { idx, bundle ->
            val selected = idx == activeDayIndex
            val star = if (bundle.isBestWindow) "★ " else ""
            val chip = createChipButton("$star${bundle.dayLabel.substringBefore(" ")}", selected, isDay = true) {
                if (activeDayIndex != idx) {
                    activeDayIndex = idx
                    activeRouteIndex = 0
                    shouldRefitCamera = true
                    renderChips()
                    renderActiveRoute()
                }
            }
            chipsContainer.addView(chip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(36)).apply {
                marginEnd = dp(6)
            })
        }

        val bundle = currentBundle() ?: return
        if (bundle.routes.size > 1) {
            val sep = View(this).apply {
                setBackgroundColor(Color.parseColor("#94A3B8"))
            }
            chipsContainer.addView(sep, LinearLayout.LayoutParams(dp(1), dp(22)).apply {
                marginEnd = dp(6)
            })

            bundle.routes.forEachIndexed { rIdx, route ->
                val selected = rIdx == activeRouteIndex
                val chip = createChipButton(route.strategy.title.removePrefix("Rota "), selected, isDay = false) {
                    selectAlternativeRoute(rIdx)
                }
                chipsContainer.addView(chip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(36)).apply {
                    marginEnd = dp(6)
                })
            }
        }
    }

    private fun selectAlternativeRoute(routeIdx: Int) {
        if (routeIdx == activeRouteIndex) return
        activeRouteIndex = routeIdx
        shouldRefitCamera = true
        renderChips()
        val route = currentRoute() ?: return
        if (route.geometry.source == RouteGeometrySource.HAVERSINE_FALLBACK) {
            loadingOverlay.visibility = View.VISIBLE
            tvLoading.text = "Traçando rodovias reais..."
            lifecycleScope.launch {
                val enriched = withContext(Dispatchers.IO) {
                    routeRepository.enrichRouteGeometry(route, currentConfig)
                }
                loadingOverlay.visibility = View.GONE
                replaceRouteAt(activeDayIndex, activeRouteIndex, enriched)
                renderActiveRoute()
            }
        } else {
            renderActiveRoute()
        }
    }

    private fun replaceRouteAt(dayIdx: Int, routeIdx: Int, updated: PlannedRoute) {
        val plan = planResult ?: return
        val bundles = plan.dayBundles.toMutableList()
        val bundle = bundles.getOrNull(dayIdx) ?: return
        val routes = bundle.routes.toMutableList()
        if (routeIdx !in routes.indices) return
        routes[routeIdx] = updated
        bundles[dayIdx] = bundle.copy(routes = routes)
        planResult = plan.copy(dayBundles = bundles)
    }

    private fun createChipButton(
        text: String,
        selected: Boolean,
        isDay: Boolean,
        onClick: () -> Unit
    ): Button = Button(this).apply {
        this.text = text
        isAllCaps = false
        textSize = 11.5f
        typeface = if (selected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        minWidth = 0
        minimumWidth = 0
        minHeight = 0
        minimumHeight = 0
        setPadding(dp(12), dp(2), dp(12), dp(2))
        val activeColor = if (isDay) Color.parseColor("#2563EB") else Color.parseColor("#F97316")
        backgroundTintList = ColorStateList.valueOf(
            if (selected) activeColor else Color.parseColor("#E6FFFFFF")
        )
        setTextColor(if (selected) Color.WHITE else Color.parseColor("#0F172A"))
        setOnClickListener { onClick() }
    }

    private fun renderActiveRoute() {
        val bundle = currentBundle() ?: return
        val route = currentRoute() ?: return

        val km = route.geometry.distanceKm.roundToInt()
        val dur = RouteSummaryFormatter.formatDuration(route.geometry.durationMinutes)
        val bestTag = if (bundle.isBestWindow) " - Melhor Janela" else ""

        tvTitle.text = "MAPA RODOVIÁRIO: ${route.strategy.title.uppercase()}"
        tvSubtitle.text = "~$km km • ${route.dayLabel}$bestTag • ${route.geometry.source.label}"
        tvFooterStats.text = "~$km km • $dur de viagem"
        tvFooterChain.text = "Rota: ${RouteSummaryFormatter.formatRouteChain(route.stops, currentConfig.isRoundTrip)}"
        tvFooterSummary.text = route.summaryText

        val warnings = mutableListOf<String>()
        route.relaxedWeatherWarning?.let { warnings.add("⚠ $it") }
        if (route.geometry.blockedProximityWarnings.isNotEmpty()) {
            warnings.add("⚠ Próximo de cidade bloqueada: ${route.geometry.blockedProximityWarnings.joinToString(", ")}")
        }
        if (warnings.isEmpty()) {
            tvWarning.visibility = View.GONE
        } else {
            tvWarning.visibility = View.VISIBLE
            tvWarning.text = warnings.joinToString(" • ")
        }

        rebuildCalloutViews(route)
        if (mapReady) {
            pushActiveRouteToWebView()
        }
    }

    private fun pushActiveRouteToWebView() {
        val plan = planResult ?: return
        val route = currentRoute() ?: return

        val regionArr = JSONArray()
        plan.regionPolygon.forEach { p ->
            regionArr.put(JSONArray().put(p.longitude).put(p.latitude))
        }

        val routeArr = JSONArray()
        route.geometry.coordinates.forEach { p ->
            routeArr.put(JSONArray().put(p.longitude).put(p.latitude))
        }

        val stopsArr = JSONArray()
        route.stops.forEachIndexed { idx, stop ->
            val isEndpoint = idx == 0 || (!currentConfig.isRoundTrip && idx == route.stops.lastIndex)
            stopsArr.put(
                JSONObject()
                    .put("id", stop.municipality.ibgeId.toString())
                    .put("lon", stop.municipality.longitude)
                    .put("lat", stop.municipality.latitude)
                    .put("isEndpoint", isEndpoint)
            )
        }

        val blockedArr = JSONArray()
        if (::catalog.isInitialized) {
            catalog.filter { it.ibgeId in currentConfig.blockedIbgeIds }.forEach { b ->
                blockedArr.put(JSONArray().put(b.longitude).put(b.latitude))
            }
        }

        val density = resources.displayMetrics.density.coerceAtLeast(1f)
        val padTopCss = ((topOverlay.height / density) + 28f).roundToInt().coerceAtLeast(130)
        val padBottomCss = ((bottomOverlay.height / density) + 28f).roundToInt().coerceAtLeast(165)

        val payload = JSONObject()
            .put("region", regionArr)
            .put("route", routeArr)
            .put("stops", stopsArr)
            .put("blocked", blockedArr)
            .put("fitBounds", shouldRefitCamera)
            .put("padTop", padTopCss)
            .put("padBottom", padBottomCss)
            .put("padSide", 48)

        shouldRefitCamera = false
        webView.evaluateJavascript("window.renderRouteData($payload);", null)
    }

    private fun fitCameraToActiveRoute() {
        val density = resources.displayMetrics.density.coerceAtLeast(1f)
        val padTopCss = ((topOverlay.height / density) + 28f).roundToInt().coerceAtLeast(130)
        val padBottomCss = ((bottomOverlay.height / density) + 28f).roundToInt().coerceAtLeast(165)
        webView.evaluateJavascript("window.fitToRoute($padTopCss, $padBottomCss, 48);", null)
    }

    private fun rebuildCalloutViews(route: PlannedRoute) {
        calloutOverlay.removeAllViews()
        calloutViews.clear()

        for ((idx, stop) in route.stops.withIndex()) {
            val isOrigin = idx == 0
            val suffix = when {
                isOrigin && currentConfig.isRoundTrip -> "\n(Origem/Retorno)"
                isOrigin -> "\n(Origem)"
                else -> ""
            }
            val tempText = "${stop.forecast.weatherEmoji.ifBlank { "🌤️" }} ${stop.forecast.minTemp}° / ${stop.forecast.maxTemp}°C"

            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = getDrawable(R.drawable.bg_callout_light)
                elevation = 3f * resources.displayMetrics.density
                setPadding(dp(7), dp(4), dp(7), dp(4))
                setOnClickListener { showStopDetailDialog(stop, isOrigin) }
            }
            val tvName = TextView(this).apply {
                text = "${stop.municipality.name}$suffix"
                setTextColor(Color.parseColor("#0F172A"))
                textSize = 10f
                typeface = Typeface.DEFAULT_BOLD
                maxLines = 2
            }
            val tvTemp = TextView(this).apply {
                text = tempText
                setTextColor(Color.parseColor("#334155"))
                textSize = 9.5f
                maxLines = 1
            }
            card.addView(tvName)
            card.addView(tvTemp)
            card.measure(
                View.MeasureSpec.makeMeasureSpec(dp(140), View.MeasureSpec.AT_MOST),
                View.MeasureSpec.makeMeasureSpec(dp(70), View.MeasureSpec.AT_MOST)
            )
            val lp = FrameLayout.LayoutParams(card.measuredWidth, card.measuredHeight).apply {
                gravity = Gravity.TOP or Gravity.START
            }
            calloutOverlay.addView(card, lp)
            calloutViews[stop.municipality.ibgeId] = card to stop
        }
    }

    private fun applyProjectedCalloutPositions(json: String) {
        if (calloutViews.isEmpty() || calloutOverlay.width <= 0 || calloutOverlay.height <= 0) return
        val density = resources.displayMetrics.density

        val root = runCatching { JSONObject(json) }.getOrNull() ?: return
        val stopsArr = root.optJSONArray("stops") ?: return
        val items = mutableListOf<LabelPlacementSolver.LabelItem>()

        for (i in 0 until stopsArr.length()) {
            val obj = stopsArr.getJSONObject(i)
            val idStr = obj.getString("id")
            val id = idStr.toIntOrNull() ?: continue
            val view = calloutViews[id]?.first ?: continue
            val xPx = obj.getDouble("x").toFloat() * density
            val yPx = obj.getDouble("y").toFloat() * density
            items.add(
                LabelPlacementSolver.LabelItem(
                    id = idStr,
                    anchor = LabelPlacementSolver.ScreenPoint(xPx, yPx),
                    width = view.measuredWidth.toFloat().coerceAtLeast(60f),
                    height = view.measuredHeight.toFloat().coerceAtLeast(32f),
                    priority = if (id == currentConfig.origin.ibgeId) 10 else 1
                )
            )
        }

        val routeScreenPoints = mutableListOf<LabelPlacementSolver.ScreenPoint>()
        val routeArr = root.optJSONArray("route")
        if (routeArr != null) {
            for (i in 0 until routeArr.length()) {
                val pt = routeArr.getJSONArray(i)
                routeScreenPoints.add(
                    LabelPlacementSolver.ScreenPoint(
                        pt.getDouble(0).toFloat() * density,
                        pt.getDouble(1).toFloat() * density
                    )
                )
            }
        }

        val topSafe = topOverlay.bottom.toFloat().coerceAtLeast(dp(120).toFloat())
        val bottomSafe = (calloutOverlay.height - bottomOverlay.top).toFloat().coerceAtLeast(dp(170).toFloat())

        val placed = LabelPlacementSolver.solve(
            items = items,
            viewportWidth = calloutOverlay.width.toFloat(),
            viewportHeight = calloutOverlay.height.toFloat(),
            routePolylineScreen = routeScreenPoints,
            paddingPx = dp(8).toFloat(),
            pinOffsetPx = dp(18).toFloat(),
            topSafeMarginPx = topSafe,
            bottomSafeMarginPx = bottomSafe
        )

        for (p in placed) {
            val id = p.id.toIntOrNull() ?: continue
            val view = calloutViews[id]?.first ?: continue
            view.x = p.rect.left
            view.y = p.rect.top
        }
    }

    private fun showStopDetailDialog(stop: CityDayWeather, isEndpoint: Boolean) {
        val f = stop.forecast
        val rainText = if (f.hasRainProbability) {
            "Manhã: ${f.morningRainProbability}%  |  Tarde: ${f.afternoonRainProbability}%"
        } else {
            "Chuva indisponível"
        }
        val builder = AlertDialog.Builder(this)
            .setTitle(stop.municipality.displayLabel)
            .setMessage(
                "${f.weatherEmoji} Mín ${f.minTemp}°C / Máx ${f.maxTemp}°C\n" +
                    "Chuva: $rainText\n" +
                    "Dia: ${stop.dayLabel}"
            )
            .setPositiveButton("Fechar", null)

        val cannotBlock = isEndpoint || stop.municipality.ibgeId == currentConfig.destination.ibgeId
        if (!cannotBlock) {
            builder.setNegativeButton("Bloquear e recalcular") { _, _ ->
                currentConfig = currentConfig.copy(
                    blockedIbgeIds = currentConfig.blockedIbgeIds + stop.municipality.ibgeId
                )
                configStore.saveConfig(currentConfig)
                generatePlanAndRender()
            }
        }
        builder.show()
    }

    private fun requestExportSnapshot() {
        if (!mapReady) {
            Toast.makeText(this, "Aguarde o mapa carregar", Toast.LENGTH_SHORT).show()
            return
        }
        Toast.makeText(this, "Gerando imagem da rota...", Toast.LENGTH_SHORT).show()
        webView.evaluateJavascript("window.requestSnapshot();", null)
    }

    private fun handleSnapshotDataUrl(dataUrl: String, route: PlannedRoute, bundle: DayRouteBundle) {
        val prefix = "data:image/png;base64,"
        if (!dataUrl.startsWith(prefix)) {
            Toast.makeText(this, "Falha ao capturar imagem do mapa", Toast.LENGTH_SHORT).show()
            return
        }
        val overlayBmp = runCatching {
            Bitmap.createBitmap(
                calloutOverlay.width.coerceAtLeast(1),
                calloutOverlay.height.coerceAtLeast(1),
                Bitmap.Config.ARGB_8888
            ).also { bmp ->
                calloutOverlay.draw(Canvas(bmp))
            }
        }.getOrNull()

        lifecycleScope.launch {
            val uriResult = withContext(Dispatchers.IO) {
                var mapBitmap: Bitmap? = null
                try {
                    val rawBytes = Base64.decode(dataUrl.removePrefix(prefix), Base64.DEFAULT)
                    mapBitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
                        ?: error("Imagem do mapa inválida")
                    RouteExportComposer.composeAndSave(
                        context = this@RouteMapActivity,
                        mapBitmap = mapBitmap,
                        overlayBitmap = overlayBmp,
                        route = route,
                        config = currentConfig,
                        isBestWindow = bundle.isBestWindow
                    )
                } finally {
                    mapBitmap?.recycle()
                    overlayBmp?.recycle()
                }
            }
            uriResult.onSuccess { uri ->
                RouteExportComposer.shareImage(
                    this@RouteMapActivity,
                    uri,
                    "${route.strategy.title} — ${route.dayLabel}"
                )
            }.onFailure { err ->
                Toast.makeText(
                    this@RouteMapActivity,
                    "Erro ao exportar imagem: ${err.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        webView.removeJavascriptInterface("AndroidBridge")
        webView.loadUrl("about:blank")
        webView.destroy()
        super.onDestroy()
    }

    companion object {
        private const val VIRTUAL_HOST = "appassets.androidplatform.net"
        private const val VIRTUAL_ASSET_PREFIX = "/assets/maplibre/"
        private const val VIRTUAL_MAP_URL = "https://$VIRTUAL_HOST${VIRTUAL_ASSET_PREFIX}route_map.html"

        private val ALLOWED_LOCAL_ASSETS = mapOf(
            "route_map.html" to "text/html",
            "maplibre-gl.js" to "application/javascript",
            "maplibre-gl.css" to "text/css"
        )

        private const val STYLE_LIBERTY = "https://tiles.openfreemap.org/styles/liberty"
        private const val STYLE_FIORD = "https://tiles.openfreemap.org/styles/fiord"
    }
}
