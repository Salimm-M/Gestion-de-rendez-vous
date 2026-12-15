package com.example.medicaremobile

import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.example.medicaremobile.viewmodel.PatientRegistrationViewModel
import com.example.medicaremobile.viewmodel.PatientRegistrationViewModelFactory
import com.google.android.material.button.MaterialButton

class PatientRegistrationActivity : AppCompatActivity() {
    private val viewModel: PatientRegistrationViewModel by viewModels {
        PatientRegistrationViewModelFactory()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_patient_registration)

        val nom = findViewById<EditText>(R.id.etRegistrationNom)
        val prenom = findViewById<EditText>(R.id.etRegistrationPrenom)
        val email = findViewById<EditText>(R.id.etRegistrationEmail)
        val telephone = findViewById<EditText>(R.id.etRegistrationTelephone)
        val motDePasse = findViewById<EditText>(R.id.etRegistrationPassword)
        val inscrire = findViewById<MaterialButton>(R.id.btnRegisterPatient)
        val progress = findViewById<ProgressBar>(R.id.registrationProgress)
        val error = findViewById<TextView>(R.id.tvRegistrationError)
        val successPanel = findViewById<View>(R.id.registrationSuccessPanel)
        val successMessage = findViewById<TextView>(R.id.tvRegistrationSuccess)
        val resend = findViewById<MaterialButton>(R.id.btnResendVerification)

        inscrire.setOnClickListener {
            viewModel.inscrire(
                nom.text.toString(),
                prenom.text.toString(),
                email.text.toString(),
                telephone.text.toString(),
                motDePasse.text.toString()
            )
        }
        resend.setOnClickListener { viewModel.renvoyerVerification() }
        viewModel.loading.observe(this) { loading ->
            progress.visibility = if (loading) View.VISIBLE else View.GONE
            inscrire.isEnabled = !loading
            nom.isEnabled = !loading
            prenom.isEnabled = !loading
            email.isEnabled = !loading
            telephone.isEnabled = !loading
            motDePasse.isEnabled = !loading
        }
        viewModel.error.observe(this) { message ->
            error.text = message.orEmpty()
            error.visibility = if (message.isNullOrBlank()) View.GONE else View.VISIBLE
        }
        viewModel.registered.observe(this) { success ->
            if (success) {
                listOf(nom, prenom, email, telephone, motDePasse, inscrire).forEach {
                    it.visibility = View.GONE
                }
                successPanel.visibility = View.VISIBLE
                successMessage.text =
                    "Votre compte a été créé. Vérifiez votre adresse e-mail avant de vous connecter."
            }
        }
        viewModel.loading.observe(this) { loading ->
            resend.isEnabled = !loading
        }
        viewModel.resendMessage.observe(this) { message ->
            if (!message.isNullOrBlank()) {
                successMessage.text = message
            }
        }
        findViewById<MaterialButton>(R.id.btnReturnToLogin).setOnClickListener {
            finish()
        }
    }
}