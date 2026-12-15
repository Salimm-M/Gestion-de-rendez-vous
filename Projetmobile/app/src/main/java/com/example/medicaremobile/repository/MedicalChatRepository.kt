package com.example.medicaremobile.repository

import com.example.medicaremobile.model.MedicalChatRequest
import com.example.medicaremobile.network.RetrofitInstance

class MedicalChatRepository {
    suspend fun discuter(request: MedicalChatRequest) =
        RetrofitInstance.api.discuterAvecAssistant(request)
}
