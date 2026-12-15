package org.example.gestionredezvous.RendezVous.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.gestionredezvous.Administration.Agents.AssistantPatientMedical;
import org.example.gestionredezvous.Authentification.entite.Medecin;
import org.example.gestionredezvous.Authentification.repositorys.MedecinRepository;
import org.example.gestionredezvous.RendezVous.dto.DisponibiliteMobileResponse;
import org.example.gestionredezvous.RendezVous.dto.MedicalChatRequest;
import org.example.gestionredezvous.RendezVous.dto.MedicalChatResponse;
import org.example.gestionredezvous.RendezVous.dto.MedicalChatTurnRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PatientMedicalChatServiceTest {

    @Mock
    private AssistantPatientMedical assistant;

    @Mock
    private MedecinRepository medecinRepository;

    private MobileRendezVousService mobileRendezVousService;
    private List<DisponibiliteMobileResponse> disponibilites;
    private UUID medecinRecherche;
    private int recherchesDisponibilites;
    private PatientMedicalChatService service;

    @BeforeEach
    void setUp() {
        mobileRendezVousService = new MobileRendezVousService(
                null, null, null, null, null) {
            @Override
            public List<DisponibiliteMobileResponse> getDisponibilites(
                    UUID medecinId,
                    LocalDate debut,
                    LocalDate fin) {
                medecinRecherche = medecinId;
                recherchesDisponibilites++;
                return disponibilites;
            }
        };
        service = new PatientMedicalChatService(
                assistant,
                medecinRepository,
                mobileRendezVousService,
                new ObjectMapper());
    }

    @Test
    void signeUrgentDeclencheAlerteSansAppelerAssistantNiChargerMedecins() {
        MedicalChatResponse response = service.repondre(
                new MedicalChatRequest("J'ai une douleur thoracique importante", List.of()));

        assertTrue(response.urgenceVitale());
        assertEquals("URGENCE", response.urgence());
        assertTrue(response.message().contains("services d’urgence"));
        assertTrue(response.message().contains("ne constitue pas un diagnostic"));
        assertTrue(response.medecins().isEmpty());
        verifyNoInteractions(assistant, medecinRepository);
        assertEquals(0, recherchesDisponibilites);
    }

    @Test
    void signeUrgentDansHistoriquePatientDeclencheAlerte() {
        MedicalChatResponse response = service.repondre(new MedicalChatRequest(
                "La douleur continue.",
                List.of(new MedicalChatTurnRequest(
                        "USER", "J'ai des difficultés à respirer depuis ce matin."))));

        assertTrue(response.urgenceVitale());
        verifyNoInteractions(assistant, medecinRepository);
        assertEquals(0, recherchesDisponibilites);
    }

    @Test
    void symptomeExplicitementNieNeDeclenchePasAlerteAutomatique() {
        when(medecinRepository.findByActifTrue()).thenReturn(List.of());
        when(assistant.evaluer(anyString())).thenReturn("""
                {
                  "message": "Merci pour cette précision. Depuis quand avez-vous ces symptômes ?",
                  "evaluationComplete": false,
                  "possibleConditions": [],
                  "specialty": null,
                  "urgency": "NORMAL",
                  "followUpQuestion": "Depuis quand ?"
                }
                """);

        MedicalChatResponse response = service.repondre(
                new MedicalChatRequest("Je n'ai pas de douleur thoracique.", List.of()));

        assertFalse(response.urgenceVitale());
        assertEquals("NORMAL", response.urgence());
    }

    @Test
    void recommandationUtiliseUnMedecinActifEtSesDisponibilitesReelles() {
        UUID doctorId = UUID.randomUUID();
        LocalDateTime prochainCreneau = LocalDateTime.now().plusDays(2).withHour(10).withMinute(0);
        Medecin medecin = Medecin.builder()
                .id(doctorId)
                .nom("Ben Ali")
                .prenom("Amira")
                .specialite("Cardiologie")
                .actif(true)
                .build();
        when(medecinRepository.findByActifTrue()).thenReturn(List.of(medecin));
        when(assistant.evaluer(anyString())).thenReturn("""
                {
                  "message": "Ces symptômes peuvent avoir plusieurs causes.",
                  "evaluationComplete": true,
                  "possibleConditions": ["Piste non confirmée"],
                  "specialty": "Cardiologie",
                  "urgency": "NORMAL",
                  "followUpQuestion": ""
                }
                """);
        disponibilites = List.of(new DisponibiliteMobileResponse(
                prochainCreneau.toLocalDate(), List.of(prochainCreneau)));

        MedicalChatResponse response = service.repondre(
                new MedicalChatRequest("Je ressens des palpitations.", List.of()));

        assertEquals(1, response.medecins().size());
        assertEquals(doctorId, response.medecins().get(0).id());
        assertEquals("Cardiologie", response.medecins().get(0).specialite());
        assertEquals(prochainCreneau.toString(), response.medecins().get(0).prochainCreneau());
        assertTrue(response.message().contains("intelligence artificielle"));
        assertFalse(response.urgenceVitale());
        assertEquals(doctorId, medecinRecherche);
        assertEquals(1, recherchesDisponibilites);
    }

    @Test
    void niveauUrgenceRetourneUneAlerteImmediatement() {
        when(medecinRepository.findByActifTrue()).thenReturn(List.of());
        when(assistant.evaluer(anyString())).thenReturn("""
                {
                  "message": "Une aide médicale urgente peut être nécessaire.",
                  "evaluationComplete": true,
                  "possibleConditions": ["Piste"],
                  "specialty": "Cardiologie",
                  "urgency": "URGENCE",
                  "followUpQuestion": ""
                }
                """);

        MedicalChatResponse response = service.repondre(
                new MedicalChatRequest("Je me sens très mal.", List.of()));

        assertTrue(response.urgenceVitale());
        assertEquals("URGENCE", response.urgence());
        assertTrue(response.pistesPossibles().isEmpty());
        assertTrue(response.medecins().isEmpty());
        assertTrue(response.message().contains("Contactez immédiatement"));
        assertEquals(0, recherchesDisponibilites);
    }
}
