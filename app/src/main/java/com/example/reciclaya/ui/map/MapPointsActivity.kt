package com.example.reciclaya.ui.map

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.reciclaya.R
import com.example.reciclaya.data.model.CentroReciclaje
import com.example.reciclaya.databinding.ActivityMapPointsBinding
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.material.button.MaterialButton
import com.google.android.material.snackbar.Snackbar

class MapPointsActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var binding: ActivityMapPointsBinding
    private lateinit var viewModel: MapPointsViewModel
    private lateinit var adapter: CentroReciclajeAdapter

    private var googleMap: GoogleMap? = null

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            habilitarUbicacionEnMapa()
        } else {
            Toast.makeText(this, "Permiso de ubicación denegado. Mostrando vista general.", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMapPointsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        viewModel = ViewModelProvider(this, MapPointsViewModelFactory())[MapPointsViewModel::class.java]

        setupMapFragment()
        setupRecyclerView()
        setupFilterChips()
        setupObservers()
        setupListeners()
        solicitarPermisosUbicacion()
    }

    private fun setupMapFragment() {
        try {
            val mapFragment = supportFragmentManager.findFragmentById(R.id.mapFragment) as? SupportMapFragment
            mapFragment?.getMapAsync(this)
        } catch (e: Exception) {
            // Fallback si la API key no está lista
            binding.layoutMapPlaceholder.visibility = View.VISIBLE
        }
    }

    override fun onMapReady(map: GoogleMap) {
        googleMap = map
        googleMap?.uiSettings?.isZoomControlsEnabled = true
        googleMap?.uiSettings?.isCompassEnabled = true

        // Posicionar en Aguascalientes, México
        val ags = LatLng(21.8853, -102.2916)
        googleMap?.moveCamera(CameraUpdateFactory.newLatLngZoom(ags, 13f))

        habilitarUbicacionEnMapa()
        actualizarMarcadoresEnMapa(viewModel.filteredCentrosState.value ?: emptyList())

        googleMap?.setOnMarkerClickListener { marker ->
            val centro = marker.tag as? CentroReciclaje
            if (centro != null) {
                mostrarDetalleCentroDialog(centro)
            }
            true
        }
    }

    private fun solicitarPermisosUbicacion() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            habilitarUbicacionEnMapa()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    private fun habilitarUbicacionEnMapa() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            try {
                googleMap?.isMyLocationEnabled = true
            } catch (e: SecurityException) {
                e.printStackTrace()
            }
        }
    }

    private fun setupRecyclerView() {
        adapter = CentroReciclajeAdapter { centro ->
            mostrarDetalleCentroDialog(centro)
        }

        binding.rvCentrosReciclaje.apply {
            layoutManager = LinearLayoutManager(this@MapPointsActivity)
            adapter = this@MapPointsActivity.adapter
        }
    }

    private fun setupFilterChips() {
        binding.chipGroupMaterials.setOnCheckedChangeListener { _, checkedId ->
            val material = when (checkedId) {
                R.id.chipPlastic -> "Plástico"
                R.id.chipMetal -> "Metal"
                R.id.chipPaper -> "Papel"
                R.id.chipGlass -> "Vidrio"
                R.id.chipCardboard -> "Cartón"
                R.id.chipElectronics -> "Electrónicos"
                else -> "Todos"
            }
            viewModel.aplicarFiltro(material)
        }
    }

    private fun setupObservers() {
        viewModel.filteredCentrosState.observe(this) { centros ->
            adapter.updateList(centros)
            actualizarMarcadoresEnMapa(centros)

            if (centros.isEmpty()) {
                binding.layoutEmptyCentros.visibility = View.VISIBLE
            } else {
                binding.layoutEmptyCentros.visibility = View.GONE
            }
        }

        viewModel.isLoading.observe(this) { loading ->
            binding.progressBarMap.visibility = if (loading) View.VISIBLE else View.GONE
        }

        viewModel.errorMessage.observe(this) { msg ->
            if (!msg.isNullOrEmpty()) {
                Snackbar.make(binding.root, msg, Snackbar.LENGTH_LONG).show()
            }
        }
    }

    private fun actualizarMarcadoresEnMapa(centros: List<CentroReciclaje>) {
        val map = googleMap ?: return
        map.clear()

        for (centro in centros) {
            val pos = LatLng(centro.latitud, centro.longitud)
            val hue = if (centro.estado.equals("Abierto", ignoreCase = true)) {
                BitmapDescriptorFactory.HUE_GREEN
            } else {
                BitmapDescriptorFactory.HUE_RED
            }

            val marker = map.addMarker(
                MarkerOptions()
                    .position(pos)
                    .title(centro.nombre)
                    .snippet("${centro.kmDistancia} km · ${centro.estado}")
                    .icon(BitmapDescriptorFactory.defaultMarker(hue))
            )
            marker?.tag = centro
        }
    }

    private fun setupListeners() {
        binding.btnBackMap.setOnClickListener {
            finish()
        }
    }

    private fun mostrarDetalleCentroDialog(centro: CentroReciclaje) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_centro_detalle, null)
        val tvName = dialogView.findViewById<TextView>(R.id.tvDetailName)
        val tvStatus = dialogView.findViewById<TextView>(R.id.tvDetailStatusDistance)
        val tvAddress = dialogView.findViewById<TextView>(R.id.tvDetailAddress)
        val tvHours = dialogView.findViewById<TextView>(R.id.tvDetailHours)
        val tvPhone = dialogView.findViewById<TextView>(R.id.tvDetailPhone)
        val tvMaterials = dialogView.findViewById<TextView>(R.id.tvDetailMaterials)
        val btnDirections = dialogView.findViewById<MaterialButton>(R.id.btnDirections)

        tvName.text = centro.nombre
        tvStatus.text = "🟢 ${centro.estado} · A ${centro.kmDistancia} km de distancia"
        tvAddress.text = "📍 ${centro.direccion}"
        tvHours.text = "🕒 ${centro.horario}"
        tvPhone.text = "📞 ${centro.telefono}"

        val materialesStr = centro.materialesAceptados.joinToString("   ") { mat ->
            val emoji = when {
                mat.contains("plast", ignoreCase = true) || mat.contains("plást", ignoreCase = true) -> "♻️"
                mat.contains("metal", ignoreCase = true) -> "🥫"
                mat.contains("papel", ignoreCase = true) -> "📄"
                mat.contains("vidrio", ignoreCase = true) -> "🍾"
                mat.contains("cart", ignoreCase = true) -> "📦"
                mat.contains("electr", ignoreCase = true) -> "🔋"
                else -> "🧴"
            }
            "$emoji $mat"
        }
        tvMaterials.text = materialesStr

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        btnDirections.setOnClickListener {
            generarRutaGpsGoogleMaps(centro)
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun generarRutaGpsGoogleMaps(centro: CentroReciclaje) {
        val gmmIntentUri = Uri.parse("geo:${centro.latitud},${centro.longitud}?q=${centro.latitud},${centro.longitud}(${Uri.encode(centro.nombre)})")
        val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
        mapIntent.setPackage("com.google.android.apps.maps")

        if (mapIntent.resolveActivity(packageManager) != null) {
            startActivity(mapIntent)
        } else {
            // Browser fallback
            val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=${centro.latitud},${centro.longitud}")
            startActivity(Intent(Intent.ACTION_VIEW, webUri))
        }
    }
}
