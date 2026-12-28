package com.noemmang.yoofinans.marketdata.adapter.in;

import com.noemmang.yoofinans.marketdata.domain.InvalidComparisonException;
import com.noemmang.yoofinans.shared.ErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

// Traduce la comparación no válida a 400 con código INVALID_COMPARISON
@RestControllerAdvice
public class ComparisonExceptionHandler {

    @ExceptionHandler(InvalidComparisonException.class)
    public ResponseEntity<ErrorResponse> handleInvalid() {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ErrorResponse("INVALID_COMPARISON"));
    }
}
