package br.com.pitinga.widgetweather.ui

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import br.com.pitinga.widgetweather.R
import br.com.pitinga.widgetweather.data.CityStore
import br.com.pitinga.widgetweather.data.WeatherParser
import br.com.pitinga.widgetweather.data.WeatherRepository
import br.com.pitinga.widgetweather.data.WeatherWorker
import br.com.pitinga.widgetweather.model.AlertLevel
import br.com.pitinga.widgetweather.model.WeatherSnapshot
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
    private lateinit var gridContainer: LinearLayout
    private var lastCitySignature: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        repository = WeatherRepository(this)
        cityStore = CityStore(this)
        tvStatus = findViewById(R.id.tv_status)
        gridContainer = findViewById(R.id.preview_grid_container)

        WeatherWorker.schedulePeriodic(this)

        findViewById<Button>(R.id.btn_cities).setOnClickListener {
            startActivity(Intent(this, CitiesActivity::class.java))
        }

        findViewById<Button>(R.id.btn_refresh).setOnClickListener {
            refreshForecast()
        }

        findViewById<Button>(R.id.btn_pin_widget).setOnClickListener {
            requestPinWidget()
        }

        lastCitySignature = currentCitySignature()
        val cached = repository.loadCached()
        if (cached != null) {
            renderPreview(cached)
        } else {
            refreshForecast()
        }
    }

    override fun onResume() {
        super.onResume()
        val sig = currentCitySignature()
        if (lastCitySignature.isNotEmpty() && sig != lastCitySignature) {
            lastCitySignature = sig
            refreshForecast()
        }
    }

    private fun currentCitySignature(): String =
        cityStore.loadCities().joinToString(",") { "${it.cptecId}:${it.name}" }

    private fun refreshForecast() {
        tvStatus.text = getString(R.string.status_updating)
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                repository.fetchAndCache()
            }
            result.onSuccess { snapshot ->
                renderPreview(snapshot)
                WeatherWidgetProvider.updateAllWidgets(this@MainActivity)
            }.onFailure { err ->
                tvStatus.text = getString(R.string.status_error, err.message ?: "sem conexão")
            }
        }
    }

    private fun requestPinWidget() {
        val manager = AppWidgetManager.getInstance(this)
        val provider = ComponentName(this, WeatherWidgetProvider::class.java)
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

    private fun renderPreview(snapshot: WeatherSnapshot) {
        val fmt = SimpleDateFormat("dd/MM HH:mm", Locale("pt", "BR"))
        tvStatus.text = "${fmt.format(Date(snapshot.updatedAtMillis))} • ${snapshot.sourcesLabel}"

        gridContainer.removeAllViews()
        val inflater = LayoutInflater.from(this)
        val byNumber = snapshot.forecasts.associateBy { it.city.number }
        val cities = cityStore.loadCities()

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
                    val spacer = android.view.View(this).apply {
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
                cardView.findViewById<TextView>(R.id.tv_city_name).text = city.displayTitle
                if (forecast != null) {
                    val (bgRes, colorHex) = when (forecast.alertLevel) {
                        AlertLevel.IDEAL -> R.drawable.bg_card_green to "#4ADE80"
                        AlertLevel.ATTENTION -> R.drawable.bg_card_yellow to "#FACC15"
                        AlertLevel.HOT -> R.drawable.bg_card_red to "#F87171"
                    }
                    cardView.findViewById<LinearLayout>(R.id.card_container)
                        .setBackgroundResource(bgRes)
                    cardView.findViewById<TextView>(R.id.tv_badge).apply {
                        text = forecast.headerBadge
                        setTextColor(Color.parseColor(colorHex))
                    }
                    val satBlock = cardView.findViewById<android.view.View>(R.id.sat_block)
                    val divider = cardView.findViewById<android.view.View>(R.id.day_divider)
                    val sunLabel = cardView.findViewById<TextView>(R.id.tv_sun_label)
                    if (forecast.isSundayOnly) {
                        satBlock.visibility = android.view.View.GONE
                        divider.visibility = android.view.View.GONE
                        sunLabel.text = "Domingo (Hoje):"
                    } else {
                        satBlock.visibility = android.view.View.VISIBLE
                        divider.visibility = android.view.View.VISIBLE
                        sunLabel.text = "Domingo:"
                        cardView.findViewById<TextView>(R.id.tv_sat_icon).text =
                            forecast.saturday.weatherEmoji.ifBlank {
                                WeatherParser.weatherCodeToEmoji(forecast.saturday.weatherCode)
                            }
                        cardView.findViewById<TextView>(R.id.tv_sat_temp).text =
                            "${forecast.saturday.minTemp}°-${forecast.saturday.maxTemp}°C"
                        cardView.findViewById<TextView>(R.id.tv_sat_rain).text =
                            "${forecast.saturday.rainProbability}% chuva"
                    }

                    cardView.findViewById<TextView>(R.id.tv_sun_icon).text =
                        forecast.sunday.weatherEmoji.ifBlank {
                            WeatherParser.weatherCodeToEmoji(forecast.sunday.weatherCode)
                        }
                    cardView.findViewById<TextView>(R.id.tv_sun_temp).text =
                        "${forecast.sunday.minTemp}°-${forecast.sunday.maxTemp}°C"
                    cardView.findViewById<TextView>(R.id.tv_sun_rain).text =
                        "${forecast.sunday.rainProbability}% chance"
                }
                row.addView(cardView)
            }
            gridContainer.addView(row)
            i += 2
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
