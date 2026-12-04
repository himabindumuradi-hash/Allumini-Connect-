package com.alumniconnect.repository;

import com.alumniconnect.entity.StudentProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface StudentProfileRepository extends JpaRepository<StudentProfile, Long> {

    Optional<StudentProfile> findByUserId(Long userId);

    @Query("""
            select s from StudentProfile s join fetch s.user u
            where lower(u.fullName) like lower(concat('%', :keyword, '%'))
               or lower(s.department) like lower(concat('%', :keyword, '%'))
               or lower(s.skills) like lower(concat('%', :keyword, '%'))
            order by u.fullName asc
            """)
    List<StudentProfile> search(@Param("keyword") String keyword);

    @Query("select s.department, count(s) from StudentProfile s where s.department is not null group by s.department order by count(s) desc")
    List<Object[]> countByDepartment();

    long countByGraduationYear(Integer graduationYear);
}
