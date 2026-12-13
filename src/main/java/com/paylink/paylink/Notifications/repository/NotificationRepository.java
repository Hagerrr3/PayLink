package com.paylink.paylink.Notifications.repository;

import com.paylink.paylink.Notifications.model.Notification;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {}
