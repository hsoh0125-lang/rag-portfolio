package com.example.backend.ingest;

import com.example.backend.ask.AiClient;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SourceController {

    private final AiClient aiClient;

    public SourceController(AiClient aiClient) {
        this.aiClient = aiClient;
    }

    @GetMapping("/api/sources")
    public List<SourceInfo> sources() {
        return aiClient.sources();
    }
}
