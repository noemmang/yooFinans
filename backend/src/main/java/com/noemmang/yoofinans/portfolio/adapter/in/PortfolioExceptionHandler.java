package com.noemmang.yoofinans.portfolio.adapter.in;

import com.noemmang.yoofinans.portfolio.domain.InsufficientBalanceException;
import com.noemmang.yoofinans.portfolio.domain.PortfolioLimitReachedException;
import com.noemmang.yoofinans.portfolio.domain.PortfolioNameAlreadyUsedException;
import com.noemmang.yoofinans.portfolio.domain.PortfolioNotFoundException;
import com.noemmang.yoofinans.shared.ErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

// Traduce las excepciones del módulo de carteras a respuestas HTTP con código de error
@RestControllerAdvice
public class PortfolioExceptionHandler {

    // Cartera inexistente o de otro usuario: 404 con código PORTFOLIO_NOT_FOUND
    @ExceptionHandler(PortfolioNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound() {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ErrorResponse("PORTFOLIO_NOT_FOUND"));
    }

    // Nombre ya usado por el usuario: 409 con código PORTFOLIO_NAME_ALREADY_USED
    @ExceptionHandler(PortfolioNameAlreadyUsedException.class)
    public ResponseEntity<ErrorResponse> handleNameAlreadyUsed() {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ErrorResponse("PORTFOLIO_NAME_ALREADY_USED"));
    }

    // Máximo de carteras alcanzado: 409 con código PORTFOLIO_LIMIT_REACHED
    @ExceptionHandler(PortfolioLimitReachedException.class)
    public ResponseEntity<ErrorResponse> handleLimitReached() {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ErrorResponse("PORTFOLIO_LIMIT_REACHED"));
    }

    // Saldo insuficiente para pagar la operación: 409 con código INSUFFICIENT_BALANCE
    @ExceptionHandler(InsufficientBalanceException.class)
    public ResponseEntity<ErrorResponse> handleInsufficientBalance() {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ErrorResponse("INSUFFICIENT_BALANCE"));
    }
}
