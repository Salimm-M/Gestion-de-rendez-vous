package com.example.medicaremobile.ui.medecin

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.webkit.WebView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.medicaremobile.R
import com.example.medicaremobile.model.Medecin
import com.example.medicaremobile.repository.MedecinRepository
import com.example.medicaremobile.repository.RendezVousRepository
import com.example.medicaremobile.ui.rendezvous.ReservationRendezVousFragment
import com.example.medicaremobile.utils.SessionManager
import com.example.medicaremobile.viewmodel.MedecinViewModel
import com.example.medicaremobile.viewmodel.MedecinViewModelFactory
import com.example.medicaremobile.viewmodel.RendezVousViewModel
import com.example.medicaremobile.viewmodel.RendezVousViewModelFactory
import com.google.android.material.button.MaterialButton

class DetailMedecinFragment : Fragment(R.layout.fragment_detail_medecin) {

    private val medecinViewModel: MedecinViewModel by activityViewModels {
        MedecinViewModelFactory(
            MedecinRepository(SessionManager(requireContext().applicationContext))
        )
    }
    private val rendezVousViewModel: RendezVousViewModel by activityViewModels {
        RendezVousViewModelFactory(RendezVousRepository())
    }

    private var currentMedecin: Medecin? = null
    private var carteWebView: WebView? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val tvNomComplet = view.findViewById<TextView>(R.id.tvDetailNomComplet)
        val tvSpecialite = view.findViewById<TextView>(R.id.tvDetailSpecialite)
        val tvDisponibilite = view.findViewById<TextView>(R.id.tvDetailDisponibilite)
        val tvAdresse = view.findViewById<TextView>(R.id.tvDetailAdresse)
        val tvEmail = view.findViewById<TextView>(R.id.tvDetailEmail)
        val tvTelephone = view.findViewById<TextView>(R.id.tvDetailTelephone)
        val btnPrendreRdv = view.findViewById<MaterialButton>(R.id.btnPrendreRdv)
        val btnVoirItineraire = view.findViewById<MaterialButton>(R.id.btnVoirItineraire)
        val webViewCarteMedecin = view.findViewById<WebView>(R.id.webViewCarteMedecin)
        val layoutAdminActions = view.findViewById<LinearLayout>(R.id.layoutAdminActions)
        val btnModifier = view.findViewById<MaterialButton>(R.id.btnModifierMedecin)
        val btnSupprimer = view.findViewById<MaterialButton>(R.id.btnSupprimerMedecin)

        carteWebView = webViewCarteMedecin

        medecinViewModel.loadSessionInfo()

        medecinViewModel.selectedMedecin.observe(viewLifecycleOwner) { medecin ->
            currentMedecin = medecin
            if (medecin == null) return@observe

            Log.d("MAPS_DEBUG", "Selected Medecin: ${medecin.nom} ${medecin.prenom} | Adresse: ${medecin.adresse}")

            val fullName = listOfNotNull(
                medecin.nom?.trim()?.takeIf { it.isNotBlank() },
                medecin.prenom?.trim()?.takeIf { it.isNotBlank() }
            ).joinToString(" ")

            tvNomComplet.text = if (fullName.isNotBlank()) "Dr. $fullName 📤" else "Médecin 📤"
            tvSpecialite.text = medecin.specialite?.takeIf { it.isNotBlank() } ?: "Spécialité non définie"
            tvDisponibilite.text = "Consultation : Disponible sur rendez-vous"

            val formattedAddress = formatAdresseText(medecin)
            tvAdresse.text = "Adresse : ${formattedAddress ?: "Non précisée"} (appuyer pour copier)"

            tvEmail.text = "Email : ${medecin.email?.takeIf { it.isNotBlank() } ?: "Non renseigné"}"

            val phoneText = medecin.telephone?.trim()?.takeIf { it.isNotBlank() }
            tvTelephone.text = if (phoneText != null) {
                "Téléphone : $phoneText (appuyer pour appeler)"
            } else {
                "Téléphone : Non renseigné"
            }

            loadCarteMedecin(webViewCarteMedecin, medecin)
        }

        // Partager la fiche médecin en appuyant sur son nom
        tvNomComplet.setOnClickListener {
            val medecin = currentMedecin ?: return@setOnClickListener
            shareMedecinInfo(medecin)
        }

