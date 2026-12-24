package com.noemmang.yoofinans.notifications.adapter.in;

import com.noemmang.yoofinans.notifications.domain.NotificationNotFoundException;
import com.noemmang.yoofinans.shared.ErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

// Traduce las excepciones de las notificaciones a respuestas HTTP con código de error
@RestControllerAdvice
public class NotificationExceptionHandler {

    @ExceptionHandler(NotificationNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound() {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ErrorResponse("NOTIFICATION_NOT_FOUND"));
    }
}
