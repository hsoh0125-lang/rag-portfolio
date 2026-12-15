package com.example.backend.ask;

import org.springframework.http.HttpStatus;

public class AiRequestRejectedException extends RuntimeException {

    private final HttpStatus status;

    public AiRequestRejectedException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
