package com.alumniconnect.repository;

import com.alumniconnect.entity.User;
import com.alumniconnect.entity.enums.AccountStatus;
import com.alumniconnect.entity.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    long countByRole(Role role);

    long countByAccountStatus(AccountStatus status);

    List<User> findAllByOrderByCreatedAtDesc();

    List<User> findByRoleOrderByFullNameAsc(Role role);

    @Query("""
            select u from User u
            where (:role is null or u.role = :role)
              and (:status is null or u.accountStatus = :status)
              and (:keyword is null or lower(u.fullName) like lower(concat('%', :keyword, '%'))
                   or lower(u.email) like lower(concat('%', :keyword, '%')))
            order by u.createdAt desc
            """)
    List<User> search(@Param("keyword") String keyword,
                      @Param("role") Role role,
                      @Param("status") AccountStatus status);

    @Query("select u from User u where u.role = :role and u.accountStatus = com.alumniconnect.entity.enums.AccountStatus.ACTIVE order by u.fullName asc")
    List<User> findActiveByRole(@Param("role") Role role);

    long countByCreatedAtAfter(java.time.LocalDateTime time);
}
