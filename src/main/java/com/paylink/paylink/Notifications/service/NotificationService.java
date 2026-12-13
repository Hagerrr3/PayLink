package com.paylink.paylink.Notifications.service;

import com.paylink.paylink.Notifications.command.NotificationCommandInvoker;
import com.paylink.paylink.Notifications.command.SendNotificationCommand;
import com.paylink.paylink.Notifications.model.Notification;
import com.paylink.paylink.Notifications.model.NotificationChannel;
import com.paylink.paylink.Notifications.provider.ProviderSelector;
import com.paylink.paylink.Notifications.repository.NotificationRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {

  private final NotificationRepository repository;
  private final ProviderSelector providerSelector;
  private final NotificationCommandInvoker commandInvoker;

  public NotificationService(
      NotificationRepository repository,
      ProviderSelector providerSelector,
      NotificationCommandInvoker commandInvoker) {

    this.repository = repository;
    this.providerSelector = providerSelector;
    this.commandInvoker = commandInvoker;
  }

  @Transactional
  public Notification createAndSend(String recipient, String message, NotificationChannel channel) {

    Notification notification = new Notification(recipient, message, channel);

    repository.save(notification);

    SendNotificationCommand command =
        new SendNotificationCommand(
            notification, repository, providerSelector.getProvider(channel));

    commandInvoker.execute(command);

    return notification;
  }

  @Transactional(readOnly = true)
  public Notification getById(UUID id) {
    return repository
        .findById(id)
        .orElseThrow(() -> new IllegalArgumentException("Notification not found: " + id));
  }
}
