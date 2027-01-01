package com.noemmang.yoofinans.identity.adapter.out;

import com.noemmang.yoofinans.instruments.application.InstrumentRepository;
import com.noemmang.yoofinans.instruments.domain.Instrument;
import com.noemmang.yoofinans.notifications.application.NotificationMailer;
import com.noemmang.yoofinans.notifications.domain.Notification;
import com.noemmang.yoofinans.notifications.domain.NotificationType;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

// Envía los avisos por correo; lo usan sobre todo el Job y vive aquí porque necesita el correo del usuario
@Component
class SmtpNotificationMailer implements NotificationMailer {

    private static final Logger log = LoggerFactory.getLogger(SmtpNotificationMailer.class);

    private final SpringDataUserJpa users;
    private final InstrumentRepository instruments;
    private final JavaMailSender sender;
    private final String password;
    private final String from;
    private final String webUrl;

    SmtpNotificationMailer(SpringDataUserJpa users, InstrumentRepository instruments, JavaMailSender sender,
                           @Value("${spring.mail.password:}") String password,
                           @Value("${yoofinans.mail.from}") String from,
                           @Value("${yoofinans.security.allowed-origin}") String webUrl) {
        this.users = users;
        this.instruments = instruments;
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
                .ifPresent(user -> afterCommit(MimeMails.create(sender, from, user.email(),
                        subject(user.notificationLanguage(), notification),
                        content(user.notificationLanguage(), notification))));
    }

    // Solo sale si el aviso queda guardado; se envía en el mismo hilo para que el Job no termine antes
    private void afterCommit(MimeMessage message) {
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

    private void deliver(MimeMessage message) {
        try {
            sender.send(message);
        } catch (MailException e) {
            log.error("No se pudo enviar un aviso por correo", e);
        }
    }

    // Título y nombre del instrumento
    private String subject(String language, Notification n) {
        EmailContent content = content(language, n);
        return content.title() + ": " + content.name();
    }

    // Textos del aviso en el idioma elegido, con el enlace a la pantalla relacionada
    EmailContent content(String language, Notification n) {
        boolean en = "en".equals(language);
        Locale locale = en ? Locale.UK : Locale.forLanguageTag("es-ES");
        String date = n.eventDate() == null ? "" : n.eventDate().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        String price = money(n.price(), locale);
        Instrument instrument = instruments.findAll().stream()
                .filter(i -> i.getTicker().equals(n.ticker())).findFirst().orElse(null);
        boolean market = n.type() == NotificationType.PRICE_ABOVE || n.type() == NotificationType.PRICE_BELOW
                || n.type() == NotificationType.PRICE_CORRECTED;
        String link = webUrl;
        if (market && instrument != null) {
            link += "/market/" + instrument.getId();
        } else if (!market && n.portfolioId() != null) {
            link += "/portfolios/" + n.portfolioId();
        }
        String icon = switch (n.type()) {
            case PRICE_ABOVE -> "&#9650;";
            case PRICE_BELOW -> "&#9660;";
            case ORDER_REJECTED, PLAN_SKIPPED, PLAN_FAILED -> "&#10005;";
            case PRICE_CORRECTED -> "&#8635;";
            default -> "&#10003;";
        };
        String title = switch (n.type()) {
            case PRICE_ABOVE, PRICE_BELOW -> en ? "Target reached" : "Objetivo alcanzado";
            case PLAN_EXECUTED -> en ? "Your plan has invested" : "Tu plan ha invertido";
            case ORDER_BOUGHT -> en ? "Purchase executed" : "Compra ejecutada";
            case ORDER_SOLD -> en ? "Sale executed" : "Venta ejecutada";
            case ORDER_TRANSFERRED -> en ? "Transfer executed" : "Traspaso ejecutado";
            case ORDER_REJECTED -> en ? "Order rejected" : "Orden rechazada";
            case PRICE_CORRECTED -> en ? "Price corrected" : "Precio corregido";
            case PLAN_SKIPPED -> en ? "Your plan skipped periods" : "Tu plan se ha saltado periodos";
            case PLAN_FAILED -> en ? "Your plan could not invest" : "Tu plan no ha podido comprar";
            case WELCOME -> throw new IllegalArgumentException("La bienvenida no se envía por correo");
        };
        String subtitle = switch (n.type()) {
            case PRICE_ABOVE -> (en ? "It closed at or above your target of " : "Ha cerrado igual o por encima de tu objetivo de ")
                    + money(n.targetPrice(), locale) + ".";
            case PRICE_BELOW -> (en ? "It closed at or below your target of " : "Ha cerrado igual o por debajo de tu objetivo de ")
                    + money(n.targetPrice(), locale) + ".";
            case PLAN_EXECUTED -> en ? n.purchases() + " purchase(s), the last on " + date + "."
                    : n.purchases() + " compra(s), la última el " + date + ".";
            case ORDER_BOUGHT, ORDER_SOLD -> (en ? "On " + date + " at " : "El " + date + " a ") + price + ".";
            case ORDER_TRANSFERRED -> (en ? "On " : "El ") + date + ".";
            case ORDER_REJECTED -> en ? "Your order dated " + date + " was not executed."
                    : "Tu orden con fecha " + date + " no se ha ejecutado.";
            case PRICE_CORRECTED -> (en ? "The close of " + date + " changed from " : "El cierre del " + date + " pasa de ")
                    + money(n.previousPrice(), locale) + (en ? " to " : " a ") + price
                    + (en ? ". Corrected sessions: " : ". Sesiones corregidas: ") + n.purchases() + ".";
            case PLAN_SKIPPED -> en ? "No price within 7 days. Skipped periods: " + n.purchases() + ", the last on " + date + "."
                    : "Sin precio en 7 días. Periodos saltados: " + n.purchases() + ", el último del " + date + ".";
            case PLAN_FAILED -> en ? "The purchase due on " + date + " failed. It will be retried."
                    : "Ha fallado la compra prevista el " + date + ". Se reintentará.";
            case WELCOME -> "";
        };
        return new EmailContent(icon, title, subtitle,
                instrument == null ? n.ticker() : instrument.getName(),
                market ? n.ticker() + " · " + date : n.ticker(),
                market ? price : money(n.amount(), locale),
                market ? (en ? "View instrument" : "Ver instrumento") : (en ? "View portfolio" : "Ver cartera"),
                link,
                en ? "You can turn these emails off in Settings." : "Puedes desactivar estos correos en Ajustes.");
    }

    // Importe en euros con el formato del idioma; vacío si el aviso no lo lleva
    private static String money(BigDecimal value, Locale locale) {
        if (value == null) {
            return "";
        }
        NumberFormat format = NumberFormat.getNumberInstance(locale);
        format.setMinimumFractionDigits(2);
        format.setMaximumFractionDigits(4);
        return format.format(value) + " €";
    }
}
