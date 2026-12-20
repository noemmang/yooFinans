package com.noemmang.yoofinans.identity.application;

import com.noemmang.yoofinans.identity.domain.UserProfile;
import java.util.Optional;

// Puerto de persistencia del perfil de usuario
public interface UserProfileRepository {

    // Busca el perfil del usuario con ese id
    Optional<UserProfile> findByUserId(Long userId);

    // Devuelve el id del usuario que tiene ese nombre de usuario, sin distinguir mayúsculas
    Optional<Long> findUserIdByUsername(String username);

    // Guarda nombre y foto (null quita la foto) y devuelve el perfil; lanza UserNotFoundException o UsernameAlreadyUsedException
    UserProfile updateProfile(Long userId, String username, String avatar);
}
