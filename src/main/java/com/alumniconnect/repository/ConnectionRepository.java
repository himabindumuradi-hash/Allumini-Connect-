package com.alumniconnect.repository;

import com.alumniconnect.entity.Connection;
import com.alumniconnect.entity.enums.ConnectionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ConnectionRepository extends JpaRepository<Connection, Long> {

    Optional<Connection> findBySenderIdAndReceiverId(Long senderId, Long receiverId);

    List<Connection> findByReceiverIdAndStatusOrderByCreatedAtDesc(Long receiverId, ConnectionStatus status);

    List<Connection> findBySenderIdAndStatusOrderByCreatedAtDesc(Long senderId, ConnectionStatus status);

    List<Connection> findByReceiverIdOrderByCreatedAtDesc(Long receiverId);

    long countByStatus(ConnectionStatus status);

    @Query("""
            select c from Connection c
            where c.status = com.alumniconnect.entity.enums.ConnectionStatus.ACCEPTED
              and (c.sender.id = :userId or c.receiver.id = :userId)
            order by c.createdAt desc
            """)
    List<Connection> findAcceptedForUser(@Param("userId") Long userId);

    @Query("""
            select count(c) from Connection c
            where c.status = com.alumniconnect.entity.enums.ConnectionStatus.ACCEPTED
              and (c.sender.id = :userId or c.receiver.id = :userId)
            """)
    long countAcceptedForUser(@Param("userId") Long userId);

    @Query("""
            select count(c) from Connection c
            where c.status = com.alumniconnect.entity.enums.ConnectionStatus.PENDING
              and c.receiver.id = :userId
            """)
    long countPendingForUser(@Param("userId") Long userId);

    @Query("""
            select case when count(c) > 0 then true else false end from Connection c
            where ((c.sender.id = :a and c.receiver.id = :b) or (c.sender.id = :b and c.receiver.id = :a))
              and c.status in (com.alumniconnect.entity.enums.ConnectionStatus.PENDING,
                               com.alumniconnect.entity.enums.ConnectionStatus.ACCEPTED)
            """)
    boolean existsActiveBetween(@Param("a") Long a, @Param("b") Long b);

    @Query("""
            select c from Connection c
            where ((c.sender.id = :a and c.receiver.id = :b) or (c.sender.id = :b and c.receiver.id = :a))
              and c.status = com.alumniconnect.entity.enums.ConnectionStatus.ACCEPTED
            """)
    Optional<Connection> findAcceptedBetween(@Param("a") Long a, @Param("b") Long b);
}
