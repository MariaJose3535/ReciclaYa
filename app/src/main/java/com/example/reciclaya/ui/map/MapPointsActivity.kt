package com.example.reciclaya.ui.map

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.example.reciclaya.util.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import com.example.reciclaya.data.model.CentroReciclaje
import com.example.reciclaya.ui.theme.ReciclaYaTheme
import com.example.reciclaya.util.AppPrefs
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions

class MapPointsActivity : ComponentActivity() {

    private lateinit var viewModel: MapPointsViewModel

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (!granted) {
            // Permiso denegado, manejado silenciosamente
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val factory = MapPointsViewModelFactory()
        viewModel = ViewModelProvider(this, factory)[MapPointsViewModel::class.java]

        solicitarPermisosUbicacion()

        setContent {
            val isDark = AppPrefs.isDarkMode(this)
            val isEnglish = AppPrefs.getLanguage(this) == "English"

            ReciclaYaTheme(darkTheme = isDark) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MapPointsScreen(
                        viewModel = viewModel,
                        isEnglish = isEnglish,
                        onBack = { finish() },
                        onGetDirections = { centro ->
                            generarRutaGpsGoogleMaps(centro)
                        }
                    )
                }
            }
        }
    }

    private fun solicitarPermisosUbicacion() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            locationPermissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    private fun generarRutaGpsGoogleMaps(centro: CentroReciclaje) {
        val gmmIntentUri = Uri.parse("geo:${centro.latitud},${centro.longitud}?q=${centro.latitud},${centro.longitud}(${Uri.encode(centro.nombre)})")
        val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
        mapIntent.setPackage("com.google.android.apps.maps")

        if (mapIntent.resolveActivity(packageManager) != null) {
            startActivity(mapIntent)
        } else {
            val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=${centro.latitud},${centro.longitud}")
            startActivity(Intent(Intent.ACTION_VIEW, webUri))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapPointsScreen(
    viewModel: MapPointsViewModel,
    isEnglish: Boolean,
    onBack: () -> Unit,
    onGetDirections: (CentroReciclaje) -> Unit
) {
    val centros by viewModel.filteredCentrosState.observeAsState(emptyList())
    val activeFilter by viewModel.activeFilter.observeAsState("Todos")
    val isLoading by viewModel.isLoading.observeAsState(false)

    var selectedCentro by remember { mutableStateOf<CentroReciclaje?>(null) }
    var googleMapInstance by remember { mutableStateOf<GoogleMap?>(null) }

    val filters = listOf("Todos", "Plástico", "Metal", "Papel", "Vidrio", "Cartón", "Electrónicos")

    // Mantener los marcadores fijos y actualizados en el mapa cuando cambian los centros
    LaunchedEffect(centros, googleMapInstance) {
        googleMapInstance?.let { map ->
            map.clear()
            for (centro in centros) {
                val pos = LatLng(centro.latitud, centro.longitud)
                val marker = map.addMarker(
                    MarkerOptions()
                        .position(pos)
                        .title(centro.nombre)
                        .snippet("${centro.kmDistancia} km · ${centro.estado}")
                )
                marker?.tag = centro
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEnglish) "Recycling Points" else "Puntos de reciclaje") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                AndroidView(
                    factory = { context ->
                        val view = android.widget.FrameLayout(context).apply { id = android.view.View.generateViewId() }
                        val fragmentManager = (context as? androidx.fragment.app.FragmentActivity)?.supportFragmentManager
                        val mapFragment = SupportMapFragment.newInstance()
                        fragmentManager?.beginTransaction()?.replace(view.id, mapFragment)?.commit()
                        mapFragment.getMapAsync { googleMap ->
                            googleMapInstance = googleMap
                            googleMap.uiSettings.isZoomControlsEnabled = true
                            val ags = LatLng(21.8853, -102.2916)
                            googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(ags, 13f))
                            googleMap.setOnMarkerClickListener { marker ->
                                val centro = marker.tag as? CentroReciclaje
                                if (centro != null) {
                                    selectedCentro = centro
                                }
                                true
                            }
                        }
                        view
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filters) { filter ->
                    FilterChip(
                        selected = activeFilter == filter,
                        onClick = { viewModel.aplicarFiltro(filter) },
                        label = { Text(filter) }
                    )
                }
            }

            Box(modifier = Modifier.fillMaxSize().weight(1f)) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(centros) { centro ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedCentro = centro },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(centro.nombre, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("🟢 ${centro.estado} · A ${centro.kmDistancia} km", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("📍 ${centro.direccion}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
            }
        }
    }

    if (selectedCentro != null) {
        CentroDetalleDialog(
            centro = selectedCentro!!,
            onDismiss = { selectedCentro = null },
            onDirections = {
                onGetDirections(selectedCentro!!)
                selectedCentro = null
            }
        )
    }
}

@Composable
fun CentroDetalleDialog(
    centro: CentroReciclaje,
    onDismiss: () -> Unit,
    onDirections: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(centro.nombre) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("🟢 ${centro.estado} · A ${centro.kmDistancia} km", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                Text("📍 ${centro.direccion}")
                Text("🕒 ${centro.horario}")
                Text("📞 ${centro.telefono}")
                Spacer(modifier = Modifier.height(4.dp))
                Text("Materiales aceptados:", fontWeight = FontWeight.Bold)
                Text(centro.materialesAceptados.joinToString(", "))
            }
        },
        confirmButton = {
            Button(onClick = onDirections) {
                Text("Cómo llegar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar")
            }
        }
    )
}
