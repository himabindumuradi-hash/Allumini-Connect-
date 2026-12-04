package com.alumniconnect.repository;

import com.alumniconnect.entity.Post;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PostRepository extends JpaRepository<Post, Long> {

    List<Post> findAllByOrderByCreatedAtDesc();

    List<Post> findByUserIdOrderByCreatedAtDesc(Long userId);

    @Query("""
            select p from Post p
            where lower(p.content) like lower(concat('%', :keyword, '%'))
               or lower(p.user.fullName) like lower(concat('%', :keyword, '%'))
            order by p.createdAt desc
            """)
    List<Post> search(@Param("keyword") String keyword);

    long countByUserId(Long userId);
}
