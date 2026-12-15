package org.example.gestionredezvous.Authentification.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class PatientRequest {
    @NotBlank(message = "Le nom est obligatoire.")
    @Size(max = 100, message = "Le nom ne peut pas dépasser 100 caractères.")
    private String nom;

    @NotBlank(message = "Le prénom est obligatoire.")
    @Size(max = 100, message = "Le prénom ne peut pas dépasser 100 caractères.")
    private String prenom;

    @NotBlank(message = "L’email est obligatoire.")
    @Email(message = "Email invalide.")
    @Size(max = 254, message = "L’email est trop long.")
    private String email;

    @NotBlank(message = "Le numéro de téléphone est obligatoire.")
    @Pattern(
            regexp = "^(\\+216)?\\s?[0-9]{2}\\s?[0-9]{3}\\s?[0-9]{3}$",
            message = "Numéro de téléphone invalide.")
    private String telephone;

    @NotBlank(message = "Le mot de passe est obligatoire.")
    @Size(min = 8, max = 128,
            message = "Le mot de passe doit contenir entre 8 et 128 caractères.")
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String motDePasse;
}
