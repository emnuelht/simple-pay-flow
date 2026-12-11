package com.api.SimplePayFlow.Exception;

import java.util.List;

import org.springframework.http.HttpStatus;

import lombok.Getter;

@Getter
public abstract class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final List<String> details;

    protected ApiException(HttpStatus status, String message) {
        this(status, message, List.of());
    }

    protected ApiException(HttpStatus status, String message, List<String> details) {
        super(message);
        this.status = status;
        this.details = details;
    }
}