package com.noemmang.yoofinans.identity.adapter.out;

import com.noemmang.yoofinans.notifications.application.NotificationMailer;
import com.noemmang.yoofinans.notifications.domain.Notification;
import com.noemmang.yoofinans.notifications.domain.NotificationType;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

// Envía los avisos por correo; lo usan sobre todo el Job y vive aquí porque necesita el correo del usuario
@Component
class SmtpNotificationMailer implements NotificationMailer {

    private static final Logger log = LoggerFactory.getLogger(SmtpNotificationMailer.class);

    private final SpringDataUserJpa users;
    private final JavaMailSender sender;
    private final String password;
    private final String from;
    private final String webUrl;

    SmtpNotificationMailer(SpringDataUserJpa users, JavaMailSender sender,
                           @Value("${spring.mail.password:}") String password,
                           @Value("${yoofinans.mail.from}") String from,
                           @Value("${yoofinans.security.allowed-origin}") String webUrl) {
        this.users = users;
        this.sender = sender;
        this.password = password;
        this.from = from;
        this.webUrl = webUrl;
    }

    // La bienvenida no se envía: el usuario todavía no ha podido activar nada
    @Override
    public void send(Notification notification) {
        if (password.isBlank() || notification.type() == NotificationType.WELCOME) {
            return;
        }
        users.findById(notification.userId())
                .filter(user -> user.notificationLanguage() != null)
                .ifPresent(user -> afterCommit(message(user.email(), user.notificationLanguage(), notification)));
    }

    // Solo sale si el aviso queda guardado; se envía en el mismo hilo para que el Job no termine antes
    private void afterCommit(SimpleMailMessage message) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            deliver(message);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                deliver(message);
            }
        });
    }

    private void deliver(SimpleMailMessage message) {
        try {
            sender.send(message);
        } catch (MailException e) {
            log.error("No se pudo enviar un aviso por correo", e);
        }
    }

    // Texto plano en el idioma elegido, con el enlace a la web
    SimpleMailMessage message(String email, String language, Notification notification) {
        boolean english = "en".equals(language);
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(email);
        message.setSubject((english ? "YooFinans alert" : "Aviso de YooFinans")
                + (notification.ticker() == null ? "" : ": " + notification.ticker()));
        message.setText(text(notification, english) + "\n\n" + webUrl + "\n\n"
                + (english ? "You can turn these emails off in your profile."
                        : "Puedes desactivar estos correos en tu perfil."));
        return message;
    }

    private static String text(Notification n, boolean english) {
        Locale locale = english ? Locale.UK : Locale.forLanguageTag("es-ES");
        String date = n.eventDate() == null ? ""
                : n.eventDate().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        String price = money(n.price(), locale);
        String amount = money(n.amount(), locale);
        String target = money(n.targetPrice(), locale);
        String ticker = n.ticker();
        return switch (n.type()) {
            case PRICE_ABOVE -> english
                    ? ticker + " closed at " + price + " on " + date + ", at or above your target of " + target + "."
                    : ticker + " cerró a " + price + " el " + date + ", igual o por encima de tu objetivo de " + target + ".";
            case PRICE_BELOW -> english
                    ? ticker + " closed at " + price + " on " + date + ", at or below your target of " + target + "."
                    : ticker + " cerró a " + price + " el " + date + ", igual o por debajo de tu objetivo de " + target + ".";
            case PLAN_EXECUTED -> english
                    ? "Your plan made " + n.purchases() + " purchase(s) of " + ticker + " for " + amount + ", the last on " + date + "."
                    : "Tu plan ha hecho " + n.purchases() + " compra(s) de " + ticker + " por " + amount + ", la última el " + date + ".";
            case ORDER_BOUGHT -> english
                    ? "Purchase of " + ticker + " executed on " + date + ": " + amount + " at " + price + "."
                    : "Compra de " + ticker + " ejecutada el " + date + ": " + amount + " a " + price + ".";
            case ORDER_SOLD -> english
                    ? "Sale of " + ticker + " executed on " + date + ": " + amount + " at " + price + "."
                    : "Venta de " + ticker + " ejecutada el " + date + ": " + amount + " a " + price + ".";
            case ORDER_TRANSFERRED -> english
                    ? "Transfer to " + ticker + " executed on " + date + ": " + amount + "."
                    : "Traspaso a " + ticker + " ejecutado el " + date + ": " + amount + ".";
            case ORDER_REJECTED -> english
                    ? "Your order for " + ticker + " dated " + date + " was rejected."
                    : "Tu orden de " + ticker + " con fecha " + date + " se ha rechazado.";
            case WELCOME -> throw new IllegalArgumentException("La bienvenida no se envía por correo");
        };
    }

    // Importe en euros con el formato del idioma; vacío si el aviso no lo lleva
    private static String money(BigDecimal value, Locale locale) {
        if (value == null) {
            return "";
        }
        NumberFormat format = NumberFormat.getNumberInstance(locale);
        format.setMinimumFractionDigits(2);
        format.setMaximumFractionDigits(4);
        return format.format(value) + " EUR";
    }
}
