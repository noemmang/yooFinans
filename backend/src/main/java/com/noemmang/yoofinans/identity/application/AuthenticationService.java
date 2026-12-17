package com.noemmang.yoofinans.identity.application;

import com.noemmang.yoofinans.identity.domain.EmailAlreadyRegisteredException;
import com.noemmang.yoofinans.identity.domain.InvalidCredentialsException;
import com.noemmang.yoofinans.identity.domain.PasswordTooLongException;
import com.noemmang.yoofinans.identity.domain.User;
import java.nio.charset.StandardCharsets;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Casos de uso de registro y login; no existe en el Job de ingestión, que no tiene API ni clave de firma
@Service
@Profile("!ingestion")
public class AuthenticationService {

    // Límite del algoritmo bcrypt: ignora lo que pase de 72 bytes
    private static final int MAX_PASSWORD_BYTES = 72;

    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;
    private final AccessTokenIssuer accessTokenIssuer;

    public AuthenticationService(UserRepository userRepository, PasswordHasher passwordHasher,
                                 AccessTokenIssuer accessTokenIssuer) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
        this.accessTokenIssuer = accessTokenIssuer;
    }

    // Registra un usuario con el correo normalizado y la contraseña hasheada; lanza si la contraseña es demasiado larga o el correo ya existe
    @Transactional
    public User register(String email, String rawPassword) {
        if (isTooLong(rawPassword)) {
            throw new PasswordTooLongException();
        }
        String normalizedEmail = User.normalizeEmail(email);
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new EmailAlreadyRegisteredException();
        }
        return userRepository.save(new User(null, normalizedEmail, passwordHasher.hash(rawPassword), null));
    }

    // Comprueba correo y contraseña y devuelve un token de acceso; lanza InvalidCredentialsException si no coinciden
    @Transactional(readOnly = true)
    public AccessToken login(String email, String rawPassword) {
        User user = userRepository.findByEmail(User.normalizeEmail(email))
                .orElseThrow(InvalidCredentialsException::new);
        if (isTooLong(rawPassword) || !passwordHasher.matches(rawPassword, user.passwordHash())) {
            throw new InvalidCredentialsException();
        }
        return accessTokenIssuer.issue(user);
    }

    // Indica si la contraseña, en bytes UTF-8, supera el máximo del hash
    private boolean isTooLong(String rawPassword) {
        return rawPassword.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES;
    }
}