package com.alumniconnect.repository;

import com.alumniconnect.entity.AlumniProfile;
import com.alumniconnect.entity.enums.AccountStatus;
import com.alumniconnect.entity.enums.VerificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AlumniProfileRepository extends JpaRepository<AlumniProfile, Long> {

    Optional<AlumniProfile> findByUserId(Long userId);

    List<AlumniProfile> findByMentoringAvailableTrue();

    List<AlumniProfile> findByVerificationStatusOrderByUserFullNameAsc(VerificationStatus status);

    long countByVerificationStatus(VerificationStatus status);

    @Query("""
            select a from AlumniProfile a join fetch a.user u
            where u.accountStatus = :activeStatus
              and (:keyword is null or lower(u.fullName) like lower(concat('%', :keyword, '%'))
                   or lower(a.currentCompany) like lower(concat('%', :keyword, '%'))
                   or lower(a.jobTitle) like lower(concat('%', :keyword, '%'))
                   or lower(a.skills) like lower(concat('%', :keyword, '%')))
              and (:department is null or a.department = :department)
              and (:graduationYear is null or a.graduationYear = :graduationYear)
              and (:company is null or lower(a.currentCompany) like lower(concat('%', :company, '%')))
              and (:skill is null or lower(a.skills) like lower(concat('%', :skill, '%')))
              and (:mentorsOnly = false or a.mentoringAvailable = true)
              and (:verifiedOnly = false or a.verificationStatus = com.alumniconnect.entity.enums.VerificationStatus.VERIFIED)
            order by u.fullName asc
            """)
    List<AlumniProfile> searchDirectory(@Param("keyword") String keyword,
                                        @Param("department") String department,
                                        @Param("graduationYear") Integer graduationYear,
                                        @Param("company") String company,
                                        @Param("skill") String skill,
                                        @Param("mentorsOnly") boolean mentorsOnly,
                                        @Param("verifiedOnly") boolean verifiedOnly,
                                        @Param("activeStatus") AccountStatus activeStatus);

    @Query("""
            select a from AlumniProfile a join fetch a.user u
            where a.mentoringAvailable = true and u.accountStatus = :activeStatus
            order by a.experienceYears desc
            """)
    List<AlumniProfile> findActiveMentors(@Param("activeStatus") AccountStatus activeStatus);

    @Query("select distinct a.department from AlumniProfile a where a.department is not null order by a.department")
    List<String> findDistinctDepartments();

    @Query("select distinct a.graduationYear from AlumniProfile a where a.graduationYear is not null order by a.graduationYear desc")
    List<Integer> findDistinctGraduationYears();

    @Query("select distinct a.currentCompany from AlumniProfile a where a.currentCompany is not null order by a.currentCompany")
    List<String> findDistinctCompanies();
}
