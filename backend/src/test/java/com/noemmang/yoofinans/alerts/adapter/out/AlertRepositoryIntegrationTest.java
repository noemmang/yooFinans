package com.noemmang.yoofinans.alerts.adapter.out;

import com.noemmang.yoofinans.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.assertThrows;

// Restricciones de price_alerts contra PostgreSQL real; una violación por test
@IntegrationTest
@Transactional
class AlertRepositoryIntegrationTest {

    private static final String INSERT_ALERT = "insert into price_alerts (user_id, instrument_id, direction, "
            + "target_price, watch_from, triggered_date) values (?, (select id from instruments where ticker = 'SXR8'), "
            + "?, ?, '2026-12-01', ?::date)";

    @Autowired JdbcTemplate jdbcTemplate;

    private Long userId;

    @BeforeEach
    void createUser() {
        userId = jdbcTemplate.queryForObject("insert into users (email, password_hash) values (?, 'x') returning id",
                Long.class, "alert-" + UUID.randomUUID() + "@example.com");
    }

    private void assertRejected(String direction, int target, String triggeredDate) {
        assertThrows(DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(INSERT_ALERT, userId, direction, target, triggeredDate));
    }

    @Test
    void rejectsUnknownDirection() {
        assertRejected("SIDEWAYS", 10, null);
    }

    @Test
    void rejectsNonPositiveTarget() {
        assertRejected("ABOVE", 0, null);
    }

    @Test
    void rejectsTriggeredDateWithoutPrice() {
        assertRejected("ABOVE", 10, "2026-12-02");
    }
}
