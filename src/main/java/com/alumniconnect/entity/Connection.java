package com.alumniconnect.entity;

import com.alumniconnect.entity.enums.ConnectionStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "connections",
        uniqueConstraints = @UniqueConstraint(name = "uk_connection_pair", columnNames = {"sender_id", "receiver_id"}),
        indexes = {
                @Index(name = "idx_connection_receiver_status", columnList = "receiver_id,status"),
                @Index(name = "idx_connection_sender_status", columnList = "sender_id,status")
        })
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Connection {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sender_id", nullable = false)
    private User sender;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "receiver_id", nullable = false)
    private User receiver;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ConnectionStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "responded_at")
    private LocalDateTime respondedAt;

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
        if (status == null) {
            status = ConnectionStatus.PENDING;
        }
    }

    @Transient
    public User getOtherUser(Long currentUserId) {
        return sender.getId().equals(currentUserId) ? receiver : sender;
    }
}
