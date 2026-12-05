package com.example.reciclaya.ui.dashboard

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.reciclaya.data.model.MaterialStat
import com.example.reciclaya.databinding.ItemMaterialStatBinding

class MaterialAdapter(
    private var list: List<MaterialStat> = emptyList()
) : RecyclerView.Adapter<MaterialAdapter.ViewHolder>() {

    fun updateList(newList: List<MaterialStat>) {
        list = newList
        notifyDataSetChanged()
    }

    class ViewHolder(val binding: ItemMaterialStatBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemMaterialStatBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = list[position]
        holder.binding.tvMaterialEmoji.text = item.emoji
        holder.binding.tvMaterialName.text = item.material
        holder.binding.tvMaterialCount.text = item.cantidad.toString()
        holder.binding.pbMaterialProgress.progress = item.porcentaje
    }

    override fun getItemCount(): Int = list.size
}
