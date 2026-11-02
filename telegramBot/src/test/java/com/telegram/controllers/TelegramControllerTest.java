package com.telegram.controllers;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import com.telegram.service.NotificationService;
import com.telegram.service.SignalNotificationRegistry;

@ExtendWith(MockitoExtension.class)
class TelegramControllerTest {

    @Mock
    private NotificationService notificationService;

    @Mock
    private SignalNotificationRegistry notificationRegistry;

    private TelegramController controller;

    @BeforeEach
    void setUp() {
        controller = new TelegramController(notificationService, notificationRegistry);
        ReflectionTestUtils.setField(controller, "analyticsApiToken", "shared-test-token");
    }

    @Test
    void sendsAuthenticatedSignalToTelegram() {
        SignalNotificationRequest signal = new SignalNotificationRequest(
                "SBER",
                "2026-10-30T00:00:00",
                250.5,
                15,
                0.72,
                0.60
        );

        org.mockito.Mockito.when(notificationRegistry.claim(signal)).thenReturn(true);

        controller.receiveSignal("shared-test-token", signal);

        verify(notificationService).sendNotification(
                org.mockito.ArgumentMatchers.argThat(message ->
                        message.contains("Сигнал: SBER")
                                && message.contains("72.0%"))
        );
        verify(notificationRegistry).markSent(signal);
    }

    @Test
    void ignoresDuplicateSignal() {
        SignalNotificationRequest signal = new SignalNotificationRequest(
                "SBER", "2026-10-30T00:00:00", 250.5, 15, 0.72, 0.60);
        org.mockito.Mockito.when(notificationRegistry.claim(signal)).thenReturn(false);

        String result = controller.receiveSignal("shared-test-token", signal);

        org.junit.jupiter.api.Assertions.assertEquals("duplicate", result);
        org.mockito.Mockito.verifyNoInteractions(notificationService);
    }

    @Test
    void rejectsUnauthenticatedSignal() {
        SignalNotificationRequest signal = new SignalNotificationRequest(
                "SBER",
                "2026-10-30T00:00:00",
                250.5,
                15,
                0.72,
                0.60
        );

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> controller.receiveSignal("wrong-token", signal)
        );

        org.junit.jupiter.api.Assertions.assertEquals(401, error.getStatusCode().value());
    }
}
