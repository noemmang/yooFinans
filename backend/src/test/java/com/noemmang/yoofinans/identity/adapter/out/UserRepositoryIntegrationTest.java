package com.noemmang.yoofinans.identity.adapter.out;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.noemmang.yoofinans.IntegrationTest;
import com.noemmang.yoofinans.identity.application.UserRepository;
import com.noemmang.yoofinans.identity.domain.EmailAlreadyRegisteredException;
import com.noemmang.yoofinans.identity.domain.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

// Persistencia de usuarios contra PostgreSQL real: lectura, traducción del duplicado y restricciones de la tabla
@IntegrationTest
@Transactional
class UserRepositoryIntegrationTest {

    private static final String INSERT_USER = "insert into users (email, password_hash) values (?, ?)";

    @Autowired UserRepository userRepository;
    @Autowired JdbcTemplate jdbcTemplate;

    @Test
    void savesUserAndReadsItBackByEmailAndId() {
        User saved = userRepository.save(new User(null, "ana@example.com", "HASHED", null));

        assertNotNull(saved.id());
        assertNotNull(saved.createdAt());
        assertTrue(userRepository.existsByEmail("ana@example.com"));
        assertEquals(saved, userRepository.findByEmail("ana@example.com").orElseThrow());
        assertEquals(saved, userRepository.findById(saved.id()).orElseThrow());
    }

    @Test
    void translatesDuplicateEmailIntoDomainException() {
        userRepository.save(new User(null, "ana@example.com", "HASHED", null));

        assertThrows(EmailAlreadyRegisteredException.class,
                () -> userRepository.save(new User(null, "ana@example.com", "OTHER", null)));
    }

    @Test
    void rejectsDuplicateEmailInDatabase() {
        jdbcTemplate.update(INSERT_USER, "ana@example.com", "HASHED");

        assertThrows(DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(INSERT_USER, "ana@example.com", "HASHED"));
    }

    @Test
    void rejectsEmailWithUppercaseInDatabase() {
        assertThrows(DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(INSERT_USER, "Ana@example.com", "HASHED"));
    }

    @Test
    void rejectsEmailWithoutAtSignInDatabase() {
        assertThrows(DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(INSERT_USER, "ana.example.com", "HASHED"));
    }

    @Test
    void rejectsEmailWithSpacesInDatabase() {
        assertThrows(DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(INSERT_USER, "an a@example.com", "HASHED"));
    }
}