package br.com.pitinga.widgetweather.ui

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import br.com.pitinga.widgetweather.R
import br.com.pitinga.widgetweather.model.City
import java.util.Collections

class CitiesAdapter(
    private val items: MutableList<City>,
    private var visibleFoldIndex: Int, // e.g. 16 for Weekend, 7 for 6-Day
    private val onStartDrag: (RecyclerView.ViewHolder) -> Unit,
    private val onRemove: (Int) -> Unit
) : RecyclerView.Adapter<CitiesAdapter.CityViewHolder>() {

    class CityViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val handle: TextView = view.findViewById(R.id.drag_handle)
        val indexLabel: TextView = view.findViewById(R.id.tv_manage_index)
        val nameLabel: TextView = view.findViewById(R.id.tv_manage_name)
        val removeBtn: TextView = view.findViewById(R.id.btn_remove_city)
        val foldDivider: TextView = view.findViewById(R.id.tv_fold_divider)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CityViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_city_manage, parent, false)
        return CityViewHolder(view)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onBindViewHolder(holder: CityViewHolder, position: Int) {
        val city = items[position]
        holder.indexLabel.text = "${position + 1}."
        holder.nameLabel.text = city.name

        val showFold = items.size > visibleFoldIndex && position == visibleFoldIndex - 1
        holder.foldDivider.visibility = if (showFold) View.VISIBLE else View.GONE

        holder.handle.setOnTouchListener { _, event ->
            if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                onStartDrag(holder)
            }
            false
        }

        holder.removeBtn.setOnClickListener {
            val pos = holder.bindingAdapterPosition
            if (pos != RecyclerView.NO_POSITION) {
                onRemove(pos)
            }
        }
    }

    override fun getItemCount(): Int = items.size

    fun setVisibleFoldIndex(index: Int) {
        visibleFoldIndex = index
        notifyDataSetChanged()
    }

    fun moveItem(from: Int, to: Int) {
        if (from == to || from !in items.indices || to !in items.indices) return
        if (from < to) {
            for (i in from until to) Collections.swap(items, i, i + 1)
        } else {
            for (i in from downTo to + 1) Collections.swap(items, i, i - 1)
        }
        notifyItemMoved(from, to)
    }

    fun refreshIndicesAndFold() {
        notifyItemRangeChanged(0, items.size)
    }
}
