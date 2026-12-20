package com.noemmang.yoofinans.identity.adapter.out;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.noemmang.yoofinans.IntegrationTest;
import com.noemmang.yoofinans.identity.application.UserProfileRepository;
import com.noemmang.yoofinans.identity.application.UserRepository;
import com.noemmang.yoofinans.identity.domain.User;
import com.noemmang.yoofinans.identity.domain.UserNotFoundException;
import com.noemmang.yoofinans.identity.domain.UserProfile;
import com.noemmang.yoofinans.identity.domain.UsernameAlreadyUsedException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

// Persistencia del perfil contra PostgreSQL real: lectura, nombre único sin mayúsculas y restricciones de nombre y foto
@IntegrationTest
@Transactional
class UserProfileRepositoryIntegrationTest {

    private static final String PREFIX = "data:image/jpeg;base64,";
    private static final String AVATAR = PREFIX + "/9j/AAAA";
    private static final String INSERT_WITH_USERNAME = "insert into users (email, password_hash, username) values (?, ?, ?)";
    private static final String INSERT_WITH_AVATAR = "insert into users (email, password_hash, avatar) values (?, ?, ?)";

    @Autowired UserRepository userRepository;
    @Autowired UserProfileRepository profileRepository;
    @Autowired JdbcTemplate jdbcTemplate;

    private Long newUser(String email) {
        return userRepository.save(new User(null, email, "HASHED", null)).id();
    }

    @Test
    void aNewUserHasNoUsernameAndNoAvatar() {
        Long id = newUser("ana@example.com");

        UserProfile profile = profileRepository.findByUserId(id).orElseThrow();

        assertEquals("ana@example.com", profile.email());
        assertNull(profile.username());
        assertNull(profile.avatar());
    }

    @Test
    void savesUsernameAndAvatarAndReadsThemBack() {
        Long id = newUser("ana@example.com");

        profileRepository.updateProfile(id, "Ana_99", AVATAR);

        UserProfile profile = profileRepository.findByUserId(id).orElseThrow();
        assertEquals("Ana_99", profile.username());
        assertEquals(AVATAR, profile.avatar());
    }

    @Test
    void removesTheAvatarWhenNullIsSaved() {
        Long id = newUser("ana@example.com");
        profileRepository.updateProfile(id, "Ana_99", AVATAR);

        profileRepository.updateProfile(id, "Ana_99", null);

        assertNull(profileRepository.findByUserId(id).orElseThrow().avatar());
    }

    @Test
    void findsTheOwnerOfAUsernameIgnoringCase() {
        Long id = newUser("ana@example.com");
        profileRepository.updateProfile(id, "Ana_99", null);

        assertEquals(id, profileRepository.findUserIdByUsername("ana_99").orElseThrow());
        assertTrue(profileRepository.findUserIdByUsername("nobody").isEmpty());
    }

    @Test
    void translatesADuplicateUsernameIgnoringCaseIntoADomainException() {
        profileRepository.updateProfile(newUser("ana@example.com"), "Ana_99", null);
        Long otherId = newUser("luis@example.com");

        assertThrows(UsernameAlreadyUsedException.class, () -> profileRepository.updateProfile(otherId, "ana_99", null));
    }

    @Test
    void reportsNotFoundWhenUpdatingAMissingUser() {
        assertThrows(UserNotFoundException.class, () -> profileRepository.updateProfile(-1L, "Ana_99", null));
    }

    @Test
    void severalUsersCanHaveNoUsername() {
        newUser("ana@example.com");
        newUser("luis@example.com");

        assertEquals(2, jdbcTemplate.queryForObject(
                "select count(*) from users where username is null and email in ('ana@example.com','luis@example.com')", Integer.class));
    }

    @Test
    void rejectsADuplicateUsernameIgnoringCaseInDatabase() {
        jdbcTemplate.update(INSERT_WITH_USERNAME, "ana@example.com", "HASHED", "Ana_99");

        assertThrows(DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(INSERT_WITH_USERNAME, "luis@example.com", "HASHED", "ANA_99"));
    }

    @Test
    void rejectsAUsernameThatIsTooShortInDatabase() {
        assertThrows(DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(INSERT_WITH_USERNAME, "ana@example.com", "HASHED", "ab"));
    }

    @Test
    void rejectsAUsernameWithSpacesInDatabase() {
        assertThrows(DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(INSERT_WITH_USERNAME, "ana@example.com", "HASHED", "ana maria"));
    }

    @Test
    void rejectsAnAvatarThatIsNotAJpegDataUrlInDatabase() {
        assertThrows(DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(INSERT_WITH_AVATAR, "ana@example.com", "HASHED", "data:image/png;base64,AAAA"));
    }

    @Test
    void rejectsAnAvatarAboveTheMaximumLengthInDatabase() {
        String tooLong = PREFIX + "A".repeat(UserProfile.AVATAR_MAX_LENGTH);

        assertThrows(DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(INSERT_WITH_AVATAR, "ana@example.com", "HASHED", tooLong));
    }
}
