package com.noemmang.yoofinans.identity.application;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Casos de uso de los avisos por correo del usuario autenticado: consultar y activar o desactivar
@Service
@Transactional
public class EmailPreferenceService {

    private final EmailPreferenceRepository preferences;

    public EmailPreferenceService(EmailPreferenceRepository preferences) {
        this.preferences = preferences;
    }

    @Transactional(readOnly = true)
    public boolean isEnabled(Long userId) {
        return preferences.isEnabled(userId);
    }

    // Activados se guardan con el idioma en que se piden
    public void update(Long userId, boolean enabled, String language) {
        preferences.save(userId, enabled ? language : null);
    }
}
