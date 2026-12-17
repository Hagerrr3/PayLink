package com.paylink.paylink.Notifications.provider;

import com.paylink.paylink.Notifications.model.Notification;
import com.paylink.paylink.Notifications.model.NotificationChannel;

public interface NotificationProvider {

  NotificationChannel getChannel();

  void send(Notification notification) throws Exception;
}
