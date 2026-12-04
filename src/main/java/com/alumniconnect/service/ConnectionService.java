package com.alumniconnect.service;

import com.alumniconnect.entity.Connection;
import com.alumniconnect.entity.User;
import com.alumniconnect.entity.enums.ConnectionStatus;
import com.alumniconnect.entity.enums.NotificationType;
import com.alumniconnect.entity.enums.Role;
import com.alumniconnect.exception.BusinessException;
import com.alumniconnect.exception.ResourceNotFoundException;
import com.alumniconnect.repository.ConnectionRepository;
import com.alumniconnect.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ConnectionService {

    private final ConnectionRepository connectionRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final EngagementService engagementService;

    @Transactional
    public Connection sendRequest(User sender, Long receiverId) {
        if (sender.getId().equals(receiverId)) {
            throw new BusinessException("You cannot send a connection request to yourself.");
        }
        User receiver = userRepository.findById(receiverId)
                .orElseThrow(() -> new ResourceNotFoundException("That user could not be found."));
        if (receiver.getRole() == Role.ADMIN) {
            throw new BusinessException("Administrator accounts do not accept connection requests.");
        }

        Connection existing = connectionRepository.findBySenderIdAndReceiverId(sender.getId(), receiverId)
                .orElse(connectionRepository.findBySenderIdAndReceiverId(receiverId, sender.getId()).orElse(null));
        if (existing != null) {
            if (existing.getStatus() == ConnectionStatus.ACCEPTED) {
                throw new BusinessException("You are already connected with " + receiver.getFullName() + ".");
            }
            if (existing.getStatus() == ConnectionStatus.PENDING) {
                throw new BusinessException("A connection request between you and " + receiver.getFullName() + " is already pending.");
            }
            existing.setSender(sender);
            existing.setReceiver(receiver);
            existing.setStatus(ConnectionStatus.PENDING);
            existing.setRespondedAt(null);
            existing.setCreatedAt(LocalDateTime.now());
            connectionRepository.save(existing);
            notifyRequest(sender, receiver);
            return existing;
        }

        Connection connection = Connection.builder()
                .sender(sender)
                .receiver(receiver)
                .status(ConnectionStatus.PENDING)
                .build();
        connectionRepository.save(connection);
        notifyRequest(sender, receiver);
        engagementService.log(sender, "CONNECTION",
                sender.getFullName() + " sent a connection request to " + receiver.getFullName());
        return connection;
    }

    private void notifyRequest(User sender, User receiver) {
        notificationService.notify(receiver,
                sender.getFullName() + " sent you a connection request.",
                NotificationType.CONNECTION, "/connections");
    }

    @Transactional
    public void accept(Long connectionId, User currentUser) {
        Connection connection = requireReceivedRequest(connectionId, currentUser);
        connection.setStatus(ConnectionStatus.ACCEPTED);
        connection.setRespondedAt(LocalDateTime.now());
        connectionRepository.save(connection);
        notificationService.notify(connection.getSender(),
                currentUser.getFullName() + " accepted your connection request. You can now message each other.",
                NotificationType.CONNECTION, "/connections");
        engagementService.log(currentUser, "CONNECTION",
                currentUser.getFullName() + " connected with " + connection.getSender().getFullName());
    }

    @Transactional
    public void reject(Long connectionId, User currentUser) {
        Connection connection = requireReceivedRequest(connectionId, currentUser);
        connection.setStatus(ConnectionStatus.REJECTED);
        connection.setRespondedAt(LocalDateTime.now());
        connectionRepository.save(connection);
    }

    @Transactional
    public void remove(Long connectionId, User currentUser) {
        Connection connection = connectionRepository.findById(connectionId)
                .orElseThrow(() -> new ResourceNotFoundException("Connection not found."));
        if (!connection.getSender().getId().equals(currentUser.getId())
                && !connection.getReceiver().getId().equals(currentUser.getId())) {
            throw new BusinessException("You are not allowed to modify this connection.");
        }
        connectionRepository.delete(connection);
        engagementService.log(currentUser, "CONNECTION", currentUser.getFullName() + " removed a connection");
    }

    private Connection requireReceivedRequest(Long connectionId, User currentUser) {
        Connection connection = connectionRepository.findById(connectionId)
                .orElseThrow(() -> new ResourceNotFoundException("Connection request not found."));
        if (!connection.getReceiver().getId().equals(currentUser.getId())) {
            throw new BusinessException("You can only respond to requests sent to you.");
        }
        if (connection.getStatus() != ConnectionStatus.PENDING) {
            throw new BusinessException("This connection request has already been handled.");
        }
        return connection;
    }

    @Transactional(readOnly = true)
    public List<Connection> pendingReceived(Long userId) {
        return connectionRepository.findByReceiverIdAndStatusOrderByCreatedAtDesc(userId, ConnectionStatus.PENDING);
    }

    @Transactional(readOnly = true)
    public List<Connection> pendingSent(Long userId) {
        return connectionRepository.findBySenderIdAndStatusOrderByCreatedAtDesc(userId, ConnectionStatus.PENDING);
    }

    @Transactional(readOnly = true)
    public List<Connection> accepted(Long userId) {
        return connectionRepository.findAcceptedForUser(userId);
    }

    @Transactional(readOnly = true)
    public long acceptedCount(Long userId) {
        return connectionRepository.countAcceptedForUser(userId);
    }

    @Transactional(readOnly = true)
    public long pendingCount(Long userId) {
        return connectionRepository.countPendingForUser(userId);
    }

    @Transactional(readOnly = true)
    public boolean connected(Long a, Long b) {
        return connectionRepository.findAcceptedBetween(a, b).isPresent();
    }

    @Transactional(readOnly = true)
    public String statusBetween(Long currentUserId, Long otherUserId) {
        return connectionRepository.findBySenderIdAndReceiverId(currentUserId, otherUserId)
                .or(() -> connectionRepository.findBySenderIdAndReceiverId(otherUserId, currentUserId))
                .map(c -> {
                    if (c.getStatus() == ConnectionStatus.PENDING) {
                        return c.getSender().getId().equals(currentUserId) ? "PENDING_SENT" : "PENDING_RECEIVED";
                    }
                    return c.getStatus().name();
                })
                .orElse("NONE");
    }

    @Transactional(readOnly = true)
    public List<User> connectedUsers(Long userId) {
        return accepted(userId).stream()
                .map(c -> c.getSender().getId().equals(userId) ? c.getReceiver() : c.getSender())
                .toList();
    }
}
