
package com.paylink.paylink.Notifications.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.paylink.paylink.Notifications.model.Notification;
import com.paylink.paylink.Notifications.model.NotificationChannel;
import com.paylink.paylink.Notifications.model.NotificationStatus;
import com.paylink.paylink.Notifications.provider.NotificationProvider;
import com.paylink.paylink.Notifications.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SendNotificationCommandTest {

    @Mock
    private NotificationRepository repository;

    @Mock
    private NotificationProvider provider;

    private Notification notification;

    @BeforeEach
    void setUp() {
        notification = new Notification(
                "customer@example.com",
                "Your payment was completed",
                NotificationChannel.EMAIL);
    }

    @Test
    void marksNotificationAsSentWhenProviderSucceeds() throws Exception {
        doNothing().when(provider).send(notification);

        SendNotificationCommand command =
                new SendNotificationCommand(notification, repository, provider);

        command.execute();

        assertEquals(NotificationStatus.SENT, notification.getStatus());
        assertEquals(1, notification.getAttempts());

        verify(provider, times(1)).send(notification);
        verify(repository, times(1)).save(notification);
    }

    @Test
    void retriesAndMarksNotificationAsSentWhenProviderSucceedsOnThirdAttempt()
            throws Exception {

        doThrow(new Exception("Temporary failure"))
                .doThrow(new Exception("Temporary failure"))
                .doNothing()
                .when(provider).send(notification);

        SendNotificationCommand command =
                new SendNotificationCommand(notification, repository, provider);

        command.execute();

        assertEquals(NotificationStatus.SENT, notification.getStatus());
        assertEquals(3, notification.getAttempts());

        verify(provider, times(3)).send(notification);
        verify(repository, times(3)).save(notification);
    }


    @Test
    void savesNotificationAfterEveryFailedAttempt() throws Exception {

        doThrow(new Exception("Provider unavailable"))
                .when(provider).send(notification);

        SendNotificationCommand command =
                new SendNotificationCommand(notification, repository, provider);

        command.execute();

        assertEquals(NotificationStatus.UNDELIVERED, notification.getStatus());
        assertEquals(SendNotificationCommand.MAX_ATTEMPTS, notification.getAttempts());
        assertEquals("Provider unavailable", notification.getLastError());

        verify(provider, times(4)).send(notification);
        verify(repository, times(4)).save(notification);
    }

}
