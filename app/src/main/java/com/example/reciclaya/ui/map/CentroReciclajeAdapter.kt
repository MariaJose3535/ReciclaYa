package com.example.reciclaya.ui.map

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.reciclaya.data.model.CentroReciclaje
import com.example.reciclaya.databinding.ItemCentroReciclajeBinding

class CentroReciclajeAdapter(
    private var list: List<CentroReciclaje> = emptyList(),
    private val onItemClick: (CentroReciclaje) -> Unit = {}
) : RecyclerView.Adapter<CentroReciclajeAdapter.ViewHolder>() {

    fun updateList(newList: List<CentroReciclaje>) {
        list = newList
        notifyDataSetChanged()
    }

    class ViewHolder(val binding: ItemCentroReciclajeBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemCentroReciclajeBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = list[position]
        holder.binding.tvCentroName.text = item.nombre
        holder.binding.tvCentroDistance.text = "${item.kmDistancia} km"

        if (item.estado.equals("Abierto", ignoreCase = true)) {
            holder.binding.tvCentroStatusBadge.text = "Abierto"
            holder.binding.tvCentroStatusBadge.setTextColor(Color.parseColor("#16A34A"))
            holder.binding.tvCentroStatusBadge.setBackgroundColor(Color.parseColor("#DCFCE7"))
        } else {
            holder.binding.tvCentroStatusBadge.text = "Cerrado"
            holder.binding.tvCentroStatusBadge.setTextColor(Color.parseColor("#DC2626"))
            holder.binding.tvCentroStatusBadge.setBackgroundColor(Color.parseColor("#FEE2E2"))
        }

        // Materiales emojis
        val materialesEmojiStr = item.materialesAceptados.joinToString("   ") { mat ->
            val emoji = when {
                mat.contains("plast", ignoreCase = true) || mat.contains("plást", ignoreCase = true) -> "♻️"
                mat.contains("metal", ignoreCase = true) || mat.contains("alumin", ignoreCase = true) -> "🥫"
                mat.contains("papel", ignoreCase = true) -> "📄"
                mat.contains("vidrio", ignoreCase = true) -> "🍾"
                mat.contains("cart", ignoreCase = true) -> "📦"
                mat.contains("electr", ignoreCase = true) -> "🔋"
                else -> "🧴"
            }
            "$emoji $mat"
        }
        holder.binding.tvCentroMateriales.text = materialesEmojiStr

        holder.itemView.setOnClickListener {
            onItemClick(item)
        }
    }

    override fun getItemCount(): Int = list.size
}
