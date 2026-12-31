package br.com.pitinga.widgetweather.forecast

import br.com.pitinga.widgetweather.forecast.sources.CptecSource
import br.com.pitinga.widgetweather.forecast.sources.OpenMeteoSource
import br.com.pitinga.widgetweather.model.City
import br.com.pitinga.widgetweather.model.CityForecast
import br.com.pitinga.widgetweather.model.MultiDayCityForecast
import br.com.pitinga.widgetweather.model.MultiDayWeatherSnapshot
import br.com.pitinga.widgetweather.model.NamedDayForecast
import br.com.pitinga.widgetweather.model.WeatherSnapshot
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.max

/**
 * Orchestrates 1..N pluggable [ForecastSource] providers, merges their data via [ForecastMerger],
 * tolerates partial failures of individual sources, and emits display-ready snapshots.
 *
 * To add or remove a forecast source, only change the [sources] list here — UI remains untouched.
 */
class ForecastAggregator(
    private val sources: List<ForecastSource> = defaultSources()
) {

    fun fetchWeekendSnapshot(
        cities: List<City>,
        today: LocalDate,
        nowMillis: Long = System.currentTimeMillis()
    ): Result<WeatherSnapshot> = runCatching {
        val (perSourceData, respondedSources) = fetchAllSources(cities, forecastDays = 8)
        if (perSourceData.isEmpty()) {
            error("Nenhuma fonte de previsão respondeu")
        }
        buildWeekendSnapshot(cities, today, nowMillis, perSourceData, respondedSources)
    }

    fun fetchMultiDaySnapshot(
        cities: List<City>,
        dayCount: Int = 6,
        today: LocalDate,
        nowMillis: Long = System.currentTimeMillis()
    ): Result<MultiDayWeatherSnapshot> = runCatching {
        val (perSourceData, respondedSources) = fetchAllSources(cities, forecastDays = max(8, dayCount + 1))
        if (perSourceData.isEmpty()) {
            error("Nenhuma fonte de previsão respondeu")
        }
        buildMultiDaySnapshot(cities, dayCount, today, nowMillis, perSourceData, respondedSources)
    }

    /**
     * Fetches both Weekend and Multi-Day snapshots in a single deduplicated pass per source,
     * avoiding duplicate requests/rate-limits and guaranteeing identical data for shared cities.
     */
    fun fetchAllSnapshots(
        weekendCities: List<City>,
        sixDayCities: List<City>,
        dayCount: Int = 6,
        today: LocalDate,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<Result<WeatherSnapshot>, Result<MultiDayWeatherSnapshot>> {
        val uniqueCities = (weekendCities + sixDayCities).distinctBy { it.cptecId }
        val (perSourceData, respondedSources) = fetchAllSources(
            uniqueCities,
            forecastDays = max(8, dayCount + 1)
        )
        if (perSourceData.isEmpty()) {
            val err = IllegalStateException("Nenhuma fonte de previsão respondeu")
            return Result.failure<WeatherSnapshot>(err) to Result.failure<MultiDayWeatherSnapshot>(err)
        }
        val weekendResult = runCatching {
            buildWeekendSnapshot(weekendCities, today, nowMillis, perSourceData, respondedSources)
        }
        val sixDayResult = runCatching {
            buildMultiDaySnapshot(sixDayCities, dayCount, today, nowMillis, perSourceData, respondedSources)
        }
        return weekendResult to sixDayResult
    }

    private fun buildWeekendSnapshot(
        cities: List<City>,
        today: LocalDate,
        nowMillis: Long,
        perSourceData: List<Pair<ForecastSource, Map<Int, Map<String, SourceDayForecast>>>>,
        respondedSources: List<ForecastSource>
    ): WeatherSnapshot {
        val allDates = collectSortedDates(perSourceData, today)
        val todaySunday = allDates.firstOrNull()?.takeIf { it.dayOfWeek == DayOfWeek.SUNDAY }
        val fmt = DateTimeFormatter.ofPattern("dd/MM")

        val forecasts = mutableListOf<CityForecast>()
        val usedSourceIds = linkedSetOf<String>()

        if (todaySunday != null) {
            val sunIso = todaySunday.toString()
            for (city in cities) {
                val contributions = collectContributions(city.cptecId, sunIso, perSourceData)
                if (contributions.isEmpty()) continue
                contributions.forEach { usedSourceIds.add(it.sourceId) }
                val sunday = ForecastMerger.mergeDay(contributions)
                forecasts.add(
                    CityForecast(
                        city = city,
                        saturday = sunday,
                        sunday = sunday,
                        alertLevel = ForecastMerger.classifyAlertLevel(sunday.maxTemp),
                        headerBadge = ForecastMerger.formatSingleDayBadge(sunday.maxTemp),
                        usedCptec = contributions.any { it.sourceId == "cptec" },
                        isSundayOnly = true
                    )
                )
            }
            if (forecasts.isEmpty()) error("Resposta vazia ao compilar previsão de domingo")
            return WeatherSnapshot(
                updatedAtMillis = nowMillis,
                forecasts = forecasts,
                weekendDatesLabel = "Dom ${todaySunday.format(fmt)} (Hoje)",
                sourcesLabel = formatSourcesLabel(respondedSources, usedSourceIds)
            )
        }

        val satDate = allDates.firstOrNull { it.dayOfWeek == DayOfWeek.SATURDAY }
            ?: error("Datas de fim de semana indisponíveis")
        val sunDate = allDates.firstOrNull { it.isAfter(satDate) && it.dayOfWeek == DayOfWeek.SUNDAY }
            ?: error("Domingo indisponível")
        val satIso = satDate.toString()
        val sunIso = sunDate.toString()

        for (city in cities) {
            val satContribs = collectContributions(city.cptecId, satIso, perSourceData)
            val sunContribs = collectContributions(city.cptecId, sunIso, perSourceData)
            if (satContribs.isEmpty() && sunContribs.isEmpty()) continue
            satContribs.forEach { usedSourceIds.add(it.sourceId) }
            sunContribs.forEach { usedSourceIds.add(it.sourceId) }

            val saturday = ForecastMerger.mergeDay(satContribs.ifEmpty { sunContribs })
            val sunday = ForecastMerger.mergeDay(sunContribs.ifEmpty { satContribs })
            val weekendPeak = max(saturday.maxTemp, sunday.maxTemp)

            forecasts.add(
                CityForecast(
                    city = city,
                    saturday = saturday,
                    sunday = sunday,
                    alertLevel = ForecastMerger.classifyAlertLevel(weekendPeak),
                    headerBadge = ForecastMerger.formatRangeBadge(saturday.maxTemp, sunday.maxTemp),
                    usedCptec = (satContribs + sunContribs).any { it.sourceId == "cptec" },
                    isSundayOnly = false
                )
            )
        }
        if (forecasts.isEmpty()) error("Resposta vazia ao compilar previsão")

        return WeatherSnapshot(
            updatedAtMillis = nowMillis,
            forecasts = forecasts,
            weekendDatesLabel = "Sáb ${satDate.format(fmt)} • Dom ${sunDate.format(fmt)}",
            sourcesLabel = formatSourcesLabel(respondedSources, usedSourceIds)
        )
    }

    private fun buildMultiDaySnapshot(
        cities: List<City>,
        dayCount: Int,
        today: LocalDate,
        nowMillis: Long,
        perSourceData: List<Pair<ForecastSource, Map<Int, Map<String, SourceDayForecast>>>>,
        respondedSources: List<ForecastSource>
    ): MultiDayWeatherSnapshot {
        val targetDates = collectSortedDates(perSourceData, today).take(dayCount)
        if (targetDates.isEmpty()) error("Datas indisponíveis")

        val forecasts = mutableListOf<MultiDayCityForecast>()
        val usedSourceIds = linkedSetOf<String>()

        for (city in cities) {
            val namedDays = mutableListOf<NamedDayForecast>()
            var usedCptec = false
            for (date in targetDates) {
                val iso = date.toString()
                val contributions = collectContributions(city.cptecId, iso, perSourceData)
                if (contributions.isEmpty()) continue
                contributions.forEach { usedSourceIds.add(it.sourceId) }
                if (contributions.any { it.sourceId == "cptec" }) usedCptec = true
                namedDays.add(
                    NamedDayForecast(
                        isoDate = iso,
                        shortLabel = shortDayLabelPtBr(date),
                        forecast = ForecastMerger.mergeDay(contributions)
                    )
                )
            }
            if (namedDays.isEmpty()) continue
            val maxTemps = namedDays.map { it.forecast.maxTemp }
            val peak = maxTemps.maxOrNull() ?: 0
            val lowMax = maxTemps.minOrNull() ?: 0

            forecasts.add(
                MultiDayCityForecast(
                    city = city,
                    days = namedDays,
                    alertLevel = ForecastMerger.classifyAlertLevel(peak),
                    headerBadge = ForecastMerger.formatRangeBadge(lowMax, peak),
                    usedCptec = usedCptec
                )
            )
        }
        if (forecasts.isEmpty()) error("Resposta vazia ao compilar previsão de $dayCount dias")

        val fmt = DateTimeFormatter.ofPattern("dd/MM")
        val first = targetDates.first()
        val last = targetDates.last()
        val dateRangeLabel =
            "${shortDayLabelPtBr(first).substringBefore(" ")} ${first.format(fmt)} – " +
                "${shortDayLabelPtBr(last).substringBefore(" ")} ${last.format(fmt)}"

        return MultiDayWeatherSnapshot(
            updatedAtMillis = nowMillis,
            forecasts = forecasts,
            dateRangeLabel = dateRangeLabel,
            sourcesLabel = formatSourcesLabel(respondedSources, usedSourceIds)
        )
    }

    private fun fetchAllSources(
        cities: List<City>,
        forecastDays: Int
    ): Pair<List<Pair<ForecastSource, Map<Int, Map<String, SourceDayForecast>>>>, List<ForecastSource>> {
        val loaded = mutableListOf<Pair<ForecastSource, Map<Int, Map<String, SourceDayForecast>>>>()
        val responded = mutableListOf<ForecastSource>()
        for (source in sources) {
            val result = source.fetch(cities, forecastDays)
            val data = result.getOrNull()
            if (!data.isNullOrEmpty()) {
                loaded.add(source to data)
                responded.add(source)
            }
        }
        return loaded to responded
    }

    private fun collectContributions(
        cityId: Int,
        isoDate: String,
        perSourceData: List<Pair<ForecastSource, Map<Int, Map<String, SourceDayForecast>>>>
    ): List<WeightedSourceDay> = perSourceData.mapNotNull { (source, data) ->
        val day = data[cityId]?.get(isoDate) ?: return@mapNotNull null
        WeightedSourceDay(
            sourceId = source.id,
            weight = source.weight,
            forecast = day
        )
    }

    private fun collectSortedDates(
        perSourceData: List<Pair<ForecastSource, Map<Int, Map<String, SourceDayForecast>>>>,
        today: LocalDate
    ): List<LocalDate> = perSourceData
        .flatMap { (_, cityMap) -> cityMap.values.flatMap { it.keys } }
        .mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }
        .filter { !it.isBefore(today) }
        .distinct()
        .sorted()

    private fun formatSourcesLabel(
        responded: List<ForecastSource>,
        usedIds: Set<String>
    ): String {
        val active = responded.filter { it.id in usedIds }
        if (active.isEmpty()) return "—"
        return active.joinToString("+") { it.shortLabel }
    }

    companion object {
        fun defaultSources(): List<ForecastSource> = listOf(
            CptecSource(weight = 0.60),
            OpenMeteoSource(weight = 0.40)
        )

        fun shortDayLabelPtBr(date: LocalDate): String {
            val dow = when (date.dayOfWeek) {
                DayOfWeek.MONDAY -> "Seg"
                DayOfWeek.TUESDAY -> "Ter"
                DayOfWeek.WEDNESDAY -> "Qua"
                DayOfWeek.THURSDAY -> "Qui"
                DayOfWeek.FRIDAY -> "Sex"
                DayOfWeek.SATURDAY -> "Sáb"
                DayOfWeek.SUNDAY -> "Dom"
                else -> ""
            }
            return "$dow %02d".format(date.dayOfMonth)
        }
    }
}
