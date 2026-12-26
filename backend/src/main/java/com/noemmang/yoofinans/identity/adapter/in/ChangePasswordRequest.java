package com.noemmang.yoofinans.identity.adapter.in;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Cuerpo de POST /api/users/me/password
public record ChangePasswordRequest(@NotBlank @Size(max = 72) String currentPassword,
                                    @NotBlank @Size(min = 8, max = 72) String newPassword) {
}
