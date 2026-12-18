package com.noemmang.yoofinans.identity.adapter.in;

import com.noemmang.yoofinans.identity.application.AuthenticationService;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// API REST pública de registro, login, renovación y cierre de sesión; no existe en el Job de ingestión
@RestController
@Profile("!ingestion")
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationService authenticationService;

    public AuthController(AuthenticationService authenticationService) {
        this.authenticationService = authenticationService;
    }

    // POST /api/auth/register: crea el usuario y devuelve 201 con su id y correo; 409 si el correo ya existe
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return UserResponse.from(authenticationService.register(request.email(), request.password()));
    }

    // POST /api/auth/login: devuelve access y refresh token; 401 si las credenciales no son correctas
    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        return TokenResponse.from(authenticationService.login(request.email(), request.password()));
    }

    // POST /api/auth/refresh: cambia un refresh token por un par nuevo; 401 si no es válido
    @PostMapping("/refresh")
    public TokenResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return TokenResponse.from(authenticationService.refresh(request.refreshToken()));
    }

    // POST /api/auth/logout: revoca el refresh token; responde 204 exista o no, para no revelar qué tokens son válidos
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody RefreshRequest request) {
        authenticationService.logout(request.refreshToken());
    }
}