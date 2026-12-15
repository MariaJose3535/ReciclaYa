package com.example.reciclaya.ui.dashboard

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.style.TextAlign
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
import android.content.res.Configuration
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.platform.LocalConfiguration


class DashboardActivity : ComponentActivity() {

    private lateinit var viewModel: DashboardViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel =
            ViewModelProvider(this, DashboardViewModelFactory())[DashboardViewModel::class.java]

        val extraName = intent.getStringExtra("EXTRA_USER_NAME") ?: ""
        val extraEmail = intent.getStringExtra("EXTRA_USER_EMAIL") ?: ""

        setContent {
            val isDark by AppPrefs.darkModeFlow.collectAsState()
            val language by AppPrefs.languageFlow.collectAsState()
            val isEnglish = language == "English"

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
                        onNavigateScan = {
                            startActivity(
                                Intent(
                                    this,
                                    ScannerActivity::class.java
                                )
                            )
                        },
                        onNavigateChallenges = {
                            startActivity(
                                Intent(
                                    this,
                                    ChallengesActivity::class.java
                                )
                            )
                        },
                        onNavigateMap = {
                            startActivity(
                                Intent(
                                    this,
                                    MapPointsActivity::class.java
                                )
                            )
                        },
                        onNavigateProfile = {
                            startActivity(
                                Intent(
                                    this,
                                    ProfileActivity::class.java
                                )
                            )
                        },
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
                        }
                    )
                }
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
    onNavigateSettings: (String, String) -> Unit
) {
    val user by viewModel.userState.observeAsState(User())
    val ecoPuntos by viewModel.ecoPuntosState.observeAsState(EcoPuntos())
    val materialStats by viewModel.materialStatsState.observeAsState(emptyList())
    val recientes by viewModel.productosEscaneadosState.observeAsState(emptyList())
    val reutilizados by viewModel.productosReutilizadosState.observeAsState(emptyList())
    val isLoading by viewModel.isLoading.observeAsState(false)

    var showAddDialog by remember { mutableStateOf(false) }

    val authUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
    val nombreMostrar = when {
        extraName.isNotBlank() -> extraName
        user.nombre.isNotBlank() && user.nombre != "Usuario ReciclaYa" -> user.nombre
        !authUser?.displayName.isNullOrBlank() -> authUser?.displayName ?: "Ana García"
        user.correo.isNotBlank() -> user.correo.substringBefore("@")
            .replaceFirstChar { it.uppercase() }

        else -> "Ana García"
    }

    val correoMostrar = when {
        extraEmail.isNotBlank() -> extraEmail
        user.correo.isNotBlank() -> user.correo
        !authUser?.email.isNullOrBlank() -> authUser?.email ?: "ana@ejemplo.com"
        else -> "ana@ejemplo.com"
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
        }
    ) { paddingValues ->
        val configuration = LocalConfiguration.current
        val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = if (isEnglish) "Welcome back" else "Hola de nuevo",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "$nombreMostrar 👋",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                                    .clickable { onNavigateProfile() },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("👤", fontSize = 18.sp)
                            }
                        }
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (isEnglish) "MY ECO-POINTS" else "MIS ECO-PUNTOS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = ecoPuntos.puntosTotales.toString(),
                                        style = MaterialTheme.typography.headlineLarge,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f)
                                    ) {
                                        Text(
                                            text = ecoPuntos.nivel,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.3f))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    MetricColumn(title = if (isEnglish) "KG RECYCLED" else "KG RECICLADOS", value = "${ecoPuntos.kgReciclados} kg")
                                    MetricColumn(title = if (isEnglish) "CO₂ AVOIDED" else "CO₂ EVITADO", value = "${ecoPuntos.co2Evitado} kg")
                                    MetricColumn(title = if (isEnglish) "ITEMS" else "ÍTEMS", value = ecoPuntos.itemsReciclados.toString())
                                }
                            }
                        }

                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item { QuickActionButton(modifier = Modifier.width(85.dp), icon = "📷", label = if (isEnglish) "Scan" else "Escanear", onClick = onNavigateScan) }
                            item { QuickActionButton(modifier = Modifier.width(85.dp), icon = "✏️", label = if (isEnglish) "Add" else "Agregar", onClick = { showAddDialog = true }) }
                            item { QuickActionButton(modifier = Modifier.width(85.dp), icon = "🏆", label = if (isEnglish) "Challenges" else "Retos", onClick = onNavigateChallenges) }
                            item { QuickActionButton(modifier = Modifier.width(85.dp), icon = "🗺️", label = if (isEnglish) "Map" else "Mapa", onClick = onNavigateMap) }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.weight(1.1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Text(
                                text = if (isEnglish) "By material" else "Por material",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (materialStats.isEmpty()) {
                            item { Text(if (isEnglish) "No materials yet" else "Sin materiales registrados", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        } else {
                            items(materialStats) { stat ->
                                MaterialStatCard(stat = stat)
                            }
                        }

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
                                TextButton(onClick = onNavigateStats) {
                                    Text(if (isEnglish) "See all" else "Ver todo", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        if (recientes.isEmpty()) {
                            item { Text(if (isEnglish) "No recent scans" else "No hay escaneos recientes", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        } else {
                            items(recientes.take(3)) { item ->
                                RecentItemCard(item = item)
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isEnglish) "What was reused?" else "¿Qué reutilizó?",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                TextButton(onClick = { showAddDialog = true }) {
                                    Text(if (isEnglish) "+ Add" else "+ Agregar", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        if (reutilizados.isEmpty()) {
                            item { Text(if (isEnglish) "No reused items" else "No hay ítems reutilizados", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        } else {
                            items(reutilizados.take(3)) { item ->
                                ReusedItemCard(item = item)
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (isEnglish) "Welcome back" else "Hola de nuevo",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$nombreMostrar 👋",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .clickable { onNavigateProfile() },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("👤", fontSize = 20.sp)
                        }
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = if (isEnglish) "MY ECO-POINTS" else "MIS ECO-PUNTOS",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = ecoPuntos.puntosTotales.toString(),
                                style = MaterialTheme.typography.displayMedium,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = ecoPuntos.nivel,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.3f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                MetricColumn(title = if (isEnglish) "KG RECYCLED" else "KG RECICLADOS", value = "${ecoPuntos.kgReciclados} kg")
                                MetricColumn(title = if (isEnglish) "CO₂ AVOIDED" else "CO₂ EVITADO", value = "${ecoPuntos.co2Evitado} kg")
                                MetricColumn(title = if (isEnglish) "ITEMS" else "ÍTEMS", value = ecoPuntos.itemsReciclados.toString())
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickActionButton(modifier = Modifier.weight(1f), icon = "📷", label = if (isEnglish) "Scan" else "Escanear", onClick = onNavigateScan)
                        QuickActionButton(modifier = Modifier.weight(1f), icon = "✏️", label = if (isEnglish) "Add" else "Agregar", onClick = { showAddDialog = true })
                        QuickActionButton(modifier = Modifier.weight(1f), icon = "🏆", label = if (isEnglish) "Challenges" else "Retos", onClick = onNavigateChallenges)
                        QuickActionButton(modifier = Modifier.weight(1f), icon = "🗺️", label = if (isEnglish) "Map" else "Mapa", onClick = onNavigateMap)
                    }

                    Text(
                        text = if (isEnglish) "By material" else "Por material",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (materialStats.isEmpty()) {
                        Text(if (isEnglish) "No materials yet" else "Sin materiales registrados", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            materialStats.forEach { stat ->
                                MaterialStatCard(stat = stat)
                            }
                        }
                    }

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
                        TextButton(onClick = onNavigateStats) {
                            Text(if (isEnglish) "See all" else "Ver todo", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (recientes.isEmpty()) {
                        Text(if (isEnglish) "No recent scans" else "No hay escaneos recientes", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            recientes.take(3).forEach { item ->
                                RecentItemCard(item = item)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isEnglish) "What was reused?" else "¿Qué reutilizó?",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(onClick = { showAddDialog = true }) {
                            Text(if (isEnglish) "+ Add" else "+ Agregar", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (reutilizados.isEmpty()) {
                        Text(if (isEnglish) "No reused items" else "No hay ítems reutilizados", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            reutilizados.take(3).forEach { item ->
                                ReusedItemCard(item = item)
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
            isEnglish = isEnglish,
            onDismiss = { showAddDialog = false },
            onSave = { name, material, puntos ->
                viewModel.agregarProductoEscaneado(name, material, puntos) { success, _ ->
                    if (success) {
                        showAddDialog = false
                    }
                }
            }
        )
    }
}
@Composable
fun MetricColumn(title: String, value: String) {
    Column {
        Text(
            title,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            value,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimary
        )
    }
}

@Composable
fun QuickActionButton(
    modifier: Modifier = Modifier,
    icon: String,
    label: String,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .height(80.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(icon, fontSize = 22.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun MaterialStatCard(stat: MaterialStat) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant,
                            RoundedCornerShape(8.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(stat.emoji, fontSize = 18.sp)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    stat.material,
                    modifier = Modifier.weight(1f),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Text(
                    stat.cantidad.toString(),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            LinearProgressIndicator(
                progress = { stat.porcentaje / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
        }
    }
}

@Composable
fun RecentItemCard(item: ProductoEscaneado) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(
                        MaterialTheme.colorScheme.surfaceVariant,
                        RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                val icon = when {
                    item.material.contains("plast", ignoreCase = true) -> "🧴"
                    item.material.contains("metal", ignoreCase = true) -> "🥫"
                    item.material.contains("papel", ignoreCase = true) -> "📦"
                    item.material.contains("vidrio", ignoreCase = true) -> "🍾"
                    else -> "♻️"
                }
                Text(icon, fontSize = 20.sp)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(item.nombreProducto, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    item.material,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                "+${item.puntos} pts",
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun ReusedItemCard(item: ProductoReutilizado) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(
                        MaterialTheme.colorScheme.primaryContainer,
                        RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text("🌱", fontSize = 20.sp)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(item.productoOriginal, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    "↳ ${item.reutilizacion}",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 13.sp
                )
            }
            Text(
                "+${item.puntos} pts",
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun AddProductDialog(
    isEnglish: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, Int) -> Unit
) {
    var productName by remember { mutableStateOf("") }
    var selectedMaterial by remember { mutableStateOf("Plástico") }
    val materials = listOf("Plástico", "Metal", "Papel", "Vidrio", "Cartón")
    var expanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEnglish) "Add Recycled Product" else "Agregar Producto Reciclado") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = productName,
                    onValueChange = { productName = it },
                    label = { Text(if (isEnglish) "Product name" else "Nombre del producto") },
                    singleLine = true
                )

                Box {
                    OutlinedButton(
                        onClick = { expanded = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("${if (isEnglish) "Material" else "Material"}: $selectedMaterial")
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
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
                        val pts = when (selectedMaterial) {
                            "Metal" -> 15
                            "Plástico" -> 10
                            "Vidrio" -> 12
                            "Papel" -> 8
                            "Cartón" -> 7
                            else -> 10
                        }
                        onSave(productName.trim(), selectedMaterial, pts)
                    }
                }
            ) {
                Text(if (isEnglish) "Save" else "Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isEnglish) "Cancel" else "Cancelar")
            }
        }
    )
}
