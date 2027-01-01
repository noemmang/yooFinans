package com.noemmang.yoofinans.identity.adapter.out;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.noemmang.yoofinans.identity.domain.User;
import com.noemmang.yoofinans.notifications.domain.Notification;
import com.noemmang.yoofinans.notifications.domain.NotificationType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

// Solo se envía a quien lo activó, en su idioma, y nunca la bienvenida
class SmtpNotificationMailerTest {

    private final SpringDataUserJpa users = mock(SpringDataUserJpa.class);
    private final JavaMailSender sender = mock(JavaMailSender.class);
    private final SmtpNotificationMailer mailer =
            new SmtpNotificationMailer(users, sender, "clave", "no-reply@example.com", "https://example.com");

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

        mailer.send(alert);

        ArgumentCaptor<SimpleMailMessage> message = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(sender).send(message.capture());
        assertTrue(message.getValue().getText().contains("SXR8 cerró a 601,50 EUR el 31/12/2026"));
    }

    @Test
    void sendsNothingWhenDisabledOrForTheWelcome() {
        when(users.findById(1L)).thenReturn(Optional.of(user(null)));

        mailer.send(alert);
        mailer.send(Notification.welcome(1L));

        verify(sender, never()).send(any(SimpleMailMessage.class));
    }
}
