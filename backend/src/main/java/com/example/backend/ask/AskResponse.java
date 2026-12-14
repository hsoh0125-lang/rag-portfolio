package com.example.backend.ask;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record AskResponse(
        String answer,
        List<Source> sources
) {
    public record Source(
            String source,
            @JsonProperty("chunk_index") int chunkIndex,
            double score,
            String content
    ) {
    }
}
