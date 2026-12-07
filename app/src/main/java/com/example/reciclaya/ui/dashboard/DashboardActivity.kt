package com.example.reciclaya.ui.dashboard

import android.content.Intent
import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.reciclaya.R
import com.example.reciclaya.databinding.ActivityDashboardBinding
import com.example.reciclaya.LoginActivity
import com.example.reciclaya.ui.profile.ProfileActivity
import com.example.reciclaya.ui.map.MapPointsActivity
import com.example.reciclaya.ui.settings.SettingsActivity
import com.example.reciclaya.ui.challenges.ChallengesActivity
import com.example.reciclaya.ui.stats.StatsActivity
import com.example.reciclaya.ui.scanner.ScannerActivity
import com.example.reciclaya.util.AppPrefs
import com.google.android.material.button.MaterialButton
import com.google.android.material.snackbar.Snackbar

class DashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDashboardBinding
    private lateinit var viewModel: DashboardViewModel

    private lateinit var materialAdapter: MaterialAdapter
    private lateinit var escaneadosAdapter: ProductoEscaneadoAdapter
    private lateinit var reutilizadosAdapter: ProductoReutilizadoAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        viewModel = ViewModelProvider(this, DashboardViewModelFactory())[DashboardViewModel::class.java]

        cargarDatosExtrasIntent()
        setupRecyclerViews()
        setupObservers()
        setupListeners()
    }

    override fun onResume() {
        super.onResume()
        applyThemeAndLanguage()
    }

    private fun applyThemeAndLanguage() {
        val isDark = AppPrefs.isDarkMode(this)
        val isEnglish = AppPrefs.getLanguage(this) == "English"

        val rootBg = if (isDark) Color.parseColor("#121212") else ContextCompat.getColor(this, R.color.bg_light)
        binding.root.setBackgroundColor(rootBg)

        // Bottom nav
        binding.tvNavHomeText.text = if (isEnglish) "Home" else "Inicio"
        binding.tvNavScanText.text = if (isEnglish) "Scan" else "Escanear"
        binding.tvNavStatsText.text = "Stats"
        binding.tvNavSettingsText.text = if (isEnglish) "Settings" else "Ajustes"
        binding.tvNavProfileText.text = if (isEnglish) "Profile" else "Perfil"

        // Quick actions & sections
        binding.tvQuickScanLabel.text = if (isEnglish) "Scan" else "Escanear"
        binding.tvQuickAddLabel.text = if (isEnglish) "Add" else "Agregar"
        binding.tvQuickChallengesLabel.text = if (isEnglish) "Challenges" else "Retos"
        binding.tvQuickMapLabel.text = if (isEnglish) "Map" else "Mapa"
        binding.tvSectionMaterial.text = if (isEnglish) "By material" else "Por material"
        binding.tvSectionRecientes.text = if (isEnglish) "Recent" else "Recientes"
        binding.tvSectionReutilizado.text = if (isEnglish) "What did you reuse?" else "¿Qué reutilizó?"
        binding.tvSeeAllRecientes.text = if (isEnglish) "See all" else "Ver todo"
        binding.tvAddReused.text = if (isEnglish) "+ Add" else "+ Agregar"
    }

    private fun cargarDatosExtrasIntent() {
        val extraName = intent.getStringExtra("EXTRA_USER_NAME")
        val extraEmail = intent.getStringExtra("EXTRA_USER_EMAIL")

        if (!extraName.isNullOrBlank()) {
            binding.tvUserName.text = "$extraName 👋"
        }
        if (!extraEmail.isNullOrBlank()) {
            binding.tvUserEmail.text = extraEmail
        }
    }

    private fun setupRecyclerViews() {
        materialAdapter = MaterialAdapter()
        binding.rvMaterialStats.apply {
            layoutManager = LinearLayoutManager(this@DashboardActivity)
            adapter = materialAdapter
        }

        escaneadosAdapter = ProductoEscaneadoAdapter()
        binding.rvProductosRecientes.apply {
            layoutManager = LinearLayoutManager(this@DashboardActivity)
            adapter = escaneadosAdapter
        }

        reutilizadosAdapter = ProductoReutilizadoAdapter()
        binding.rvProductosReutilizados.apply {
            layoutManager = LinearLayoutManager(this@DashboardActivity)
            adapter = reutilizadosAdapter
        }
    }

    private fun setupObservers() {
        viewModel.userState.observe(this) { user ->
            val extraName = intent.getStringExtra("EXTRA_USER_NAME")
            val extraEmail = intent.getStringExtra("EXTRA_USER_EMAIL")

            val nombreMostrar = when {
                !extraName.isNullOrBlank() -> extraName
                user.nombre.isNotBlank() && user.nombre != "Usuario ReciclaYa" -> user.nombre
                user.correo.isNotBlank() -> user.correo.substringBefore("@").replaceFirstChar { it.uppercase() }
                else -> "Usuario ReciclaYa"
            }

            val correoMostrar = when {
                !extraEmail.isNullOrBlank() -> extraEmail
                user.correo.isNotBlank() -> user.correo
                else -> ""
            }

            binding.tvUserName.text = "$nombreMostrar 👋"
            if (correoMostrar.isNotBlank()) {
                binding.tvUserEmail.text = correoMostrar
                binding.tvUserEmail.visibility = View.VISIBLE
            } else {
                binding.tvUserEmail.visibility = View.GONE
            }
        }

        viewModel.ecoPuntosState.observe(this) { eco ->
            binding.tvEcoPuntos.text = eco.puntosTotales.toString()
            binding.tvNivelBadge.text = eco.nivel
            binding.tvKgReciclados.text = "${eco.kgReciclados} kg"
            binding.tvCo2Evitado.text = "${eco.co2Evitado} kg"
            binding.tvItemsCount.text = eco.itemsReciclados.toString()
        }

        viewModel.materialStatsState.observe(this) { stats ->
            materialAdapter.updateList(stats)
        }

        viewModel.productosEscaneadosState.observe(this) { list ->
            escaneadosAdapter.updateList(list)
            if (list.isEmpty()) {
                binding.layoutEmptyState.visibility = View.VISIBLE
            } else {
                binding.layoutEmptyState.visibility = View.GONE
            }
        }

        viewModel.productosReutilizadosState.observe(this) { list ->
            reutilizadosAdapter.updateList(list)
        }

        viewModel.isLoading.observe(this) { loading ->
            binding.progressBarDashboard.visibility = if (loading) View.VISIBLE else View.GONE
        }

        viewModel.errorMessage.observe(this) { message ->
            if (!message.isNullOrEmpty()) {
                Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
            }
        }
    }

    private fun setupListeners() {
        binding.btnQuickScan.setOnClickListener {
            startActivity(Intent(this, ScannerActivity::class.java))
        }

        binding.btnQuickAdd.setOnClickListener {
            mostrarDialogoAgregarProducto()
        }

        binding.tvAddReused.setOnClickListener {
            mostrarDialogoAgregarProducto()
        }

        binding.btnQuickChallenges.setOnClickListener {
            startActivity(Intent(this, ChallengesActivity::class.java))
        }

        binding.btnQuickMap.setOnClickListener {
            startActivity(Intent(this, MapPointsActivity::class.java))
        }

        binding.btnProfileAvatar.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }

        binding.navProfile.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }

        binding.navScan.setOnClickListener {
            startActivity(Intent(this, ScannerActivity::class.java))
        }

        binding.navStats.setOnClickListener {
            startActivity(Intent(this, StatsActivity::class.java))
            finish()
        }

        binding.navSettings.setOnClickListener {
            val intent = Intent(this, SettingsActivity::class.java).apply {
                putExtra("EXTRA_USER_NAME", binding.tvUserName.text.toString().removeSuffix(" 👋").trim())
                putExtra("EXTRA_USER_EMAIL", binding.tvUserEmail.text.toString().trim())
            }
            startActivity(intent)
        }
    }

    private fun mostrarDialogoAgregarProducto() {
        val view = layoutInflater.inflate(R.layout.dialog_add_producto, null)
        val etName = view.findViewById<EditText>(R.id.etDialogProductName)
        val spMaterial = view.findViewById<Spinner>(R.id.spDialogMaterial)
        val btnSave = view.findViewById<MaterialButton>(R.id.btnDialogSave)

        val materiales = arrayOf("Plástico", "Metal", "Papel", "Vidrio", "Cartón", "Electrónico", "Orgánico")
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, materiales)
        spMaterial.adapter = adapter

        val dialog = AlertDialog.Builder(this)
            .setView(view)
            .create()

        btnSave.setOnClickListener {
            val name = etName.text.toString().trim()
            val material = spMaterial.selectedItem.toString()

            if (name.isEmpty()) {
                etName.error = "Ingresa el nombre del producto"
                return@setOnClickListener
            }

            val puntos = when (material) {
                "Metal" -> 15
                "Plástico" -> 10
                "Vidrio" -> 12
                "Papel" -> 8
                "Cartón" -> 7
                "Electrónico" -> 50
                "Orgánico" -> 10
                else -> 10
            }

            viewModel.agregarProductoEscaneado(name, material, puntos) { success, error ->
                if (success) {
                    val prefs = getSharedPreferences("reciclaya_prefs", Context.MODE_PRIVATE)

                    val normMaterial = material.lowercase()
                        .replace("á", "a")
                        .replace("é", "e")
                        .replace("í", "i")
                        .replace("ó", "o")
                        .replace("ú", "u")

                    // Total scans (Reto 3: Escáner veloz, max 10)
                    val totalScans = prefs.getInt("challenge_progress_3", 0)
                    prefs.edit().putInt("challenge_progress_3", (totalScans + 1).coerceAtMost(10)).apply()

                    when {
                        normMaterial.contains("plast") -> {
                            val count = prefs.getInt("challenge_progress_1", 0)
                            prefs.edit().putInt("challenge_progress_1", (count + 1).coerceAtMost(5)).apply()
                        }
                        normMaterial.contains("vidrio") || normMaterial.contains("cristal") -> {
                            val count = prefs.getInt("challenge_progress_4", 0)
                            prefs.edit().putInt("challenge_progress_4", (count + 1).coerceAtMost(4)).apply()
                        }
                        normMaterial.contains("elect") || normMaterial.contains("aparato") -> {
                            val count = prefs.getInt("challenge_progress_5", 0)
                            prefs.edit().putInt("challenge_progress_5", (count + 1).coerceAtMost(1)).apply()
                        }
                        normMaterial.contains("organ") || normMaterial.contains("compost") -> {
                            val count = prefs.getInt("challenge_progress_2", 0)
                            prefs.edit().putInt("challenge_progress_2", (count + 1).coerceAtMost(3)).apply()
                        }
                    }

                    Toast.makeText(this, "¡Producto registrado! +$puntos eco-puntos", Toast.LENGTH_SHORT).show()
                    dialog.dismiss()
                } else {
                    Toast.makeText(this, "Error: $error", Toast.LENGTH_LONG).show()
                }
            }
        }

        dialog.show()
    }
}
