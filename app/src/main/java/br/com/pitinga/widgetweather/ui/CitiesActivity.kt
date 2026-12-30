package br.com.pitinga.widgetweather.ui

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import br.com.pitinga.widgetweather.R
import br.com.pitinga.widgetweather.data.CitySearchRepository
import br.com.pitinga.widgetweather.data.CityStore
import br.com.pitinga.widgetweather.data.CptecCityMatch
import br.com.pitinga.widgetweather.data.WeatherWorker
import br.com.pitinga.widgetweather.model.City
import br.com.pitinga.widgetweather.model.WidgetListType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Clean city manager with drag-and-drop reordering, widget fold indicator, and Undo on delete.
 */
class CitiesActivity : AppCompatActivity() {

    private lateinit var cityStore: CityStore
    private lateinit var etSearch: EditText
    private lateinit var tvHeaderTitle: TextView
    private lateinit var tvSearchStatus: TextView
    private lateinit var tvActiveListTitle: TextView
    private lateinit var btnSearchCity: Button
    private lateinit var btnClearSearch: Button
    private lateinit var pbSearchLoading: ProgressBar
    private lateinit var searchResultsContainer: LinearLayout
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: CitiesAdapter
    private lateinit var itemTouchHelper: ItemTouchHelper
    private lateinit var undoBar: LinearLayout
    private lateinit var tvUndoMessage: TextView

    private var currentListType: WidgetListType = WidgetListType.WEEKEND
    private val activeCities = mutableListOf<City>()

