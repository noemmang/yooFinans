package com.noemmang.yoofinans.identity.application;

// Puerto de la preferencia de avisos por correo
public interface EmailPreferenceRepository {

    // Indica si el usuario recibe los avisos por correo
    boolean isEnabled(Long userId);

    // Guarda el idioma de los correos, o null para no enviarlos
    void save(Long userId, String language);
}
