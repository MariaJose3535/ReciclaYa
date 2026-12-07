package com.example.reciclaya.ui.challenges

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.reciclaya.R
import com.example.reciclaya.data.model.Reto
import com.example.reciclaya.util.AppPrefs
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

class RetoAdapter(
    private var retos: List<Reto>,
    private val onClaimClicked: (Reto) -> Unit
) : RecyclerView.Adapter<RetoAdapter.RetoViewHolder>() {

    class RetoViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val cardItem: MaterialCardView = view.findViewById(R.id.cardRetoItem)
        val tvIcon: TextView = view.findViewById(R.id.tvRetoIcon)
        val tvTitle: TextView = view.findViewById(R.id.tvRetoTitle)
        val tvDesc: TextView = view.findViewById(R.id.tvRetoDesc)
        val tvPoints: TextView = view.findViewById(R.id.tvRetoPoints)
        val layoutInProgress: LinearLayout = view.findViewById(R.id.layoutInProgress)
        val tvFraction: TextView = view.findViewById(R.id.tvRetoProgressFraction)
        val tvPercentage: TextView = view.findViewById(R.id.tvRetoProgressPercentage)
        val pbProgress: ProgressBar = view.findViewById(R.id.pbRetoProgress)
        val btnClaim: MaterialButton = view.findViewById(R.id.btnClaimReward)
        val layoutCompleted: View = view.findViewById(R.id.layoutCompleted)
        val tvCompletedText: TextView = view.findViewById(R.id.tvCompletedBadgeText)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RetoViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_reto, parent, false)
        return RetoViewHolder(view)
    }

    override fun onBindViewHolder(holder: RetoViewHolder, position: Int) {
        val reto = retos[position]
        val context = holder.itemView.context
        val isEnglish = AppPrefs.getLanguage(context) == "English"

        holder.tvIcon.text = reto.icono
        holder.tvTitle.text = reto.titulo
        holder.tvDesc.text = reto.descripcion
        holder.tvPoints.text = "+${reto.puntos} pts"

        holder.btnClaim.text = if (isEnglish) "🎁 Claim Reward" else "🎁 Reclamar Recompensa"
        holder.tvCompletedText.text = if (isEnglish) "☑ Completed!" else "☑ ¡Completado!"

        val isCompleted = reto.completado
        val isClaimed = reto.reclamado

        if (isCompleted && isClaimed) {
            holder.layoutInProgress.visibility = View.GONE
            holder.btnClaim.visibility = View.GONE
            holder.layoutCompleted.visibility = View.VISIBLE
            holder.cardItem.setStrokeColor(ContextCompat.getColor(context, R.color.green_primary))
        } else if (isCompleted && !isClaimed) {
            holder.layoutInProgress.visibility = View.GONE
            holder.layoutCompleted.visibility = View.GONE
            holder.btnClaim.visibility = View.VISIBLE
            holder.cardItem.setStrokeColor(ContextCompat.getColor(context, R.color.green_primary))

            holder.btnClaim.setOnClickListener {
                onClaimClicked(reto)
            }
        } else {
            holder.layoutInProgress.visibility = View.VISIBLE
            holder.btnClaim.visibility = View.GONE
            holder.layoutCompleted.visibility = View.GONE
            holder.cardItem.setStrokeColor(Color.TRANSPARENT)

            holder.tvFraction.text = "${reto.progresoActual}/${reto.progresoTotal}"
            holder.tvPercentage.text = "${reto.porcentaje}%"
            holder.pbProgress.progress = reto.porcentaje
        }
    }

    override fun getItemCount(): Int = retos.size

    fun updateData(newRetos: List<Reto>) {
        retos = newRetos
        notifyDataSetChanged()
    }
}
