package com.noemmang.yoofinans.identity.domain;

// No existe un usuario con ese id
public class UserNotFoundException extends RuntimeException {

    public UserNotFoundException(Long id) {
        super("User not found: " + id);
    }
}