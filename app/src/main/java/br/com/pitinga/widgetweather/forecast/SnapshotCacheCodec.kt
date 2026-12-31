package br.com.pitinga.widgetweather.forecast

import br.com.pitinga.widgetweather.model.AlertLevel
import br.com.pitinga.widgetweather.model.City
import br.com.pitinga.widgetweather.model.CityForecast
import br.com.pitinga.widgetweather.model.DayForecast
import br.com.pitinga.widgetweather.model.MultiDayCityForecast
import br.com.pitinga.widgetweather.model.MultiDayWeatherSnapshot
import br.com.pitinga.widgetweather.model.NamedDayForecast
import br.com.pitinga.widgetweather.model.WeatherSnapshot
import org.json.JSONArray
import org.json.JSONObject

/**
 * Serializes and deserializes *already resolved* domain snapshots so the cache
 * is completely independent of any external API schema (Open-Meteo JSON, CPTEC XML, etc.).
 */
object SnapshotCacheCodec {

    fun encodeWeekend(snapshot: WeatherSnapshot): String {
        val root = JSONObject()
            .put("updatedAtMillis", snapshot.updatedAtMillis)
            .put("weekendDatesLabel", snapshot.weekendDatesLabel)
            .put("sourcesLabel", snapshot.sourcesLabel)
        val arr = JSONArray()
        for (item in snapshot.forecasts) {
            arr.put(
                JSONObject()
                    .put("city", encodeCity(item.city))
                    .put("saturday", encodeDay(item.saturday))
                    .put("sunday", encodeDay(item.sunday))
                    .put("alertLevel", item.alertLevel.name)
                    .put("headerBadge", item.headerBadge)
                    .put("usedCptec", item.usedCptec)
                    .put("isSundayOnly", item.isSundayOnly)
            )
        }
        return root.put("forecasts", arr).toString()
    }

    fun decodeWeekend(json: String): WeatherSnapshot? = runCatching {
        val root = JSONObject(json)
        val arr = root.getJSONArray("forecasts")
        val forecasts = (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            CityForecast(
                city = decodeCity(obj.getJSONObject("city")),
                saturday = decodeDay(obj.getJSONObject("saturday")),
                sunday = decodeDay(obj.getJSONObject("sunday")),
                alertLevel = AlertLevel.valueOf(obj.getString("alertLevel")),
                headerBadge = obj.getString("headerBadge"),
                usedCptec = obj.optBoolean("usedCptec", false),
                isSundayOnly = obj.optBoolean("isSundayOnly", false)
            )
        }
        WeatherSnapshot(
            updatedAtMillis = root.getLong("updatedAtMillis"),
            forecasts = forecasts,
            weekendDatesLabel = root.optString("weekendDatesLabel", ""),
            sourcesLabel = root.optString("sourcesLabel", "")
        )
    }.getOrNull()

    fun encodeMultiDay(snapshot: MultiDayWeatherSnapshot): String {
        val root = JSONObject()
            .put("updatedAtMillis", snapshot.updatedAtMillis)
            .put("dateRangeLabel", snapshot.dateRangeLabel)
            .put("sourcesLabel", snapshot.sourcesLabel)
        val arr = JSONArray()
        for (item in snapshot.forecasts) {
            val daysArr = JSONArray()
            for (d in item.days) {
                daysArr.put(
                    JSONObject()
                        .put("isoDate", d.isoDate)
                        .put("shortLabel", d.shortLabel)
                        .put("forecast", encodeDay(d.forecast))
                )
            }
            arr.put(
                JSONObject()
                    .put("city", encodeCity(item.city))
                    .put("days", daysArr)
                    .put("alertLevel", item.alertLevel.name)
                    .put("headerBadge", item.headerBadge)
                    .put("usedCptec", item.usedCptec)
            )
        }
        return root.put("forecasts", arr).toString()
    }

    fun decodeMultiDay(json: String): MultiDayWeatherSnapshot? = runCatching {
        val root = JSONObject(json)
        val arr = root.getJSONArray("forecasts")
        val forecasts = (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            val daysArr = obj.getJSONArray("days")
            val days = (0 until daysArr.length()).map { j ->
                val d = daysArr.getJSONObject(j)
                NamedDayForecast(
                    isoDate = d.getString("isoDate"),
                    shortLabel = d.getString("shortLabel"),
                    forecast = decodeDay(d.getJSONObject("forecast"))
                )
            }
            MultiDayCityForecast(
                city = decodeCity(obj.getJSONObject("city")),
                days = days,
                alertLevel = AlertLevel.valueOf(obj.getString("alertLevel")),
                headerBadge = obj.getString("headerBadge"),
                usedCptec = obj.optBoolean("usedCptec", false)
            )
        }
        MultiDayWeatherSnapshot(
            updatedAtMillis = root.getLong("updatedAtMillis"),
            forecasts = forecasts,
            dateRangeLabel = root.optString("dateRangeLabel", ""),
            sourcesLabel = root.optString("sourcesLabel", "")
        )
    }.getOrNull()

    private fun encodeCity(city: City): JSONObject = JSONObject()
        .put("number", city.number)
        .put("name", city.name)
        .put("latitude", city.latitude)
        .put("longitude", city.longitude)
        .put("cptecId", city.cptecId)

    private fun decodeCity(obj: JSONObject): City = City(
        number = obj.getInt("number"),
        name = obj.getString("name"),
        latitude = obj.getDouble("latitude"),
        longitude = obj.getDouble("longitude"),
        cptecId = obj.getInt("cptecId")
    )

    private fun encodeDay(day: DayForecast): JSONObject = JSONObject()
        .put("minTemp", day.minTemp)
        .put("maxTemp", day.maxTemp)
        .put("rainProbability", day.rainProbability)
        .put("weatherCode", day.weatherCode)
        .put("weatherEmoji", day.weatherEmoji)
        .put("morningRainProbability", day.morningRainProbability)
        .put("afternoonRainProbability", day.afternoonRainProbability)
        .put("hasRainProbability", day.hasRainProbability)

    private fun decodeDay(obj: JSONObject): DayForecast {
        val rain = obj.getInt("rainProbability")
        return DayForecast(
            minTemp = obj.getInt("minTemp"),
            maxTemp = obj.getInt("maxTemp"),
            rainProbability = rain,
            weatherCode = obj.optInt("weatherCode", 0),
            weatherEmoji = obj.optString("weatherEmoji", WeatherCondition.PARTLY_CLOUDY.emoji),
            morningRainProbability = obj.optInt("morningRainProbability", rain),
            afternoonRainProbability = obj.optInt("afternoonRainProbability", rain),
            hasRainProbability = obj.optBoolean("hasRainProbability", true)
        )
    }
}
