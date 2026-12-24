package com.noemmang.yoofinans.notifications.adapter.out;

import static org.junit.jupiter.api.Assertions.assertThrows;

import com.noemmang.yoofinans.IntegrationTest;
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
}
