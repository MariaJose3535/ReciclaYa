package com.example.reciclaya.ui.stats

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.reciclaya.R
import com.example.reciclaya.databinding.ActivityStatsBinding
import com.example.reciclaya.ui.dashboard.DashboardActivity
import com.example.reciclaya.ui.profile.ProfileActivity
import com.example.reciclaya.ui.settings.SettingsActivity
import com.example.reciclaya.ui.scanner.ScannerActivity
import com.example.reciclaya.util.AppPrefs

class MaterialStatAdapter(private var items: List<MaterialStatItem>) : RecyclerView.Adapter<MaterialStatAdapter.ViewHolder>() {
    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvIcon: TextView = view.findViewById(R.id.tvStatMatIcon)
        val tvName: TextView = view.findViewById(R.id.tvStatMatName)
        val tvCount: TextView = view.findViewById(R.id.tvStatMatCount)
        val tvKg: TextView = view.findViewById(R.id.tvStatMatKg)
        val pbProgress: ProgressBar = view.findViewById(R.id.pbStatMatProgress)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_stat_material, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.tvIcon.text = item.icono
        holder.tvName.text = item.nombre
        holder.tvCount.text = item.count.toString()
        holder.tvKg.text = "${item.kg} kg"
        holder.pbProgress.progress = item.porcentaje
    }

    override fun getItemCount(): Int = items.size

    fun updateList(newItems: List<MaterialStatItem>) {
        items = newItems
        notifyDataSetChanged()
    }
}

class StatsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStatsBinding
    private lateinit var viewModel: StatsViewModel
    private lateinit var materialAdapter: MaterialStatAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStatsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        viewModel = ViewModelProvider(this, StatsViewModelFactory())[StatsViewModel::class.java]

        setupRecyclerView()
        setupObservers()
        setupListeners()
        applyThemeAndLanguage()
    }

    override fun onResume() {
        super.onResume()
        viewModel.cargarDatos()
        applyThemeAndLanguage()
    }

    private fun setupRecyclerView() {
        materialAdapter = MaterialStatAdapter(emptyList())
        binding.rvStatMaterials.apply {
            layoutManager = LinearLayoutManager(this@StatsActivity)
            adapter = materialAdapter
        }
    }

    private fun setupObservers() {
        viewModel.statsState.observe(this) { state ->
            // 2x2 Grid values
            binding.tvStatEcoPoints.text = "${state.ecoPuntos} pts"
            binding.tvStatKgReciclados.text = "${state.kgReciclados} kg"
            binding.tvStatCo2Evitado.text = "${state.co2Evitado} kg"
            binding.tvStatArboles.text = state.arbolesEquiv.toString()

            // Impacto ambiental inferior
            binding.tvValImpArboles.text = state.arbolesEquiv.toString()
            binding.tvValImpAgua.text = "${state.aguaAhorrada} L"
            binding.tvValImpEnergia.text = "${state.energiaRecuperada} kWh"

            // Materiales
            materialAdapter.updateList(state.materiales)

            // Gráfica de barras (Ítems por día)
            actualizarGraficaBarras(state.itemsPorDia)

            // Selector de periodo UI
            actualizarSelectorPeriodo(state.periodo)
        }
    }

    private fun actualizarGraficaBarras(counts: List<Int>) {
        val bars = listOf(binding.barL, binding.barM1, binding.barM2, binding.barJ, binding.barV, binding.barS, binding.barD)
        val countTextViews = listOf(binding.tvCountL, binding.tvCountM1, binding.tvCountM2, binding.tvCountJ, binding.tvCountV, binding.tvCountS, binding.tvCountD)

        val maxVal = counts.maxOrNull()?.coerceAtLeast(1) ?: 1
        val maxHeightDp = 90f // max height in dp

        counts.forEachIndexed { index, count ->
            if (index < bars.size && index < countTextViews.size) {
                val bar = bars[index]
                val tvCount = countTextViews[index]

                tvCount.text = "$count"

                val heightDp = ((count.toFloat() / maxVal) * maxHeightDp).coerceAtLeast(10f)
                val heightPx = (heightDp * resources.displayMetrics.density).toInt()
                bar.layoutParams.height = heightPx
                bar.requestLayout()

                val isHighest = count == maxVal && count > 0
                if (isHighest) {
                    bar.setBackgroundColor(ContextCompat.getColor(this, R.color.green_button))
                } else {
                    bar.setBackgroundColor(Color.parseColor("#DCFCE7"))
                }
            }
        }
    }

    private fun actualizarSelectorPeriodo(periodo: String) {
        val greenPrimary = ContextCompat.getColor(this, R.color.green_primary)
        val textGray = ContextCompat.getColor(this, R.color.text_gray)
        val white = ContextCompat.getColor(this, R.color.white)

        binding.btnPeriodSemana.setBackgroundColor(if (periodo == "Semana") white else Color.TRANSPARENT)
        binding.btnPeriodSemana.setTextColor(if (periodo == "Semana") greenPrimary else textGray)

        binding.btnPeriodMes.setBackgroundColor(if (periodo == "Mes") white else Color.TRANSPARENT)
        binding.btnPeriodMes.setTextColor(if (periodo == "Mes") greenPrimary else textGray)

        binding.btnPeriodAnio.setBackgroundColor(if (periodo == "Año") white else Color.TRANSPARENT)
        binding.btnPeriodAnio.setTextColor(if (periodo == "Año") greenPrimary else textGray)
    }

    private fun setupListeners() {
        binding.btnBackStats.setOnClickListener {
            finish()
        }

        binding.btnPeriodSemana.setOnClickListener {
            viewModel.setPeriodo("Semana")
        }
        binding.btnPeriodMes.setOnClickListener {
            viewModel.setPeriodo("Mes")
        }
        binding.btnPeriodAnio.setOnClickListener {
            viewModel.setPeriodo("Año")
        }

        // Navegación inferior
        binding.navHomeStats.setOnClickListener {
            startActivity(Intent(this, DashboardActivity::class.java))
            finish()
        }
        binding.navScanStats.setOnClickListener {
            startActivity(Intent(this, ScannerActivity::class.java))
            finish()
        }
        binding.navSettingsStats.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
            finish()
        }
        binding.navProfileStats.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
            finish()
        }
    }

    private fun applyThemeAndLanguage() {
        val isDark = AppPrefs.isDarkMode(this)
        val isEnglish = AppPrefs.getLanguage(this) == "English"

        val rootBg = if (isDark) Color.parseColor("#121212") else ContextCompat.getColor(this, R.color.bg_light)
        binding.rootLayoutStats.setBackgroundColor(rootBg)

        // Traducciones UI
        binding.tvStatsTitle.text = if (isEnglish) "Statistics" else "Estadísticas"
        binding.btnPeriodSemana.text = if (isEnglish) "Week" else "Semana"
        binding.btnPeriodMes.text = if (isEnglish) "Month" else "Mes"
        binding.btnPeriodAnio.text = if (isEnglish) "Year" else "Año"

        binding.tvLabelEcoPoints.text = if (isEnglish) "ECO-POINTS" else "ECO-PUNTOS"
        binding.tvLabelKgReciclados.text = if (isEnglish) "RECYCLED KG" else "KG RECICLADOS"
        binding.tvLabelCo2Evitado.text = if (isEnglish) "AVOIDED CO₂" else "CO₂ EVITADO"
        binding.tvLabelArboles.text = if (isEnglish) "TREES EQUIV." else "ÁRBOLES EQUIV."

        binding.tvTitleItemsPorDia.text = if (isEnglish) "Items per day" else "Ítems por día"
        binding.tvTitlePorMaterial.text = if (isEnglish) "By material" else "Por material"
        binding.tvTitleImpacto.text = if (isEnglish) "Your environmental impact" else "Tu impacto ambiental"
        binding.tvLabelImpArboles.text = if (isEnglish) "Equivalent trees" else "Árboles equivalentes"
        binding.tvLabelImpAgua.text = if (isEnglish) "Water saved" else "Agua ahorrada"
        binding.tvLabelImpEnergia.text = if (isEnglish) "Energy recovered" else "Energía recuperada"

        // Bottom nav
        binding.tvNavHomeStatsText.text = if (isEnglish) "Home" else "Inicio"
        binding.tvNavScanStatsText.text = if (isEnglish) "Scan" else "Escanear"
        binding.tvNavStatsStatsText.text = if (isEnglish) "Stats" else "Stats"
        binding.tvNavSettingsStatsText.text = if (isEnglish) "Settings" else "Ajustes"
        binding.tvNavProfileStatsText.text = if (isEnglish) "Profile" else "Perfil"
    }
}
