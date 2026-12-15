package org.example.gestionredezvous.Authentification.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.example.gestionredezvous.Authentification.enumeration.TypeDocument;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
public class DocumentDto {
    private UUID id;
    private TypeDocument typeDocument;
    private String nomFichier;
    private LocalDateTime dateTelechargement;
}