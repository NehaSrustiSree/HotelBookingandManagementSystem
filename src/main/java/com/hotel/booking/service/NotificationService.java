package com.hotel.booking.service;

import com.hotel.booking.dto.ApiDtos.NotificationResponse;
import com.hotel.booking.model.Notification;
import com.hotel.booking.model.UserAccount;
import com.hotel.booking.repository.NotificationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationService {
    private final NotificationRepository notifications;
    private final UserService userService;

    public NotificationService(NotificationRepository notifications, UserService userService) {
        this.notifications = notifications;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> list(String email) {
        UserAccount user = userService.requireByEmail(email);
        return notifications.findByRecipientIdOrderByCreatedAtDesc(user.getId()).stream().map(this::response).toList();
    }

    @Transactional
    public NotificationResponse markRead(String email, long id) {
        UserAccount user = userService.requireByEmail(email);
        Notification notification = notifications.findByIdAndRecipientId(id, user.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Notification not found"));
        notification.markRead();
        return response(notification);
    }

    @Transactional
    public void create(UserAccount recipient, String title, String message) {
        notifications.save(new Notification(recipient, title, message));
    }

    private NotificationResponse response(Notification notification) {
        return new NotificationResponse(notification.getId(), notification.getTitle(), notification.getMessage(),
                notification.isRead(), notification.getCreatedAt());
    }
}
