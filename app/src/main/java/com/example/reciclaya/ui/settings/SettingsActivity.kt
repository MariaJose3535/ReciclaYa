package com.example.reciclaya.ui.settings

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import com.example.reciclaya.R
import com.example.reciclaya.databinding.ActivitySettingsBinding
import com.example.reciclaya.ui.dashboard.DashboardActivity
import com.example.reciclaya.ui.map.MapPointsActivity
import com.example.reciclaya.ui.profile.ProfileActivity
import com.example.reciclaya.ui.stats.StatsActivity
import com.example.reciclaya.ui.scanner.ScannerActivity
import com.google.firebase.auth.FirebaseAuth

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private lateinit var viewModel: SettingsViewModel

    private var isUpdatingUI = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val factory = SettingsViewModelFactory(application)
        viewModel = ViewModelProvider(this, factory)[SettingsViewModel::class.java]

        cargarDatosUsuario()
        setupObservers()
        setupListeners()
    }

    private fun cargarDatosUsuario() {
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

        binding.tvAccountName.text = nombreMostrar
        binding.tvAccountEmail.text = correoMostrar
        binding.tvAccountCity.text = "Ciudad de México"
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

            binding.tvAccountName.text = nombreMostrar
            binding.tvAccountEmail.text = correoMostrar
        }

        viewModel.settingsState.observe(this) { state ->
            isUpdatingUI = true
            binding.switchDarkMode.isChecked = state.darkMode
            binding.switchNotifications.isChecked = state.notificationsEnabled

            actualizarUiTema(state.selectedTheme)
            actualizarUiIdioma(state.selectedLanguage)
            actualizarUiUnidadPeso(state.weightUnit)
            isUpdatingUI = false
        }
    }

    private fun setupListeners() {
        // Botón regresar
        binding.btnBackSettings.setOnClickListener {
            val intent = Intent(this, DashboardActivity::class.java).apply {
                putExtra("EXTRA_USER_NAME", binding.tvAccountName.text.toString())
                putExtra("EXTRA_USER_EMAIL", binding.tvAccountEmail.text.toString())
            }
            startActivity(intent)
            finish()
        }

        // Modo oscuro switch
        binding.switchDarkMode.setOnCheckedChangeListener { _, isChecked ->
            if (!isUpdatingUI) {
                viewModel.setDarkMode(isChecked)
            }
        }

        // Tarjetas de tema
        binding.cardThemeLight.setOnClickListener {
            viewModel.setTheme("Claro")
        }

        binding.cardThemeDark.setOnClickListener {
            viewModel.setTheme("Oscuro")
        }

        // Selector de idioma
        binding.cardLangEs.setOnClickListener {
            viewModel.setLanguage("Español")
            Toast.makeText(this, "🌐 Idioma cambiado a Español", Toast.LENGTH_SHORT).show()
        }

        binding.cardLangEn.setOnClickListener {
            viewModel.setLanguage("English")
            Toast.makeText(this, "🌐 Language changed to English", Toast.LENGTH_SHORT).show()
        }

        // Notificaciones
        binding.switchNotifications.setOnCheckedChangeListener { _, isChecked ->
            if (!isUpdatingUI) {
                viewModel.setNotifications(isChecked)
                Toast.makeText(this, if (isChecked) "🔔 Notificaciones activadas" else "🔕 Notificaciones desactivadas", Toast.LENGTH_SHORT).show()
            }
        }

        // Unidad de peso (kg / lb)
        binding.tvUnitKg.setOnClickListener {
            viewModel.setWeightUnit("kg")
        }
        binding.tvUnitLb.setOnClickListener {
            viewModel.setWeightUnit("lb")
        }

        // Navegación inferior
        binding.navHomeSettings.setOnClickListener {
            val intent = Intent(this, DashboardActivity::class.java).apply {
                putExtra("EXTRA_USER_NAME", binding.tvAccountName.text.toString())
                putExtra("EXTRA_USER_EMAIL", binding.tvAccountEmail.text.toString())
            }
            startActivity(intent)
            finish()
        }

        binding.navScanSettings.setOnClickListener {
            startActivity(Intent(this, ScannerActivity::class.java))
            finish()
        }

        binding.navStatsSettings.setOnClickListener {
            startActivity(Intent(this, StatsActivity::class.java))
            finish()
        }

        binding.navProfileSettings.setOnClickListener {
            val intent = Intent(this, ProfileActivity::class.java).apply {
                putExtra("EXTRA_USER_NAME", binding.tvAccountName.text.toString())
                putExtra("EXTRA_USER_EMAIL", binding.tvAccountEmail.text.toString())
            }
            startActivity(intent)
            finish()
        }
    }

    private fun actualizarUiTema(tema: String) {
        val isDark = (tema == "Oscuro")
        val greenColor = ContextCompat.getColor(this, R.color.green_primary)

        val rootBg = if (isDark) Color.parseColor("#121212") else ContextCompat.getColor(this, R.color.bg_light)
        val cardBg = if (isDark) Color.parseColor("#1E293B") else ContextCompat.getColor(this, R.color.white)
        val textColor = if (isDark) Color.parseColor("#FFFFFF") else ContextCompat.getColor(this, R.color.text_dark)
        val textGrayColor = if (isDark) Color.parseColor("#94A3B8") else ContextCompat.getColor(this, R.color.text_gray)

        binding.rootLayout.setBackgroundColor(rootBg)
        binding.scrollViewSettings.setBackgroundColor(rootBg)

        val cards = listOf(binding.cardApariencia, binding.cardIdioma, binding.cardPreferencias, binding.cardCuenta, binding.btnBackSettings)
        cards.forEach { it.setCardBackgroundColor(cardBg) }
        binding.bottomNavigationContainerSettings.setBackgroundColor(cardBg)

        val titles = listOf(
            binding.tvSettingsTitle, binding.tvModeDarkTitle, binding.tvThemeTitle,
            binding.tvNotificationsTitle, binding.tvWeightUnitTitle,
            binding.tvNameLabel, binding.tvEmailLabel, binding.tvCityLabel,
            binding.tvAccountName, binding.tvAccountEmail, binding.tvAccountCity,
            binding.tvNavHome, binding.tvNavScan, binding.tvNavStats, binding.tvNavSettings, binding.tvNavProfile
        )
        titles.forEach { it.setTextColor(textColor) }
        binding.tvNavSettings.setTextColor(greenColor)

        val sections = listOf(binding.tvSectionApariencia, binding.tvSectionIdioma, binding.tvSectionPreferencias, binding.tvSectionCuenta, binding.tvFooterVersion)
        sections.forEach { it.setTextColor(textGrayColor) }

        if (tema == "Claro") {
            binding.cardThemeLight.setCardBackgroundColor(Color.parseColor("#DCFCE7"))
            binding.tvThemeLight.setTextColor(greenColor)

            binding.cardThemeDark.setCardBackgroundColor(if (isDark) Color.parseColor("#334155") else Color.parseColor("#F8FAFC"))
            binding.tvThemeDark.setTextColor(textGrayColor)
        } else {
            binding.cardThemeLight.setCardBackgroundColor(Color.parseColor("#334155"))
            binding.tvThemeLight.setTextColor(textGrayColor)

            binding.cardThemeDark.setCardBackgroundColor(Color.parseColor("#DCFCE7"))
            binding.tvThemeDark.setTextColor(greenColor)
        }
    }

    private fun actualizarUiIdioma(idioma: String) {
        val greenButton = ContextCompat.getColor(this, R.color.green_button)
        val white = ContextCompat.getColor(this, R.color.white)
        val textGray = ContextCompat.getColor(this, R.color.text_gray)

        if (idioma == "Español") {
            binding.cardLangEs.setCardBackgroundColor(greenButton)
            binding.tvLangEs.setTextColor(white)

            binding.cardLangEn.setCardBackgroundColor(Color.parseColor("#F1F5F9"))
            binding.tvLangEn.setTextColor(textGray)

            // Textos en Español
            binding.tvSettingsTitle.text = "Configuración"
            binding.tvSectionApariencia.text = "APARIENCIA"
            binding.tvModeDarkTitle.text = "Modo oscuro"
            binding.tvThemeTitle.text = "Tema"
            binding.tvThemeLight.text = "Claro"
            binding.tvThemeDark.text = "Oscuro"
            binding.tvSectionIdioma.text = "IDIOMA"
            binding.tvSectionPreferencias.text = "PREFERENCIAS"
            binding.tvNotificationsTitle.text = "Notificaciones"
            binding.tvWeightUnitTitle.text = "Unidad de peso"
            binding.tvSectionCuenta.text = "CUENTA"
            binding.tvNameLabel.text = "Nombre"
            binding.tvEmailLabel.text = "Correo"
            binding.tvCityLabel.text = "Ciudad"
            binding.tvFooterVersion.text = "ReciclaYa v1.0.0 · Hecho con 💚"
            binding.tvNavHome.text = "Inicio"
            binding.tvNavScan.text = "Escanear"
            binding.tvNavStats.text = "Stats"
            binding.tvNavSettings.text = "Ajustes"
            binding.tvNavProfile.text = "Perfil"
        } else {
            binding.cardLangEs.setCardBackgroundColor(Color.parseColor("#F1F5F9"))
            binding.tvLangEs.setTextColor(textGray)

            binding.cardLangEn.setCardBackgroundColor(greenButton)
            binding.tvLangEn.setTextColor(white)

            // Textos en English
            binding.tvSettingsTitle.text = "Settings"
            binding.tvSectionApariencia.text = "APPEARANCE"
            binding.tvModeDarkTitle.text = "Dark mode"
            binding.tvThemeTitle.text = "Theme"
            binding.tvThemeLight.text = "Light"
            binding.tvThemeDark.text = "Dark"
            binding.tvSectionIdioma.text = "LANGUAGE"
            binding.tvSectionPreferencias.text = "PREFERENCES"
            binding.tvNotificationsTitle.text = "Notifications"
            binding.tvWeightUnitTitle.text = "Weight unit"
            binding.tvSectionCuenta.text = "ACCOUNT"
            binding.tvNameLabel.text = "Name"
            binding.tvEmailLabel.text = "Email"
            binding.tvCityLabel.text = "City"
            binding.tvFooterVersion.text = "ReciclaYa v1.0.0 · Made with 💚"
            binding.tvNavHome.text = "Home"
            binding.tvNavScan.text = "Scan"
            binding.tvNavStats.text = "Stats"
            binding.tvNavSettings.text = "Settings"
            binding.tvNavProfile.text = "Profile"
        }
    }

    private fun actualizarUiUnidadPeso(unidad: String) {
        val greenPrimary = ContextCompat.getColor(this, R.color.green_primary)
        val textGray = ContextCompat.getColor(this, R.color.text_gray)
        val white = ContextCompat.getColor(this, R.color.white)

        if (unidad == "kg") {
            binding.tvUnitKg.setBackgroundColor(white)
            binding.tvUnitKg.setTextColor(greenPrimary)

            binding.tvUnitLb.setBackgroundColor(Color.TRANSPARENT)
            binding.tvUnitLb.setTextColor(textGray)
        } else {
            binding.tvUnitKg.setBackgroundColor(Color.TRANSPARENT)
            binding.tvUnitKg.setTextColor(textGray)

            binding.tvUnitLb.setBackgroundColor(white)
            binding.tvUnitLb.setTextColor(greenPrimary)
        }
    }
}
