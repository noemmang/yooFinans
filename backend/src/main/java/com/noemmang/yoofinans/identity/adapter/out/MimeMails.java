package com.noemmang.yoofinans.identity.adapter.out;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.mail.MailPreparationException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;

// Convierte el contenido en un correo con versión HTML y de texto
final class MimeMails {

    private MimeMails() {
    }

    static MimeMessage create(JavaMailSender sender, String from, String to, String subject, EmailContent content) {
        try {
            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(from);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(content.text(), content.html());
            return message;
        } catch (MessagingException e) {
            throw new MailPreparationException(e);
        }
    }
}
