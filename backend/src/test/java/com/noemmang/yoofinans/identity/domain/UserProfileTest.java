package com.noemmang.yoofinans.identity.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Base64;
import java.util.List;
import org.junit.jupiter.api.Test;

// Reglas del perfil: formato del nombre de usuario y de la foto (JPEG en base64, con tope de tamaño)
class UserProfileTest {

    private static final String PREFIX = "data:image/jpeg;base64,";
    private static final String VALID_AVATAR = PREFIX + Base64.getEncoder().encodeToString(new byte[] {1, 2, 3, 4});

    @Test
    void acceptsAValidUsernameAndTrimsIt() {
        assertEquals("Ana_99", UserProfile.validateUsername("  Ana_99 "));
        assertEquals("a.b-c", UserProfile.validateUsername("a.b-c"));
    }

    @Test
    void acceptsUsernamesOfTheMinimumAndMaximumLength() {
        assertEquals("abc", UserProfile.validateUsername("abc"));
        assertEquals("a".repeat(30), UserProfile.validateUsername("a".repeat(30)));
    }

    @Test
    void rejectsUsernamesOutOfRangeOrWithForbiddenCharacters() {
        List<String> invalid = List.of("ab", "a".repeat(31), "ana maria", "ana@mail", "añadido", "", "   ");
        for (String username : invalid) {
            assertThrows(InvalidUsernameException.class, () -> UserProfile.validateUsername(username), username);
        }
    }

    @Test
    void rejectsANullUsername() {
        assertThrows(InvalidUsernameException.class, () -> UserProfile.validateUsername(null));
    }

    @Test
    void acceptsNoAvatar() {
        assertNull(UserProfile.validateAvatar(null));
    }

    @Test
    void acceptsAJpegDataUrl() {
        assertEquals(VALID_AVATAR, UserProfile.validateAvatar(VALID_AVATAR));
    }

    @Test
    void rejectsAvatarsThatAreNotAJpegDataUrl() {
        List<String> invalid = List.of(
                "data:image/png;base64,AAAA",
                "data:image/svg+xml;base64,AAAA",
                "https://example.com/photo.jpg",
                "javascript:alert(1)",
                PREFIX,
                PREFIX + "not base64!",
                "");
        for (String avatar : invalid) {
            assertThrows(InvalidAvatarException.class, () -> UserProfile.validateAvatar(avatar), avatar);
        }
    }

    @Test
    void rejectsAvatarWithAnImpossibleBase64Length() {
        assertThrows(InvalidAvatarException.class, () -> UserProfile.validateAvatar(PREFIX + "AAAAA"));
    }

    @Test
    void rejectsAvatarAboveTheMaximumLength() {
        String tooLong = PREFIX + "A".repeat(UserProfile.AVATAR_MAX_LENGTH);

        assertThrows(InvalidAvatarException.class, () -> UserProfile.validateAvatar(tooLong));
    }
}
