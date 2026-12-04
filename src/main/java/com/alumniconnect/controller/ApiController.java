package com.alumniconnect.controller;

import com.alumniconnect.entity.Message;
import com.alumniconnect.entity.Notification;
import com.alumniconnect.entity.User;
import com.alumniconnect.exception.BusinessException;
import com.alumniconnect.security.UserPrincipal;
import com.alumniconnect.service.MessageService;
import com.alumniconnect.service.NotificationService;
import com.alumniconnect.service.PostService;
import com.alumniconnect.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ApiController {

    private final NotificationService notificationService;
    private final MessageService messageService;
    private final PostService postService;
    private final UserService userService;

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of("status", "UP", "application", "AlumniConnect");
    }

    @GetMapping("/notifications/unread")
    public Map<String, Object> unreadNotifications(@AuthenticationPrincipal UserPrincipal principal) {
        List<Notification> notifications = notificationService.latestForUser(principal.getId());
        List<Map<String, Object>> items = notifications.stream().map(n -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", n.getId());
            map.put("message", n.getNotificationMessage());
            map.put("type", n.getNotificationType().name());
            map.put("read", n.isRead());
            map.put("link", n.getLink());
            map.put("createdAt", n.getCreatedAt().toString());
            return map;
        }).toList();
        return Map.of("count", notificationService.unreadCount(principal.getId()), "notifications", items);
    }

    @GetMapping("/messages/{userId}")
    public ResponseEntity<?> conversation(@PathVariable Long userId,
                                          @RequestParam(required = false)
                                          @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime after,
                                          @AuthenticationPrincipal UserPrincipal principal) {
        try {
            List<Message> messages = messageService.pollConversation(principal.getId(), userId, after);
            List<Map<String, Object>> items = messages.stream().map(m -> {
                Map<String, Object> map = new LinkedHashMap<>();
                map.put("id", m.getId());
                map.put("senderId", m.getSender().getId());
                map.put("senderName", m.getSender().getFullName());
                map.put("content", m.getMessageContent());
                map.put("sentAt", m.getSentAt().toString());
                map.put("read", m.isReadStatus());
                return map;
            }).toList();
            return ResponseEntity.ok(Map.of("messages", items));
        } catch (BusinessException ex) {
            return ResponseEntity.status(403).body(Map.of("error", ex.getMessage()));
        }
    }

    @PostMapping("/posts/{id}/like")
    public ResponseEntity<?> like(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal principal) {
        try {
            User current = userService.getById(principal.getId());
            PostService.LikeResult result = postService.toggleLike(current, id);
            return ResponseEntity.ok(Map.of("liked", result.liked(), "count", result.count()));
        } catch (BusinessException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    @GetMapping("/me/summary")
    public Map<String, Object> summary(@AuthenticationPrincipal UserPrincipal principal) {
        User user = userService.getById(principal.getId());
        return Map.of(
                "id", user.getId(),
                "fullName", user.getFullName(),
                "role", user.getRole().name(),
                "unreadNotifications", notificationService.unreadCount(user.getId()),
                "unreadMessages", messageService.unreadCount(user.getId())
        );
    }
}
