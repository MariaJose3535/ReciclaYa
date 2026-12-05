package com.example.reciclaya

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.util.Patterns
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.reciclaya.databinding.ActivityLoginBinding
import com.example.reciclaya.ui.dashboard.DashboardActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        binding.btnLogin.setOnClickListener {
            realizarLogin()
        }

        binding.tvForgotPassword.setOnClickListener {
            startActivity(Intent(this, ForgotPasswordActivity::class.java))
        }

        binding.tvRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }

        binding.btnGoogle.setOnClickListener {
            Toast.makeText(this, "Acceso con Google próximamente disponible", Toast.LENGTH_SHORT).show()
        }

        binding.btnApple.setOnClickListener {
            Toast.makeText(this, "Acceso con Apple próximamente disponible", Toast.LENGTH_SHORT).show()
        }

        binding.tvBiometric.setOnClickListener {
            Toast.makeText(this, "Acceso Biométrico próximamente disponible", Toast.LENGTH_SHORT).show()
        }
    }

    private fun realizarLogin() {
        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()

        binding.etEmail.error = null
        binding.etPassword.error = null

        if (email.isEmpty()) {
            binding.etEmail.error = "El correo electrónico es obligatorio"
            binding.etEmail.requestFocus()
            return
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.etEmail.error = "Formato de correo electrónico inválido"
            binding.etEmail.requestFocus()
            return
        }

        if (password.isEmpty()) {
            binding.etPassword.error = "La contraseña es obligatoria"
            binding.etPassword.requestFocus()
            return
        }

        if (password.length < 6) {
            binding.etPassword.error = "La contraseña debe tener al menos 6 caracteres"
            binding.etPassword.requestFocus()
            return
        }

        setLoadingState(true)

        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                setLoadingState(false)
                if (task.isSuccessful) {
                    Toast.makeText(this, "¡Bienvenido a ReciclaYa!", Toast.LENGTH_SHORT).show()
                    val nombre = auth.currentUser?.displayName ?: email.substringBefore("@").replaceFirstChar { it.uppercase() }
                    navegarAlDashboard(nombre, email)
                } else {
                    val exception = task.exception
                    Log.e("LoginActivity", "Error al iniciar sesión en Firebase", exception)

                    when (exception) {
                        is FirebaseAuthInvalidUserException -> {
                            binding.etEmail.error = "No existe una cuenta registrada con este correo"
                            binding.etEmail.requestFocus()
                        }
                        is FirebaseAuthInvalidCredentialsException -> {
                            binding.etPassword.error = "Contraseña o correo incorrectos"
                            binding.etPassword.requestFocus()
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
                    "2. Entra a tu proyecto (reciclaya-60f01)\n" +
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

    private fun setLoadingState(isLoading: Boolean) {
        binding.btnLogin.isEnabled = !isLoading
        binding.btnLogin.text = if (isLoading) "Iniciando sesión..." else "Iniciar sesión"
    }
}
