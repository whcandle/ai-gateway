package com.mg.aigateway.api;

import com.mg.aigateway.dto.AiProcessResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

  @ExceptionHandler(MethodArgumentNotValidException.class)
  @ResponseStatus(HttpStatus.BAD_REQUEST)
  public AiProcessResponse handleValidation(MethodArgumentNotValidException e) {
    var detail = e.getBindingResult().getFieldErrors().stream()
      .collect(Collectors.toMap(
        fe -> fe.getField(),
        fe -> fe.getDefaultMessage() == null ? "invalid" : fe.getDefaultMessage(),
        (a, b) -> a
      ));

    return AiProcessResponse.fail("INVALID_INPUT", "request validation failed", Map.of("fields", detail));
  }

  @ExceptionHandler(Exception.class)
  @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
  public AiProcessResponse handleAny(Exception e) {
    return AiProcessResponse.fail("INTERNAL_ERROR", "gateway internal error", Map.of("reason", e.getMessage()));
  }
}
