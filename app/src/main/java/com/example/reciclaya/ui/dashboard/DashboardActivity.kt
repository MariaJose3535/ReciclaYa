package com.example.reciclaya.ui.dashboard

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.example.reciclaya.util.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import com.example.reciclaya.data.model.EcoPuntos
import com.example.reciclaya.data.model.MaterialStat
import com.example.reciclaya.data.model.ProductoEscaneado
import com.example.reciclaya.data.model.ProductoReutilizado
import com.example.reciclaya.data.model.User
import com.example.reciclaya.ui.challenges.ChallengesActivity
import com.example.reciclaya.ui.map.MapPointsActivity
import com.example.reciclaya.ui.profile.ProfileActivity
import com.example.reciclaya.ui.scanner.ScannerActivity
import com.example.reciclaya.ui.settings.SettingsActivity
import com.example.reciclaya.ui.stats.StatsActivity
import com.example.reciclaya.ui.theme.ReciclaYaTheme
import com.example.reciclaya.util.AppPrefs

class DashboardActivity : ComponentActivity() {

    private lateinit var viewModel: DashboardViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel = ViewModelProvider(this, DashboardViewModelFactory())[DashboardViewModel::class.java]

        val extraName = intent.getStringExtra("EXTRA_USER_NAME") ?: ""
        val extraEmail = intent.getStringExtra("EXTRA_USER_EMAIL") ?: ""

