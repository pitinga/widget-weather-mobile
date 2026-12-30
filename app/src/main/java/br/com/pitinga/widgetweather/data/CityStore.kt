package br.com.pitinga.widgetweather.data

import android.content.Context
import br.com.pitinga.widgetweather.model.City
import br.com.pitinga.widgetweather.model.DefaultCities
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persists the user's selected cities (CPTEC IDs + coordinates) in SharedPreferences.
 */
class CityStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadCities(): List<City> {
        val raw = prefs.getString(KEY_CITIES_JSON, null) ?: return DefaultCities.RS_WEEKEND_ROUTE
        return runCatching {
            val arr = JSONArray(raw)
            if (arr.length() == 0) return DefaultCities.RS_WEEKEND_ROUTE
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
        }.getOrDefault(DefaultCities.RS_WEEKEND_ROUTE)
    }

    fun saveCities(cities: List<City>) {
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
        prefs.edit().putString(KEY_CITIES_JSON, arr.toString()).apply()
    }

    fun resetToDefault(): List<City> {
        prefs.edit().remove(KEY_CITIES_JSON).apply()
        return DefaultCities.RS_WEEKEND_ROUTE
    }

    companion object {
        private const val PREFS_NAME = "cities_prefs"
        private const val KEY_CITIES_JSON = "selected_cities"
    }
}
