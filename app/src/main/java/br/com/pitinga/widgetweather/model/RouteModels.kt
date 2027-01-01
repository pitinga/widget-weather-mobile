package br.com.pitinga.widgetweather.model

data class GeoPoint(
    val latitude: Double,
    val longitude: Double
)

data class Municipality(
    val ibgeId: Int,
    val name: String,
    val uf: String,
    val latitude: Double,
    val longitude: Double,
    val cptecId: Int = 0
) {
    val displayLabel: String
        get() = "$name ($uf)"

    fun toGeoPoint(): GeoPoint = GeoPoint(latitude, longitude)
}

enum class RouteDayMode {
    WEEKEND,
    SPECIFIC_DATE
}

enum class RouteStrategy(val id: String, val title: String) {
    RECOMMENDED("recommended", "Rota Recomendada"),
    DRIEST("driest", "Mais Seca"),
    COOLEST_SHORT("coolest", "Mais Fresca")
}

enum class RouteGeometrySource(val label: String) {
    VALHALLA("Valhalla/OSM"),
    OSRM("OSRM/OSM"),
    HAVERSINE_FALLBACK("Estimativa linear (offline)")
}

data class RouteCriteria(
    val idealMinTempC: Int = 12,
    val idealMaxTempC: Int = 24,
    val maxAcceptableRainPct: Int = 40,
    val targetMinKm: Int = 150,
    val targetMaxKm: Int = 350,
    val minStops: Int = 4,
    val maxStops: Int = 8,
    val regionBufferKm: Double = 10.0,
    val excludeUnpaved: Boolean = true
)

data class RouteConfig(
    val regionAnchors: List<Municipality>,
    val origin: Municipality,
    val destination: Municipality,
    val blockedIbgeIds: Set<Int> = emptySet(),
    val dayMode: RouteDayMode = RouteDayMode.WEEKEND,
    val specificIsoDate: String? = null,
    val criteria: RouteCriteria = RouteCriteria(),
    val useOnlySavedCities: Boolean = false
) {
    val isRoundTrip: Boolean
        get() = origin.ibgeId == destination.ibgeId
}

data class CityDayWeather(
    val municipality: Municipality,
    val isoDate: String,
    val dayLabel: String,
    val forecast: DayForecast,
    val isSavedFavorite: Boolean = false
)

data class ScoredCity(
    val weather: CityDayWeather,
    val totalScore: Double,
    val rainScore: Double,
    val tempScore: Double,
    val passedStrictFilters: Boolean
)

data class RouteGeometry(
    val coordinates: List<GeoPoint>,
    val distanceKm: Double,
    val durationMinutes: Int,
    val source: RouteGeometrySource,
    val avoidedBlockedCitiesStrictly: Boolean,
    val blockedProximityWarnings: List<String> = emptyList()
)

data class PlannedRoute(
    val strategy: RouteStrategy,
    val isoDate: String,
    val dayLabel: String,
    val stops: List<CityDayWeather>,
    val geometry: RouteGeometry,
    val averageScore: Double,
    val averageMaxTempC: Double,
    val maxRainPct: Int,
    val summaryText: String,
    val relaxedWeatherWarning: String? = null
)

data class DayRouteBundle(
    val isoDate: String,
    val dayLabel: String,
    val isBestWindow: Boolean,
    val routes: List<PlannedRoute>,
    val bestScore: Double
)

data class RoutePlanResult(
    val config: RouteConfig,
    val regionPolygon: List<GeoPoint>,
    val candidateCountInRegion: Int,
    val evaluatedCount: Int,
    val dayBundles: List<DayRouteBundle>,
    val generatedAtMillis: Long
)
