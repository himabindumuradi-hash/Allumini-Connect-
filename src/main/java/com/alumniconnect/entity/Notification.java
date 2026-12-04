package com.alumniconnect.entity;

import com.alumniconnect.entity.enums.NotificationType;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "notifications", indexes = {
        @Index(name = "idx_notification_user_read", columnList = "user_id,is_read"),
        @Index(name = "idx_notification_created", columnList = "created_at")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "notification_message", nullable = false, length = 500)
    private String notificationMessage;

    @Enumerated(EnumType.STRING)
    @Column(name = "notification_type", nullable = false, length = 20)
    private NotificationType notificationType;

    @Column(name = "is_read", nullable = false)
    private boolean read;

    @Column(length = 255)
    private String link;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    @Transient
    public String getIcon() {
        if (notificationType == null) {
            return "bi-bell";
        }
        return switch (notificationType) {
            case CONNECTION -> "bi-person-plus";
            case MENTORSHIP -> "bi-mortarboard";
            case MESSAGE -> "bi-chat-dots";
            case EVENT -> "bi-calendar-event";
            case JOB -> "bi-briefcase";
            case SYSTEM -> "bi-stars";
        };
    }

    @Transient
    public String getTypeLabel() {
        return notificationType == null ? "Update" : switch (notificationType) {
            case CONNECTION -> "Connection";
            case MENTORSHIP -> "Mentorship";
            case MESSAGE -> "Message";
            case EVENT -> "Event";
            case JOB -> "Opportunity";
            case SYSTEM -> "Platform";
        };
    }
}
