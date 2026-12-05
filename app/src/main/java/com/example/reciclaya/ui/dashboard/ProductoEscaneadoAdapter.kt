package com.example.reciclaya.ui.dashboard

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.reciclaya.data.model.ProductoEscaneado
import com.example.reciclaya.databinding.ItemProductoEscaneadoBinding

class ProductoEscaneadoAdapter(
    private var list: List<ProductoEscaneado> = emptyList()
) : RecyclerView.Adapter<ProductoEscaneadoAdapter.ViewHolder>() {

    fun updateList(newList: List<ProductoEscaneado>) {
        list = newList
        notifyDataSetChanged()
    }

    class ViewHolder(val binding: ItemProductoEscaneadoBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemProductoEscaneadoBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = list[position]
        holder.binding.tvProductName.text = item.nombreProducto
        holder.binding.tvProductMaterial.text = item.material
        holder.binding.tvProductPoints.text = "+${item.puntos} pts"

        val icon = when {
            item.material.contains("plast", ignoreCase = true) || item.material.contains("plást", ignoreCase = true) -> "🧴"
            item.material.contains("metal", ignoreCase = true) || item.material.contains("alumin", ignoreCase = true) || item.material.contains("lata", ignoreCase = true) -> "🥫"
            item.material.contains("papel", ignoreCase = true) -> "📦"
            item.material.contains("vidrio", ignoreCase = true) || item.material.contains("cristal", ignoreCase = true) -> "🍾"
            item.material.contains("cart", ignoreCase = true) -> "📄"
            else -> "♻️"
        }
        holder.binding.tvProductIcon.text = icon
    }

    override fun getItemCount(): Int = list.size
}
