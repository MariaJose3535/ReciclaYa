package com.example.reciclaya.ui.profile

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import com.example.reciclaya.LoginActivity
import com.example.reciclaya.data.model.EcoPuntos
import com.example.reciclaya.data.model.User
import com.example.reciclaya.ui.challenges.ChallengesActivity
import com.example.reciclaya.ui.dashboard.DashboardActivity
import com.example.reciclaya.ui.map.MapPointsActivity
import com.example.reciclaya.ui.scanner.ScannerActivity
import com.example.reciclaya.ui.settings.SettingsActivity
import com.example.reciclaya.ui.stats.StatsActivity
import com.example.reciclaya.ui.theme.ReciclaYaTheme
import com.example.reciclaya.util.AppPrefs
import com.google.firebase.auth.FirebaseAuth

class ProfileActivity : ComponentActivity() {

    private lateinit var viewModel: ProfileViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel = ViewModelProvider(this, ProfileViewModelFactory())[ProfileViewModel::class.java]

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
                    ProfileScreen(
                        viewModel = viewModel,
                        extraName = extraName,
                        extraEmail = extraEmail,
                        isEnglish = isEnglish,
                        onBack = { finish() },
                        onNavigateHome = { name, email ->
                            val intent = Intent(this, DashboardActivity::class.java).apply {
                                putExtra("EXTRA_USER_NAME", name)
                                putExtra("EXTRA_USER_EMAIL", email)
                            }
                            startActivity(intent)
                            finish()
                        },
                        onNavigateScan = {
                            startActivity(Intent(this, ScannerActivity::class.java))
                            finish()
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
                        },
                        onNavigateChallenges = { startActivity(Intent(this, ChallengesActivity::class.java)) },
                        onNavigateMap = { startActivity(Intent(this, MapPointsActivity::class.java)) },
                        onLogout = {
                            viewModel.logout()
                            val intent = Intent(this, LoginActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                            }
                            startActivity(intent)
                            finish()
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    extraName: String,
    extraEmail: String,
    isEnglish: Boolean,
    onBack: () -> Unit,
    onNavigateHome: (String, String) -> Unit,
    onNavigateScan: () -> Unit,
    onNavigateStats: () -> Unit,
    onNavigateSettings: (String, String) -> Unit,
    onNavigateChallenges: () -> Unit,
    onNavigateMap: () -> Unit,
    onLogout: () -> Unit
) {
    val user by viewModel.userState.observeAsState(User())
    val ecoPuntos by viewModel.ecoPuntosState.observeAsState(EcoPuntos())
    val levelProgress by viewModel.levelProgressState.observeAsState(LevelProgressState())
    val isLoading by viewModel.isLoading.observeAsState(false)

    var showRateDialog by remember { mutableStateOf(false) }
    var showContactDialog by remember { mutableStateOf(false) }
    var showLegalDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    val authUser = FirebaseAuth.getInstance().currentUser
    val nombreMostrar = when {
        extraName.isNotBlank() -> extraName
        user.nombre.isNotBlank() && user.nombre != "Usuario ReciclaYa" -> user.nombre
        !authUser?.displayName.isNullOrBlank() -> authUser?.displayName ?: "Ana García"
        user.correo.isNotBlank() -> user.correo.substringBefore("@").replaceFirstChar { it.uppercase() }
        else -> "Ana García"
    }

    val correoMostrar = when {
        extraEmail.isNotBlank() -> extraEmail
        user.correo.isNotBlank() -> user.correo
        !authUser?.email.isNullOrBlank() -> authUser?.email ?: "ana@ejemplo.com"
        else -> "ana@ejemplo.com"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEnglish) "My profile" else "Mi perfil") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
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
                    onClick = { onNavigateHome(nombreMostrar, correoMostrar) }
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
                    selected = true,
                    onClick = {}
                )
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
                // User Header
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(80.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("👤", fontSize = 36.sp)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = nombreMostrar,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$correoMostrar · Aguascalientes",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text(
                                text = "🌿 Nivel ${levelProgress.currentLevel.replace(" 🌿", "").replace(" 🏆", "").replace(" 🥈", "").replace(" 🥉", "")}",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                // Level Progress Bar
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Progreso de Nivel", fontWeight = FontWeight.Bold)
                                Text("${levelProgress.currentPoints}/${levelProgress.targetPoints} pts", color = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { levelProgress.percentageProgress / 100f },
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }

                // 4 Stat Cards Grid
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatCard("🌟", "${ecoPuntos.puntosTotales} pts", "Puntos totales", Modifier.weight(1f))
                            StatCard("♻️", "${ecoPuntos.kgReciclados} kg", "Kg reciclados", Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatCard("🌍", "${ecoPuntos.co2Evitado} kg", "CO2 evitado", Modifier.weight(1f))
                            StatCard("📦", "${ecoPuntos.itemsReciclados}", "Items reciclados", Modifier.weight(1f))
                        }
                    }
                }

                // Menu Options List
                item {
                    Column {
                        MenuOptionItem(
                            icon = "🏆",
                            title = if (isEnglish) "Weekly challenges" else "Retos semanales",
                            onClick = onNavigateChallenges
                        )
                        MenuOptionItem(
                            icon = "🗺️",
                            title = if (isEnglish) "Points map" else "Mapa de puntos",
                            onClick = onNavigateMap
                        )
                        MenuOptionItem(
                            icon = "📬",
                            title = if (isEnglish) "Contact" else "Contacto",
                            onClick = { showContactDialog = true }
                        )
                        MenuOptionItem(
                            icon = "📄",
                            title = if (isEnglish) "Legal & help" else "Legal y ayuda",
                            onClick = { showLegalDialog = true }
                        )
                        MenuOptionItem(
                            icon = "⭐",
                            title = if (isEnglish) "Rate app" else "Valorar la app",
                            onClick = { showRateDialog = true }
                        )
                        MenuOptionItem(
                            icon = "⚙️",
                            title = if (isEnglish) "Settings" else "Configuración",
                            onClick = { onNavigateSettings(nombreMostrar, correoMostrar) }
                        )
                        MenuOptionItem(
                            icon = "🚪",
                            title = if (isEnglish) "Log out" else "Cerrar sesión",
                            textColor = MaterialTheme.colorScheme.error,
                            onClick = { showLogoutDialog = true }
                        )
                    }
                }
            }

            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
        }
    }

    if (showRateDialog) {
        RateAppDialog(
            onDismiss = { showRateDialog = false },
            onSubmit = { rating, feedback ->
                viewModel.enviarValoracion(rating, feedback)
                showRateDialog = false
            }
        )
    }

    if (showContactDialog) {
        ContactDialog(
            onDismiss = { showContactDialog = false }
        )
    }

    if (showLegalDialog) {
        LegalDialog(
            isEnglish = isEnglish,
            onDismiss = { showLegalDialog = false }
        )
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Cerrar Sesión") },
            text = { Text("¿Estás seguro de que deseas cerrar sesión en ReciclaYa?") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        showLogoutDialog = false
                        onLogout()
                    }
                ) {
                    Text("Cerrar Sesión")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
fun StatCard(emoji: String, value: String, label: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(emoji, fontSize = 24.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Text(value, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun MenuOptionItem(icon: String, title: String, textColor: Color = MaterialTheme.colorScheme.onSurface, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(icon, fontSize = 20.sp)
            Spacer(modifier = Modifier.width(16.dp))
            Text(title, color = textColor, fontWeight = FontWeight.Medium, fontSize = 16.sp)
        }
    }
}

@Composable
fun RateAppDialog(
    onDismiss: () -> Unit,
    onSubmit: (Int, String) -> Unit
) {
    var rating by remember { mutableStateOf(5) }
    var feedback by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Valorar ReciclaYa") },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (i in 1..5) {
                        Text(
                            text = if (i <= rating) "⭐" else "☆",
                            fontSize = 32.sp,
                            modifier = Modifier.clickable { rating = i }
                        )
                    }
                }
                if (rating <= 3) {
                    OutlinedTextField(
                        value = feedback,
                        onValueChange = { feedback = it },
                        label = { Text("¿Cómo podemos mejorar?") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSubmit(rating, feedback) }) {
                Text("Enviar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
fun ContactDialog(
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Contacto ReciclaYa") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("¡Ponte en contacto con nuestro equipo o síguenos en redes sociales!", textAlign = TextAlign.Center)

                // Instagram genérico sin perfil específico
                OutlinedButton(
                    onClick = {
                        try {
                            val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://www.instagram.com"))
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            Toast.makeText(context, "No se pudo abrir Instagram", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("📸  Instagram", fontWeight = FontWeight.Bold)
                }

                // WhatsApp genérico
                OutlinedButton(
                    onClick = {
                        try {
                            val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://wa.me/"))
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            Toast.makeText(context, "No se pudo abrir WhatsApp", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("💬  WhatsApp", fontWeight = FontWeight.Bold)
                }

                // Correo electrónico genérico
                OutlinedButton(
                    onClick = {
                        try {
                            val intent = Intent(Intent.ACTION_SENDTO, android.net.Uri.parse("mailto:"))
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            Toast.makeText(context, "No se encontró app de correo", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("✉️  Correo electrónico", fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Cerrar")
            }
        }
    )
}

@Composable
fun LegalDialog(
    isEnglish: Boolean,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEnglish) "Legal & Help" else "Legal y ayuda") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(350.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = if (isEnglish) "Terms of Service" else "Términos y Condiciones",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (isEnglish)
                        "By using ReciclaYa, you agree to eco-friendly practices, honest recycling reporting, and proper use of your registered account. Eco-points are redeemable within the community and reward system."
                        else
                        "Al utilizar ReciclaYa, aceptas participar de manera honesta en las prácticas ecológicas de reciclaje, el registro verídico de materiales y el buen uso de tu cuenta de usuario. Los eco-puntos acumulados forman parte del sistema de recompensas comunitarias.",
                    style = MaterialTheme.typography.bodySmall
                )

                Text(
                    text = if (isEnglish) "Privacy Policy" else "Política de Privacidad",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (isEnglish)
                        "We protect your personal data (name, email and recycling stats). Data is securely stored using Firebase Authentication and Firestore strictly for managing your eco-points and app functionality. We never share data with third parties."
                        else
                        "Protegemos tu información personal (nombre, correo y estadísticas de reciclaje). Tus datos se almacenan de forma segura utilizando Firebase Authentication y Firestore exclusivamente para la gestión de tus eco-puntos y el funcionamiento de la app. Jamás compartimos tus datos con terceros.",
                    style = MaterialTheme.typography.bodySmall
                )

                Text(
                    text = if (isEnglish) "FAQ & Support" else "Preguntas Frecuentes (FAQ)",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (isEnglish)
                        "• How to earn points? Scan product barcodes or add recycled items manually.\n• How do levels work? Progress from Seed (Semilla) to Green Planet (Planeta Verde) as you accumulate points.\n• Where are recycling centers? Check the Points Map for locations in Aguascalientes."
                        else
                        "• ¿Cómo gano puntos? Escanea códigos de barras de productos o registra ítems reciclados manualmente.\n• ¿Cómo funcionan los niveles? Progresas desde Semilla hasta Planeta Verde conforme acumulas eco-puntos.\n• ¿Dónde hay centros de reciclaje? Consulta el Mapa de Puntos para ubicar centros cercanos en Aguascalientes.",
                    style = MaterialTheme.typography.bodySmall
                )

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "ReciclaYa v1.0.0 · © 2026",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text(if (isEnglish) "Close" else "Cerrar")
            }
        }
    )
}
