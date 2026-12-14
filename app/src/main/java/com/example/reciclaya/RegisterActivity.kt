package com.example.reciclaya

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.appcompat.app.AlertDialog
import com.example.reciclaya.ui.dashboard.DashboardActivity
import com.example.reciclaya.ui.theme.ReciclaYaTheme
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore

class RegisterActivity : ComponentActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        setContent {
            ReciclaYaTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    RegisterScreen(
                        onBackClick = { finish() },
                        onRegisterClick = { name, email, password, onLoadingChange ->
                            realizarRegistro(name, email, password, onLoadingChange)
                        }
                    )
                }
            }
        }
    }

    private fun realizarRegistro(name: String, email: String, password: String, onLoadingChange: (Boolean) -> Unit) {
        if (name.isEmpty() || name.length !in 2..50) {
            Toast.makeText(this, "El nombre debe tener entre 2 y 50 caracteres", Toast.LENGTH_SHORT).show()
            onLoadingChange(false)
            return
        }
        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "Ingresa un correo electrónico válido", Toast.LENGTH_SHORT).show()
            onLoadingChange(false)
            return
        }
        if (password.length < 6) {
            Toast.makeText(this, "La contraseña debe tener al menos 6 caracteres", Toast.LENGTH_SHORT).show()
            onLoadingChange(false)
            return
        }

        onLoadingChange(true)
        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val firebaseUser = auth.currentUser
                    val uid = firebaseUser?.uid ?: "demo_user"

                    val profileUpdates = UserProfileChangeRequest.Builder()
                        .setDisplayName(name)
                        .build()
                    firebaseUser?.updateProfile(profileUpdates)

                    val userMap = hashMapOf(
                        "uid" to uid,
                        "nombre" to name,
                        "correo" to email,
                        "fechaRegistro" to System.currentTimeMillis()
                    )

                    val ecoPuntosMap = hashMapOf(
                        "usuarioId" to uid,
                        "puntosTotales" to 0,
                        "nivel" to "Brote 🌿",
                        "kgReciclados" to 0.0,
                        "co2Evitado" to 0.0,
                        "itemsReciclados" to 0
                    )

                    db.collection("usuarios").document(uid).set(userMap)
                        .addOnCompleteListener {
                            db.collection("ecoPuntos").document(uid).set(ecoPuntosMap)
                                .addOnCompleteListener {
                                    onLoadingChange(false)
                                    Toast.makeText(this, "¡Cuenta creada con éxito!", Toast.LENGTH_SHORT).show()
                                    navegarAlDashboard(name, email)
                                }
                        }
                } else {
                    onLoadingChange(false)
                    val exception = task.exception
                    if (exception is FirebaseAuthUserCollisionException) {
                        Toast.makeText(this, "Este correo ya está registrado. Intenta iniciar sesión.", Toast.LENGTH_LONG).show()
                    } else {
                        mostrarErrorFirebaseDialog(name, email, exception?.localizedMessage ?: "Error desconocido")
                    }
                }
            }
    }

    private fun mostrarErrorFirebaseDialog(nombre: String, correo: String, errorMsg: String) {
        val mensajeExplicativo = if (errorMsg.contains("disabled", ignoreCase = true) || errorMsg.contains("provider", ignoreCase = true)) {
            "El método de inicio de sesión por Correo/Contraseña está DESHABILITADO en tu Firebase Console.\n\n" +
                    "📌 Para habilitarlo:\n" +
                    "1. Ve a console.firebase.google.com\n" +
                    "2. Entra a tu proyecto\n" +
                    "3. Ve a Authentication > Sign-in method\n" +
                    "4. Activa 'Correo electrónico/Contraseña'"
        } else {
            "Detalle del error de Firebase:\n$errorMsg"
        }

        AlertDialog.Builder(this)
            .setTitle("Error de Registro en Firebase")
            .setMessage(mensajeExplicativo)
            .setPositiveButton("Aceptar", null)
            .setNeutralButton("Ingresar en Modo Prueba") { _, _ ->
                Toast.makeText(this, "Accediendo en modo de prueba...", Toast.LENGTH_SHORT).show()
                navegarAlDashboard(nombre, correo)
            }
            .show()
    }

    private fun navegarAlDashboard(nombre: String, correo: String) {
        val intent = Intent(this, DashboardActivity::class.java).apply {
            putExtra("EXTRA_USER_NAME", nombre)
            putExtra("EXTRA_USER_EMAIL", correo)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterScreen(
    onBackClick: () -> Unit,
    onRegisterClick: (String, String, String, (Boolean) -> Unit) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var passwordVisible by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Crear cuenta") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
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
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "🌱 Únete a ReciclaYa",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Regístrate para empezar a reciclar y ganar eco-puntos",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(32.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nombre completo") },
                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Correo electrónico") },
                leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Contraseña (mín. 6 caracteres)") },
                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                singleLine = true,
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = {
                    isLoading = true
                    onRegisterClick(name, email, password) { loading ->
                        isLoading = loading
                    }
                },
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Text("Registrarse", fontSize = 16.sp)
                }
            }
        }
    }
}
