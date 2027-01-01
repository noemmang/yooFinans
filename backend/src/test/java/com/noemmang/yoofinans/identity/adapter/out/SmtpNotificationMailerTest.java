package com.noemmang.yoofinans.identity.adapter.out;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.noemmang.yoofinans.identity.domain.User;
import com.noemmang.yoofinans.instruments.application.InstrumentRepository;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import com.noemmang.yoofinans.notifications.domain.Notification;
import com.noemmang.yoofinans.notifications.domain.NotificationType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSender;

// Solo se envía a quien lo activó, en su idioma, y nunca la bienvenida
class SmtpNotificationMailerTest {

    private final SpringDataUserJpa users = mock(SpringDataUserJpa.class);
    private final JavaMailSender sender = mock(JavaMailSender.class);
    private final SmtpNotificationMailer mailer =
            new SmtpNotificationMailer(users, mock(InstrumentRepository.class), sender, "clave", "no-reply@example.com", "https://example.com");

    private final Notification alert = Notification.priceReached(1L, NotificationType.PRICE_ABOVE, "SXR8",
            new BigDecimal("600"), LocalDate.of(2026, 12, 31), new BigDecimal("601.5"));

    private UserEntity user(String language) {
        UserEntity user = new UserEntity(new User(null, "ana@example.com", "HASH", null));
        user.changeNotificationLanguage(language);
        return user;
    }

    @Test
    void sendsTheAlertInTheChosenLanguage() {
        when(users.findById(1L)).thenReturn(Optional.of(user("es")));

        when(sender.createMimeMessage()).thenReturn(new MimeMessage((Session) null));

        mailer.send(alert);

        verify(sender).send(any(MimeMessage.class));
        String html = mailer.content("es", alert).html();
        assertTrue(html.contains("601,50 €"));
        assertTrue(html.contains("600,00 €"));
    }

    @Test
    void sendsNothingWhenDisabledOrForTheWelcome() {
        when(users.findById(1L)).thenReturn(Optional.of(user(null)));

        mailer.send(alert);
        mailer.send(Notification.welcome(1L));

        verify(sender, never()).send(any(MimeMessage.class));
    }
}
