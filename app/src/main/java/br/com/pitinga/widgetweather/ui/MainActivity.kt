package br.com.pitinga.widgetweather.ui

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import android.widget.ProgressBar
import br.com.pitinga.widgetweather.R
import br.com.pitinga.widgetweather.data.CityStore
import br.com.pitinga.widgetweather.data.WeatherRepository
import br.com.pitinga.widgetweather.data.WeatherWorker
import br.com.pitinga.widgetweather.model.AlertLevel
import br.com.pitinga.widgetweather.model.MultiDayWeatherSnapshot
import br.com.pitinga.widgetweather.model.WeatherSnapshot
import br.com.pitinga.widgetweather.model.WidgetListType
import br.com.pitinga.widgetweather.widget.SixDayWidgetProvider
import br.com.pitinga.widgetweather.widget.WeatherWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var repository: WeatherRepository
    private lateinit var cityStore: CityStore
    private lateinit var tvStatus: TextView
    private lateinit var tvActiveScopeLabel: TextView
    private lateinit var tvWidgetSummary: TextView
    private lateinit var gridContainer: LinearLayout
    private lateinit var tabWeekend: Button
    private lateinit var tabSixDay: Button
    private lateinit var btnRefresh: Button
    private lateinit var btnRefreshInterval: Button
    private lateinit var pbLoading: ProgressBar
    private lateinit var retryBar: LinearLayout
    private lateinit var tvRetryMessage: TextView

    private var activeTab: WidgetListType = WidgetListType.WEEKEND
    private var lastSignatureWeekend: String = ""
    private var lastSignatureSixDay: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_main)

        val root = findViewById<View>(R.id.main_root)
        val baseLeft = root.paddingLeft
        val baseTop = root.paddingTop
        val baseRight = root.paddingRight
        val baseBottom = root.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            v.setPadding(
                baseLeft + bars.left,
                baseTop + bars.top,
                baseRight + bars.right,
                baseBottom + bars.bottom
            )
            insets
        }

        repository = WeatherRepository(this)
        cityStore = CityStore(this)
        tvStatus = findViewById(R.id.tv_status)
        tvActiveScopeLabel = findViewById(R.id.tv_active_scope_label)
        tvWidgetSummary = findViewById(R.id.tv_widget_summary)
        gridContainer = findViewById(R.id.preview_grid_container)
        tabWeekend = findViewById(R.id.tab_weekend)
        tabSixDay = findViewById(R.id.tab_six_day)
        btnRefresh = findViewById(R.id.btn_refresh)
        btnRefreshInterval = findViewById(R.id.btn_refresh_interval)
        pbLoading = findViewById(R.id.pb_loading)
        retryBar = findViewById(R.id.retry_bar)
        tvRetryMessage = findViewById(R.id.tv_retry_message)

        val installedVersion = resolveVersionLabel()
        findViewById<TextView>(R.id.tv_app_version).text = installedVersion
        findViewById<TextView>(R.id.tv_footer_version).text = "${getString(R.string.app_name)} • $installedVersion"

        WeatherWorker.schedulePeriodic(this)
        updateRefreshIntervalLabel()

        btnRefreshInterval.setOnClickListener {
            showRefreshIntervalDialog()
        }

        tabWeekend.setOnClickListener { switchTab(WidgetListType.WEEKEND) }
        tabSixDay.setOnClickListener { switchTab(WidgetListType.SIX_DAY) }

        findViewById<Button>(R.id.btn_plan_routes).setOnClickListener {
            startActivity(Intent(this, br.com.pitinga.widgetweather.ui.route.RouteConfigActivity::class.java))
        }

        findViewById<Button>(R.id.btn_help).setOnClickListener {
            showHelpDialog()
        }

        findViewById<Button>(R.id.btn_cities).setOnClickListener {
            val intent = Intent(this, CitiesActivity::class.java).apply {
                putExtra(CitiesActivity.EXTRA_LIST_TYPE, activeTab.name)
            }
            startActivity(intent)
        }

        btnRefresh.setOnClickListener {
            refreshActiveTab()
        }

        findViewById<Button>(R.id.btn_retry_fetch).setOnClickListener {
            refreshActiveTab()
        }

        findViewById<Button>(R.id.btn_pin_widget).setOnClickListener {
            requestPinWidget(activeTab)
        }

        lastSignatureWeekend = signatureFor(WidgetListType.WEEKEND)
        lastSignatureSixDay = signatureFor(WidgetListType.SIX_DAY)

        applyInitialTabFromIntent(intent)
        updateTabStyles()
        updateWidgetSummary()
        renderActiveFromCacheOrFetch()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val requested = intent.getStringExtra(EXTRA_INITIAL_TAB)
            ?.let { name -> WidgetListType.entries.firstOrNull { it.name == name } }
        if (requested != null && requested != activeTab) {
            switchTab(requested)
        }
    }

    private fun applyInitialTabFromIntent(sourceIntent: Intent?) {
        val requested = sourceIntent?.getStringExtra(EXTRA_INITIAL_TAB)
            ?.let { name -> WidgetListType.entries.firstOrNull { it.name == name } }
        if (requested != null) {
            activeTab = requested
        }
    }

    override fun onResume() {
        super.onResume()
        val sigW = signatureFor(WidgetListType.WEEKEND)
        val sig6 = signatureFor(WidgetListType.SIX_DAY)
        val weekendChanged = lastSignatureWeekend.isNotEmpty() && sigW != lastSignatureWeekend
        val sixDayChanged = lastSignatureSixDay.isNotEmpty() && sig6 != lastSignatureSixDay
        lastSignatureWeekend = sigW
        lastSignatureSixDay = sig6

        updateWidgetSummary()
        updateRefreshIntervalLabel()

        if (weekendChanged || sixDayChanged) {
            WeatherWorker.enqueueRefreshNow(this)
            if (activeTab == WidgetListType.WEEKEND && weekendChanged) {
                refreshActiveTab()
            } else if (activeTab == WidgetListType.SIX_DAY && sixDayChanged) {
                refreshActiveTab()
            }
        }
    }

    private fun resolveVersionLabel(): String {
        return runCatching {
            val name = packageManager.getPackageInfo(packageName, 0).versionName
            if (name.isNullOrBlank()) "v?" else "v$name"
        }.getOrDefault("v?")
    }

    private fun updateRefreshIntervalLabel() {
        val minutes = WeatherWorker.getRefreshIntervalMinutes(this)
        val shortLabel = WeatherWorker.formatShortInterval(minutes)
        btnRefreshInterval.text = "Auto: $shortLabel ▾"
    }

    private fun showRefreshIntervalDialog() {
        val options = WeatherWorker.INTERVAL_OPTIONS
        val labels = options.map { it.second }.toTypedArray()
        val currentMinutes = WeatherWorker.getRefreshIntervalMinutes(this)
        val checkedIndex = options.indexOfFirst { it.first == currentMinutes }.coerceAtLeast(0)

        AlertDialog.Builder(this)
            .setTitle("Atualização automática")
            .setSingleChoiceItems(labels, checkedIndex) { dialog, which ->
                val (selectedMinutes, selectedLabel) = options[which]
                WeatherWorker.setRefreshIntervalMinutes(this, selectedMinutes)
                updateRefreshIntervalLabel()
                Toast.makeText(
                    this,
                    if (selectedMinutes == 0L) {
                        "Atualização automática desligada (somente manual)"
                    } else {
                        "Atualização automática: $selectedLabel"
                    },
                    Toast.LENGTH_SHORT
                ).show()
                dialog.dismiss()
            }
            .setNegativeButton("Fechar", null)
            .show()
    }

    private fun showHelpDialog() {
        val currentInterval = WeatherWorker.formatShortInterval(WeatherWorker.getRefreshIntervalMinutes(this))
        AlertDialog.Builder(this)
            .setTitle("Como funciona o Rota Clima RS (${resolveVersionLabel()})")
            .setMessage(
                "• Dois widgets independentes:\n" +
                    "  – Fim de Semana: 2 cidades por linha (mostra Sáb e Dom; aos domingos mostra só hoje).\n" +
                    "  – Próximos 6 Dias: 1 cidade por linha com previsão para 6 dias.\n\n" +
                    "• Listas separadas:\n" +
                    "  Escolha a aba acima e toque em \"Editar cidades\" para configurar somente aquele widget.\n\n" +
                    "• Cores das bordas (pela máxima do período):\n" +
                    "  – Verde: Ideal (< 25°C)\n" +
                    "  – Amarelo: Atenção (25°C a 30°C)\n" +
                    "  – Vermelho: Quente (> 30°C)\n\n" +
                    "• Probabilidade de chuva por período:\n" +
                    "  M: Manhã (06h–12h) | T: Tarde (12h–18h). O ícone do dia acompanha o maior risco diurno (06h–18h).\n\n" +
                    "• Fontes dos dados:\n" +
                    "  Previsão principal do CPTEC/INPE (60%), com ajuste fino e chance de chuva da Open-Meteo (ECMWF, GFS e ICON — 40%).\n\n" +
                    "• Atualização:\n" +
                    "  Configurada para \"$currentInterval\" (altere no rodapé) ou manual tocando em ↻ no canto inferior direito do widget."
            )
            .setPositiveButton("Entendi", null)
            .show()
    }

    private fun switchTab(type: WidgetListType) {
        if (activeTab == type) return
        activeTab = type
        retryBar.visibility = View.GONE
        updateTabStyles()
        updateWidgetSummary()
        renderActiveFromCacheOrFetch()
    }

    private fun updateWidgetSummary() {
        val count = cityStore.loadCities(activeTab).size
        if (activeTab == WidgetListType.WEEKEND) {
            tvActiveScopeLabel.text = "Gerenciando: Fim de Semana"
            tvWidgetSummary.text = "2 cidades por linha • $count na lista (16 cabem sem rolar)"
        } else {
            tvActiveScopeLabel.text = "Gerenciando: Próximos 6 Dias"
            tvWidgetSummary.text = "1 cidade por linha • $count na lista (7 cabem sem rolar)"
        }
    }

    private fun updateTabStyles() {
        val activeBg = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.primary))
        val inactiveBg = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.surface_container_high))
        val activeText = ContextCompat.getColor(this, R.color.on_primary)
        val inactiveText = ContextCompat.getColor(this, R.color.on_surface_secondary)
        if (activeTab == WidgetListType.WEEKEND) {
            tabWeekend.backgroundTintList = activeBg
            tabWeekend.setTextColor(activeText)
            tabSixDay.backgroundTintList = inactiveBg
            tabSixDay.setTextColor(inactiveText)
        } else {
            tabSixDay.backgroundTintList = activeBg
            tabSixDay.setTextColor(activeText)
            tabWeekend.backgroundTintList = inactiveBg
            tabWeekend.setTextColor(inactiveText)
        }
    }

    private fun setLoading(loading: Boolean) {
        pbLoading.visibility = if (loading) View.VISIBLE else View.INVISIBLE
        btnRefresh.isEnabled = !loading
        btnRefresh.text = if (loading) "Atualizando..." else "Atualizar"
    }

    private fun showFetchError(errorMessage: String?, hasCache: Boolean, cachedTimeMillis: Long?) {
        retryBar.visibility = View.VISIBLE
        if (hasCache && cachedTimeMillis != null) {
            val fmt = SimpleDateFormat("HH:mm", Locale("pt", "BR"))
            tvRetryMessage.text = "Sem conexão • exibindo previsão de ${fmt.format(Date(cachedTimeMillis))}"
        } else {
            tvRetryMessage.text = getString(R.string.status_error, errorMessage ?: "sem conexão")
            tvStatus.text = getString(R.string.status_error, errorMessage ?: "sem conexão")
        }
    }

    private fun renderActiveFromCacheOrFetch() {
        when (activeTab) {
            WidgetListType.WEEKEND -> {
                val cached = repository.loadCached()
                if (cached != null) renderWeekendPreview(cached) else refreshActiveTab()
            }
            WidgetListType.SIX_DAY -> {
                val cached = repository.loadCachedSixDay()
                if (cached != null) renderSixDayPreview(cached) else refreshActiveTab()
            }
        }
    }

    private fun signatureFor(type: WidgetListType): String =
        cityStore.loadCities(type).joinToString(",") { "${it.cptecId}:${it.name}" }

    private fun refreshActiveTab() {
        setLoading(true)
        retryBar.visibility = View.GONE
        tvStatus.text = getString(R.string.status_updating)
        lifecycleScope.launch {
            when (activeTab) {
                WidgetListType.WEEKEND -> {
                    val result = withContext(Dispatchers.IO) { repository.fetchAndCache() }
                    setLoading(false)
                    result.onSuccess { snapshot ->
                        renderWeekendPreview(snapshot)
                        WeatherWidgetProvider.updateAllWidgets(this@MainActivity)
                    }.onFailure { err ->
                        val cached = repository.loadCached()
                        showFetchError(err.message, cached != null, cached?.updatedAtMillis)
                    }
                }
                WidgetListType.SIX_DAY -> {
                    val result = withContext(Dispatchers.IO) { repository.fetchAndCacheSixDay() }
                    setLoading(false)
                    result.onSuccess { snapshot ->
                        renderSixDayPreview(snapshot)
                        SixDayWidgetProvider.updateAllWidgets(this@MainActivity)
                    }.onFailure { err ->
                        val cached = repository.loadCachedSixDay()
                        showFetchError(err.message, cached != null, cached?.updatedAtMillis)
                    }
                }
            }
        }
    }

    private fun requestPinWidget(type: WidgetListType) {
        val manager = AppWidgetManager.getInstance(this)
        val providerClass = if (type == WidgetListType.WEEKEND) {
            WeatherWidgetProvider::class.java
        } else {
            SixDayWidgetProvider::class.java
        }
        val provider = ComponentName(this, providerClass)
        if (manager.isRequestPinAppWidgetSupported) {
            manager.requestPinAppWidget(provider, null, null)
        } else {
            Toast.makeText(
                this,
                "Segure na tela inicial → Widgets → Clima RS",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun renderWeekendPreview(snapshot: WeatherSnapshot) {
        val fmt = SimpleDateFormat("dd/MM 'às' HH:mm", Locale("pt", "BR"))
        val dates = if (snapshot.weekendDatesLabel.isNotBlank()) " • ${snapshot.weekendDatesLabel}" else ""
        tvStatus.text = "Atualizado ${fmt.format(Date(snapshot.updatedAtMillis))}$dates"

        gridContainer.removeAllViews()
        val inflater = LayoutInflater.from(this)
        val byNumber = snapshot.forecasts.associateBy { it.city.number }
        val cities = cityStore.loadCities(WidgetListType.WEEKEND)

        var i = 0
        while (i < cities.size) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(4) }
            }

            for (col in 0..1) {
                val city = cities.getOrNull(i + col)
                if (city == null) {
                    val spacer = View(this).apply {
                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                            marginStart = dp(2)
                        }
                    }
                    row.addView(spacer)
                    continue
                }
                val cardView = inflater.inflate(R.layout.widget_city_card, row, false)
                val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    if (col == 0) marginEnd = dp(2) else marginStart = dp(2)
                }
                cardView.layoutParams = lp

                val forecast = byNumber[city.number]
                cardView.findViewById<TextView>(R.id.tv_city_name).text = city.name
                if (forecast != null) {
                    val (bgRes, colorHex) = alertStyle(forecast.alertLevel)
                    cardView.findViewById<LinearLayout>(R.id.card_container).setBackgroundResource(bgRes)
                    cardView.findViewById<TextView>(R.id.tv_badge).apply {
                        text = forecast.headerBadge
                        setTextColor(Color.parseColor(colorHex))
                    }
                    val satBlock = cardView.findViewById<View>(R.id.sat_block)
                    val divider = cardView.findViewById<View>(R.id.day_divider)
                    val sunLabel = cardView.findViewById<TextView>(R.id.tv_sun_label)
                    if (forecast.isSundayOnly) {
                        satBlock.visibility = View.GONE
                        divider.visibility = View.GONE
                        sunLabel.text = "Domingo (Hoje)"
                    } else {
                        satBlock.visibility = View.VISIBLE
                        divider.visibility = View.VISIBLE
                        sunLabel.text = "Domingo"
                        cardView.findViewById<TextView>(R.id.tv_sat_icon).text =
                            forecast.saturday.weatherEmoji.ifBlank { "🌤️" }
                        cardView.findViewById<TextView>(R.id.tv_sat_temp).text =
                            "${forecast.saturday.minTemp}°-${forecast.saturday.maxTemp}°C"
                        cardView.findViewById<TextView>(R.id.tv_sat_rain).text =
                            forecast.saturday.rainPeriodLabeledStacked
                    }

                    cardView.findViewById<TextView>(R.id.tv_sun_icon).text =
                        forecast.sunday.weatherEmoji.ifBlank { "🌤️" }
                    cardView.findViewById<TextView>(R.id.tv_sun_temp).text =
                        "${forecast.sunday.minTemp}°-${forecast.sunday.maxTemp}°C"
                    cardView.findViewById<TextView>(R.id.tv_sun_rain).text =
                        forecast.sunday.rainPeriodLabeledStacked
                }
                row.addView(cardView)
            }
            gridContainer.addView(row)
            i += 2
        }
    }

    private fun renderSixDayPreview(snapshot: MultiDayWeatherSnapshot) {
        val fmt = SimpleDateFormat("dd/MM 'às' HH:mm", Locale("pt", "BR"))
        val dates = if (snapshot.dateRangeLabel.isNotBlank()) " • ${snapshot.dateRangeLabel}" else ""
        tvStatus.text = "Atualizado ${fmt.format(Date(snapshot.updatedAtMillis))}$dates"

        gridContainer.removeAllViews()
        val inflater = LayoutInflater.from(this)
        val byNumber = snapshot.forecasts.associateBy { it.city.number }
        val cities = cityStore.loadCities(WidgetListType.SIX_DAY)

        val dayIds = listOf(
            Triple(R.id.d0_label, R.id.d0_icon, R.id.d0_temp to R.id.d0_rain),
            Triple(R.id.d1_label, R.id.d1_icon, R.id.d1_temp to R.id.d1_rain),
            Triple(R.id.d2_label, R.id.d2_icon, R.id.d2_temp to R.id.d2_rain),
            Triple(R.id.d3_label, R.id.d3_icon, R.id.d3_temp to R.id.d3_rain),
            Triple(R.id.d4_label, R.id.d4_icon, R.id.d4_temp to R.id.d4_rain),
            Triple(R.id.d5_label, R.id.d5_icon, R.id.d5_temp to R.id.d5_rain)
        )

        for (city in cities) {
            val card = inflater.inflate(R.layout.widget_six_day_card, gridContainer, false)
            card.findViewById<TextView>(R.id.tv_city_name).text = city.name
            val forecast = byNumber[city.number]
            if (forecast != null) {
                val (bgRes, colorHex) = alertStyle(forecast.alertLevel)
                card.findViewById<LinearLayout>(R.id.card_container).setBackgroundResource(bgRes)
                card.findViewById<TextView>(R.id.tv_badge).apply {
                    text = forecast.headerBadge
                    setTextColor(Color.parseColor(colorHex))
                }
                for (i in 0 until 6) {
                    val day = forecast.days.getOrNull(i) ?: continue
                    val (lblId, iconId, tempRain) = dayIds[i]
                    val emoji = day.forecast.weatherEmoji.ifBlank { "🌤️" }
                    card.findViewById<TextView>(lblId).text = day.shortLabel
                    card.findViewById<TextView>(iconId).text = emoji
                    card.findViewById<TextView>(tempRain.first).text =
                        "${day.forecast.minTemp}°-${day.forecast.maxTemp}°C"
                    card.findViewById<TextView>(tempRain.second).text =
                        day.forecast.rainPeriodLabeledStacked
                }
            }
            gridContainer.addView(card)
        }
    }

    private fun alertStyle(level: AlertLevel): Pair<Int, String> = when (level) {
        AlertLevel.IDEAL -> R.drawable.bg_card_green to "#4ADE80"
        AlertLevel.ATTENTION -> R.drawable.bg_card_yellow to "#FACC15"
        AlertLevel.HOT -> R.drawable.bg_card_red to "#F87171"
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        const val EXTRA_INITIAL_TAB = "extra_initial_tab"
    }
}
