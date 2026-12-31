package br.com.pitinga.widgetweather.data

import android.content.Context
import br.com.pitinga.widgetweather.forecast.ForecastAggregator
import br.com.pitinga.widgetweather.forecast.SnapshotCacheCodec
import br.com.pitinga.widgetweather.model.City
import br.com.pitinga.widgetweather.model.CptecDayForecast
import br.com.pitinga.widgetweather.model.MultiDayWeatherSnapshot
import br.com.pitinga.widgetweather.model.WeatherSnapshot
import br.com.pitinga.widgetweather.model.WidgetListType
import org.json.JSONObject
import java.time.LocalDate
import java.time.ZoneId

/**
 * Thin persistence & facade layer for the presentation tier.
 *
 * All multi-source fetching, weighting, merging, and conflict resolution live inside
 * [ForecastAggregator] and [br.com.pitinga.widgetweather.forecast.ForecastMerger].
 * The UI and widgets only ever read display-ready [WeatherSnapshot] / [MultiDayWeatherSnapshot].
 */
class WeatherRepository(
    private val context: Context,
    private val aggregator: ForecastAggregator = ForecastAggregator()
) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun brazilToday(): LocalDate =
        LocalDate.now(ZoneId.of("America/Sao_Paulo"))

    private fun citiesSignature(cities: List<City>): String =
        cities.joinToString(",") { "${it.cptecId}:${it.name}" }

    fun loadCached(
        cities: List<City> = CityStore(context).loadCities(WidgetListType.WEEKEND)
    ): WeatherSnapshot? {
        val savedSig = prefs.getString(KEY_SIG, null)
        if (!savedSig.isNullOrEmpty() && savedSig != citiesSignature(cities)) return null

        prefs.getString(KEY_RESOLVED_WEEKEND, null)?.let { encoded ->
            SnapshotCacheCodec.decodeWeekend(encoded)?.let { return it }
        }
        // Seamless one-time migration fallback for caches written before v0.10.0.
        return loadLegacyWeekend(cities)
    }

    fun loadCachedSixDay(
        cities: List<City> = CityStore(context).loadCities(WidgetListType.SIX_DAY)
    ): MultiDayWeatherSnapshot? {
        val savedSig = prefs.getString(KEY_SIG_6D, null)
        if (!savedSig.isNullOrEmpty() && savedSig != citiesSignature(cities)) return null

        prefs.getString(KEY_RESOLVED_6D, null)?.let { encoded ->
            SnapshotCacheCodec.decodeMultiDay(encoded)?.let { return it }
        }
        return loadLegacySixDay(cities)
    }

    fun fetchAndCache(
        cities: List<City> = CityStore(context).loadCities(WidgetListType.WEEKEND)
    ): Result<WeatherSnapshot> {
        val today = brazilToday()
        return aggregator.fetchWeekendSnapshot(cities, today).onSuccess { snapshot ->
            prefs.edit()
                .putString(KEY_RESOLVED_WEEKEND, SnapshotCacheCodec.encodeWeekend(snapshot))
                .putString(KEY_SIG, citiesSignature(cities))
                .putLong(KEY_UPDATED_AT, snapshot.updatedAtMillis)
                .apply()
        }
    }

    fun fetchAndCacheSixDay(
        cities: List<City> = CityStore(context).loadCities(WidgetListType.SIX_DAY)
    ): Result<MultiDayWeatherSnapshot> {
        val today = brazilToday()
        return aggregator.fetchMultiDaySnapshot(cities, SIX_DAY_COUNT, today).onSuccess { snapshot ->
            prefs.edit()
                .putString(KEY_RESOLVED_6D, SnapshotCacheCodec.encodeMultiDay(snapshot))
                .putString(KEY_SIG_6D, citiesSignature(cities))
                .putLong(KEY_UPDATED_AT_6D, snapshot.updatedAtMillis)
                .apply()
        }
    }

    fun fetchAndCacheAll(
        weekendCities: List<City> = CityStore(context).loadCities(WidgetListType.WEEKEND),
        sixDayCities: List<City> = CityStore(context).loadCities(WidgetListType.SIX_DAY)
    ): Pair<Result<WeatherSnapshot>, Result<MultiDayWeatherSnapshot>> {
        val today = brazilToday()
        val (weekendResult, sixDayResult) = aggregator.fetchAllSnapshots(
            weekendCities = weekendCities,
            sixDayCities = sixDayCities,
            dayCount = SIX_DAY_COUNT,
            today = today
        )
        weekendResult.onSuccess { snapshot ->
            prefs.edit()
                .putString(KEY_RESOLVED_WEEKEND, SnapshotCacheCodec.encodeWeekend(snapshot))
                .putString(KEY_SIG, citiesSignature(weekendCities))
                .putLong(KEY_UPDATED_AT, snapshot.updatedAtMillis)
                .apply()
        }
        sixDayResult.onSuccess { snapshot ->
            prefs.edit()
                .putString(KEY_RESOLVED_6D, SnapshotCacheCodec.encodeMultiDay(snapshot))
                .putString(KEY_SIG_6D, citiesSignature(sixDayCities))
                .putLong(KEY_UPDATED_AT_6D, snapshot.updatedAtMillis)
                .apply()
        }
        return weekendResult to sixDayResult
    }

    private fun loadLegacyWeekend(cities: List<City>): WeatherSnapshot? {
        val raw = prefs.getString(KEY_RAW_JSON, null) ?: return null
        val updatedAt = prefs.getLong(KEY_UPDATED_AT, 0L)
        val cptecMap = decodeCptecCache(prefs.getString(KEY_CPTEC_XML_MAP, null))
        val today = brazilToday()
        return runCatching {
            val forecasts = WeatherParser.parseBatchResponse(raw, cities, today, cptecMap)
            if (forecasts.isEmpty()) null
            else WeatherSnapshot(
                updatedAtMillis = updatedAt,
                forecasts = forecasts,
                weekendDatesLabel = WeatherParser.extractWeekendDatesLabel(raw, today),
                sourcesLabel = if (forecasts.any { it.usedCptec }) "CPTEC+Multi" else "Multi"
            )
        }.getOrNull()
    }

    private fun loadLegacySixDay(cities: List<City>): MultiDayWeatherSnapshot? {
        val raw = prefs.getString(KEY_RAW_JSON_6D, null) ?: return null
        val updatedAt = prefs.getLong(KEY_UPDATED_AT_6D, 0L)
        val cptecMap = decodeCptecCache(prefs.getString(KEY_CPTEC_XML_MAP_6D, null))
        val today = brazilToday()
        return runCatching {
            val forecasts = WeatherParser.parseMultiDayBatchResponse(raw, cities, SIX_DAY_COUNT, today, cptecMap)
            if (forecasts.isEmpty()) null
            else MultiDayWeatherSnapshot(
                updatedAtMillis = updatedAt,
                forecasts = forecasts,
                dateRangeLabel = WeatherParser.extractMultiDayRangeLabel(raw, SIX_DAY_COUNT, today),
                sourcesLabel = if (forecasts.any { it.usedCptec }) "CPTEC+Multi" else "Multi"
            )
        }.getOrNull()
    }

    private fun decodeCptecCache(jsonStr: String?): Map<Int, Map<String, CptecDayForecast>> {
        if (jsonStr.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(jsonStr)
            val result = mutableMapOf<Int, Map<String, CptecDayForecast>>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val id = k.toIntOrNull() ?: continue
                result[id] = CptecParser.parseForecastXml(obj.getString(k))
            }
            result
        }.getOrDefault(emptyMap())
    }

    companion object {
        const val SIX_DAY_COUNT = 6
        private const val PREFS_NAME = "weather_cache"
        private const val KEY_RESOLVED_WEEKEND = "resolved_weekend_snapshot"
        private const val KEY_RESOLVED_6D = "resolved_6d_snapshot"
        private const val KEY_RAW_JSON = "raw_json"
        private const val KEY_CPTEC_XML_MAP = "cptec_xml_map"
        private const val KEY_SIG = "cities_sig"
        private const val KEY_UPDATED_AT = "updated_at"
        private const val KEY_RAW_JSON_6D = "raw_json_6d"
        private const val KEY_CPTEC_XML_MAP_6D = "cptec_xml_map_6d"
        private const val KEY_SIG_6D = "cities_sig_6d"
        private const val KEY_UPDATED_AT_6D = "updated_at_6d"
    }
}
