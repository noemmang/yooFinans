package com.noemmang.yoofinans.identity.application;

// Puerto de envío del correo de recuperación
public interface PasswordResetMailer {

    // Envía al correo indicado el enlace con el token, en español ('es') o inglés ('en'); no falla si el envío falla
    void send(String email, String rawToken, String language);
}
