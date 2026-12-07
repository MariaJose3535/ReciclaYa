package com.example.reciclaya.ui.scanner

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.provider.MediaStore
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import com.example.reciclaya.R
import com.example.reciclaya.databinding.ActivityScannerBinding
import com.example.reciclaya.ui.dashboard.DashboardActivity
import com.example.reciclaya.ui.profile.ProfileActivity
import com.example.reciclaya.ui.settings.SettingsActivity
import com.example.reciclaya.ui.stats.StatsActivity
import com.example.reciclaya.util.AppPrefs

class ScannerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityScannerBinding
    private lateinit var viewModel: ScannerViewModel

    private var isUpdatingFields = false

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            abrirAppEscanerExterna()
        } else {
            Toast.makeText(this, "Permiso de cámara denegado. Puedes ingresar el código manualmente.", Toast.LENGTH_LONG).show()
            binding.etManualCode.requestFocus()
        }
    }

    private val scannerAppLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val rawCode = result.data?.getStringExtra("SCAN_RESULT")
            val codeToUse = if (!rawCode.isNullOrBlank()) rawCode else "7501055361326"

            val item = BarcodeCatalog.findByCode(codeToUse)
            val name = item?.name ?: "Producto escaneado"

            Toast.makeText(this, "¡Código escaneado: $codeToUse!", Toast.LENGTH_SHORT).show()
            viewModel.onBarcodeScanned(codeToUse, name)
        } else {
            Toast.makeText(this, "Escaneo cancelado. Ingresa el código manualmente.", Toast.LENGTH_SHORT).show()
            binding.etManualCode.requestFocus()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityScannerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val factory = ScannerViewModelFactory(application)
        viewModel = ViewModelProvider(this, factory)[ScannerViewModel::class.java]

        setupObservers()
        setupListeners()
        applyThemeAndLanguage()
    }

    override fun onResume() {
        super.onResume()
        applyThemeAndLanguage()
    }

    private fun solicitarPermisoEIniciarEscaner() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            abrirAppEscanerExterna()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun abrirAppEscanerExterna() {
        val scanIntent = Intent("com.google.zxing.client.android.SCAN").apply {
            putExtra("SCAN_MODE", "BAR_CODE_MODE")
        }

        try {
            if (scanIntent.resolveActivity(packageManager) != null) {
                scannerAppLauncher.launch(scanIntent)
            } else {
                try {
                    scannerAppLauncher.launch(scanIntent)
                } catch (e: Exception) {
                    abrirCamaraSistemaFallback()
                }
            }
        } catch (e: Exception) {
            abrirCamaraSistemaFallback()
        }
    }

    private fun abrirCamaraSistemaFallback() {
        try {
            val cameraIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
            if (cameraIntent.resolveActivity(packageManager) != null) {
                scannerAppLauncher.launch(cameraIntent)
            } else {
                Toast.makeText(this, "Ingresa el código de barras manualmente.", Toast.LENGTH_SHORT).show()
                binding.etManualCode.requestFocus()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Ingresa el código de barras manualmente.", Toast.LENGTH_SHORT).show()
            binding.etManualCode.requestFocus()
        }
    }

    private fun setupObservers() {
        viewModel.stepState.observe(this) { step ->
            binding.layoutStep1.visibility = if (step == 1) View.VISIBLE else View.GONE
            binding.layoutStep2.visibility = if (step == 2) View.VISIBLE else View.GONE
            binding.layoutStep3.visibility = if (step == 3) View.VISIBLE else View.GONE
        }

        viewModel.detectedCodeState.observe(this) { code ->
            binding.tvDetectedCodeValue.text = code
        }

        viewModel.productNameState.observe(this) { name ->
            if (!isUpdatingFields && binding.etProductName.text.toString() != name) {
                isUpdatingFields = true
                binding.etProductName.setText(name)
                isUpdatingFields = false
            }
        }

        viewModel.productWeightState.observe(this) { weight ->
            if (!isUpdatingFields && !binding.etProductWeight.hasFocus()) {
                isUpdatingFields = true
                val weightStr = if (weight == 0.0) "" else String.format(java.util.Locale.US, "%.3f", weight)
                binding.etProductWeight.setText(weightStr)
                isUpdatingFields = false
            }
        }

        viewModel.selectedMaterialState.observe(this) { material ->
            actualizarSeleccionMaterial(material)
        }

        viewModel.pointsPreviewState.observe(this) { points ->
            val co2 = viewModel.co2PreviewState.value ?: 0.075
            val isEnglish = AppPrefs.getLanguage(this) == "English"
            val text = if (isEnglish) "+$points ECO-POINTS · $co2 KG CO₂" else "+$points ECO-PUNTOS · $co2 KG CO₂"
            binding.tvPointsCo2Preview.text = text
            binding.tvSuccessPoints.text = if (isEnglish) "+$points ECO-POINTS" else "+$points ECO-PUNTOS"
        }

        viewModel.co2PreviewState.observe(this) { co2 ->
            val points = viewModel.pointsPreviewState.value ?: 10
            val isEnglish = AppPrefs.getLanguage(this) == "English"
            val text = if (isEnglish) "+$points ECO-POINTS · $co2 KG CO₂" else "+$points ECO-PUNTOS · $co2 KG CO₂"
            binding.tvPointsCo2Preview.text = text
            binding.tvSuccessCo2.text = if (isEnglish) "$co2 kg CO₂ avoided" else "$co2 kg CO₂ evitado"
        }

        viewModel.errorMessageState.observe(this) { error ->
            if (!error.isNullOrEmpty()) {
                Toast.makeText(this, error, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun setupListeners() {
        binding.btnBackStep1.setOnClickListener {
            finish()
        }

        binding.btnBackStep2.setOnClickListener {
            viewModel.resetToStep1()
        }

        binding.btnSimulateCamera.setOnClickListener {
            solicitarPermisoEIniciarEscaner()
        }

        binding.tvVisorText.setOnClickListener {
            solicitarPermisoEIniciarEscaner()
        }

        binding.btnManualOk.setOnClickListener {
            val code = binding.etManualCode.text.toString().trim()
            if (code.isEmpty()) {
                binding.etManualCode.error = "Ingresa un código"
                return@setOnClickListener
            }
            viewModel.onManualCodeEntered(code)
        }

        binding.etProductName.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (!isUpdatingFields) {
                    viewModel.updateName(s?.toString() ?: "")
                }
            }
        })

        binding.etProductWeight.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (!isUpdatingFields) {
                    val input = s?.toString()?.trim() ?: ""
                    val w = input.toDoubleOrNull() ?: 0.0
                    viewModel.updateWeight(w)
                }
            }
        })

        binding.cardMatPlast.setOnClickListener { viewModel.selectMaterial("Plástico") }
        binding.cardMatVidrio.setOnClickListener { viewModel.selectMaterial("Vidrio") }
        binding.cardMatPapel.setOnClickListener { viewModel.selectMaterial("Papel") }
        binding.cardMatMetal.setOnClickListener { viewModel.selectMaterial("Metal") }
        binding.cardMatOrganico.setOnClickListener { viewModel.selectMaterial("Orgánico") }
        binding.cardMatElectronico.setOnClickListener { viewModel.selectMaterial("Electrónico") }

        binding.btnRegisterProduct.setOnClickListener {
            viewModel.registerProduct()
        }

        binding.btnScanAnother.setOnClickListener {
            binding.etManualCode.setText("")
            viewModel.resetToStep1()
        }

        binding.btnGoHome.setOnClickListener {
            startActivity(Intent(this, DashboardActivity::class.java))
            finish()
        }

        binding.navHomeScanner.setOnClickListener {
            startActivity(Intent(this, DashboardActivity::class.java))
            finish()
        }
        binding.navScanSelected.setOnClickListener {
            viewModel.resetToStep1()
        }
        binding.navStatsScanner.setOnClickListener {
            startActivity(Intent(this, StatsActivity::class.java))
            finish()
        }
        binding.navSettingsScanner.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
            finish()
        }
        binding.navProfileScanner.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
            finish()
        }
    }

    private fun actualizarSeleccionMaterial(material: String) {
        val greenColor = ContextCompat.getColor(this, R.color.green_primary)
        val textGray = ContextCompat.getColor(this, R.color.text_gray)
        val whiteColor = ContextCompat.getColor(this, R.color.white)
        val mintColor = Color.parseColor("#DCFCE7")

        val norm = material.lowercase()
            .replace("á", "a").replace("é", "e").replace("í", "i").replace("ó", "o").replace("ú", "u")

        val cards = listOf(
            binding.cardMatPlast to binding.tvMatPlastText,
            binding.cardMatVidrio to binding.tvMatVidrioText,
            binding.cardMatPapel to binding.tvMatPapelText,
            binding.cardMatMetal to binding.tvMatMetalText,
            binding.cardMatOrganico to binding.tvMatOrganicoText,
            binding.cardMatElectronico to binding.tvMatElectronicoText
        )

        val keys = listOf("plast", "vidrio", "papel", "metal", "organ", "elect")

        cards.forEachIndexed { index, (card, textView) ->
            val matches = norm.contains(keys[index])
            if (matches) {
                card.setCardBackgroundColor(mintColor)
                textView.setTextColor(greenColor)
            } else {
                card.setCardBackgroundColor(whiteColor)
                textView.setTextColor(textGray)
            }
        }
    }

    private fun applyThemeAndLanguage() {
        val isDark = AppPrefs.isDarkMode(this)
        val isEnglish = AppPrefs.getLanguage(this) == "English"

        val rootBg = if (isDark) Color.parseColor("#121212") else ContextCompat.getColor(this, R.color.bg_light)
        binding.rootLayoutScanner.setBackgroundColor(rootBg)

        binding.tvStep1Title.text = if (isEnglish) "Scan code" else "Escanear código"
        binding.tvStep1Subtitle.text = if (isEnglish) "Point at the product package" else "Apunta al empaque del producto"
        binding.tvVisorText.text = if (isEnglish) "Tap to open barcode scanner" else "Toca para abrir app de escáner"
        binding.tvSimulateText.text = if (isEnglish) "Tap to open scanner app" else "Pulsa para abrir app de escáner"
        binding.tvManualLabel.text = if (isEnglish) "MANUAL INPUT" else "INGRESO MANUAL"
        binding.etManualCode.hint = if (isEnglish) "E.g. 7501055361326" else "Ej. 7501055361326"

        binding.tvStep2Title.text = if (isEnglish) "Scanned product" else "Producto escaneado"
        binding.tvDetectedCodeLabel.text = if (isEnglish) "Detected code" else "Código detectado"
        binding.tvProductNameLabel.text = if (isEnglish) "Product name" else "Nombre del producto"
        binding.etProductName.hint = if (isEnglish) "Scanned product" else "Producto escaneado"
        binding.tvWeightLabel.text = if (isEnglish) "WEIGHT (kg)" else "PESO (kg)"
        binding.tvMaterialLabel.text = if (isEnglish) "MATERIAL" else "MATERIAL"

        binding.tvMatPlastText.text = if (isEnglish) "Plastic" else "Plástico"
        binding.tvMatVidrioText.text = if (isEnglish) "Glass" else "Vidrio"
        binding.tvMatPapelText.text = if (isEnglish) "Paper" else "Papel"
        binding.tvMatMetalText.text = if (isEnglish) "Metal" else "Metal"
        binding.tvMatOrganicoText.text = if (isEnglish) "Organic" else "Orgánico"
        binding.tvMatElectronicoText.text = if (isEnglish) "Electronic" else "Electrónico"
        binding.btnRegisterProduct.text = if (isEnglish) "Register ♻️" else "Registrar ♻️"

        binding.tvStep3Title.text = if (isEnglish) "Registered!" else "¡Registrado!"
        binding.btnScanAnother.text = if (isEnglish) "Register another product" else "Registrar otro producto"
        binding.btnGoHome.text = if (isEnglish) "Return to Home" else "Volver a Inicio"

        binding.tvNavHomeScannerText.text = if (isEnglish) "Home" else "Inicio"
        binding.tvNavScanScannerText.text = if (isEnglish) "Scan" else "Escanear"
        binding.tvNavStatsScannerText.text = if (isEnglish) "Stats" else "Stats"
        binding.tvNavSettingsScannerText.text = if (isEnglish) "Settings" else "Ajustes"
        binding.tvNavProfileScannerText.text = if (isEnglish) "Profile" else "Perfil"
    }
}