        setContent {
            val isDark = AppPrefs.isDarkMode(this)
            val isEnglish = AppPrefs.getLanguage(this) == "English"

            ReciclaYaTheme(darkTheme = isDark) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    DashboardScreen(
                        viewModel = viewModel,
                        extraName = extraName,
                        extraEmail = extraEmail,
                        isEnglish = isEnglish,
                        onNavigateScan = { startActivity(Intent(this, ScannerActivity::class.java)) },
                        onNavigateChallenges = { startActivity(Intent(this, ChallengesActivity::class.java)) },
                        onNavigateMap = { startActivity(Intent(this, MapPointsActivity::class.java)) },
                        onNavigateProfile = { startActivity(Intent(this, ProfileActivity::class.java)) },
                        onNavigateStats = {
                            startActivity(Intent(this, StatsActivity::class.java))
                            finish()
                        },
                        onNavigateSettings = { name, email ->
                            val intent = Intent(this, SettingsActivity::class.java).apply {
                                putExtra("EXTRA_USER_NAME", name)
                                putExtra("EXTRA_USER_EMAIL", email)
                            }
                            startActivity(intent)
                        },
                        onAddProduct = { name, material, puntos ->
                            agregarProductoConLogicaRetos(name, material, puntos)
                        }
                    )
                }
            }
        }
    }

    private fun agregarProductoConLogicaRetos(name: String, material: String, puntos: Int) {
        viewModel.agregarProductoEscaneado(name, material, puntos) { success, error ->
            if (success) {
                val prefs = getSharedPreferences("reciclaya_prefs", Context.MODE_PRIVATE)
                val normMaterial = material.lowercase()
                    .replace("á", "a")
                    .replace("é", "e")
                    .replace("í", "i")
                    .replace("ó", "o")
                    .replace("ú", "u")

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
            } else {
                Toast.makeText(this, "Error: $error", Toast.LENGTH_LONG).show()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    extraName: String,
    extraEmail: String,
    isEnglish: Boolean,
    onNavigateScan: () -> Unit,
    onNavigateChallenges: () -> Unit,
    onNavigateMap: () -> Unit,
    onNavigateProfile: () -> Unit,
    onNavigateStats: () -> Unit,
    onNavigateSettings: (String, String) -> Unit,
    onAddProduct: (String, String, Int) -> Unit
) {
    val user by viewModel.userState.observeAsState(User())
    val ecoPuntos by viewModel.ecoPuntosState.observeAsState(EcoPuntos())
    val materialStats by viewModel.materialStatsState.observeAsState(emptyList())
    val productosEscaneados by viewModel.productosEscaneadosState.observeAsState(emptyList())
    val productosReutilizados by viewModel.productosReutilizadosState.observeAsState(emptyList())
    val isLoading by viewModel.isLoading.observeAsState(false)

    var showAddDialog by remember { mutableStateOf(false) }

    val nombreMostrar = when {
        extraName.isNotBlank() -> extraName
        user.nombre.isNotBlank() && user.nombre != "Usuario ReciclaYa" -> user.nombre
        user.correo.isNotBlank() -> user.correo.substringBefore("@").replaceFirstChar { it.uppercase() }
        else -> "Usuario ReciclaYa"
    }

    val correoMostrar = when {
        extraEmail.isNotBlank() -> extraEmail
        user.correo.isNotBlank() -> user.correo
        else -> ""
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Home, contentDescription = null) },
                    label = { Text(if (isEnglish) "Home" else "Inicio") },
                    selected = true,
                    onClick = {}
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.QrCodeScanner, contentDescription = null) },
                    label = { Text(if (isEnglish) "Scan" else "Escanear") },
                    selected = false,
                    onClick = onNavigateScan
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
                    onClick = { onNavigateSettings(nombreMostrar, correoMostrar) }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Person, contentDescription = null) },
                    label = { Text(if (isEnglish) "Profile" else "Perfil") },
                    selected = false,
                    onClick = onNavigateProfile
                )
            }
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Agregar producto")
            }
        }
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header Greeting & Profile Avatar
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "$nombreMostrar 👋",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            if (correoMostrar.isNotBlank()) {
                                Text(
                                    text = correoMostrar,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(
                            onClick = onNavigateProfile,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Text("👤", fontSize = 22.sp)
                        }
                    }
                }

                // Green Eco-Puntos Card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF16A34A)),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Eco-Puntos totales", color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp)
                                    Text(
                                        text = "${ecoPuntos.puntosTotales}",
                                        color = Color.White,
                                        fontSize = 36.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Surface(
                                    color = Color.White.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = ecoPuntos.nivel.ifBlank { "Brote 🌿" },
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                EcoStatItem("♻️", "${ecoPuntos.kgReciclados} kg", "Reciclado")
                                EcoStatItem("🌍", "${ecoPuntos.co2Evitado} kg", "CO2 Evitado")
                                EcoStatItem("📦", "${ecoPuntos.itemsReciclados}", "Items")
                            }
                        }
                    }
                }

                // Quick Action Buttons Row
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        QuickActionButton("📸", if (isEnglish) "Scan" else "Escanear", onNavigateScan)
                        QuickActionButton("➕", if (isEnglish) "Add" else "Agregar", { showAddDialog = true })
                        QuickActionButton("🏆", if (isEnglish) "Challenges" else "Retos", onNavigateChallenges)
                        QuickActionButton("🗺️", if (isEnglish) "Map" else "Mapa", onNavigateMap)
                    }
                }

                // Section: Material Distribution
                item {
                    Text(
                        text = if (isEnglish) "By material" else "Por material",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                items(materialStats) { stat ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(stat.emoji, fontSize = 24.sp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(stat.material, fontWeight = FontWeight.Bold)
                                    Text("${stat.cantidad} items", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Text("${stat.porcentaje}%", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                // Recent Scans Section
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isEnglish) "Recent" else "Recientes",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(onClick = onNavigateScan) {
                            Text(if (isEnglish) "See all" else "Ver todo")
                        }
                    }
                }

                if (productosEscaneados.isEmpty()) {
                    item {
                        Text(
                            text = "No hay productos escaneados aún. ¡Empieza a escanear!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(productosEscaneados.take(5)) { prod ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(prod.nombreProducto, fontWeight = FontWeight.Bold)
                                    Text(prod.material, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "+${prod.puntos} pts",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }
                }

                // Reused items list section
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isEnglish) "What did you reuse?" else "¿Qué reutilizó?",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(onClick = { showAddDialog = true }) {
                            Text(if (isEnglish) "+ Add" else "+ Agregar")
                        }
                    }
                }

                if (productosReutilizados.isEmpty()) {
                    item {
                        Text(
                            text = "Registra tus manualidades o reutilizaciones.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(productosReutilizados) { rev ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(rev.productoOriginal, fontWeight = FontWeight.Bold)
                                Text("Reutilización: ${rev.reutilizacion}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
        }
    }

    if (showAddDialog) {
        AddProductDialog(
            onDismiss = { showAddDialog = false },
            onSave = { name, material, points ->
                onAddProduct(name, material, points)
                showAddDialog = false
            }
        )
    }
}

@Composable
fun EcoStatItem(emoji: String, value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(emoji, fontSize = 20.sp)
        Text(value, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text(label, color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
    }
}

@Composable
fun QuickActionButton(emoji: String, label: String, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(8.dp)
    ) {
        Surface(
            modifier = Modifier.size(56.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(emoji, fontSize = 24.sp)
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddProductDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, Int) -> Unit
) {
    var productName by remember { mutableStateOf("") }
    var selectedMaterial by remember { mutableStateOf("Plástico") }
    val materials = listOf("Plástico", "Metal", "Papel", "Vidrio", "Cartón", "Electrónico", "Orgánico")
    var expanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Registrar Producto") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = productName,
                    onValueChange = { productName = it },
                    label = { Text("Nombre del producto") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    OutlinedTextField(
                        value = selectedMaterial,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Material") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        materials.forEach { mat ->
                            DropdownMenuItem(
                                text = { Text(mat) },
                                onClick = {
                                    selectedMaterial = mat
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (productName.isNotBlank()) {
                        val puntos = when (selectedMaterial) {
                            "Metal" -> 15
                            "Plástico" -> 10
                            "Vidrio" -> 12
                            "Papel" -> 8
                            "Cartón" -> 7
                            "Electrónico" -> 50
                            "Orgánico" -> 10
                            else -> 10
                        }
                        onSave(productName, selectedMaterial, puntos)
                    }
                }
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
