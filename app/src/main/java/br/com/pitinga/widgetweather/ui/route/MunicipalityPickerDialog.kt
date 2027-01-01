package br.com.pitinga.widgetweather.ui.route

import android.content.Context
import android.graphics.Color
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import br.com.pitinga.widgetweather.R
import br.com.pitinga.widgetweather.model.Municipality
import br.com.pitinga.widgetweather.route.MunicipalityCatalog

/**
 * Offline instant municipality picker backed by the bundled 5,571-row IBGE catalog.
 * Displays user-saved cities first when query is empty.
 */
object MunicipalityPickerDialog {

    fun show(
        context: Context,
        title: String,
        catalog: List<Municipality>,
        savedMunicipalities: List<Municipality>,
        onSelected: (Municipality) -> Unit
    ) {
        val density = context.resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(8))
            setBackgroundColor(ContextCompat.getColor(context, R.color.surface_container))
        }

        val etSearch = EditText(context).apply {
            hint = "Digite o nome da cidade (ex: Gramado RS)"
            setTextColor(ContextCompat.getColor(context, R.color.on_surface))
            setHintTextColor(ContextCompat.getColor(context, R.color.on_surface_variant))
            background = ContextCompat.getDrawable(context, R.drawable.bg_refresh_btn)
            setPadding(dp(12), dp(12), dp(12), dp(12))
            isSingleLine = true
        }
        root.addView(
            etSearch,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48))
        )

        val tvHint = TextView(context).apply {
            text = "Cidades salvas nos widgets (ou busque qualquer município do Brasil)"
            setTextColor(ContextCompat.getColor(context, R.color.on_surface_variant))
            textSize = 11.5f
            setPadding(dp(2), dp(8), dp(2), dp(4))
        }
        root.addView(tvHint)

        val resultsLayout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        val scroll = ScrollView(context).apply {
            addView(resultsLayout)
        }
        root.addView(
            scroll,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(320))
        )

        lateinit var dialog: AlertDialog

        fun renderList(query: String) {
            resultsLayout.removeAllViews()
            val items = if (query.trim().isEmpty()) {
                tvHint.text = if (savedMunicipalities.isNotEmpty()) {
                    "Sugestões rápidas • ${catalog.size} municípios offline disponíveis"
                } else {
                    "Digite para buscar entre ${catalog.size} municípios brasileiros"
                }
                (savedMunicipalities + catalog).distinctBy { it.ibgeId }.take(30)
            } else {
                val matches = MunicipalityCatalog.search(catalog, query, limit = 30)
                tvHint.text = if (matches.isEmpty()) {
                    "Nenhum município encontrado para \"$query\""
                } else {
                    "${matches.size} resultado(s) — toque para selecionar"
                }
                matches
            }

            for (m in items) {
                val row = TextView(context).apply {
                    text = m.displayLabel
                    setTextColor(ContextCompat.getColor(context, R.color.on_surface))
                    textSize = 14.5f
                    gravity = Gravity.CENTER_VERTICAL
                    minHeight = dp(48)
                    setPadding(dp(10), dp(8), dp(10), dp(8))
                    background = ContextCompat.getDrawable(context, R.drawable.bg_panel)
                    setOnClickListener {
                        onSelected(m)
                        dialog.dismiss()
                    }
                }
                val lp = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(6) }
                resultsLayout.addView(row, lp)
            }
        }

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                renderList(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })

        dialog = AlertDialog.Builder(context)
            .setTitle(title)
            .setView(root)
            .setNegativeButton("Cancelar", null)
            .create()

        dialog.setOnShowListener {
            dialog.window?.decorView?.setBackgroundColor(Color.parseColor("#FF111824"))
            renderList("")
        }
        dialog.show()
    }
}
