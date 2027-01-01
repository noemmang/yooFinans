package com.noemmang.yoofinans.notifications.adapter.out;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.noemmang.yoofinans.IntegrationTest;
import com.noemmang.yoofinans.notifications.application.NotificationRepository;
import com.noemmang.yoofinans.notifications.domain.Notification;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

// Restricciones de notifications contra PostgreSQL real; una violación por test
@IntegrationTest
@Transactional
class NotificationRepositoryIntegrationTest {

    private static final String INSERT = "insert into notifications (user_id, notification_type) values (?, ?)";

    @Autowired JdbcTemplate jdbcTemplate;
    @Autowired NotificationRepository notificationRepository;

    private Long userId;

    @BeforeEach
    void createUser() {
        userId = jdbcTemplate.queryForObject("insert into users (email, password_hash) values (?, 'x') returning id",
                Long.class, "notification-" + UUID.randomUUID() + "@example.com");
    }

    @Test
    void rejectsUnknownType() {
        assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update(INSERT, userId, "OTHER"));
    }

    @Test
    void rejectsPriceNoticeWithoutItsData() {
        assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update(INSERT, userId, "PRICE_ABOVE"));
    }

    @Test
    void rejectsUnknownUser() {
        assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update(INSERT, -1L, "WELCOME"));
    }

    @Test
    void rejectsCorrectedPriceWithoutItsData() {
        assertThrows(DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(INSERT, userId, "PRICE_CORRECTED"));
    }

    @Test
    void savesACorrectedPriceWithThePreviousOne() {
        Notification saved = notificationRepository.save(Notification.priceCorrected(userId, "SXR8",
                LocalDate.of(2026, 12, 3), new BigDecimal("738.360000"), new BigDecimal("739.660000"), 1));

        assertEquals(new BigDecimal("738.360000"), saved.previousPrice());
    }

    @Test
    void deletesOnlyNoticesCreatedBeforeTheLimit() {
        String insertAt = "insert into notifications (user_id, notification_type, created_at) "
                + "values (?, 'WELCOME', now() - cast(? as interval))";
        jdbcTemplate.update(insertAt, userId, "90 days");
        jdbcTemplate.update(insertAt, userId, "10 days");

        notificationRepository.deleteCreatedBefore(Instant.now().minus(30, ChronoUnit.DAYS));

        assertEquals(1, jdbcTemplate.queryForObject("select count(*) from notifications where user_id = ?",
                Integer.class, userId));
    }
}
