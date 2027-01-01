package br.com.pitinga.widgetweather.data

import android.content.Context
import br.com.pitinga.widgetweather.forecast.ForecastMerger
import br.com.pitinga.widgetweather.forecast.SourceDayForecast
import br.com.pitinga.widgetweather.forecast.WeatherCondition
import br.com.pitinga.widgetweather.forecast.WeightedSourceDay
import br.com.pitinga.widgetweather.forecast.sources.OpenMeteoSource
import br.com.pitinga.widgetweather.model.City
import br.com.pitinga.widgetweather.model.CityDayWeather
import br.com.pitinga.widgetweather.model.DayForecast
import br.com.pitinga.widgetweather.model.DayRouteBundle
import br.com.pitinga.widgetweather.model.Municipality
import br.com.pitinga.widgetweather.model.PlannedRoute
import br.com.pitinga.widgetweather.model.RouteConfig
import br.com.pitinga.widgetweather.model.RouteDayMode
import br.com.pitinga.widgetweather.model.RouteGeometry
import br.com.pitinga.widgetweather.model.RoutePlanResult
import br.com.pitinga.widgetweather.model.WidgetListType
import br.com.pitinga.widgetweather.route.FallbackChainRouteGeometryProvider
import br.com.pitinga.widgetweather.route.HaversineFallbackRouteProvider
import br.com.pitinga.widgetweather.route.MunicipalityCatalog
import br.com.pitinga.widgetweather.route.OsrmRouteProvider
import br.com.pitinga.widgetweather.route.RouteGeometryProvider
import br.com.pitinga.widgetweather.route.RoutePlanner
import br.com.pitinga.widgetweather.route.RouteSummaryFormatter
import br.com.pitinga.widgetweather.route.ValhallaRouteProvider
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Orchestrates offline IBGE catalog loading, batch regional weather lookup via [OpenMeteoSource],
 * reuse of cached widget CPTEC+Open-Meteo forecasts on matching cities, deterministic route planning,
 * disk-cached road routing (`Valhalla -> OSRM -> Haversine`), and on-demand alternative enrichment.
 */
