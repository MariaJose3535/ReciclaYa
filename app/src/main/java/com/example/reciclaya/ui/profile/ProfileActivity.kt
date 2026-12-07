package com.example.reciclaya.ui.profile

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import com.example.reciclaya.LoginActivity
import com.example.reciclaya.R
import com.example.reciclaya.databinding.ActivityProfileBinding
import com.example.reciclaya.ui.dashboard.DashboardActivity
import com.example.reciclaya.ui.map.MapPointsActivity
import com.example.reciclaya.ui.settings.SettingsActivity
import com.example.reciclaya.ui.challenges.ChallengesActivity
import com.example.reciclaya.ui.stats.StatsActivity
import com.example.reciclaya.ui.scanner.ScannerActivity
import com.example.reciclaya.util.AppPrefs
import com.google.android.material.button.MaterialButton
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.auth.FirebaseAuth

class ProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProfileBinding
    private lateinit var viewModel: ProfileViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        viewModel = ViewModelProvider(this, ProfileViewModelFactory())[ProfileViewModel::class.java]

        cargarDatosExtrasIntent()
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
        binding.tvNavHomeProfileText.text = if (isEnglish) "Home" else "Inicio"
        binding.tvNavScanProfileText.text = if (isEnglish) "Scan" else "Escanear"
        binding.tvNavStatsProfileText.text = if (isEnglish) "Stats" else "Stats"
        binding.tvNavSettingsProfileText.text = if (isEnglish) "Settings" else "Ajustes"
        binding.tvNavProfileSelectedText.text = if (isEnglish) "Profile" else "Perfil"

        // Profile Menu & Header
        binding.tvProfileTitle.text = if (isEnglish) "My profile" else "Mi perfil"
        binding.tvMenuChallengesText.text = if (isEnglish) "🏆   Weekly challenges" else "🏆   Retos semanales"
        binding.tvMenuMapText.text = if (isEnglish) "🗺️   Points map" else "🗺️   Mapa de puntos"
        binding.tvMenuContactText.text = if (isEnglish) "📬   Contact" else "📬   Contacto"
        binding.tvMenuLegalText.text = if (isEnglish) "📄   Legal & help" else "📄   Legal y ayuda"
        binding.tvMenuRateText.text = if (isEnglish) "⭐   Rate app" else "⭐   Valorar la app"
        binding.tvMenuSettingsText.text = if (isEnglish) "⚙️   Settings" else "⚙️   Configuración"
        binding.tvMenuLogoutText.text = if (isEnglish) "🚪   Log out" else "🚪   Cerrar sesión"
    }

    private fun cargarDatosExtrasIntent() {
        val extraName = intent.getStringExtra("EXTRA_USER_NAME")
        val extraEmail = intent.getStringExtra("EXTRA_USER_EMAIL")
        val authUser = FirebaseAuth.getInstance().currentUser

        val nombreMostrar = when {
            !extraName.isNullOrBlank() -> extraName
            !authUser?.displayName.isNullOrBlank() -> authUser?.displayName
            !authUser?.email.isNullOrBlank() -> authUser?.email?.substringBefore("@")?.replaceFirstChar { it.uppercase() }
            else -> "Ana García"
        }

        val correoMostrar = when {
            !extraEmail.isNullOrBlank() -> extraEmail
            !authUser?.email.isNullOrBlank() -> authUser?.email
            else -> "ana@ejemplo.com"
        }

        binding.tvProfileName.text = nombreMostrar
        binding.tvProfileEmailCity.text = "$correoMostrar · Aguascalientes"
    }

    private fun setupObservers() {
        viewModel.userState.observe(this) { user ->
            val extraName = intent.getStringExtra("EXTRA_USER_NAME")
            val extraEmail = intent.getStringExtra("EXTRA_USER_EMAIL")
            val authUser = FirebaseAuth.getInstance().currentUser

            val nombreMostrar = when {
                !extraName.isNullOrBlank() -> extraName
                user.nombre.isNotBlank() && user.nombre != "Usuario ReciclaYa" -> user.nombre
                !authUser?.displayName.isNullOrBlank() -> authUser?.displayName
                user.correo.isNotBlank() -> user.correo.substringBefore("@").replaceFirstChar { it.uppercase() }
                else -> "Ana García"
            }

            val correoMostrar = when {
                !extraEmail.isNullOrBlank() -> extraEmail
                user.correo.isNotBlank() -> user.correo
                !authUser?.email.isNullOrBlank() -> authUser?.email
                else -> "ana@ejemplo.com"
            }

            binding.tvProfileName.text = nombreMostrar
            binding.tvProfileEmailCity.text = "$correoMostrar · Aguascalientes"
        }

        viewModel.ecoPuntosState.observe(this) { eco ->
            binding.tvStatPoints.text = "${eco.puntosTotales} pts"
            binding.tvStatKg.text = "${eco.kgReciclados} kg"
            binding.tvStatCo2.text = "${eco.co2Evitado} kg"
            binding.tvStatItems.text = eco.itemsReciclados.toString()
            binding.tvProfileLevelBadge.text = "🌿 Nivel ${eco.nivel.replace(" 🌿", "").replace(" 🏆", "").replace(" 🥈", "").replace(" 🥉", "")}"
        }

        viewModel.levelProgressState.observe(this) { progress ->
            binding.tvLevelProgressText.text = "${progress.currentPoints}/${progress.targetPoints} pts"
            binding.pbLevelProgress.progress = progress.percentageProgress
        }

        viewModel.isLoading.observe(this) { loading ->
            binding.progressBarProfile.visibility = if (loading) View.VISIBLE else View.GONE
        }

        viewModel.errorMessage.observe(this) { msg ->
            if (!msg.isNullOrEmpty()) {
                Snackbar.make(binding.root, msg, Snackbar.LENGTH_LONG).show()
            }
        }

        viewModel.ratingSuccess.observe(this) { success ->
            if (success) {
                Toast.makeText(this, "¡Gracias por tu valoración! 🌱", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupListeners() {
        binding.btnBackProfile.setOnClickListener {
            finish()
        }

        binding.btnMenuChallenges.setOnClickListener {
            startActivity(Intent(this, ChallengesActivity::class.java))
        }

        binding.btnMenuMap.setOnClickListener {
            startActivity(Intent(this, MapPointsActivity::class.java))
        }

        binding.btnMenuContact.setOnClickListener {
            Toast.makeText(this, "📬 Contacto: soporte@reciclaya.org", Toast.LENGTH_LONG).show()
        }

        binding.btnMenuLegal.setOnClickListener {
            Toast.makeText(this, "📄 ReciclaYa v1.0 - Términos y Condiciones", Toast.LENGTH_SHORT).show()
        }

        binding.btnMenuRateApp.setOnClickListener {
            mostrarDialogoValorarApp()
        }

        binding.btnMenuSettings.setOnClickListener {
            val intent = Intent(this, SettingsActivity::class.java).apply {
                putExtra("EXTRA_USER_NAME", binding.tvProfileName.text.toString())
                putExtra("EXTRA_USER_EMAIL", binding.tvProfileEmailCity.text.toString().substringBefore(" ·"))
            }
            startActivity(intent)
        }

        binding.navSettingsProfile.setOnClickListener {
            val intent = Intent(this, SettingsActivity::class.java).apply {
                putExtra("EXTRA_USER_NAME", binding.tvProfileName.text.toString())
                putExtra("EXTRA_USER_EMAIL", binding.tvProfileEmailCity.text.toString().substringBefore(" ·"))
            }
            startActivity(intent)
            finish()
        }

        binding.btnMenuLogout.setOnClickListener {
            mostrarDialogoLogout()
        }

        binding.navHomeProfile.setOnClickListener {
            val intent = Intent(this, DashboardActivity::class.java).apply {
                putExtra("EXTRA_USER_NAME", binding.tvProfileName.text.toString())
                putExtra("EXTRA_USER_EMAIL", binding.tvProfileEmailCity.text.toString().substringBefore(" ·"))
            }
            startActivity(intent)
            finish()
        }

        binding.navScanProfile.setOnClickListener {
            startActivity(Intent(this, ScannerActivity::class.java))
            finish()
        }

        binding.navStatsProfile.setOnClickListener {
            startActivity(Intent(this, StatsActivity::class.java))
            finish()
        }
    }

    private fun mostrarDialogoValorarApp() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_rate_app, null)
        val star1 = dialogView.findViewById<TextView>(R.id.star1)
        val star2 = dialogView.findViewById<TextView>(R.id.star2)
        val star3 = dialogView.findViewById<TextView>(R.id.star3)
        val star4 = dialogView.findViewById<TextView>(R.id.star4)
        val star5 = dialogView.findViewById<TextView>(R.id.star5)
        val etFeedback = dialogView.findViewById<EditText>(R.id.etRateFeedback)
        val btnSubmit = dialogView.findViewById<MaterialButton>(R.id.btnSubmitRating)
        val btnMaybeLater = dialogView.findViewById<TextView>(R.id.btnMaybeLater)

        var selectedRating = 5
        val stars = listOf(star1, star2, star3, star4, star5)

        fun updateStars(rating: Int) {
            selectedRating = rating
            stars.forEachIndexed { index, star ->
                star.text = if (index < rating) "⭐" else "☆"
            }
            if (rating <= 3) {
                etFeedback.visibility = View.VISIBLE
            } else {
                etFeedback.visibility = View.GONE
            }
        }

        updateStars(5)

        stars.forEachIndexed { index, textView ->
            textView.setOnClickListener {
                updateStars(index + 1)
            }
        }

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        btnSubmit.setOnClickListener {
            val feedback = etFeedback.text.toString().trim()
            viewModel.enviarValoracion(selectedRating, feedback)

            Toast.makeText(this, "¡Muchas gracias por tu valoración de $selectedRating estrellas! 🌱", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }

        btnMaybeLater.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun mostrarDialogoLogout() {
        AlertDialog.Builder(this)
            .setTitle("Cerrar Sesión")
            .setMessage("¿Estás seguro de que deseas cerrar sesión en ReciclaYa?")
            .setPositiveButton("Cerrar Sesión") { _, _ ->
                viewModel.logout()
                val intent = Intent(this, LoginActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}
