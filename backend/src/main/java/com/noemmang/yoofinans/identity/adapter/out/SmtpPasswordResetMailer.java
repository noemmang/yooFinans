package com.noemmang.yoofinans.identity.adapter.out;

import com.noemmang.yoofinans.identity.application.PasswordResetMailer;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

// Envía el correo de recuperación por SMTP; el enlace y el token nunca se escriben en el log
@Component
@Profile("!ingestion")
class SmtpPasswordResetMailer implements PasswordResetMailer {

    private static final Logger log = LoggerFactory.getLogger(SmtpPasswordResetMailer.class);

    private final JavaMailSender sender;
    private final String password;
    private final String from;
    private final String webUrl;

    SmtpPasswordResetMailer(JavaMailSender sender,
                            @Value("${spring.mail.password:}") String password,
                            @Value("${yoofinans.mail.from}") String from,
                            @Value("${yoofinans.security.allowed-origin}") String webUrl) {
        this.sender = sender;
        this.password = password;
        this.from = from;
        this.webUrl = webUrl;
    }

    // Envía en un hilo aparte: la respuesta de la API no espera al servidor de correo ni delata si la cuenta existe
    @Override
    public void send(String email, String rawToken, String language) {
        if (password.isBlank()) {
            log.warn("Correo sin configurar (MAIL_PASSWORD vacío): no se envía la recuperación");
            return;
        }
        MimeMessage message = message(email, rawToken, language);
        Thread.ofVirtual().start(() -> {
            try {
                sender.send(message);
            } catch (MailException e) {
                log.error("No se pudo enviar el correo de recuperación", e);
            }
        });
    }

    // Correo en el idioma pedido; el token va tras '#', que el navegador no envía al servidor de la web
    private MimeMessage message(String email, String rawToken, String language) {
        boolean en = "en".equals(language);
        EmailContent content = new EmailContent("&#128274;",
                en ? "Reset your password" : "Restablece tu contraseña",
                en ? "The link works once and expires in 30 minutes." : "El enlace sirve una sola vez y caduca en 30 minutos.",
                null, null, null,
                en ? "Choose a new password" : "Elegir contraseña nueva",
                webUrl + "/reset-password#token=" + rawToken,
                en ? "If you did not ask for it, ignore this email." : "Si no lo has pedido, ignora este correo.");
        String subject = en ? "Reset your YooFinans password" : "Restablece tu contraseña de YooFinans";
        return MimeMails.create(sender, from, email, subject, content);
    }
}
