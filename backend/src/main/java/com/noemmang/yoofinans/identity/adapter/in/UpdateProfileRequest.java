package com.noemmang.yoofinans.identity.adapter.in;

import com.noemmang.yoofinans.identity.domain.UserProfile;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Cuerpo de PUT /api/users/me/profile: sustituye el perfil entero (avatar null quita la foto)
public record UpdateProfileRequest(@NotBlank @Size(max = 100) String username,
                                   @Size(max = UserProfile.AVATAR_MAX_LENGTH) String avatar) {
}
