package com.example.reciclaya.ui.settings

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import com.example.reciclaya.ui.dashboard.DashboardActivity
import com.example.reciclaya.ui.profile.ProfileActivity
import com.example.reciclaya.ui.scanner.ScannerActivity
import com.example.reciclaya.ui.stats.StatsActivity
import com.example.reciclaya.ui.theme.ReciclaYaTheme
import com.example.reciclaya.util.AppPrefs
import com.google.firebase.auth.FirebaseAuth

class SettingsActivity : ComponentActivity() {

    private lateinit var viewModel: SettingsViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val factory = SettingsViewModelFactory(application)
        viewModel = ViewModelProvider(this, factory)[SettingsViewModel::class.java]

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
                    SettingsScreen(
                        viewModel = viewModel,
                        extraName = extraName,
                        extraEmail = extraEmail,
                        isEnglish = isEnglish,
                        onBack = {
                            val intent = Intent(this, DashboardActivity::class.java).apply {
                                putExtra("EXTRA_USER_NAME", extraName)
                                putExtra("EXTRA_USER_EMAIL", extraEmail)
                            }
                            startActivity(intent)
                            finish()
                        },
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
                        onNavigateProfile = { name, email ->
                            val intent = Intent(this, ProfileActivity::class.java).apply {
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
fun SettingsScreen(
    viewModel: SettingsViewModel,
    extraName: String,
    extraEmail: String,
    isEnglish: Boolean,
    onBack: () -> Unit,
    onNavigateHome: (String, String) -> Unit,
    onNavigateScan: () -> Unit,
    onNavigateStats: () -> Unit,
    onNavigateProfile: (String, String) -> Unit
) {
    val user by viewModel.userState.observeAsState(com.example.reciclaya.data.model.User())
    val settings by viewModel.settingsState.observeAsState(SettingsState())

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

    val context = androidx.compose.ui.platform.LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEnglish) "Settings" else "Configuración") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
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
                    selected = true,
                    onClick = {}
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Person, contentDescription = null) },
                    label = { Text(if (isEnglish) "Profile" else "Perfil") },
                    selected = false,
                    onClick = { onNavigateProfile(nombreMostrar, correoMostrar) }
                )
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text(
                text = if (isEnglish) "APPEARANCE" else "APARIENCIA",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (isEnglish) "Dark mode" else "Modo oscuro", fontWeight = FontWeight.SemiBold)
                        Switch(
                            checked = settings.darkMode,
                            onCheckedChange = { viewModel.setDarkMode(it) }
                        )
                    }

                    HorizontalDivider()

                    Text(if (isEnglish) "Theme" else "Tema", fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ThemeOptionCard(
                            modifier = Modifier.weight(1f),
                            title = if (isEnglish) "Light" else "Claro",
                            isSelected = settings.selectedTheme == "Claro",
                            onClick = { viewModel.setTheme("Claro") }
                        )
                        ThemeOptionCard(
                            modifier = Modifier.weight(1f),
                            title = if (isEnglish) "Dark" else "Oscuro",
                            isSelected = settings.selectedTheme == "Oscuro",
                            onClick = { viewModel.setTheme("Oscuro") }
                        )
                    }
                }
            }

            Text(
                text = if (isEnglish) "LANGUAGE" else "IDIOMA",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ThemeOptionCard(
                        modifier = Modifier.weight(1f),
                        title = "Español",
                        isSelected = settings.selectedLanguage == "Español",
                        onClick = {
                            viewModel.setLanguage("Español")
                            Toast.makeText(context, "🌐 Idioma cambiado a Español", Toast.LENGTH_SHORT).show()
                        }
                    )
                    ThemeOptionCard(
                        modifier = Modifier.weight(1f),
                        title = "English",
                        isSelected = settings.selectedLanguage == "English",
                        onClick = {
                            viewModel.setLanguage("English")
                            Toast.makeText(context, "🌐 Language changed to English", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }

            Text(
                text = if (isEnglish) "PREFERENCES" else "PREFERENCIAS",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (isEnglish) "Notifications" else "Notificaciones", fontWeight = FontWeight.SemiBold)
                        Switch(
                            checked = settings.notificationsEnabled,
                            onCheckedChange = {
                                viewModel.setNotifications(it)
                                Toast.makeText(context, if (it) "🔔 Notificaciones activadas" else "🔕 Notificaciones desactivadas", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (isEnglish) "Weight unit" else "Unidad de peso", fontWeight = FontWeight.SemiBold)
                        Row(
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                                .padding(4.dp)
                        ) {
                            listOf("kg", "lb").forEach { unit ->
                                val isSelected = settings.weightUnit == unit
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                                        .clickable { viewModel.setWeightUnit(unit) }
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = unit,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Text(
                text = if (isEnglish) "ACCOUNT" else "CUENTA",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AccountDetailRow(label = if (isEnglish) "Name" else "Nombre", value = nombreMostrar)
                    HorizontalDivider()
                    AccountDetailRow(label = if (isEnglish) "Email" else "Correo", value = correoMostrar)
                    HorizontalDivider()
                    AccountDetailRow(label = if (isEnglish) "City" else "Ciudad", value = "Aguascalientes")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (isEnglish) "ReciclaYa v1.0.0 · Made with 💚" else "ReciclaYa v1.0.0 · Hecho con 💚",
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun ThemeOptionCard(modifier: Modifier = Modifier, title: String, isSelected: Boolean, onClick: () -> Unit) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = title,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun AccountDetailRow(label: String, value: String, modifier: Modifier = Modifier) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontWeight = FontWeight.SemiBold)
    }
}
