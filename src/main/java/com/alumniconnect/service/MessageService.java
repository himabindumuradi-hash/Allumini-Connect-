package com.alumniconnect.service;

import com.alumniconnect.dto.ConversationSummary;
import com.alumniconnect.entity.Connection;
import com.alumniconnect.entity.Message;
import com.alumniconnect.entity.User;
import com.alumniconnect.entity.enums.NotificationType;
import com.alumniconnect.exception.BusinessException;
import com.alumniconnect.exception.ResourceNotFoundException;
import com.alumniconnect.repository.ConnectionRepository;
import com.alumniconnect.repository.MessageRepository;
import com.alumniconnect.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MessageService {

    private final MessageRepository messageRepository;
    private final ConnectionRepository connectionRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final EngagementService engagementService;

    @Transactional(readOnly = true)
    public List<ConversationSummary> conversations(Long userId) {
        Map<Long, ConversationSummary> summaries = new LinkedHashMap<>();

        for (Message message : messageRepository.findAllInvolving(userId)) {
            User other = message.getSender().getId().equals(userId) ? message.getReceiver() : message.getSender();
            ConversationSummary existing = summaries.get(other.getId());
            if (existing == null) {
                summaries.put(other.getId(), new ConversationSummary(
                        other,
                        message.getMessageContent(),
                        message.getSentAt(),
                        message.getReceiver().getId().equals(userId) && !message.isReadStatus() ? 1 : 0,
                        connectionRepository.findAcceptedBetween(userId, other.getId()).isPresent()));
            } else {
                if (message.getReceiver().getId().equals(userId) && !message.isReadStatus()) {
                    existing.setUnreadCount(existing.getUnreadCount() + 1);
                }
            }
        }

        for (Connection connection : connectionRepository.findAcceptedForUser(userId)) {
            User other = connection.getSender().getId().equals(userId) ? connection.getReceiver() : connection.getSender();
            summaries.computeIfAbsent(other.getId(), id ->
                    new ConversationSummary(other, null, connection.getCreatedAt(), 0, true));
        }

        return summaries.values().stream()
                .sorted(Comparator.comparing(ConversationSummary::getLastMessageAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    @Transactional
    public List<Message> openConversation(Long currentUserId, Long otherUserId) {
        requireConnected(currentUserId, otherUserId);
        messageRepository.markConversationRead(currentUserId, otherUserId);
        return messageRepository.findConversation(currentUserId, otherUserId);
    }

    @Transactional(readOnly = true)
    public List<Message> conversationReadOnly(Long currentUserId, Long otherUserId) {
        requireConnected(currentUserId, otherUserId);
        return messageRepository.findConversation(currentUserId, otherUserId);
    }

    @Transactional
    public Message send(User sender, Long receiverId, String content) {
        requireConnected(sender.getId(), receiverId);
        if (content == null || content.isBlank()) {
            throw new BusinessException("Message cannot be empty.");
        }
        User receiver = userRepository.findById(receiverId)
                .orElseThrow(() -> new ResourceNotFoundException("Recipient not found."));
        Message message = Message.builder()
                .sender(sender)
                .receiver(receiver)
                .messageContent(content.trim())
                .readStatus(false)
                .build();
        messageRepository.save(message);
        notificationService.notify(receiver,
                "New message from " + sender.getFullName() + ".",
                NotificationType.MESSAGE, "/messages/" + sender.getId());
        engagementService.log(sender, "MESSAGE", sender.getFullName() + " sent a message to " + receiver.getFullName());
        return message;
    }

    @Transactional(readOnly = true)
    public long unreadCount(Long userId) {
        return messageRepository.countByReceiverIdAndReadStatusFalse(userId);
    }

    @Transactional(readOnly = true)
    public long unreadFrom(Long userId, Long senderId) {
        return messageRepository.countBySenderIdAndReceiverIdAndReadStatusFalse(senderId, userId);
    }

    public void requireConnected(Long a, Long b) {
        if (a.equals(b)) {
            throw new BusinessException("You cannot message yourself.");
        }
        boolean connected = connectionRepository.findAcceptedBetween(a, b).isPresent();
        if (!connected) {
            throw new BusinessException("Messaging is available only between accepted connections.");
        }
    }

    @Transactional
    public void markAllRead(Long userId) {
        messageRepository.markAllRead(userId);
    }

    @Transactional
    public List<Message> pollConversation(Long currentUserId, Long otherUserId, LocalDateTime after) {
        requireConnected(currentUserId, otherUserId);
        messageRepository.markConversationRead(currentUserId, otherUserId);
        if (after == null) {
            return messageRepository.findConversation(currentUserId, otherUserId);
        }
        return messageRepository.findConversationAfter(currentUserId, otherUserId, after);
    }

    @Transactional(readOnly = true)
    public List<User> messageableUsers(Long userId) {
        return connectionRepository.findAcceptedForUser(userId).stream()
                .map(c -> c.getSender().getId().equals(userId) ? c.getReceiver() : c.getSender())
                .collect(Collectors.toList());
    }
}
