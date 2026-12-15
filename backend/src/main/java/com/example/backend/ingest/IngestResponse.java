package com.example.backend.ingest;

public record IngestResponse(
        String source,
        int pages,
        int chunks
) {
}
