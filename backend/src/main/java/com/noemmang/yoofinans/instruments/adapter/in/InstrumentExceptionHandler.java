package com.noemmang.yoofinans.instruments.adapter.in;

import com.noemmang.yoofinans.instruments.domain.InstrumentNotFoundException;
import com.noemmang.yoofinans.shared.ErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

// Traduce las excepciones del módulo a respuestas HTTP con código de error
@RestControllerAdvice
public class InstrumentExceptionHandler {

    // Instrumento inexistente: 404 con código INSTRUMENT_NOT_FOUND
    @ExceptionHandler(InstrumentNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound() {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ErrorResponse("INSTRUMENT_NOT_FOUND"));
    }
}