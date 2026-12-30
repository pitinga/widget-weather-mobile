package br.com.pitinga.widgetweather.ui

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import br.com.pitinga.widgetweather.R
import br.com.pitinga.widgetweather.data.CitySearchRepository
import br.com.pitinga.widgetweather.data.CityStore
import br.com.pitinga.widgetweather.data.CptecCityMatch
import br.com.pitinga.widgetweather.data.WeatherWorker
import br.com.pitinga.widgetweather.model.City
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Lets the user search Brazilian cities directly from CPTEC/INPE,
 * add/remove/reorder them, or reset to the default 14 RS cities.
 */
class CitiesActivity : AppCompatActivity() {

    private lateinit var cityStore: CityStore
    private lateinit var etSearch: EditText
    private lateinit var tvSearchStatus: TextView
    private lateinit var btnClearSearch: Button
    private lateinit var searchResultsContainer: LinearLayout
    private lateinit var activeCitiesContainer: LinearLayout
    private val activeCities = mutableListOf<City>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_cities)

        cityStore = CityStore(this)
        etSearch = findViewById(R.id.et_search_city)
        tvSearchStatus = findViewById(R.id.tv_search_status)
        btnClearSearch = findViewById(R.id.btn_clear_search)
        searchResultsContainer = findViewById(R.id.search_results_container)
        activeCitiesContainer = findViewById(R.id.active_cities_container)

        activeCities.addAll(cityStore.loadCities())
        renderActiveCities()

        etSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                searchCities()
                true
            } else false
        }

        findViewById<Button>(R.id.btn_search_city).setOnClickListener {
            searchCities()
        }

        btnClearSearch.setOnClickListener {
            clearSearchDropdown()
        }

        findViewById<Button>(R.id.btn_reset_cities).setOnClickListener {
            activeCities.clear()
            activeCities.addAll(cityStore.resetToDefault())
            clearSearchDropdown()
            renderActiveCities()
            WeatherWorker.enqueueRefreshNow(this)
            Toast.makeText(this, "Lista padrão (14 RS) restaurada", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btn_done_cities).setOnClickListener {
            cityStore.saveCities(activeCities)
            WeatherWorker.enqueueRefreshNow(this)
            finish()
        }
    }

    private fun hideKeyboard() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        currentFocus?.let { imm?.hideSoftInputFromWindow(it.windowToken, 0) }
    }

    private fun clearSearchDropdown() {
        etSearch.text?.clear()
        searchResultsContainer.removeAllViews()
        btnClearSearch.visibility = View.GONE
        tvSearchStatus.text = "Busque qualquer município brasileiro disponível no CPTEC/INPE."
        hideKeyboard()
    }

    private fun searchCities() {
        hideKeyboard()
        val query = etSearch.text.toString().trim()
        if (query.length < 2) {
            Toast.makeText(this, "Digite pelo menos 2 letras", Toast.LENGTH_SHORT).show()
            return
        }
        tvSearchStatus.text = "Buscando no CPTEC..."
        searchResultsContainer.removeAllViews()
        btnClearSearch.visibility = View.VISIBLE

        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                CitySearchRepository.searchCptecCities(query)
            }
            result.onSuccess { matches ->
                if (matches.isEmpty()) {
                    tvSearchStatus.text = "Nenhuma cidade encontrada para \"$query\"."
                } else {
                    tvSearchStatus.text = "${matches.size} cidade(s) encontrada(s) no CPTEC:"
                    renderSearchResults(matches.take(15))
                }
            }.onFailure { err ->
                tvSearchStatus.text = "Erro ao buscar no CPTEC: ${err.message}"
            }
        }
    }

    private fun renderSearchResults(matches: List<CptecCityMatch>) {
        searchResultsContainer.removeAllViews()
        val inflater = LayoutInflater.from(this)
        val existingIds = activeCities.map { it.cptecId }.toSet()

        for (match in matches) {
            val row = inflater.inflate(R.layout.item_city_search_result, searchResultsContainer, false)
            row.findViewById<TextView>(R.id.tv_result_name).text = "${match.label}  (ID ${match.id})"
            val btnAdd = row.findViewById<Button>(R.id.btn_add_city)
            if (existingIds.contains(match.id)) {
                btnAdd.isEnabled = false
                btnAdd.text = "✓"
            } else {
                btnAdd.isEnabled = true
                btnAdd.text = "+"
                btnAdd.setOnClickListener {
                    addCityFromMatch(match, btnAdd)
                }
            }
            searchResultsContainer.addView(row)
        }
    }

    private fun addCityFromMatch(match: CptecCityMatch, btnAdd: Button) {
        if (activeCities.any { it.cptecId == match.id }) {
            Toast.makeText(this, "${match.name} já está na lista", Toast.LENGTH_SHORT).show()
            return
        }
        btnAdd.isEnabled = false
        btnAdd.text = "..."

        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                CitySearchRepository.resolveCoordinatesForCity(match, activeCities.size + 1)
            }
            result.onSuccess { city ->
                activeCities.add(city)
                cityStore.saveCities(activeCities)
                renderActiveCities()
                clearSearchDropdown()
                Toast.makeText(this@CitiesActivity, "${city.name} adicionada", Toast.LENGTH_SHORT).show()
            }.onFailure { err ->
                btnAdd.isEnabled = true
                btnAdd.text = "+"
                Toast.makeText(this@CitiesActivity, "Erro: ${err.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun renderActiveCities() {
        activeCitiesContainer.removeAllViews()
        val inflater = LayoutInflater.from(this)
        activeCities.forEachIndexed { index, city ->
            val row = inflater.inflate(R.layout.item_city_manage, activeCitiesContainer, false)
            row.findViewById<TextView>(R.id.tv_manage_name).text = "${index + 1}. ${city.name}"
            row.findViewById<TextView>(R.id.tv_manage_meta).text = "CPTEC ID ${city.cptecId}"

            val btnUp = row.findViewById<Button>(R.id.btn_move_up)
            btnUp.isEnabled = index > 0
            btnUp.setOnClickListener {
                val tmp = activeCities[index - 1]
                activeCities[index - 1] = activeCities[index]
                activeCities[index] = tmp
                persistAndRedraw()
            }

            val btnDown = row.findViewById<Button>(R.id.btn_move_down)
            btnDown.isEnabled = index < activeCities.lastIndex
            btnDown.setOnClickListener {
                val tmp = activeCities[index + 1]
                activeCities[index + 1] = activeCities[index]
                activeCities[index] = tmp
                persistAndRedraw()
            }

            row.findViewById<Button>(R.id.btn_remove_city).setOnClickListener {
                if (activeCities.size <= 1) {
                    Toast.makeText(this, "Mantenha ao menos 1 cidade", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                activeCities.removeAt(index)
                persistAndRedraw()
            }

            activeCitiesContainer.addView(row)
        }
    }

    private fun persistAndRedraw() {
        val normalized = activeCities.mapIndexed { idx, c -> c.copy(number = idx + 1) }
        activeCities.clear()
        activeCities.addAll(normalized)
        cityStore.saveCities(activeCities)
        renderActiveCities()
    }
}
