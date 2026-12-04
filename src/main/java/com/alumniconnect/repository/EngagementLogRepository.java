package com.alumniconnect.repository;

import com.alumniconnect.entity.EngagementLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface EngagementLogRepository extends JpaRepository<EngagementLog, Long> {

    List<EngagementLog> findTop25ByOrderByCreatedAtDesc();

    List<EngagementLog> findByUserIdOrderByCreatedAtDesc(Long userId);

    long countByCreatedAtAfter(LocalDateTime time);

    @Query("select l.activityType, count(l) from EngagementLog l group by l.activityType order by count(l) desc")
    List<Object[]> countByActivityType();

    @Query("select l from EngagementLog l where l.user.id = :userId order by l.createdAt desc")
    List<EngagementLog> findRecentForUser(@Param("userId") Long userId);
}
