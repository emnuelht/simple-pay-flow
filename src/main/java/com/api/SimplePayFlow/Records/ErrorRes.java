package com.api.SimplePayFlow.Records;

import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ErrorRes(
    LocalDateTime timestamp,
    int status,
    String error,
    String message,
    List<String> details,
    String path
) {
}