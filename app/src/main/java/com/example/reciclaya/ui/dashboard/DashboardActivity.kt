package com.example.reciclaya.ui.dashboard

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.reciclaya.R
import com.example.reciclaya.databinding.ActivityDashboardBinding
import com.example.reciclaya.LoginActivity
import com.example.reciclaya.ui.profile.ProfileActivity
import com.example.reciclaya.ui.map.MapPointsActivity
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
            Toast.makeText(this, "📷 Abriendo módulo de escáner...", Toast.LENGTH_SHORT).show()
        }

        binding.btnQuickAdd.setOnClickListener {
            mostrarDialogoAgregarProducto()
        }

        binding.tvAddReused.setOnClickListener {
            mostrarDialogoAgregarProducto()
        }

        binding.btnQuickChallenges.setOnClickListener {
            Toast.makeText(this, "🏆 Próximamente: Retos ecológicos semanales", Toast.LENGTH_SHORT).show()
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
            binding.btnQuickScan.performClick()
        }

        binding.navStats.setOnClickListener {
            startActivity(Intent(this, MapPointsActivity::class.java))
        }

        binding.navSettings.setOnClickListener {
            Toast.makeText(this, "⚙️ Ajustes de cuenta", Toast.LENGTH_SHORT).show()
        }
    }

    private fun mostrarDialogoAgregarProducto() {
        val view = layoutInflater.inflate(R.layout.dialog_add_producto, null)
        val etName = view.findViewById<EditText>(R.id.etDialogProductName)
        val spMaterial = view.findViewById<Spinner>(R.id.spDialogMaterial)
        val btnSave = view.findViewById<MaterialButton>(R.id.btnDialogSave)

        val materiales = arrayOf("Plástico", "Metal", "Papel", "Vidrio", "Cartón")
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
                else -> 10
            }

            viewModel.agregarProductoEscaneado(name, material, puntos) { success, error ->
                if (success) {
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
