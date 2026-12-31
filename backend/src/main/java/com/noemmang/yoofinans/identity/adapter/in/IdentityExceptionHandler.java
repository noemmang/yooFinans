package com.noemmang.yoofinans.identity.adapter.in;

import com.noemmang.yoofinans.identity.domain.EmailAlreadyRegisteredException;
import com.noemmang.yoofinans.identity.domain.InvalidAvatarException;
import com.noemmang.yoofinans.identity.domain.InvalidCredentialsException;
import com.noemmang.yoofinans.identity.domain.InvalidRefreshTokenException;
import com.noemmang.yoofinans.identity.domain.InvalidResetTokenException;
import com.noemmang.yoofinans.identity.domain.InvalidUsernameException;
import com.noemmang.yoofinans.identity.domain.PasswordTooLongException;
import com.noemmang.yoofinans.identity.domain.UserNotFoundException;
import com.noemmang.yoofinans.identity.domain.UsernameAlreadyUsedException;
import com.noemmang.yoofinans.identity.domain.WrongPasswordException;
import com.noemmang.yoofinans.shared.ErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

// Traduce las excepciones del módulo de identidad a respuestas HTTP con código de error
@RestControllerAdvice
public class IdentityExceptionHandler {

    // Correo ya registrado: 409 con código EMAIL_ALREADY_REGISTERED
    @ExceptionHandler(EmailAlreadyRegisteredException.class)
    public ResponseEntity<ErrorResponse> handleEmailAlreadyRegistered() {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ErrorResponse("EMAIL_ALREADY_REGISTERED"));
    }

    // Contraseña actual incorrecta: 400 y no 401, para que el frontend no lo tome por sesión caducada
    @ExceptionHandler(WrongPasswordException.class)
    public ResponseEntity<ErrorResponse> handleWrongPassword() {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ErrorResponse("WRONG_PASSWORD"));
    }

    // Credenciales incorrectas: 401 con código INVALID_CREDENTIALS
    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ErrorResponse> handleInvalidCredentials() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new ErrorResponse("INVALID_CREDENTIALS"));
    }

    // Refresh token no válido (desconocido, caducado, ya usado): 401 con código INVALID_REFRESH_TOKEN
    @ExceptionHandler(InvalidRefreshTokenException.class)
    public ResponseEntity<ErrorResponse> handleInvalidRefreshToken() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new ErrorResponse("INVALID_REFRESH_TOKEN"));
    }

    // Enlace de recuperación que no vale: 400 con código INVALID_RESET_TOKEN
    @ExceptionHandler(InvalidResetTokenException.class)
    public ResponseEntity<ErrorResponse> handleInvalidResetToken() {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ErrorResponse("INVALID_RESET_TOKEN"));
    }

    // Contraseña demasiado larga en bytes: 400 con código PASSWORD_TOO_LONG
    @ExceptionHandler(PasswordTooLongException.class)
    public ResponseEntity<ErrorResponse> handlePasswordTooLong() {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ErrorResponse("PASSWORD_TOO_LONG"));
    }

    // Usuario inexistente (por ejemplo, borrado con un token aún vigente): 404 con código USER_NOT_FOUND
    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleUserNotFound() {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ErrorResponse("USER_NOT_FOUND"));
    }

    // Nombre de usuario con formato no válido: 400 con código INVALID_USERNAME
    @ExceptionHandler(InvalidUsernameException.class)
    public ResponseEntity<ErrorResponse> handleInvalidUsername() {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ErrorResponse("INVALID_USERNAME"));
    }

    // Foto que no es un JPEG en base64 válido: 400 con código INVALID_AVATAR
    @ExceptionHandler(InvalidAvatarException.class)
    public ResponseEntity<ErrorResponse> handleInvalidAvatar() {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ErrorResponse("INVALID_AVATAR"));
    }

    // Nombre de usuario de otra persona: 409 con código USERNAME_ALREADY_USED
    @ExceptionHandler(UsernameAlreadyUsedException.class)
    public ResponseEntity<ErrorResponse> handleUsernameAlreadyUsed() {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ErrorResponse("USERNAME_ALREADY_USED"));
    }
}
