package com.smartev.service;

import com.smartev.model.Notification;
import com.smartev.repository.NotificationRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    public List<Notification> findByUser(int userId) {
        return notificationRepository.findByUser(userId);
    }

    public int countUnread(int userId) {
        return notificationRepository.countUnreadByUser(userId);
    }

    public void notify(int userId, String title, String message, String type) {
        Notification n = new Notification(userId, title, message, type);
        notificationRepository.save(n);
    }

    public void markRead(int notificationId) {
        notificationRepository.markRead(notificationId);
    }

    public void markAllRead(int userId) {
        notificationRepository.markAllReadForUser(userId);
    }
}
