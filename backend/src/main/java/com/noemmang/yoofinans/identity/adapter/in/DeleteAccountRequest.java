package com.noemmang.yoofinans.identity.adapter.in;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Cuerpo de POST /api/users/me/delete
public record DeleteAccountRequest(@NotBlank @Size(max = 72) String password) {
}
