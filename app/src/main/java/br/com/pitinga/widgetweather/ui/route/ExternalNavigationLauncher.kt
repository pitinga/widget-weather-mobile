package br.com.pitinga.widgetweather.ui.route

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import br.com.pitinga.widgetweather.model.PlannedRoute
import br.com.pitinga.widgetweather.model.RouteConfig
import java.util.Locale

/**
 * Launches external turn-by-turn navigation using validated HTTPS Google Maps Directions URLs.
 * Respects Google Maps' max 9 intermediate waypoints limit.
 */
object ExternalNavigationLauncher {

    private const val MAX_GOOGLE_WAYPOINTS = 9

    fun buildGoogleMapsUrl(route: PlannedRoute, config: RouteConfig): String? {
        val stops = route.stops
        if (stops.isEmpty()) return null

        val origin = stops.first().municipality
        val destination = if (config.isRoundTrip) origin else stops.last().municipality
        val rawIntermediates = if (config.isRoundTrip) stops.drop(1) else stops.drop(1).dropLast(1)
        val intermediates = rawIntermediates.take(MAX_GOOGLE_WAYPOINTS)

        val originParam = "%.5f,%.5f".format(Locale.US, origin.latitude, origin.longitude)
        val destParam = "%.5f,%.5f".format(Locale.US, destination.latitude, destination.longitude)
        val sb = StringBuilder("https://www.google.com/maps/dir/?api=1")
            .append("&origin=").append(Uri.encode(originParam))
            .append("&destination=").append(Uri.encode(destParam))
            .append("&travelmode=driving")

        if (intermediates.isNotEmpty()) {
            val wpStr = intermediates.joinToString("|") {
                "%.5f,%.5f".format(Locale.US, it.municipality.latitude, it.municipality.longitude)
            }
            sb.append("&waypoints=").append(Uri.encode(wpStr))
        }
        return sb.toString()
    }

    fun openRouteInMaps(context: Context, route: PlannedRoute, config: RouteConfig) {
        val url = buildGoogleMapsUrl(route, config) ?: return
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Abrir rota no mapa"))
        }.onFailure {
            Toast.makeText(context, "Nenhum app de mapas disponível", Toast.LENGTH_SHORT).show()
        }
    }
}
