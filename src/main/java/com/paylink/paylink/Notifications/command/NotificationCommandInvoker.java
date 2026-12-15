package com.paylink.paylink.Notifications.command;

import org.springframework.stereotype.Component;

@Component
public class NotificationCommandInvoker {

  public void execute(NotificationCommand command) {
    command.execute();
  }
}
