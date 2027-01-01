package br.com.pitinga.widgetweather.ui.route

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import br.com.pitinga.widgetweather.R

/**
 * Placeholder replaced in Milestone 5 with full MapLibre Native interactive map,
 * weather callout overlay, snapshot export, and external navigation.
 */
class RouteMapActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(TextView(this).apply {
            text = "Carregando mapa de rotas..."
            setTextColor(getColor(R.color.on_surface))
            setBackgroundColor(getColor(R.color.surface))
        })
    }
}
