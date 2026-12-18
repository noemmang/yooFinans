package com.noemmang.yoofinans.identity.adapter.in;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Cuerpo de POST /api/auth/refresh y /api/auth/logout
public record RefreshRequest(@NotBlank @Size(max = 200) String refreshToken) {
}