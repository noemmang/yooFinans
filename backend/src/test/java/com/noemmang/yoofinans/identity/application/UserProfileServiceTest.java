package com.noemmang.yoofinans.identity.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.noemmang.yoofinans.identity.domain.InvalidAvatarException;
import com.noemmang.yoofinans.identity.domain.InvalidUsernameException;
import com.noemmang.yoofinans.identity.domain.UserNotFoundException;
import com.noemmang.yoofinans.identity.domain.UserProfile;
import com.noemmang.yoofinans.identity.domain.UsernameAlreadyUsedException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

// Casos de uso del perfil: validación previa, nombre único entre usuarios y conservación del propio nombre
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserProfileServiceTest {

    private static final Long USER_ID = 1L;
    private static final String AVATAR = "data:image/jpeg;base64,/9j/AAAA";

    @Mock UserProfileRepository userProfileRepository;

    private UserProfileService service;

    @BeforeEach
    void setUp() {
        service = new UserProfileService(userProfileRepository);
    }

    @Test
    void returnsTheProfileOfTheUser() {
        UserProfile profile = new UserProfile(USER_ID, "ana@example.com", "Ana_99", null);
        when(userProfileRepository.findByUserId(USER_ID)).thenReturn(Optional.of(profile));

        assertEquals(profile, service.get(USER_ID));
    }

    @Test
    void reportsNotFoundWhenTheUserDoesNotExist() {
        when(userProfileRepository.findByUserId(USER_ID)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> service.get(USER_ID));
    }

    @Test
    void savesTheTrimmedUsernameAndTheAvatar() {
        UserProfile saved = new UserProfile(USER_ID, "ana@example.com", "Ana_99", AVATAR);
        when(userProfileRepository.findUserIdByUsername("Ana_99")).thenReturn(Optional.empty());
        when(userProfileRepository.updateProfile(USER_ID, "Ana_99", AVATAR)).thenReturn(saved);

        assertEquals(saved, service.update(USER_ID, "  Ana_99 ", AVATAR));
        verify(userProfileRepository).updateProfile(USER_ID, "Ana_99", AVATAR);
    }

    @Test
    void removesTheAvatarWhenNoneIsSent() {
        when(userProfileRepository.findUserIdByUsername("Ana_99")).thenReturn(Optional.empty());

        service.update(USER_ID, "Ana_99", null);

        verify(userProfileRepository).updateProfile(USER_ID, "Ana_99", null);
    }

    @Test
    void rejectsAUsernameThatBelongsToAnotherUser() {
        when(userProfileRepository.findUserIdByUsername("Ana_99")).thenReturn(Optional.of(2L));

        assertThrows(UsernameAlreadyUsedException.class, () -> service.update(USER_ID, "Ana_99", null));
        verify(userProfileRepository, never()).updateProfile(any(), anyString(), any());
    }

    @Test
    void allowsKeepingTheOwnUsername() {
        when(userProfileRepository.findUserIdByUsername("Ana_99")).thenReturn(Optional.of(USER_ID));

        service.update(USER_ID, "Ana_99", null);

        verify(userProfileRepository).updateProfile(USER_ID, "Ana_99", null);
    }

    @Test
    void rejectsAnInvalidUsernameWithoutTouchingTheRepository() {
        assertThrows(InvalidUsernameException.class, () -> service.update(USER_ID, "a b", null));
        verify(userProfileRepository, never()).updateProfile(any(), anyString(), any());
    }

    @Test
    void rejectsAnInvalidAvatarWithoutTouchingTheRepository() {
        assertThrows(InvalidAvatarException.class, () -> service.update(USER_ID, "Ana_99", "data:image/png;base64,AAAA"));
        verify(userProfileRepository, never()).updateProfile(any(), anyString(), any());
    }
}
