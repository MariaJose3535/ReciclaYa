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
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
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
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException

class LoginActivity : ComponentActivity() {

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        auth = FirebaseAuth.getInstance()

        setContent {
            ReciclaYaTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    LoginScreen(
                        onLoginClick = { email, password, onLoadingChange ->
                            realizarLogin(email, password, onLoadingChange)
                        },
                        onForgotPasswordClick = {
                            startActivity(Intent(this, ForgotPasswordActivity::class.java))
                        },
                        onRegisterClick = {
                            startActivity(Intent(this, RegisterActivity::class.java))
                        },
                        onSocialLoginClick = { provider ->
                            Toast.makeText(this, "Acceso con $provider próximamente disponible", Toast.LENGTH_SHORT).show()
                        },
                        onBiometricClick = {
                            Toast.makeText(this, "Acceso Biométrico próximamente disponible", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        }
    }

    private fun realizarLogin(email: String, password: String, onLoadingChange: (Boolean) -> Unit) {
        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "Correo electrónico inválido", Toast.LENGTH_SHORT).show()
            onLoadingChange(false)
            return
        }
        if (password.length < 6) {
            Toast.makeText(this, "La contraseña debe tener al menos 6 caracteres", Toast.LENGTH_SHORT).show()
            onLoadingChange(false)
            return
        }

        onLoadingChange(true)
        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                onLoadingChange(false)
                if (task.isSuccessful) {
                    Toast.makeText(this, "¡Bienvenido a ReciclaYa!", Toast.LENGTH_SHORT).show()
                    val nombre = auth.currentUser?.displayName ?: email.substringBefore("@").replaceFirstChar { it.uppercase() }
                    navegarAlDashboard(nombre, email)
                } else {
                    val exception = task.exception
                    when (exception) {
                        is FirebaseAuthInvalidUserException -> {
                            Toast.makeText(this, "No existe una cuenta registrada con este correo", Toast.LENGTH_LONG).show()
                        }
                        is FirebaseAuthInvalidCredentialsException -> {
                            Toast.makeText(this, "Contraseña o correo incorrectos", Toast.LENGTH_LONG).show()
                        }
                        else -> {
                            mostrarErrorFirebaseDialog(email, exception?.localizedMessage ?: "Error desconocido")
                        }
                    }
                }
            }
    }

    private fun mostrarErrorFirebaseDialog(correo: String, errorMsg: String) {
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
        val nombreModoPrueba = correo.substringBefore("@").replaceFirstChar { it.uppercase() }

        AlertDialog.Builder(this)
            .setTitle("Error de Inicio de Sesión")
            .setMessage(mensajeExplicativo)
            .setPositiveButton("Aceptar", null)
            .setNeutralButton("Ingresar en Modo Prueba") { _, _ ->
                Toast.makeText(this, "Accediendo en modo de prueba...", Toast.LENGTH_SHORT).show()
                navegarAlDashboard(nombreModoPrueba, correo)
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

@Composable
fun LoginScreen(
    onLoginClick: (String, String, (Boolean) -> Unit) -> Unit,
    onForgotPasswordClick: () -> Unit,
    onRegisterClick: () -> Unit,
    onSocialLoginClick: (String) -> Unit,
    onBiometricClick: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var passwordVisible by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Card(
            modifier = Modifier.size(90.dp),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(text = "♻️", fontSize = 40.sp)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "ReciclaYa",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Inicia sesión para continuar",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(32.dp))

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
            label = { Text("Contraseña") },
            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
            singleLine = true,
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = onForgotPasswordClick) {
                Text("¿Olvidaste tu contraseña?")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                isLoading = true
                onLoginClick(email, password) { loading ->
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
                Text("Iniciar sesión", fontSize = 16.sp)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text("¿No tienes cuenta?", color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = onRegisterClick) {
                Text("Regístrate")
            }
        }
    }
}
