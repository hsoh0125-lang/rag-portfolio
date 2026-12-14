package com.example.backend.ask;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AskController {

    private final AiClient aiClient;

    public AskController(AiClient aiClient) {
        this.aiClient = aiClient;
    }

    @PostMapping("/api/ask")
    public AskResponse ask(@Valid @RequestBody AskRequest request) {
        return aiClient.ask(request.question());
    }
}
