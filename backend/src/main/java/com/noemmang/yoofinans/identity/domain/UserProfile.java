package com.noemmang.yoofinans.identity.domain;

import java.util.Base64;
import java.util.regex.Pattern;

// Datos de perfil de un usuario: nombre de usuario y foto, ambos opcionales (null hasta que el usuario los elige)
public record UserProfile(Long userId, String email, String username, String avatar) {

    // Tope de la foto en caracteres (data URL completa); cabe en una columna varchar de PostgreSQL
    public static final int AVATAR_MAX_LENGTH = 30_000;

    private static final Pattern USERNAME_FORMAT = Pattern.compile("[A-Za-z0-9_.-]{3,30}");
    private static final String AVATAR_PREFIX = "data:image/jpeg;base64,";
    private static final Pattern AVATAR_PAYLOAD = Pattern.compile("[A-Za-z0-9+/]+={0,2}");

    // Devuelve el nombre sin espacios a los lados o lanza InvalidUsernameException si no son 3 a 30 letras, números, punto, guion o guion bajo
    public static String validateUsername(String rawUsername) {
        if (rawUsername == null) {
            throw new InvalidUsernameException();
        }
        String username = rawUsername.trim();
        if (!USERNAME_FORMAT.matcher(username).matches()) {
            throw new InvalidUsernameException();
        }
        return username;
    }

    // Devuelve la foto tal cual (null si no hay) o lanza InvalidAvatarException si no es un JPEG en base64 válido y dentro del tope
    public static String validateAvatar(String avatar) {
        if (avatar == null) {
            return null;
        }
        if (avatar.length() > AVATAR_MAX_LENGTH || !avatar.startsWith(AVATAR_PREFIX)) {
            throw new InvalidAvatarException();
        }
        String payload = avatar.substring(AVATAR_PREFIX.length());
        if (!AVATAR_PAYLOAD.matcher(payload).matches()) {
            throw new InvalidAvatarException();
        }
        try {
            Base64.getDecoder().decode(payload);
        } catch (IllegalArgumentException e) {
            throw new InvalidAvatarException();
        }
        return avatar;
    }
}
