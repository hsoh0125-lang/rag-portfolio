package com.example.backend.ingest;

import com.example.backend.ask.AiClient;
import com.example.backend.ask.AiRequestRejectedException;
import java.io.IOException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class IngestController {

    private final AiClient aiClient;

    public IngestController(AiClient aiClient) {
        this.aiClient = aiClient;
    }

    @PostMapping("/api/ingest/pdf")
    public IngestResponse ingestPdf(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            throw new AiRequestRejectedException(HttpStatus.BAD_REQUEST, "빈 파일은 올릴 수 없습니다.");
        }
        String filename = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        try {
            return aiClient.ingestPdf(filename, file.getBytes());
        } catch (IOException e) {
            throw new AiRequestRejectedException(HttpStatus.BAD_REQUEST, "파일을 읽지 못했습니다.");
        }
    }
}
