package com.example.reciclaya

import android.content.res.ColorStateList
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Patterns
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth

class ForgotPasswordActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_forgot_password)

        auth = FirebaseAuth.getInstance()

        val btnBack = findViewById<CardView>(R.id.btnBack)
        val layoutForm = findViewById<LinearLayout>(R.id.layoutForm)
        val layoutSuccess = findViewById<LinearLayout>(R.id.layoutSuccess)
        val etEmail = findViewById<TextInputEditText>(R.id.etRecoverEmail)
        val btnSendLink = findViewById<MaterialButton>(R.id.btnSendLink)
        val tvSentEmailInfo = findViewById<TextView>(R.id.tvSentEmailInfo)
        val btnBackToLogin = findViewById<MaterialButton>(R.id.btnBackToLogin)

        btnBack.setOnClickListener { finish() }
        btnBackToLogin.setOnClickListener { finish() }

        etEmail.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val isValid = Patterns.EMAIL_ADDRESS.matcher(s.toString().trim()).matches()
                if (isValid) {
                    btnSendLink.backgroundTintList = ColorStateList.valueOf(
                        ContextCompat.getColor(this@ForgotPasswordActivity, R.color.green_button)
                    )
                    btnSendLink.setTextColor(ContextCompat.getColor(this@ForgotPasswordActivity, R.color.white))
                } else {
                    btnSendLink.backgroundTintList = ColorStateList.valueOf(0xFFDCFCE7.toInt())
                    btnSendLink.setTextColor(ContextCompat.getColor(this@ForgotPasswordActivity, R.color.green_primary))
                }
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        btnSendLink.setOnClickListener {
            val email = etEmail.text.toString().trim()
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                Toast.makeText(this, "Ingresa un correo válido", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            auth.sendPasswordResetEmail(email)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        layoutForm.visibility = View.GONE
                        layoutSuccess.visibility = View.VISIBLE
                        tvSentEmailInfo.text = "Enviamos un enlace de recuperación a:\n$email"
                    } else {
                        Toast.makeText(
                            this,
                            "Error: ${task.exception?.localizedMessage}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
        }
    }
}
