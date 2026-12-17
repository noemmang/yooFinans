package com.noemmang.yoofinans.identity.application;

import com.noemmang.yoofinans.identity.domain.User;
import com.noemmang.yoofinans.identity.domain.UserNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso de consulta de usuarios
@Service
@Transactional(readOnly = true)
public class UserQueryService {

    private final UserRepository userRepository;

    public UserQueryService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    // Devuelve el usuario con ese id o lanza UserNotFoundException si no existe
    public User getById(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new UserNotFoundException(id));
    }
}