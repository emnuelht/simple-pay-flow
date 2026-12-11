package com.api.SimplePayFlow.Exception;

import java.util.List;

import org.springframework.http.HttpStatus;

public class BusinessException extends ApiException {

    public BusinessException(String message) {
        super(HttpStatus.UNPROCESSABLE_CONTENT, message);
    }

    public BusinessException(String message, List<String> details) {
        super(HttpStatus.UNPROCESSABLE_CONTENT, message, details);
    }
}