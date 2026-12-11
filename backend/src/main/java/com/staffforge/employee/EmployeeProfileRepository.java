package com.staffforge.employee;

import com.staffforge.project.SeniorityLevel;
import com.staffforge.user.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface EmployeeProfileRepository extends JpaRepository<EmployeeProfile, Long> {
    Optional<EmployeeProfile> findByUserId(Long userId);

    Optional<EmployeeProfile> findByUser(User user);

    List<EmployeeProfile> findByDepartment(String department);

    List<EmployeeProfile> findBySeniorityLevel(SeniorityLevel seniorityLevel);

    @Query("SELECT ep FROM EmployeeProfile ep JOIN FETCH ep.user u WHERE u.enabled = true")
    List<EmployeeProfile> findAllEnabledWithUser();

    @Query("""
            SELECT ep FROM EmployeeProfile ep
            JOIN FETCH ep.user u
            LEFT JOIN FETCH ep.employeeSkills es
            LEFT JOIN FETCH es.skill
            WHERE u.enabled = true
            """)
    List<EmployeeProfile> findAllEnabledWithUserAndSkills();
}
