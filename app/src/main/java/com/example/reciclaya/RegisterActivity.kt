package com.example.reciclaya

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.util.Patterns
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.reciclaya.databinding.ActivityRegisterBinding
import com.example.reciclaya.ui.dashboard.DashboardActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        binding.btnBackRegister.setOnClickListener { finish() }

        binding.btnCreateAccount.setOnClickListener {
            realizarRegistro()
        }
    }

    private fun realizarRegistro() {
        val name = binding.etRegName.text.toString().trim()
        val email = binding.etRegEmail.text.toString().trim()
        val password = binding.etRegPassword.text.toString().trim()

        binding.etRegName.error = null
        binding.etRegEmail.error = null
        binding.etRegPassword.error = null

        if (name.isEmpty()) {
            binding.etRegName.error = "El nombre es obligatorio"
            binding.etRegName.requestFocus()
            return
        }

        if (name.length !in 2..50) {
            binding.etRegName.error = "El nombre debe tener entre 2 y 50 caracteres"
            binding.etRegName.requestFocus()
            return
        }

        if (email.isEmpty()) {
            binding.etRegEmail.error = "El correo es obligatorio"
            binding.etRegEmail.requestFocus()
            return
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.etRegEmail.error = "Ingresa un correo electrónico válido"
            binding.etRegEmail.requestFocus()
            return
        }

        if (password.isEmpty()) {
            binding.etRegPassword.error = "La contraseña es obligatoria"
            binding.etRegPassword.requestFocus()
            return
        }

        if (password.length < 6) {
            binding.etRegPassword.error = "La contraseña debe tener al menos 6 caracteres"
            binding.etRegPassword.requestFocus()
            return
        }

        setLoadingState(true)

        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val firebaseUser = auth.currentUser
                    val uid = firebaseUser?.uid ?: "demo_user"

                    // Actualizar el perfil en Firebase Auth con el nombre ingresado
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
                                    setLoadingState(false)
                                    Toast.makeText(this, "¡Cuenta creada con éxito!", Toast.LENGTH_SHORT).show()
                                    navegarAlDashboard(name, email)
                                }
                        }
                } else {
                    setLoadingState(false)
                    val exception = task.exception
                    Log.e("RegisterActivity", "Error al registrar en Firebase", exception)

                    if (exception is FirebaseAuthUserCollisionException) {
                        binding.etRegEmail.error = "Este correo ya está registrado en Firebase. Intenta iniciar sesión."
                        binding.etRegEmail.requestFocus()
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
                    "2. Entra a tu proyecto (reciclaya-60f01)\n" +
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

    private fun setLoadingState(isLoading: Boolean) {
        binding.btnCreateAccount.isEnabled = !isLoading
        binding.btnCreateAccount.text = if (isLoading) "Creando cuenta..." else "Registrarse"
    }
}
