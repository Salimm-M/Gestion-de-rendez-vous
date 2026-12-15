package com.example.medicaremobile.repository

import com.example.medicaremobile.model.CreerRendezVousRequest
import com.example.medicaremobile.network.RetrofitInstance

class RendezVousRepository {
    suspend fun getMedecins(recherche: String? = null, specialite: String? = null) =
        RetrofitInstance.api.getMedecinsActifs(recherche, specialite)

    suspend fun getMedecin(id: String) =
        RetrofitInstance.api.getMedecin(id)

    suspend fun getDisponibilites(id: String, debut: String, fin: String) =
        RetrofitInstance.api.getDisponibilites(id, debut, fin)

    suspend fun creer(request: CreerRendezVousRequest) =
        RetrofitInstance.api.creerRendezVous(request)

    suspend fun getMesRendezVous() =
        RetrofitInstance.api.getMesRendezVous()

    suspend fun getRendezVous(id: String) =
        RetrofitInstance.api.getRendezVous(id)

    suspend fun getOrdonnance(id: String) =
        RetrofitInstance.api.getOrdonnance(id)

    suspend fun annuler(id: String) =
        RetrofitInstance.api.annulerRendezVous(id)

    suspend fun getProfil() =
        RetrofitInstance.api.getProfil()

    suspend fun getNotifications() =
        RetrofitInstance.api.getNotifications()

    suspend fun getNombreNotificationsNonLues() =
        RetrofitInstance.api.getNombreNotificationsNonLues()

    suspend fun marquerNotificationLue(id: String) =
        RetrofitInstance.api.marquerNotificationLue(id)
}
