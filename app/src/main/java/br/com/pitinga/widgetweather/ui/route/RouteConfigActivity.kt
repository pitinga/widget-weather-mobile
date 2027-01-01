package br.com.pitinga.widgetweather.ui.route

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.ImageButton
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
import br.com.pitinga.widgetweather.R
import br.com.pitinga.widgetweather.data.RouteConfigStore
import br.com.pitinga.widgetweather.data.RouteRepository
import br.com.pitinga.widgetweather.model.Municipality
import br.com.pitinga.widgetweather.model.RouteConfig
import br.com.pitinga.widgetweather.model.RouteDayMode
import br.com.pitinga.widgetweather.route.GeoMath
import br.com.pitinga.widgetweather.route.MunicipalityCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class RouteConfigActivity : AppCompatActivity() {

    private lateinit var routeRepository: RouteRepository
    private lateinit var configStore: RouteConfigStore
    private lateinit var catalog: List<Municipality>
    private lateinit var savedMunicipalities: List<Municipality>
    private lateinit var config: RouteConfig

    private lateinit var anchorButtons: List<Button>
    private lateinit var tvRegionCount: TextView
    private lateinit var btnOrigin: Button
    private lateinit var btnDestination: Button
    private lateinit var cbRoundTrip: CheckBox
    private lateinit var blockedContainer: LinearLayout
    private lateinit var btnDayWeekend: Button
    private lateinit var btnDaySpecific: Button
    private lateinit var btnMaxTemp: Button
    private lateinit var btnMaxRain: Button
    private lateinit var btnDistanceRange: Button
    private lateinit var cbExcludeUnpaved: CheckBox
    private lateinit var cbOnlySavedCities: CheckBox
    private lateinit var btnGenerate: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_route_config)

        val root = findViewById<View>(R.id.route_config_root)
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

        routeRepository = RouteRepository(this)
        configStore = RouteConfigStore(this)

        anchorButtons = listOf(
            findViewById(R.id.btn_anchor_0),
            findViewById(R.id.btn_anchor_1),
            findViewById(R.id.btn_anchor_2),
            findViewById(R.id.btn_anchor_3)
        )
        tvRegionCount = findViewById(R.id.tv_region_count)
        btnOrigin = findViewById(R.id.btn_origin)
        btnDestination = findViewById(R.id.btn_destination)
        cbRoundTrip = findViewById(R.id.cb_round_trip)
        blockedContainer = findViewById(R.id.blocked_cities_container)
        btnDayWeekend = findViewById(R.id.btn_day_weekend)
        btnDaySpecific = findViewById(R.id.btn_day_specific)
        btnMaxTemp = findViewById(R.id.btn_max_temp)
        btnMaxRain = findViewById(R.id.btn_max_rain)
        btnDistanceRange = findViewById(R.id.btn_distance_range)
        cbExcludeUnpaved = findViewById(R.id.cb_exclude_unpaved)
        cbOnlySavedCities = findViewById(R.id.cb_only_saved_cities)
        btnGenerate = findViewById(R.id.btn_generate_routes)
        btnGenerate.isEnabled = false

        findViewById<ImageButton>(R.id.btn_route_back).setOnClickListener { finish() }

        lifecycleScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                val cat = routeRepository.loadCatalog()
                val savedCities = routeRepository.savedWidgetCities()
                val savedMun = savedCities.mapNotNull { c ->
                    MunicipalityCatalog.findNearest(
                        cat,
                        br.com.pitinga.widgetweather.model.GeoPoint(c.latitude, c.longitude),
                        maxDistanceKm = 18.0
                    )?.copy(cptecId = c.cptecId)
                }.distinctBy { it.ibgeId }
                val cfg = configStore.loadConfig(cat)
                Triple(cat, savedMun, cfg)
            }
            catalog = loaded.first
            savedMunicipalities = loaded.second
            config = normalizeAnchors(loaded.third)
            btnGenerate.isEnabled = true
            wireListeners()
            renderAll()
        }
    }

    private fun normalizeAnchors(raw: RouteConfig): RouteConfig {
        val anchors = raw.regionAnchors.toMutableList()
        while (anchors.size < 4) {
            anchors.add(raw.origin)
        }
        return raw.copy(regionAnchors = anchors.take(4))
    }

    private fun wireListeners() {
        findViewById<Button>(R.id.btn_route_reset).setOnClickListener {
            config = normalizeAnchors(configStore.resetToDefault(catalog))
            renderAll()
            Toast.makeText(this, "Padrão Serra Gaúcha restaurado", Toast.LENGTH_SHORT).show()
        }

        anchorButtons.forEachIndexed { idx, btn ->
            btn.setOnClickListener {
                MunicipalityPickerDialog.show(
                    context = this,
                    title = "Cidade âncora ${idx + 1} da região",
                    catalog = catalog,
                    savedMunicipalities = savedMunicipalities
                ) { selected ->
                    val updated = config.regionAnchors.toMutableList()
                    updated[idx] = selected
                    config = config.copy(regionAnchors = updated)
                    configStore.saveConfig(config)
                    renderAll()
                }
            }
        }

        btnOrigin.setOnClickListener {
            MunicipalityPickerDialog.show(
                context = this,
                title = "Cidade de origem",
                catalog = catalog,
                savedMunicipalities = savedMunicipalities
            ) { selected ->
                val newDest = if (cbRoundTrip.isChecked) selected else config.destination
                config = config.copy(origin = selected, destination = newDest)
                configStore.saveConfig(config)
                renderAll()
            }
        }

        cbRoundTrip.setOnCheckedChangeListener { _, isChecked ->
            val newDest = if (isChecked) config.origin else config.destination
            config = config.copy(destination = newDest)
            btnDestination.visibility = if (isChecked) View.GONE else View.VISIBLE
            configStore.saveConfig(config)
            renderOriginDestination()
        }

        btnDestination.setOnClickListener {
            MunicipalityPickerDialog.show(
                context = this,
                title = "Cidade de destino",
                catalog = catalog,
                savedMunicipalities = savedMunicipalities
            ) { selected ->
                config = config.copy(destination = selected)
                configStore.saveConfig(config)
                renderAll()
            }
        }

        findViewById<Button>(R.id.btn_add_blocked).setOnClickListener {
            MunicipalityPickerDialog.show(
                context = this,
                title = "Bloquear cidade",
                catalog = catalog,
                savedMunicipalities = savedMunicipalities
            ) { selected ->
                if (selected.ibgeId == config.origin.ibgeId || selected.ibgeId == config.destination.ibgeId) {
                    Toast.makeText(this, "Origem e destino não podem ser bloqueados", Toast.LENGTH_SHORT).show()
                    return@show
                }
                config = config.copy(blockedIbgeIds = config.blockedIbgeIds + selected.ibgeId)
                configStore.saveConfig(config)
                renderAll()
            }
        }

        btnDayWeekend.setOnClickListener {
            config = config.copy(dayMode = RouteDayMode.WEEKEND, specificIsoDate = null)
            configStore.saveConfig(config)
            renderDaySelection()
        }

        btnDaySpecific.setOnClickListener {
            showSpecificDatePicker()
        }

        btnMaxTemp.setOnClickListener {
            val options = listOf(20, 22, 24, 26, 28, 30)
            val labels = options.map { "Até ${it}°C" }.toTypedArray()
            val checked = options.indexOf(config.criteria.idealMaxTempC).coerceAtLeast(0)
            AlertDialog.Builder(this)
                .setTitle("Temperatura máxima ideal")
                .setSingleChoiceItems(labels, checked) { dialog, which ->
                    config = config.copy(criteria = config.criteria.copy(idealMaxTempC = options[which]))
                    configStore.saveConfig(config)
                    renderCriteria()
                    dialog.dismiss()
                }
                .setNegativeButton("Fechar", null)
                .show()
        }

        btnMaxRain.setOnClickListener {
            val options = listOf(15, 25, 40, 60)
            val labels = options.map { "Até $it%" }.toTypedArray()
            val checked = options.indexOf(config.criteria.maxAcceptableRainPct).coerceAtLeast(0)
            AlertDialog.Builder(this)
                .setTitle("Chance máxima de chuva")
                .setSingleChoiceItems(labels, checked) { dialog, which ->
                    config = config.copy(criteria = config.criteria.copy(maxAcceptableRainPct = options[which]))
                    configStore.saveConfig(config)
                    renderCriteria()
                    dialog.dismiss()
                }
                .setNegativeButton("Fechar", null)
                .show()
        }

        btnDistanceRange.setOnClickListener {
            val options = listOf(
                Triple("Curta (80–200 km)", 80, 200),
                Triple("Média (150–350 km)", 150, 350),
                Triple("Longa (250–500 km)", 250, 500)
            )
            val labels = options.map { it.first }.toTypedArray()
            val checked = options.indexOfFirst { it.third == config.criteria.targetMaxKm }.coerceAtLeast(1)
            AlertDialog.Builder(this)
                .setTitle("Distância alvo")
                .setSingleChoiceItems(labels, checked) { dialog, which ->
                    val (_, minKm, maxKm) = options[which]
                    config = config.copy(
                        criteria = config.criteria.copy(targetMinKm = minKm, targetMaxKm = maxKm)
                    )
                    configStore.saveConfig(config)
                    renderCriteria()
                    dialog.dismiss()
                }
                .setNegativeButton("Fechar", null)
                .show()
        }

        cbExcludeUnpaved.setOnCheckedChangeListener { _, checked ->
            config = config.copy(criteria = config.criteria.copy(excludeUnpaved = checked))
            configStore.saveConfig(config)
        }

        cbOnlySavedCities.setOnCheckedChangeListener { _, checked ->
            config = config.copy(useOnlySavedCities = checked)
            configStore.saveConfig(config)
            renderRegionInfo()
        }

        btnGenerate.setOnClickListener {
            configStore.saveConfig(config)
            startActivity(Intent(this, RouteMapActivity::class.java))
        }
    }

    private fun showSpecificDatePicker() {
        val today = LocalDate.now(ZoneId.of("America/Sao_Paulo"))
        val fmt = DateTimeFormatter.ofPattern("dd/MM")
        val dates = (0..6).map { today.plusDays(it.toLong()) }
        val labels = dates.map { d ->
            val name = when (d.dayOfWeek) {
                DayOfWeek.MONDAY -> "Segunda"
                DayOfWeek.TUESDAY -> "Terça"
                DayOfWeek.WEDNESDAY -> "Quarta"
                DayOfWeek.THURSDAY -> "Quinta"
                DayOfWeek.FRIDAY -> "Sexta"
                DayOfWeek.SATURDAY -> "Sábado"
                DayOfWeek.SUNDAY -> "Domingo"
            }
            val suffix = if (d == today) " (Hoje)" else ""
            "$name (${d.format(fmt)})$suffix"
        }.toTypedArray()

        AlertDialog.Builder(this)
            .setTitle("Escolha o dia da viagem")
            .setItems(labels) { dialog, which ->
                config = config.copy(
                    dayMode = RouteDayMode.SPECIFIC_DATE,
                    specificIsoDate = dates[which].toString()
                )
                configStore.saveConfig(config)
                renderDaySelection()
                dialog.dismiss()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun renderAll() {
        config.regionAnchors.forEachIndexed { idx, m ->
            anchorButtons[idx].text = "${idx + 1}. ${m.name}"
        }
        renderRegionInfo()
        renderOriginDestination()
        renderBlockedCities()
        renderDaySelection()
        renderCriteria()
    }

    private fun renderRegionInfo() {
        val polygon = GeoMath.buildRegionPolygon(config.regionAnchors.map { it.toGeoPoint() })
        val totalInPoly = catalog.count { m ->
            GeoMath.isPointInPolygonOrBuffer(m.toGeoPoint(), polygon, config.criteria.regionBufferKm)
        }
        val evalCap = RouteRepository.MAX_WEATHER_CANDIDATES
        tvRegionCount.text = if (config.useOnlySavedCities) {
            "Modo cidades salvas ativo • $totalInPoly municípios na área geográfica"
        } else if (totalInPoly > evalCap) {
            "$totalInPoly municípios na região (amostragem espacial de até $evalCap cidades)"
        } else {
            "$totalInPoly municípios na região selecionada"
        }
    }

    private fun renderOriginDestination() {
        btnOrigin.text = "Origem: ${config.origin.displayLabel}"
        cbRoundTrip.isChecked = config.isRoundTrip
        btnDestination.visibility = if (config.isRoundTrip) View.GONE else View.VISIBLE
        btnDestination.text = "Destino: ${config.destination.displayLabel}"
    }

    private fun renderBlockedCities() {
        blockedContainer.removeAllViews()
        if (config.blockedIbgeIds.isEmpty()) {
            val empty = TextView(this).apply {
                text = "Nenhuma cidade bloqueada."
                setTextColor(ContextCompat.getColor(this@RouteConfigActivity, R.color.on_surface_variant))
                textSize = 12f
                setPadding(0, 4, 0, 4)
            }
            blockedContainer.addView(empty)
            return
        }
        val density = resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()
        val blocked = catalog.filter { it.ibgeId in config.blockedIbgeIds }
        for (city in blocked) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = ContextCompat.getDrawable(this@RouteConfigActivity, R.drawable.bg_refresh_btn)
                setPadding(dp(10), dp(4), dp(4), dp(4))
            }
            val label = TextView(this).apply {
                text = "✕ ${city.displayLabel}"
                setTextColor(ContextCompat.getColor(this@RouteConfigActivity, R.color.error))
                textSize = 12.5f
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            val btnRemove = Button(this).apply {
                text = "Remover"
                isAllCaps = false
                textSize = 11.5f
                minHeight = dp(40)
                minWidth = 0
                setTextColor(ContextCompat.getColor(this@RouteConfigActivity, R.color.on_surface_secondary))
                backgroundTintList = ColorStateList.valueOf(
                    ContextCompat.getColor(this@RouteConfigActivity, R.color.surface_container_highest)
                )
                setOnClickListener {
                    config = config.copy(blockedIbgeIds = config.blockedIbgeIds - city.ibgeId)
                    configStore.saveConfig(config)
                    renderAll()
                }
            }
            row.addView(label)
            row.addView(btnRemove)
            blockedContainer.addView(
                row,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(4)
                }
            )
        }
    }

    private fun renderDaySelection() {
        val activeBg = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.primary))
        val inactiveBg = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.surface_container_high))
        val activeText = ContextCompat.getColor(this, R.color.on_primary)
        val inactiveText = ContextCompat.getColor(this, R.color.on_surface_secondary)

        if (config.dayMode == RouteDayMode.WEEKEND) {
            btnDayWeekend.backgroundTintList = activeBg
            btnDayWeekend.setTextColor(activeText)
            btnDaySpecific.backgroundTintList = inactiveBg
            btnDaySpecific.setTextColor(inactiveText)
            btnDaySpecific.text = "Escolher dia ▾"
        } else {
            btnDayWeekend.backgroundTintList = inactiveBg
            btnDayWeekend.setTextColor(inactiveText)
            btnDaySpecific.backgroundTintList = activeBg
            btnDaySpecific.setTextColor(activeText)
            val dateLabel = config.specificIsoDate?.let {
                runCatching { LocalDate.parse(it).format(DateTimeFormatter.ofPattern("dd/MM")) }.getOrNull()
            } ?: "Escolher"
            btnDaySpecific.text = "Dia: $dateLabel ▾"
        }
    }

    private fun renderCriteria() {
        btnMaxTemp.text = "Temperatura máxima ideal: até ${config.criteria.idealMaxTempC}°C ▾"
        btnMaxRain.text = "Chance máxima de chuva: até ${config.criteria.maxAcceptableRainPct}% ▾"
        val rangeLabel = when {
            config.criteria.targetMaxKm <= 200 -> "Curta"
            config.criteria.targetMaxKm <= 350 -> "Média"
            else -> "Longa"
        }
        btnDistanceRange.text = "Distância alvo: $rangeLabel (${config.criteria.targetMinKm}–${config.criteria.targetMaxKm} km) ▾"
        cbExcludeUnpaved.isChecked = config.criteria.excludeUnpaved
        cbOnlySavedCities.isChecked = config.useOnlySavedCities
    }
}
