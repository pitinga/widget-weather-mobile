package br.com.pitinga.widgetweather.data

import android.content.Context
import br.com.pitinga.widgetweather.model.City
import br.com.pitinga.widgetweather.model.DefaultCities
import br.com.pitinga.widgetweather.model.WidgetListType
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persists two completely independent city lists in SharedPreferences:
 * - WidgetListType.WEEKEND (preserves existing "selected_cities" key)
 * - WidgetListType.SIX_DAY ("selected_cities_6d")
 */
class CityStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadCities(listType: WidgetListType = WidgetListType.WEEKEND): List<City> {
        val raw = prefs.getString(listType.prefKey, null) ?: return defaultFor(listType)
        return runCatching {
            val arr = JSONArray(raw)
            if (arr.length() == 0) return defaultFor(listType)
            (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
                City(
                    number = idx + 1,
                    name = obj.getString("name"),
                    latitude = obj.getDouble("latitude"),
                    longitude = obj.getDouble("longitude"),
                    cptecId = obj.getInt("cptecId")
                )
            }
        }.getOrDefault(defaultFor(listType))
    }

    fun saveCities(cities: List<City>, listType: WidgetListType = WidgetListType.WEEKEND) {
        val normalized = cities.mapIndexed { idx, c -> c.copy(number = idx + 1) }
        val arr = JSONArray()
        for (city in normalized) {
            arr.put(
                JSONObject()
                    .put("name", city.name)
                    .put("latitude", city.latitude)
                    .put("longitude", city.longitude)
                    .put("cptecId", city.cptecId)
            )
        }
        prefs.edit().putString(listType.prefKey, arr.toString()).apply()
    }

    fun resetToDefault(listType: WidgetListType = WidgetListType.WEEKEND): List<City> {
        prefs.edit().remove(listType.prefKey).apply()
        return defaultFor(listType)
    }

    private fun defaultFor(listType: WidgetListType): List<City> = when (listType) {
        WidgetListType.WEEKEND -> DefaultCities.RS_WEEKEND_ROUTE
        WidgetListType.SIX_DAY -> DefaultCities.RS_WEEKEND_ROUTE
    }

    companion object {
        private const val PREFS_NAME = "cities_prefs"
    }
}
