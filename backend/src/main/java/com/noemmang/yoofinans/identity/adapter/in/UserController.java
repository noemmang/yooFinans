package com.noemmang.yoofinans.identity.adapter.in;

import com.noemmang.yoofinans.identity.application.UserProfileService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// API REST del usuario autenticado: su perfil (el id sale siempre del sub del token, nunca de la petición)
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserProfileService userProfileService;

    public UserController(UserProfileService userProfileService) {
        this.userProfileService = userProfileService;
    }

    // GET /api/users/me: devuelve el perfil del usuario del token; 401 sin token válido
    @GetMapping("/me")
    public ProfileResponse me(@AuthenticationPrincipal Jwt jwt) {
        return ProfileResponse.from(userProfileService.get(Long.valueOf(jwt.getSubject())));
    }

    // PUT /api/users/me/profile: guarda nombre de usuario y foto; 400 si no son válidos, 409 si el nombre ya está en uso
    @PutMapping("/me/profile")
    public ProfileResponse updateProfile(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UpdateProfileRequest request) {
        return ProfileResponse.from(
                userProfileService.update(Long.valueOf(jwt.getSubject()), request.username(), request.avatar()));
    }
}
