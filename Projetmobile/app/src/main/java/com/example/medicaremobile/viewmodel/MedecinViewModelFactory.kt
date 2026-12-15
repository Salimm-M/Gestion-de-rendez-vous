package com.example.medicaremobile.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.medicaremobile.repository.MedecinRepository

class MedecinViewModelFactory(private val repository: MedecinRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MedecinViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MedecinViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}