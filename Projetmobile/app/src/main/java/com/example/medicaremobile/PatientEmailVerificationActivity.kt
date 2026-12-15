package com.example.medicaremobile

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.example.medicaremobile.viewmodel.PatientEmailVerificationViewModel
import com.example.medicaremobile.viewmodel.PatientEmailVerificationViewModelFactory
import com.google.android.material.button.MaterialButton

class PatientEmailVerificationActivity : AppCompatActivity() {
    private val viewModel: PatientEmailVerificationViewModel by viewModels {
        PatientEmailVerificationViewModelFactory()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_patient_email_verification)

        val message = findViewById<TextView>(R.id.tvEmailVerificationMessage)
        val progress = findViewById<ProgressBar>(R.id.emailVerificationProgress)
        val email = findViewById<EditText>(R.id.etVerificationEmail)
        val resend = findViewById<MaterialButton>(R.id.btnResendVerificationEmail)
        val login = findViewById<MaterialButton>(R.id.btnVerificationReturnLogin)

        resend.setOnClickListener {
            viewModel.renvoyer(email.text.toString())
        }
        login.setOnClickListener {
            startActivity(
                Intent(this, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            )
        }

        viewModel.message.observe(this) { text ->
            message.text = text.orEmpty()
            message.visibility = if (text.isNullOrBlank()) View.GONE else View.VISIBLE
        }
        viewModel.loading.observe(this) { loading ->
            progress.visibility = if (loading) View.VISIBLE else View.GONE
            resend.isEnabled = !loading
            login.isEnabled = !loading
        }
        viewModel.verified.observe(this) { verified ->
            if (verified) {
                email.visibility = View.GONE
                resend.visibility = View.GONE
            }
        }
        viewModel.verifier(intent?.data?.lastPathSegment)
    }
}
