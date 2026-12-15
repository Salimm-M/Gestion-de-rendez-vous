package com.example.medicaremobile.ui.medecin

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.medicaremobile.MainActivity
import com.example.medicaremobile.R
import com.example.medicaremobile.model.Medecin
import com.example.medicaremobile.repository.MedecinRepository
import com.example.medicaremobile.ui.adapter.MedecinAdapter
import com.example.medicaremobile.utils.SessionManager
import com.example.medicaremobile.viewmodel.MedecinViewModel
import com.example.medicaremobile.viewmodel.MedecinViewModelFactory
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.textfield.TextInputEditText

class ListeMedecinsFragment : Fragment(R.layout.fragment_liste_medecins) {

    private val medecinViewModel: MedecinViewModel by activityViewModels {
        MedecinViewModelFactory(
            MedecinRepository(SessionManager(requireContext().applicationContext))
        )
    }

    private lateinit var medecinAdapter: MedecinAdapter
    private var rawMedecins: List<Medecin> = emptyList()
    private var currentGouvernorat: String = "Tous"
    private var currentDelegation: String = "Toutes"
    private var sortByProximite: Boolean = false

    private var chipGouvernoratRef: Chip? = null
    private var chipDelegationRef: Chip? = null

    // Position réelle du patient (récupérée via GPS / réseau)
    private var userLat: Double? = null
    private var userLng: Double? = null

    // Fallback uniquement si GPS désactivé / permission refusée / aucune position disponible
    private val fallbackLat: Double = 36.8065
    private val fallbackLng: Double = 10.1815

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

        if (granted) {
            fetchRealPatientLocation()
        } else {
            Toast.makeText(
                requireContext(),
                "Permission localisation refusée — position par défaut utilisée",
                Toast.LENGTH_SHORT
            ).show()
            submitFilteredList()
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val etSearch = view.findViewById<TextInputEditText>(R.id.etSearchMedecin)
        val chipGroup = view.findViewById<ChipGroup>(R.id.chipGroupSpecialites)
        val recyclerView = view.findViewById<RecyclerView>(R.id.recyclerViewMedecins)
        val fabAddMedecin = view.findViewById<FloatingActionButton>(R.id.fabAddMedecin)
        fabAddMedecin.visibility = View.GONE

        recyclerView.layoutManager = LinearLayoutManager(requireContext())

        medecinAdapter = MedecinAdapter(emptyList()) { medecin ->
            medecinViewModel.selectMedecin(medecin)
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, DetailMedecinFragment())
                .addToBackStack(null)
                .commit()
        }
        recyclerView.adapter = medecinAdapter

