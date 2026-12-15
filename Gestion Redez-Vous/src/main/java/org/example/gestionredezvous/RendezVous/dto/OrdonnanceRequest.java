package org.example.gestionredezvous.RendezVous.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record OrdonnanceRequest(
        @NotEmpty(message = "Ajoutez au moins un médicament.")
        List<@Valid MedicamentOrdonnanceRequest> medicaments) {
}