    private var lastRemovedCity: City? = null
    private var lastRemovedIndex: Int = -1
    private val handler = Handler(Looper.getMainLooper())
    private val hideUndoRunnable = Runnable { undoBar.visibility = View.GONE }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_cities)

        val root = findViewById<View>(R.id.cities_root)
        val baseLeft = root.paddingLeft
        val baseTop = root.paddingTop
        val baseRight = root.paddingRight
        val baseBottom = root.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
                    or WindowInsetsCompat.Type.displayCutout()
                    or WindowInsetsCompat.Type.ime()
            )
            v.setPadding(
                baseLeft + bars.left,
                baseTop + bars.top,
                baseRight + bars.right,
                baseBottom + bars.bottom
            )
            insets
        }

        cityStore = CityStore(this)
        etSearch = findViewById(R.id.et_search_city)
        tvHeaderTitle = findViewById(R.id.tv_cities_header_title)
        tvSearchStatus = findViewById(R.id.tv_search_status)
        tvActiveListTitle = findViewById(R.id.tv_active_list_title)
        btnSearchCity = findViewById(R.id.btn_search_city)
        btnClearSearch = findViewById(R.id.btn_clear_search)
        pbSearchLoading = findViewById(R.id.pb_search_loading)
        searchResultsContainer = findViewById(R.id.search_results_container)
        recyclerView = findViewById(R.id.rv_active_cities)
        undoBar = findViewById(R.id.undo_bar)
        tvUndoMessage = findViewById(R.id.tv_undo_message)

        findViewById<Button>(R.id.btn_back_cities).setOnClickListener {
            finish()
        }

        intent.getStringExtra(EXTRA_LIST_TYPE)?.let { raw ->
            currentListType = runCatching { WidgetListType.valueOf(raw) }.getOrDefault(WidgetListType.WEEKEND)
        }

        tvHeaderTitle.text = if (currentListType == WidgetListType.WEEKEND) {
            "Cidades — Fim de Semana"
        } else {
            "Cidades — Próximos 6 Dias"
        }

        setupRecyclerView()

        findViewById<Button>(R.id.btn_undo_remove).setOnClickListener {
            undoLastRemove()
        }

        loadCurrentList()

        etSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                searchCities()
                true
            } else false
        }

        btnSearchCity.setOnClickListener {
            searchCities()
        }

        btnClearSearch.setOnClickListener {
            clearSearchDropdown()
        }

        findViewById<Button>(R.id.btn_reset_cities).setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Restaurar lista padrão?")
                .setMessage(
                    "Isso vai substituir a lista de \"${currentListType.label}\" pelas 14 cidades padrão do Rio Grande do Sul."
                )
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Restaurar") { _, _ ->
                    activeCities.clear()
                    activeCities.addAll(cityStore.resetToDefault(currentListType))
                    clearSearchDropdown()
                    hideUndo()
                    adapter.notifyDataSetChanged()
                    updateTitleCount()
                    WeatherWorker.enqueueRefreshNow(this)
                    Toast.makeText(
                        this,
                        "Lista padrão restaurada em ${currentListType.label}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                .show()
        }

        findViewById<Button>(R.id.btn_done_cities).setOnClickListener {
            cityStore.saveCities(activeCities, currentListType)
            WeatherWorker.enqueueRefreshNow(this)
            finish()
        }
    }

    private fun setupRecyclerView() {
        adapter = CitiesAdapter(
            items = activeCities,
            visibleFoldIndex = foldIndexFor(currentListType),
            onStartDrag = { holder -> itemTouchHelper.startDrag(holder) },
            onRemove = { pos -> removeCityAt(pos) }
        )

        val callback = object : ItemTouchHelper.SimpleCallback(
            ItemTouchHelper.UP or ItemTouchHelper.DOWN,
            0
        ) {
            override fun isLongPressDragEnabled(): Boolean = true

            override fun onMove(
                rv: RecyclerView,
                source: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean {
                adapter.moveItem(source.bindingAdapterPosition, target.bindingAdapterPosition)
                return true
            }

            override fun onSelectedChanged(viewHolder: RecyclerView.ViewHolder?, actionState: Int) {
                super.onSelectedChanged(viewHolder, actionState)
                if (actionState == ItemTouchHelper.ACTION_STATE_DRAG) {
                    viewHolder?.itemView?.alpha = 0.85f
                }
            }

            override fun clearView(rv: RecyclerView, viewHolder: RecyclerView.ViewHolder) {
                super.clearView(rv, viewHolder)
                viewHolder.itemView.alpha = 1.0f
                persistNormalized()
                adapter.refreshIndicesAndFold()
            }

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {}
        }

        itemTouchHelper = ItemTouchHelper(callback)
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter
        itemTouchHelper.attachToRecyclerView(recyclerView)
    }

    private fun foldIndexFor(type: WidgetListType): Int =
        if (type == WidgetListType.WEEKEND) 16 else 7

    private fun removeCityAt(pos: Int) {
        if (activeCities.size <= 1) {
            Toast.makeText(this, "Mantenha ao menos 1 cidade", Toast.LENGTH_SHORT).show()
            return
        }
        val removed = activeCities.removeAt(pos)
        lastRemovedCity = removed
        lastRemovedIndex = pos

        persistNormalized()
        adapter.notifyItemRemoved(pos)
        adapter.refreshIndicesAndFold()
        updateTitleCount()

        tvUndoMessage.text = "${removed.name} removida"
        undoBar.visibility = View.VISIBLE
        handler.removeCallbacks(hideUndoRunnable)
        handler.postDelayed(hideUndoRunnable, 6000L)
    }

    private fun undoLastRemove() {
        val city = lastRemovedCity ?: return
        val insertAt = lastRemovedIndex.coerceIn(0, activeCities.size)
        activeCities.add(insertAt, city)
        persistNormalized()
        adapter.notifyItemInserted(insertAt)
        adapter.refreshIndicesAndFold()
        updateTitleCount()
        hideUndo()
    }

    private fun hideUndo() {
        handler.removeCallbacks(hideUndoRunnable)
        undoBar.visibility = View.GONE
        lastRemovedCity = null
    }

    private fun loadCurrentList() {
        activeCities.clear()
        activeCities.addAll(cityStore.loadCities(currentListType))
        adapter.setVisibleFoldIndex(foldIndexFor(currentListType))
        updateTitleCount()
    }

    private fun updateTitleCount() {
        tvActiveListTitle.text = "Suas cidades (${activeCities.size})"
    }

    private fun persistNormalized() {
        val normalized = activeCities.mapIndexed { idx, c -> c.copy(number = idx + 1) }
        activeCities.clear()
        activeCities.addAll(normalized)
        cityStore.saveCities(activeCities, currentListType)
    }

    private fun hideKeyboard() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        currentFocus?.let { imm?.hideSoftInputFromWindow(it.windowToken, 0) }
    }

    private fun clearSearchDropdown() {
        etSearch.text?.clear()
        searchResultsContainer.removeAllViews()
        btnClearSearch.visibility = View.GONE
        tvSearchStatus.text = "Busque qualquer município brasileiro."
        hideKeyboard()
    }

    private fun searchCities() {
        hideKeyboard()
        val query = etSearch.text.toString().trim()
        if (query.length < 2) {
            Toast.makeText(this, "Digite pelo menos 2 letras", Toast.LENGTH_SHORT).show()
            return
        }
        tvSearchStatus.text = "Buscando cidades..."
        searchResultsContainer.removeAllViews()
        btnClearSearch.visibility = View.VISIBLE
        btnSearchCity.isEnabled = false
        pbSearchLoading.visibility = View.VISIBLE

        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                CitySearchRepository.searchCptecCities(query)
            }
            pbSearchLoading.visibility = View.GONE
            btnSearchCity.isEnabled = true
            result.onSuccess { matches ->
                if (matches.isEmpty()) {
                    tvSearchStatus.text = "Nenhuma cidade para \"$query\". Tente sem acentos ou parte do nome."
                } else {
                    tvSearchStatus.text = "${matches.size} encontrada(s) — toque em Adicionar:"
                    renderSearchResults(matches.take(15))
                }
            }.onFailure {
                tvSearchStatus.text = "Sem conexão para buscar agora. Tente novamente."
            }
        }
    }

    private fun renderSearchResults(matches: List<CptecCityMatch>) {
        searchResultsContainer.removeAllViews()
        val inflater = LayoutInflater.from(this)
        val existingIds = activeCities.map { it.cptecId }.toSet()
        val disabledColor = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.surface_container_highest))
        val addColor = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.action_positive))

        for (match in matches) {
            val row = inflater.inflate(R.layout.item_city_search_result, searchResultsContainer, false)
            row.findViewById<TextView>(R.id.tv_result_name).text = match.label
            val btnAdd = row.findViewById<Button>(R.id.btn_add_city)
            if (existingIds.contains(match.id)) {
                btnAdd.isEnabled = false
                btnAdd.text = "Na lista"
                btnAdd.backgroundTintList = disabledColor
            } else {
                btnAdd.isEnabled = true
                btnAdd.text = "Adicionar"
                btnAdd.backgroundTintList = addColor
                btnAdd.setOnClickListener {
                    addCityFromMatch(match, btnAdd)
                }
            }
            searchResultsContainer.addView(row)
        }
    }

    private fun addCityFromMatch(match: CptecCityMatch, btnAdd: Button) {
        val targetList = currentListType
        val targetCities = cityStore.loadCities(targetList).toMutableList()
        if (targetCities.any { it.cptecId == match.id }) {
            Toast.makeText(this, "${match.name} já está em ${targetList.label}", Toast.LENGTH_SHORT).show()
            return
        }
        btnAdd.isEnabled = false
        btnAdd.text = "..."

        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                CitySearchRepository.resolveCoordinatesForCity(match, targetCities.size + 1)
            }
            result.onSuccess { city ->
                val latest = cityStore.loadCities(targetList).toMutableList()
                if (latest.none { it.cptecId == city.cptecId }) {
                    latest.add(city.copy(number = latest.size + 1))
                    cityStore.saveCities(latest, targetList)
                }
                if (currentListType == targetList) {
                    activeCities.clear()
                    activeCities.addAll(cityStore.loadCities(targetList))
                    adapter.notifyDataSetChanged()
                    updateTitleCount()
                    clearSearchDropdown()
                    recyclerView.scrollToPosition(activeCities.lastIndex)
                }
                Toast.makeText(
                    this@CitiesActivity,
                    "${city.name} adicionada em ${targetList.label}",
                    Toast.LENGTH_SHORT
                ).show()
            }.onFailure {
                btnAdd.isEnabled = true
                btnAdd.text = "Adicionar"
                Toast.makeText(this@CitiesActivity, "Erro ao adicionar cidade", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(hideUndoRunnable)
        super.onDestroy()
    }

    companion object {
        const val EXTRA_LIST_TYPE = "extra_list_type"
    }
}