        tvAdresse.setOnClickListener {
            val medecin = currentMedecin ?: return@setOnClickListener
            val formattedAddress = formatAdresseText(medecin)
            if (formattedAddress.isNullOrBlank()) {
                Toast.makeText(requireContext(), "Adresse non précisée", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Adresse Médecin", formattedAddress))
            Toast.makeText(requireContext(), "Adresse copiée", Toast.LENGTH_SHORT).show()
        }

        tvTelephone.setOnClickListener {
            val phone = currentMedecin?.telephone?.trim().orEmpty()
            if (phone.isBlank()) {
                Toast.makeText(requireContext(), "Numéro de téléphone non renseigné", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
        }

        layoutAdminActions.visibility = View.GONE

        btnPrendreRdv.setOnClickListener {
            val medecin = currentMedecin ?: return@setOnClickListener
            rendezVousViewModel.selectMedecin(medecin)
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, ReservationRendezVousFragment())
                .addToBackStack(null)
                .commit()
        }

        btnVoirItineraire.setOnClickListener {
            val medecin = currentMedecin ?: return@setOnClickListener
            Log.d("MAPS_DEBUG", "Click Itinéraire -> Adresse: ${medecin.adresse}")
            openMapsForMedecin(medecin)
        }

    }

    override fun onDestroyView() {
        carteWebView?.apply {
            stopLoading()
            loadUrl("about:blank")
            destroy()
        }
        carteWebView = null
        super.onDestroyView()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun loadCarteMedecin(webView: WebView, medecin: Medecin) {
        val lat = medecin.adresse?.latitude
        val lng = medecin.adresse?.longitude

        if (lat == null || lng == null || (lat == 0.0 && lng == 0.0)) {
            webView.visibility = View.GONE
            return
        }

        webView.visibility = View.VISIBLE
        webView.settings.javaScriptEnabled = true

        val nomSafe = listOfNotNull(medecin.nom, medecin.prenom)
            .joinToString(" ")
            .trim()
            .ifBlank { "Médecin" }
            .replace("'", "\\'")

        val html = """
            <!DOCTYPE html>
            <html>
            <head>
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" />
                <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
                <style>
                    html, body, #map { margin: 0; padding: 0; width: 100%; height: 100%; }
                </style>
            </head>
            <body>
                <div id="map"></div>
                <script>
                    var map = L.map('map').setView([$lat, $lng], 15);
                    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
                        maxZoom: 19
                    }).addTo(map);
                    L.marker([$lat, $lng]).addTo(map)
                        .bindPopup('Dr. $nomSafe')
                        .openPopup();
                </script>
            </body>
            </html>
        """.trimIndent()

        webView.loadDataWithBaseURL("https://unpkg.com", html, "text/html", "UTF-8", null)
    }

    private fun shareMedecinInfo(medecin: Medecin) {
        val fullName = listOfNotNull(
            medecin.nom?.trim()?.takeIf { it.isNotBlank() },
            medecin.prenom?.trim()?.takeIf { it.isNotBlank() }
        ).joinToString(" ").ifBlank { "Médecin" }

        val spec = medecin.specialite?.takeIf { it.isNotBlank() } ?: "Spécialité non définie"
        val tel = medecin.telephone?.trim()?.takeIf { it.isNotBlank() } ?: "Non renseigné"
        val adr = formatAdresseText(medecin) ?: "Non précisée"
        val lat = medecin.adresse?.latitude
        val lng = medecin.adresse?.longitude

        val mapsLine = if (lat != null && lng != null && (lat != 0.0 || lng != 0.0)) {
            "\n📍 Localisation : https://www.google.com/maps/search/?api=1&query=$lat,$lng"
        } else {
            ""
        }

        val shareText = buildString {
            append("🩺 Dr. $fullName\n")
            append("Spécialité : $spec\n")
            append("📞 Téléphone : $tel\n")
            append("🏥 Adresse : $adr")
            append(mapsLine)
        }

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Contact Dr. $fullName")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        startActivity(Intent.createChooser(sendIntent, "Partager la fiche du médecin"))
    }

    private fun formatAdresseText(medecin: Medecin): String? {
        val adr = medecin.adresse ?: return null
        val parts = listOfNotNull(
            adr.adresseComplete?.trim()?.takeIf { it.isNotBlank() },
            adr.delegation?.trim()?.takeIf { it.isNotBlank() },
            adr.gouvernorat?.trim()?.takeIf { it.isNotBlank() }
        )
        return if (parts.isNotEmpty()) parts.joinToString(", ") else null
    }

    private fun openMapsForMedecin(medecin: Medecin) {
        val adr = medecin.adresse
        val lat = adr?.latitude
        val lng = adr?.longitude
        val label = Uri.encode("Dr. ${medecin.nom.orEmpty()} ${medecin.prenom.orEmpty()}".trim())

        val uri = if (lat != null && lng != null && (lat != 0.0 || lng != 0.0)) {
            Uri.parse("google.navigation:q=$lat,$lng")
        } else {
            val adrText = formatAdresseText(medecin)
            if (adrText == null) {
                Toast.makeText(
                    requireContext(),
                    "Adresse mta3 el médecin mch mawjouda fel base",
                    Toast.LENGTH_SHORT
                ).show()
                return
            }
            Uri.parse("geo:0,0?q=${Uri.encode("$adrText, Tunisie ($label)")}")
        }

        val mapIntent = Intent(Intent.ACTION_VIEW, uri)
        try {
            startActivity(mapIntent)
        } catch (_: Exception) {
            Toast.makeText(
                requireContext(),
                "Aucune application de carte disponible sur l'appareil",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

}