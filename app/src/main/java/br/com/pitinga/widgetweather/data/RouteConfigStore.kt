package br.com.pitinga.widgetweather.data

import android.content.Context
import br.com.pitinga.widgetweather.model.Municipality
import br.com.pitinga.widgetweather.model.RouteConfig
import br.com.pitinga.widgetweather.model.RouteCriteria
import br.com.pitinga.widgetweather.model.RouteDayMode
import br.com.pitinga.widgetweather.route.MunicipalityCatalog
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persists user route planning preferences (`route_config_prefs.xml`).
 * Ships a ready-to-test Serra Gaúcha preset when unconfigured.
 */
class RouteConfigStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadConfig(catalog: List<Municipality>): RouteConfig {
        val raw = prefs.getString(KEY_CONFIG_JSON, null)
        if (!raw.isNullOrBlank()) {
            decode(raw)?.let { return it }
        }
        return defaultSerraGauchaConfig(catalog)
    }

    fun saveConfig(config: RouteConfig) {
        prefs.edit().putString(KEY_CONFIG_JSON, encode(config)).apply()
    }

    fun resetToDefault(catalog: List<Municipality>): RouteConfig {
        prefs.edit().remove(KEY_CONFIG_JSON).apply()
        return defaultSerraGauchaConfig(catalog)
    }

    private fun encode(config: RouteConfig): String {
        val anchorsArr = JSONArray()
        config.regionAnchors.forEach { anchorsArr.put(encodeMunicipality(it)) }
        val blockedArr = JSONArray()
        config.blockedIbgeIds.forEach { blockedArr.put(it) }

        val criteriaObj = JSONObject()
            .put("idealMinTempC", config.criteria.idealMinTempC)
            .put("idealMaxTempC", config.criteria.idealMaxTempC)
            .put("maxAcceptableRainPct", config.criteria.maxAcceptableRainPct)
            .put("targetMinKm", config.criteria.targetMinKm)
            .put("targetMaxKm", config.criteria.targetMaxKm)
            .put("minStops", config.criteria.minStops)
            .put("maxStops", config.criteria.maxStops)
            .put("regionBufferKm", config.criteria.regionBufferKm)
            .put("excludeUnpaved", config.criteria.excludeUnpaved)

        return JSONObject()
            .put("anchors", anchorsArr)
            .put("origin", encodeMunicipality(config.origin))
            .put("destination", encodeMunicipality(config.destination))
            .put("blocked", blockedArr)
            .put("dayMode", config.dayMode.name)
            .put("specificIsoDate", config.specificIsoDate ?: JSONObject.NULL)
            .put("useOnlySavedCities", config.useOnlySavedCities)
            .put("criteria", criteriaObj)
            .toString()
    }

    private fun decode(raw: String): RouteConfig? = runCatching {
        val root = JSONObject(raw)
        val anchorsArr = root.getJSONArray("anchors")
        val anchors = (0 until anchorsArr.length()).map { decodeMunicipality(anchorsArr.getJSONObject(it)) }
        if (anchors.isEmpty()) return null
        val origin = decodeMunicipality(root.getJSONObject("origin"))
        val destination = decodeMunicipality(root.getJSONObject("destination"))
        val blockedArr = root.optJSONArray("blocked") ?: JSONArray()
        val blocked = (0 until blockedArr.length()).map { blockedArr.getInt(it) }.toSet()
        val dayMode = runCatching {
            RouteDayMode.valueOf(root.optString("dayMode", RouteDayMode.WEEKEND.name))
        }.getOrDefault(RouteDayMode.WEEKEND)
        val specificDate = if (root.isNull("specificIsoDate")) null else root.optString("specificIsoDate").takeIf { it.isNotBlank() }
        val cObj = root.optJSONObject("criteria")
        val criteria = if (cObj != null) {
            RouteCriteria(
                idealMinTempC = cObj.optInt("idealMinTempC", 12),
                idealMaxTempC = cObj.optInt("idealMaxTempC", 24),
                maxAcceptableRainPct = cObj.optInt("maxAcceptableRainPct", 40),
                targetMinKm = cObj.optInt("targetMinKm", 150),
                targetMaxKm = cObj.optInt("targetMaxKm", 350),
                minStops = cObj.optInt("minStops", 4),
                maxStops = cObj.optInt("maxStops", 8),
                regionBufferKm = cObj.optDouble("regionBufferKm", 10.0),
                excludeUnpaved = cObj.optBoolean("excludeUnpaved", true)
            )
        } else {
            RouteCriteria()
        }
        RouteConfig(
            regionAnchors = anchors,
            origin = origin,
            destination = destination,
            blockedIbgeIds = blocked,
            dayMode = dayMode,
            specificIsoDate = specificDate,
            criteria = criteria,
            useOnlySavedCities = root.optBoolean("useOnlySavedCities", false)
        )
    }.getOrNull()

    private fun encodeMunicipality(m: Municipality): JSONObject = JSONObject()
        .put("ibgeId", m.ibgeId)
        .put("name", m.name)
        .put("uf", m.uf)
        .put("latitude", m.latitude)
        .put("longitude", m.longitude)
        .put("cptecId", m.cptecId)

    private fun decodeMunicipality(obj: JSONObject): Municipality = Municipality(
        ibgeId = obj.getInt("ibgeId"),
        name = obj.getString("name"),
        uf = obj.getString("uf"),
        latitude = obj.getDouble("latitude"),
        longitude = obj.getDouble("longitude"),
        cptecId = obj.optInt("cptecId", 0)
    )

    companion object {
        const val PREFS_NAME = "route_config_prefs"
        private const val KEY_CONFIG_JSON = "route_config_v1"

        fun defaultSerraGauchaConfig(catalog: List<Municipality>): RouteConfig {
            val poa = MunicipalityCatalog.findByNameAndUf(catalog, "Porto Alegre", "RS")
                ?: Municipality(4314902, "Porto Alegre", "RS", -30.0346, -51.2177, cptecId = 237)
            val caxias = MunicipalityCatalog.findByNameAndUf(catalog, "Caxias do Sul", "RS")
                ?: Municipality(4305108, "Caxias do Sul", "RS", -29.1678, -51.1794, cptecId = 1368)
            val saoChico = MunicipalityCatalog.findByNameAndUf(catalog, "São Francisco de Paula", "RS")
                ?: Municipality(4318200, "São Francisco de Paula", "RS", -29.4472, -50.5836)
            val montenegro = MunicipalityCatalog.findByNameAndUf(catalog, "Montenegro", "RS")
                ?: Municipality(4312401, "Montenegro", "RS", -29.6889, -51.4608, cptecId = 3356)
            return RouteConfig(
                regionAnchors = listOf(caxias, saoChico, poa, montenegro),
                origin = poa,
                destination = poa,
                blockedIbgeIds = emptySet(),
                dayMode = RouteDayMode.WEEKEND,
                criteria = RouteCriteria()
            )
        }
    }
}
