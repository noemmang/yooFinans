package com.noemmang.yoofinans.identity.adapter.in;

import com.noemmang.yoofinans.identity.application.AccountService;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// Contraseña y borrado de la cuenta del token
@RestController
@Profile("!ingestion")
@RequestMapping("/api/users/me")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    // Cambia la contraseña y devuelve tokens nuevos; 400 WRONG_PASSWORD si la actual no coincide
    @PostMapping("/password")
    public TokenResponse changePassword(@AuthenticationPrincipal Jwt jwt,
                                        @Valid @RequestBody ChangePasswordRequest request) {
        return TokenResponse.from(accountService.changePassword(
                Long.valueOf(jwt.getSubject()), request.currentPassword(), request.newPassword()));
    }

    // Borra la cuenta y responde 204; es POST porque la contraseña viaja en el cuerpo
    @PostMapping("/delete")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody DeleteAccountRequest request) {
        accountService.delete(Long.valueOf(jwt.getSubject()), request.password());
    }
}
