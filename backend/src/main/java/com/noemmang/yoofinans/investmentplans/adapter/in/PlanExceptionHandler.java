package com.noemmang.yoofinans.investmentplans.adapter.in;

import com.noemmang.yoofinans.investmentplans.domain.PlanLimitReachedException;
import com.noemmang.yoofinans.investmentplans.domain.PlanNotFoundException;
import com.noemmang.yoofinans.investmentplans.domain.StartDateWithoutPricesException;
import com.noemmang.yoofinans.shared.ErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

// Traduce las excepciones de los planes a respuestas HTTP con código de error
@RestControllerAdvice
public class PlanExceptionHandler {

    @ExceptionHandler(PlanNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound() {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ErrorResponse("PLAN_NOT_FOUND"));
    }

    @ExceptionHandler(PlanLimitReachedException.class)
    public ResponseEntity<ErrorResponse> handleLimitReached() {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ErrorResponse("PLAN_LIMIT_REACHED"));
    }

    @ExceptionHandler(StartDateWithoutPricesException.class)
    public ResponseEntity<ErrorResponse> handleStartDateWithoutPrices() {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ErrorResponse("START_DATE_WITHOUT_PRICES"));
    }
}