        medecinViewModel.loadSessionInfo()

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                medecinViewModel.updateSearchQuery(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })

        medecinViewModel.specialites.observe(viewLifecycleOwner) { specialitesList ->
            chipGroup.removeAllViews()

            // 1. Chip tri proximité basé sur la position réelle du patient
            val chipProximite = Chip(requireContext()).apply {
                text = if (sortByProximite) "📍 Proximité (Actif)" else "📍 Proximité"
                isCheckable = true
                isChecked = sortByProximite
                setOnClickListener {
                    sortByProximite = isChecked
                    text = if (sortByProximite) "📍 Proximité (Actif)" else "📍 Proximité"
                    if (sortByProximite) {
                        fetchRealPatientLocation()
                    } else {
                        submitFilteredList()
                    }
                }
            }
            chipGroup.addView(chipProximite)

            // 2. Chip filtre gouvernorat
            val chipGouvernorat = Chip(requireContext()).apply {
                text = if (currentGouvernorat == "Tous") "🏙️ Gouvernorat" else "🏙️ $currentGouvernorat"
                setOnClickListener {
                    showGouvernoratDialog()
                }
            }
            chipGouvernoratRef = chipGouvernorat
            chipGroup.addView(chipGouvernorat)

            // 3. Chip filtre délégation (visible uniquement si un gouvernorat est choisi)
            val chipDelegation = Chip(requireContext()).apply {
                text = if (currentDelegation == "Toutes") "🏘️ Délégation" else "🏘️ $currentDelegation"
                visibility = if (currentGouvernorat == "Tous") View.GONE else View.VISIBLE
                setOnClickListener {
                    showDelegationDialog()
                }
            }
            chipDelegationRef = chipDelegation
            chipGroup.addView(chipDelegation)

            // 4. Chips spécialités
            specialitesList.forEachIndexed { index, spec ->
                val chip = Chip(requireContext()).apply {
                    text = spec
                    isCheckable = true
                    isChecked = index == 0
                    setOnClickListener {
                        medecinViewModel.selectSpecialite(spec)
                    }
                }
                chipGroup.addView(chip)
            }
        }

        medecinViewModel.medecins.observe(viewLifecycleOwner) { list ->
            rawMedecins = list
            submitFilteredList()
        }

        medecinViewModel.actionMessage.observe(viewLifecycleOwner) { message ->
            if (message != null) {
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
                medecinViewModel.clearActionMessage()
            }
        }

        medecinViewModel.errorMessage.observe(viewLifecycleOwner) { error ->
            if (error != null) {
                Log.e("MEDECIN_DEBUG", error)
                Toast.makeText(requireContext(), error, Toast.LENGTH_LONG).show()
                medecinViewModel.clearErrorMessage()
            }
        }

        if (!medecinViewModel.hasValidToken()) {
            val intent = Intent(requireContext(), MainActivity::class.java)
            startActivity(intent)
            requireActivity().finish()
            return
        }

        medecinViewModel.fetchMedecins()
    }

    private fun fetchRealPatientLocation() {
        val ctx = requireContext()
        val hasFine = ContextCompat.checkSelfPermission(
            ctx, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            ctx, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasFine && !hasCoarse) {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
            return
        }

        val locationManager = ctx.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (locationManager == null) {
            submitFilteredList()
            return
        }

        val gpsEnabled = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
        val netEnabled = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)

        if (!gpsEnabled && !netEnabled) {
            Toast.makeText(
                ctx,
                "Activez le GPS / Localisation pour trier selon votre position réelle",
                Toast.LENGTH_SHORT
            ).show()
            submitFilteredList()
            return
        }

        val bestLastLocation = listOfNotNull(
            if (gpsEnabled) locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER) else null,
            if (netEnabled) locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) else null
        ).maxByOrNull { it.time }

        if (bestLastLocation != null) {
            userLat = bestLastLocation.latitude
            userLng = bestLastLocation.longitude
            Log.d("MEDECIN_DEBUG", "Position patient (lastKnown): $userLat, $userLng")
            submitFilteredList()
        } else {
            submitFilteredList()
        }

        val provider = when {
            gpsEnabled -> LocationManager.GPS_PROVIDER
            netEnabled -> LocationManager.NETWORK_PROVIDER
            else -> null
        } ?: return

        try {
            @Suppress("DEPRECATION")
            locationManager.requestSingleUpdate(
                provider,
                object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        userLat = location.latitude
                        userLng = location.longitude
                        Log.d("MEDECIN_DEBUG", "Position patient mise à jour: $userLat, $userLng")
                        if (sortByProximite) {
                            submitFilteredList()
                        }
                    }

                    override fun onStatusChanged(p: String?, s: Int, e: Bundle?) = Unit
                    override fun onProviderEnabled(p: String) = Unit
                    override fun onProviderDisabled(p: String) = Unit
                },
                Looper.getMainLooper()
            )
        } catch (_: SecurityException) {
            submitFilteredList()
        }
    }

    private fun showGouvernoratDialog() {
        val gouvernorats = listOf(
            "Tous", "Tunis", "Ariana", "Ben Arous", "Manouba",
            "Nabeul", "Sousse", "Monastir", "Sfax", "Bizerte",
            "Kairouan", "Gabès"
        )
        val currentIdx = gouvernorats.indexOfFirst { it.equals(currentGouvernorat, ignoreCase = true) }
            .coerceAtLeast(0)

        AlertDialog.Builder(requireContext())
            .setTitle("Filtrer par gouvernorat")
            .setSingleChoiceItems(gouvernorats.toTypedArray(), currentIdx) { dialog, which ->
                currentGouvernorat = gouvernorats[which]
                currentDelegation = "Toutes"

                chipGouvernoratRef?.text =
                    if (currentGouvernorat == "Tous") "🏙️ Gouvernorat" else "🏙️ $currentGouvernorat"

                chipDelegationRef?.apply {
                    text = "🏘️ Délégation"
                    visibility = if (currentGouvernorat == "Tous") View.GONE else View.VISIBLE
                }

                submitFilteredList()
                dialog.dismiss()
            }
            .setNegativeButton("Fermer", null)
            .show()
    }

    private fun showDelegationDialog() {
        val dynamicDelegations = rawMedecins
            .filter { it.adresse?.gouvernorat?.equals(currentGouvernorat, ignoreCase = true) == true }
            .mapNotNull { it.adresse?.delegation?.trim()?.takeIf { d -> d.isNotBlank() } }
            .distinct()
            .sorted()

        if (dynamicDelegations.isEmpty()) {
            Toast.makeText(
                requireContext(),
                "Aucune délégation renseignée pour $currentGouvernorat",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val options = listOf("Toutes") + dynamicDelegations
        val currentIdx = options.indexOfFirst { it.equals(currentDelegation, ignoreCase = true) }
            .coerceAtLeast(0)

        AlertDialog.Builder(requireContext())
            .setTitle("Délégation ($currentGouvernorat)")
            .setSingleChoiceItems(options.toTypedArray(), currentIdx) { dialog, which ->
                currentDelegation = options[which]
                chipDelegationRef?.text =
                    if (currentDelegation == "Toutes") "🏘️ Délégation" else "🏘️ $currentDelegation"
                submitFilteredList()
                dialog.dismiss()
            }
            .setNegativeButton("Fermer", null)
            .show()
    }

    private fun submitFilteredList() {
        val byGov = if (currentGouvernorat == "Tous") {
            rawMedecins
        } else {
            rawMedecins.filter {
                it.adresse?.gouvernorat?.equals(currentGouvernorat, ignoreCase = true) == true
            }
        }

        val byDelegation = if (currentGouvernorat == "Tous" || currentDelegation == "Toutes") {
            byGov
        } else {
            byGov.filter {
                it.adresse?.delegation?.equals(currentDelegation, ignoreCase = true) == true
            }
        }

        val originLat = userLat ?: fallbackLat
        val originLng = userLng ?: fallbackLng

        val distancesMap = mutableMapOf<String, Double>()
        if (sortByProximite) {
            byDelegation.forEach { med ->
                val lat = med.adresse?.latitude
                val lng = med.adresse?.longitude
                if (lat != null && lng != null && (lat != 0.0 || lng != 0.0) && med.id.isNotBlank()) {
                    distancesMap[med.id] = distanceKm(originLat, originLng, lat, lng)
                }
            }
        }

        val finalList = if (!sortByProximite) {
            byDelegation
        } else {
            byDelegation.sortedBy { med ->
                distancesMap[med.id] ?: Double.MAX_VALUE
            }
        }

        Log.d("MEDECIN_DEBUG", "Liste affichée: ${finalList.size} | Gov: $currentGouvernorat | Del: $currentDelegation")
        medecinAdapter.updateList(finalList, distancesMap)
    }

    private fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val results = FloatArray(1)
        Location.distanceBetween(lat1, lon1, lat2, lon2, results)
        return results[0] / 1000.0
    }

}