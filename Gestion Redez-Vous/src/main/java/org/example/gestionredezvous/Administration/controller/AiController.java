package org.example.gestionredezvous.Administration.controller;

import lombok.AllArgsConstructor;
import org.example.gestionredezvous.Administration.Agents.AssistantMedical;
import org.example.gestionredezvous.Administration.dto.ChatRequest;
import org.example.gestionredezvous.Administration.dto.ChatResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController()
@RequestMapping("/api/admin/ai")
@AllArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AiController {
    private final AssistantMedical assistantMedical;

    @PostMapping("/ask")
    public ChatResponse askGrok(@RequestBody ChatRequest request) {
        if (request == null || request.prompt() == null || request.prompt().isBlank()) {
            throw new IllegalArgumentException("La question ne peut pas être vide.");
        }
        if (request.prompt().length() > 12000) {
            throw new IllegalArgumentException("La conversation est trop longue. Démarrez une nouvelle conversation.");
        }

        String reponse = assistantMedical.chat(
                "Réponds en français de manière claire : " + request.prompt()
        );
        return new ChatResponse(reponse, List.of());
    }

    @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class})
    public ResponseEntity<Map<String, String>> handleChatError(RuntimeException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("message", e.getMessage()));
    }
}