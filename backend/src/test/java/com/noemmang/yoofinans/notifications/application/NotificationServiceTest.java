package com.noemmang.yoofinans.notifications.application;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.noemmang.yoofinans.notifications.domain.Notification;
import com.noemmang.yoofinans.notifications.domain.NotificationType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

// No repetir un aviso ya dado y borrar los de más de dos meses
class NotificationServiceTest {

    private final NotificationRepository repository = mock(NotificationRepository.class);
    private final NotificationService service = new NotificationService(repository, mock(NotificationMailer.class));

    @Test
    void doesNotRepeatAFailureAlreadyNotified() {
        LocalDate day = LocalDate.of(2026, 12, 1);
        when(repository.exists(1L, NotificationType.PLAN_FAILED, 2L, "SXR8", day)).thenReturn(true);

        service.publishOnce(Notification.planFailed(1L, 2L, "SXR8", day, new BigDecimal("100.00")));

        verify(repository, never()).save(any());
    }

    @Test
    void deletesNoticesOlderThanTwoCalendarMonths() {
        service.deleteExpired(Instant.parse("2027-01-01T18:30:00Z"));

        verify(repository).deleteCreatedBefore(Instant.parse("2026-11-01T18:30:00Z"));
    }
}
