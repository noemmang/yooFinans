package com.noemmang.yoofinans.identity.application;

import com.noemmang.yoofinans.identity.domain.UserNotFoundException;
import com.noemmang.yoofinans.identity.domain.UserProfile;
import com.noemmang.yoofinans.identity.domain.UsernameAlreadyUsedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Casos de uso del perfil del usuario autenticado: consultarlo y cambiar nombre de usuario y foto
@Service
public class UserProfileService {

    private final UserProfileRepository userProfileRepository;

    public UserProfileService(UserProfileRepository userProfileRepository) {
        this.userProfileRepository = userProfileRepository;
    }

    // Devuelve el perfil del usuario o lanza UserNotFoundException si no existe
    @Transactional(readOnly = true)
    public UserProfile get(Long userId) {
        return userProfileRepository.findByUserId(userId).orElseThrow(() -> new UserNotFoundException(userId));
    }

    // Valida y guarda nombre y foto; el nombre solo puede repetirse si es del propio usuario (se compara sin mayúsculas)
    @Transactional
    public UserProfile update(Long userId, String rawUsername, String rawAvatar) {
        String username = UserProfile.validateUsername(rawUsername);
        String avatar = UserProfile.validateAvatar(rawAvatar);
        userProfileRepository.findUserIdByUsername(username).ifPresent(ownerId -> {
            if (!ownerId.equals(userId)) {
                throw new UsernameAlreadyUsedException();
            }
        });
        return userProfileRepository.updateProfile(userId, username, avatar);
    }
}
