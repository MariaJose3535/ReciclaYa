package com.example.reciclaya.ui.dashboard

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.reciclaya.data.model.ProductoReutilizado
import com.example.reciclaya.databinding.ItemProductoReutilizadoBinding

class ProductoReutilizadoAdapter(
    private var list: List<ProductoReutilizado> = emptyList()
) : RecyclerView.Adapter<ProductoReutilizadoAdapter.ViewHolder>() {

    fun updateList(newList: List<ProductoReutilizado>) {
        list = newList
        notifyDataSetChanged()
    }

    class ViewHolder(val binding: ItemProductoReutilizadoBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemProductoReutilizadoBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = list[position]
        holder.binding.tvOriginalProduct.text = item.productoOriginal
        holder.binding.tvReuseType.text = "↳ ${item.reutilizacion}"
        holder.binding.tvReusedPoints.text = "+${item.puntos} pts"
    }

    override fun getItemCount(): Int = list.size
}
