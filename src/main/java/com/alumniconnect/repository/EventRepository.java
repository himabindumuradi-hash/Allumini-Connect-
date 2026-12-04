package com.alumniconnect.repository;

import com.alumniconnect.entity.Event;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface EventRepository extends JpaRepository<Event, Long> {

    List<Event> findAllByOrderByEventDateDesc();

    List<Event> findByEventDateAfterAndActiveTrueOrderByEventDateAsc(LocalDateTime now);

    List<Event> findByEventDateBeforeOrderByEventDateDesc(LocalDateTime now);

    List<Event> findTop3ByEventDateAfterAndActiveTrueOrderByEventDateAsc(LocalDateTime now);

    long countByEventDateAfter(LocalDateTime now);

    @Query("""
            select e from Event e
            where (:keyword is null or lower(e.title) like lower(concat('%', :keyword, '%'))
                   or lower(e.location) like lower(concat('%', :keyword, '%'))
                   or lower(e.description) like lower(concat('%', :keyword, '%')))
            order by e.eventDate desc
            """)
    List<Event> search(@Param("keyword") String keyword);
}
