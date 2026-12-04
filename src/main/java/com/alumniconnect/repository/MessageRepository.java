package com.alumniconnect.repository;

import com.alumniconnect.entity.Message;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Long> {

    @Query("""
            select m from Message m
            where (m.sender.id = :a and m.receiver.id = :b) or (m.sender.id = :b and m.receiver.id = :a)
            order by m.sentAt asc
            """)
    List<Message> findConversation(@Param("a") Long a, @Param("b") Long b);

    @Query("""
            select m from Message m
            where m.sender.id = :userId or m.receiver.id = :userId
            order by m.sentAt desc
            """)
    List<Message> findAllInvolving(@Param("userId") Long userId);

    @Query("""
            select m from Message m
            where ((m.sender.id = :a and m.receiver.id = :b) or (m.sender.id = :b and m.receiver.id = :a))
              and m.sentAt > :after
            order by m.sentAt asc
            """)
    List<Message> findConversationAfter(@Param("a") Long a, @Param("b") Long b, @Param("after") LocalDateTime after);

    long countByReceiverIdAndReadStatusFalse(Long receiverId);

    long countBySenderIdAndReceiverIdAndReadStatusFalse(Long senderId, Long receiverId);

    @Modifying
    @Query("update Message m set m.readStatus = true where m.receiver.id = :userId and m.sender.id = :senderId and m.readStatus = false")
    int markConversationRead(@Param("userId") Long userId, @Param("senderId") Long senderId);

    @Modifying
    @Query("update Message m set m.readStatus = true where m.receiver.id = :userId and m.readStatus = false")
    int markAllRead(@Param("userId") Long userId);
}
