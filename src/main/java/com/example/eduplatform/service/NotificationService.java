package com.example.eduplatform.service;

import com.example.eduplatform.domain.Notification;
import com.example.eduplatform.domain.User;
import com.example.eduplatform.dto.NotificationDto;
import com.example.eduplatform.exception.ResourceNotFoundException;
import com.example.eduplatform.repository.NotificationRepository;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NotificationService {

    private final NotificationRepository notifications;
    private final EntityLookup lookup;

    /** Вызывается из других сервисов в рамках их транзакции. */
    @Transactional
    public void notify(User user, String message) {
        Notification notification = new Notification();
        notification.setUser(user);
        notification.setMessage(message);
        notification.setCreatedAt(LocalDateTime.now());
        notifications.save(notification);
    }

    public List<NotificationDto> forUser(Long userId) {
        lookup.user(userId);
        return notifications.findByUserIdOrderByIdDesc(userId).stream().map(NotificationDto::from).toList();
    }

    @Transactional
    public NotificationDto markRead(Long id) {
        Notification notification = notifications.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification", id));
        notification.setRead(true);
        return NotificationDto.from(notification);
    }
}
