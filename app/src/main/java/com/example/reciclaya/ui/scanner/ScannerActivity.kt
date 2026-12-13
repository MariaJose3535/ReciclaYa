package com.example.reciclaya.ui.scanner

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.example.reciclaya.util.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import com.example.reciclaya.ui.dashboard.DashboardActivity
import com.example.reciclaya.ui.profile.ProfileActivity
import com.example.reciclaya.ui.settings.SettingsActivity
import com.example.reciclaya.ui.stats.StatsActivity
import com.example.reciclaya.ui.theme.ReciclaYaTheme
import com.example.reciclaya.util.AppPrefs

class ScannerActivity : ComponentActivity() {

    private lateinit var viewModel: ScannerViewModel

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            abrirAppEscanerExterna()
        } else {
            Toast.makeText(this, "Permiso de cámara denegado. Puedes ingresar el código manualmente.", Toast.LENGTH_LONG).show()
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
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val factory = ScannerViewModelFactory(application)
        viewModel = ViewModelProvider(this, factory)[ScannerViewModel::class.java]

        setContent {
            val isDark = AppPrefs.isDarkMode(this)
            val isEnglish = AppPrefs.getLanguage(this) == "English"

            ReciclaYaTheme(darkTheme = isDark) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    ScannerScreen(
                        viewModel = viewModel,
                        isEnglish = isEnglish,
                        onBack = { finish() },
                        onStartCamera = { solicitarPermisoEIniciarEscaner() },
                        onNavigateHome = {
                            startActivity(Intent(this, DashboardActivity::class.java))
                            finish()
                        },
                        onNavigateStats = {
                            startActivity(Intent(this, StatsActivity::class.java))
                            finish()
                        },
                        onNavigateSettings = {
                            startActivity(Intent(this, SettingsActivity::class.java))
                            finish()
                        },
                        onNavigateProfile = {
                            startActivity(Intent(this, ProfileActivity::class.java))
                            finish()
                        }
                    )
                }
            }
        }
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
                scannerAppLauncher.launch(scanIntent)
            }
        } catch (e: Exception) {
            abrirCamaraSistemaFallback()
        }
    }

    private fun abrirCamaraSistemaFallback() {
        try {
            val cameraIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
            scannerAppLauncher.launch(cameraIntent)
        } catch (e: Exception) {
            Toast.makeText(this, "Ingresa el código de barras manualmente.", Toast.LENGTH_SHORT).show()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScannerScreen(
    viewModel: ScannerViewModel,
    isEnglish: Boolean,
    onBack: () -> Unit,
    onStartCamera: () -> Unit,
    onNavigateHome: () -> Unit,
    onNavigateStats: () -> Unit,
    onNavigateSettings: () -> Unit,
    onNavigateProfile: () -> Unit
) {
    val step by viewModel.stepState.observeAsState(1)
    val detectedCode by viewModel.detectedCodeState.observeAsState("345656")
    val productName by viewModel.productNameState.observeAsState("")
    val productWeight by viewModel.productWeightState.observeAsState(0.030)
    val selectedMaterial by viewModel.selectedMaterialState.observeAsState("Plástico")
    val pointsPreview by viewModel.pointsPreviewState.observeAsState(10)
    val co2Preview by viewModel.co2PreviewState.observeAsState(0.075)

    var manualCodeInput by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when (step) {
                            1 -> if (isEnglish) "Scan code" else "Escanear código"
                            2 -> if (isEnglish) "Scanned product" else "Producto escaneado"
                            else -> if (isEnglish) "Registered!" else "¡Registrado!"
                        }
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (step > 1) viewModel.resetToStep1() else onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Home, contentDescription = null) },
                    label = { Text(if (isEnglish) "Home" else "Inicio") },
                    selected = false,
                    onClick = onNavigateHome
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.QrCodeScanner, contentDescription = null) },
                    label = { Text(if (isEnglish) "Scan" else "Escanear") },
                    selected = true,
                    onClick = {}
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.BarChart, contentDescription = null) },
                    label = { Text("Stats") },
                    selected = false,
                    onClick = onNavigateStats
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                    label = { Text(if (isEnglish) "Settings" else "Ajustes") },
                    selected = false,
                    onClick = onNavigateSettings
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Person, contentDescription = null) },
                    label = { Text(if (isEnglish) "Profile" else "Perfil") },
                    selected = false,
                    onClick = onNavigateProfile
                )
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
        ) {
            when (step) {
                1 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (isEnglish) "Point at the product package" else "Apunta al empaque del producto",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(24.dp))

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .clickable { onStartCamera() },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("📷", fontSize = 64.sp)
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = if (isEnglish) "Tap to open barcode scanner" else "Toca para abrir app de escáner",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(32.dp))

                        Text(
                            text = if (isEnglish) "MANUAL INPUT" else "INGRESO MANUAL",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.align(Alignment.Start)
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = manualCodeInput,
                                onValueChange = { manualCodeInput = it },
                                label = { Text(if (isEnglish) "E.g. 7501055361326" else "Ej. 7501055361326") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    if (manualCodeInput.isNotBlank()) {
                                        viewModel.onManualCodeEntered(manualCodeInput.trim())
                                    }
                                }
                            ) {
                                Text("OK")
                            }
                        }
                    }
                }
                2 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(24.dp)
                    ) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF16A34A)),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Text(
                                    text = if (isEnglish) "+$pointsPreview ECO-POINTS · $co2Preview KG CO₂" else "+$pointsPreview ECO-PUNTOS · $co2Preview KG CO₂",
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isEnglish) "$co2Preview kg CO₂ avoided" else "$co2Preview kg CO₂ evitado",
                                    color = Color.White.copy(alpha = 0.8f),
                                    fontSize = 14.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Text(
                            text = if (isEnglish) "Detected code: $detectedCode" else "Código detectado: $detectedCode",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedTextField(
                            value = productName,
                            onValueChange = { viewModel.updateName(it) },
                            label = { Text(if (isEnglish) "Product name" else "Nombre del producto") },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedTextField(
                            value = if (productWeight == 0.0) "" else productWeight.toString(),
                            onValueChange = { viewModel.updateWeight(it.toDoubleOrNull() ?: 0.0) },
                            label = { Text(if (isEnglish) "WEIGHT (kg)" else "PESO (kg)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        Text(
                            text = if (isEnglish) "MATERIAL" else "MATERIAL",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        val materials = listOf("Plástico", "Vidrio", "Papel", "Metal", "Orgánico", "Electrónico")
                        val materialIcons = mapOf("Plástico" to "🧴", "Vidrio" to "🍾", "Papel" to "📦", "Metal" to "🥫", "Orgánico" to "🍌", "Electrónico" to "📱")

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            materials.chunked(2).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowItems.forEach { mat ->
                                        val isSelected = selectedMaterial.equals(mat, ignoreCase = true)
                                        Card(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { viewModel.selectMaterial(mat) },
                                            colors = CardDefaults.cardColors(
                                                containerColor = if (isSelected) Color(0xFFDCFCE7) else MaterialTheme.colorScheme.surfaceVariant
                                            ),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(16.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(materialIcons[mat] ?: "♻️", fontSize = 20.sp)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = mat,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (isSelected) Color(0xFF16A34A) else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        Button(
                            onClick = { viewModel.registerProduct() },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text(if (isEnglish) "Register ♻️" else "Registrar ♻️")
                        }
                    }
                }
                3 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("🎉", fontSize = 64.sp)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (isEnglish) "Registered!" else "¡Registrado!",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (isEnglish) "+$pointsPreview ECO-POINTS" else "+$pointsPreview ECO-PUNTOS",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(32.dp))

                        Button(
                            onClick = { viewModel.resetToStep1() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (isEnglish) "Register another product" else "Registrar otro producto")
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedButton(
                            onClick = onNavigateHome,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (isEnglish) "Return to Home" else "Volver a Inicio")
                        }
                    }
                }
            }
        }
    }
}
