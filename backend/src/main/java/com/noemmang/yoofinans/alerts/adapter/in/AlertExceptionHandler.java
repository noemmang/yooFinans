package com.noemmang.yoofinans.alerts.adapter.in;

import com.noemmang.yoofinans.alerts.domain.AlertLimitReachedException;
import com.noemmang.yoofinans.alerts.domain.AlertNotFoundException;
import com.noemmang.yoofinans.shared.ErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

// Traduce las excepciones de las alertas a respuestas HTTP con código de error
@RestControllerAdvice
public class AlertExceptionHandler {

    @ExceptionHandler(AlertNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound() {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ErrorResponse("ALERT_NOT_FOUND"));
    }

    @ExceptionHandler(AlertLimitReachedException.class)
    public ResponseEntity<ErrorResponse> handleLimit() {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ErrorResponse("ALERT_LIMIT_REACHED"));
    }
}
