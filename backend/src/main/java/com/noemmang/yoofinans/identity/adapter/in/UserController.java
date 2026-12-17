package com.noemmang.yoofinans.identity.adapter.in;

import com.noemmang.yoofinans.identity.application.UserQueryService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// API REST del usuario autenticado
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserQueryService userQueryService;

    public UserController(UserQueryService userQueryService) {
        this.userQueryService = userQueryService;
    }

    // GET /api/users/me: devuelve el usuario del token (el id está en el sub del JWT); 401 sin token válido
    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal Jwt jwt) {
        return UserResponse.from(userQueryService.getById(Long.valueOf(jwt.getSubject())));
    }
}