class RouteRepository(
    private val context: Context,
    private val openMeteoSource: OpenMeteoSource = OpenMeteoSource(weight = 1.0),
    private val routeProvider: RouteGeometryProvider = FallbackChainRouteGeometryProvider(
        listOf(
            ValhallaRouteProvider(),
            OsrmRouteProvider(),
            HaversineFallbackRouteProvider()
        )
    )
) {
    private val geometryCache = RouteGeometryCache(context)
    private val cityStore = CityStore(context)
    private val weatherRepository = WeatherRepository(context)

    fun loadCatalog(): List<Municipality> {
        cachedCatalog?.let { return it }
        synchronized(catalogLock) {
            cachedCatalog?.let { return it }
            val text = context.assets.open(ASSET_FILE_NAME).bufferedReader(Charsets.UTF_8).use { it.readText() }
            val parsed = MunicipalityCatalog.parseCsv(text)
            cachedCatalog = parsed
            return parsed
        }
    }

    fun savedWidgetCities(): List<City> =
        (cityStore.loadCities(WidgetListType.WEEKEND) + cityStore.loadCities(WidgetListType.SIX_DAY))
            .distinctBy { "${it.cptecId}:${it.name}" }

    fun generatePlan(
        config: RouteConfig,
        today: LocalDate = LocalDate.now(ZoneId.of("America/Sao_Paulo"))
    ): Result<RoutePlanResult> = runCatching {
        val catalog = loadCatalog()
        val savedCities = savedWidgetCities()
        val (regionPolygon, candidates) = MunicipalityCatalog.selectCandidatesInRegion(
            all = catalog,
            config = config,
            savedCities = savedCities,
            maxCandidates = MAX_WEATHER_CANDIDATES
        )
        require(candidates.isNotEmpty()) { "Nenhuma cidade encontrada na região selecionada" }

        // Pass ibgeId as lookup key so every municipality stays uniquely keyed in OpenMeteoSource.
        val tempCities = candidates.mapIndexed { idx, m ->
            City(
                number = idx + 1,
                name = m.name,
                latitude = m.latitude,
                longitude = m.longitude,
                cptecId = m.ibgeId
            )
        }
        val weatherMap = openMeteoSource.fetch(tempCities, forecastDays = 8).getOrThrow()
        val targetDates = resolveTargetDates(config, today)
        require(targetDates.isNotEmpty()) { "Datas de previsão indisponíveis" }

        val widgetSixDayCache = weatherRepository.loadCachedSixDay()
        val favoriteNames = savedCities.map { MunicipalityCatalog.normalize(it.name) }.toSet()
        val blockedMunicipalities = resolveBlockedMunicipalities(catalog, config.blockedIbgeIds)

        val bundles = mutableListOf<DayRouteBundle>()
        val fmt = DateTimeFormatter.ofPattern("dd/MM")

        for ((date, dayLabel) in targetDates) {
            val iso = date.toString()
            val cityWeathers = candidates.mapNotNull { m ->
                val rawSourceDay = weatherMap[m.ibgeId]?.get(iso)
                val cachedOverride = findCachedSixDayForecast(widgetSixDayCache, m, iso)
                val dayForecast = when {
                    cachedOverride != null -> enrichWmoFromEmoji(cachedOverride)
                    rawSourceDay != null -> sourceDayToDayForecast(rawSourceDay)
                    else -> return@mapNotNull null
                }
                CityDayWeather(
                    municipality = m,
                    isoDate = iso,
                    dayLabel = dayLabel,
                    forecast = dayForecast,
                    isSavedFavorite = m.cptecId != 0 || MunicipalityCatalog.normalize(m.name) in favoriteNames
                )
            }

            if (cityWeathers.isEmpty()) continue
            val planned = RoutePlanner.planForDay(config, iso, dayLabel, cityWeathers)
            if (planned.isEmpty()) continue

            // Fetch real road geometry eagerly only for the top option per day to honor server fair-use.
            val enrichedTop = enrichGeometry(planned.first(), blockedMunicipalities, config.criteria.excludeUnpaved)
            val allRoutes = listOf(enrichedTop) + planned.drop(1)
            val bestScore = enrichedTop.averageScore
            val labelWithDate = if (dayLabel.contains(date.format(fmt))) dayLabel else "$dayLabel (${date.format(fmt)})"

            bundles.add(
                DayRouteBundle(
                    isoDate = iso,
                    dayLabel = labelWithDate,
                    isBestWindow = false,
                    routes = allRoutes,
                    bestScore = bestScore
                )
            )
        }

        require(bundles.isNotEmpty()) { "Não foi possível gerar rotas para as datas selecionadas" }

        RoutePlanResult(
            config = config,
            regionPolygon = regionPolygon,
            candidateCountInRegion = candidates.size,
            evaluatedCount = candidates.size,
            dayBundles = RoutePlanner.pickBestWindow(bundles),
            generatedAtMillis = System.currentTimeMillis()
        )
    }

    /**
     * Lazily fetches/caches real road geometry when the user taps an alternative route tab.
     */
    fun enrichRouteGeometry(route: PlannedRoute, config: RouteConfig): PlannedRoute {
        val blocked = resolveBlockedMunicipalities(loadCatalog(), config.blockedIbgeIds)
        return enrichGeometry(route, blocked, config.criteria.excludeUnpaved)
    }

    private fun enrichGeometry(
        route: PlannedRoute,
        blockedMunicipalities: List<Municipality>,
        excludeUnpaved: Boolean
    ): PlannedRoute {
        val waypoints = route.geometry.coordinates.ifEmpty {
            route.stops.map { it.municipality.toGeoPoint() }
        }
        val cached = geometryCache.get(waypoints, blockedMunicipalities, excludeUnpaved)
        val geometry: RouteGeometry = if (cached != null) {
            cached
        } else {
            val fetched = routeProvider.fetchRoute(waypoints, blockedMunicipalities, excludeUnpaved)
                .getOrElse { return route }
            geometryCache.put(waypoints, blockedMunicipalities, excludeUnpaved, fetched)
            fetched
        }
        val summary = RouteSummaryFormatter.formatSummary(
            dayLabel = route.dayLabel,
            stops = route.stops,
            averageMaxTempC = route.averageMaxTempC,
            maxRainPct = route.maxRainPct
        )
        return route.copy(geometry = geometry, summaryText = summary)
    }

    private fun resolveTargetDates(config: RouteConfig, today: LocalDate): List<Pair<LocalDate, String>> {
        val fmt = DateTimeFormatter.ofPattern("dd/MM")
        if (config.dayMode == RouteDayMode.SPECIFIC_DATE && !config.specificIsoDate.isNullOrBlank()) {
            val parsed = runCatching { LocalDate.parse(config.specificIsoDate) }.getOrNull()
            if (parsed != null && !parsed.isBefore(today)) {
                return listOf(parsed to "${fullDayNamePtBr(parsed.dayOfWeek)} (${parsed.format(fmt)})")
            }
        }
        // Default: Weekend (Saturday & Sunday), or Sunday (Hoje) if today is already Sunday.
        if (today.dayOfWeek == DayOfWeek.SUNDAY) {
            return listOf(today to "Domingo (${today.format(fmt)})")
        }
        val upcoming = (0..7).map { today.plusDays(it.toLong()) }
        val sat = upcoming.firstOrNull { it.dayOfWeek == DayOfWeek.SATURDAY } ?: today
        val sun = upcoming.firstOrNull { it.isAfter(sat) && it.dayOfWeek == DayOfWeek.SUNDAY } ?: sat.plusDays(1)
        return listOf(
            sat to "Sábado (${sat.format(fmt)})",
            sun to "Domingo (${sun.format(fmt)})"
        )
    }

    private fun resolveBlockedMunicipalities(catalog: List<Municipality>, blockedIds: Set<Int>): List<Municipality> {
        if (blockedIds.isEmpty()) return emptyList()
        return catalog.filter { it.ibgeId in blockedIds }
    }

    private fun findCachedSixDayForecast(
        snapshot: br.com.pitinga.widgetweather.model.MultiDayWeatherSnapshot?,
        municipality: Municipality,
        isoDate: String
    ): DayForecast? {
        if (snapshot == null) return null
        val normTarget = MunicipalityCatalog.normalize(municipality.name)
        val cityForecast = snapshot.forecasts.firstOrNull {
            (municipality.cptecId != 0 && it.city.cptecId == municipality.cptecId) ||
                MunicipalityCatalog.normalize(it.city.name) == normTarget
        } ?: return null
        return cityForecast.days.firstOrNull { it.isoDate == isoDate }?.forecast
    }

    private fun sourceDayToDayForecast(day: SourceDayForecast): DayForecast {
        val merged = ForecastMerger.mergeDay(
            listOf(WeightedSourceDay(sourceId = "open_meteo", weight = 1.0, forecast = day))
        )
        return merged.copy(weatherCode = conditionToRepresentativeWmo(day.condition))
    }

    private fun enrichWmoFromEmoji(forecast: DayForecast): DayForecast {
        if (forecast.weatherCode != 0) return forecast
        val wmo = when (forecast.weatherEmoji) {
            "⛈️", "🌩️" -> 95
            "🌧️" -> 63
            "🌦️" -> 53
            "🌫️" -> 45
            "☁️" -> 3
            "🌤️", "⛅" -> 2
            else -> 0
        }
        return forecast.copy(weatherCode = wmo)
    }

    private fun conditionToRepresentativeWmo(condition: WeatherCondition?): Int = when (condition) {
        WeatherCondition.STORM -> 95
        WeatherCondition.RAIN -> 63
        WeatherCondition.SHOWERS -> 53
        WeatherCondition.FOG -> 45
        WeatherCondition.CLOUDY -> 3
        WeatherCondition.PARTLY_CLOUDY -> 2
        WeatherCondition.CLEAR, null -> 0
    }

    private fun fullDayNamePtBr(dow: DayOfWeek): String = when (dow) {
        DayOfWeek.MONDAY -> "Segunda"
        DayOfWeek.TUESDAY -> "Terça"
        DayOfWeek.WEDNESDAY -> "Quarta"
        DayOfWeek.THURSDAY -> "Quinta"
        DayOfWeek.FRIDAY -> "Sexta"
        DayOfWeek.SATURDAY -> "Sábado"
        DayOfWeek.SUNDAY -> "Domingo"
    }

    companion object {
        const val ASSET_FILE_NAME = "br_municipalities.csv"
        const val MAX_WEATHER_CANDIDATES = 35
        private val catalogLock = Any()
        @Volatile
        private var cachedCatalog: List<Municipality>? = null
    }
}
