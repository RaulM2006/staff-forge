package com.staffforge.allocation;

import com.staffforge.project.ProjectStatus;
import com.staffforge.user.User;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface AllocationRepository extends JpaRepository<Allocation, Long> {
    List<Allocation> findByPositionId(Long positionId);

    @Query("SELECT a FROM Allocation a WHERE a.user.id = :userId")
    List<Allocation> findByUserId(@Param("userId") Long userId);

    @Query("""
            SELECT a FROM Allocation a
            JOIN FETCH a.position pos
            JOIN FETCH pos.project proj
            LEFT JOIN FETCH proj.projectManager pm
            WHERE a.user.id = :userId
            ORDER BY a.startDate DESC, a.id DESC
            """)
    List<Allocation> findByUserIdWithProjectAndManager(@Param("userId") Long userId);

    @Query("""
            SELECT a FROM Allocation a
            JOIN FETCH a.user u
            LEFT JOIN FETCH u.employeeProfile ep
            JOIN FETCH a.position pos
            JOIN FETCH pos.project proj
            LEFT JOIN FETCH proj.projectManager pm
            ORDER BY a.startDate DESC, a.id DESC
            """)
    List<Allocation> findAllWithDetails();

    List<Allocation> findByUser(User user);

    List<Allocation> findByPositionProjectId(Long projectId);

    @Query("SELECT a FROM Allocation a WHERE a.user.id = :userId AND ((a.startDate <= :endDate AND a.endDate >= :startDate) OR (a.startDate >= :startDate AND a.endDate <= :endDate))")
    List<Allocation> findByUserIdAndDateRange(@Param("userId") Long userId, @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    @Query("SELECT a FROM Allocation a WHERE a.user.id = :userId " +
           "AND a.startDate <= :endDate " +
           "AND (a.endDate IS NULL OR a.endDate >= :startDate)")
    List<Allocation> findOverlappingAllocations(
            @Param("userId") Long userId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);

    @Query("SELECT COALESCE(SUM(a.allocationPercentage), 0) FROM Allocation a " +
           "WHERE a.user.id = :userId " +
           "AND a.startDate <= :endDate " +
           "AND (a.endDate IS NULL OR a.endDate >= :startDate)")
    Integer getUtilizedCapacity(
            @Param("userId") Long userId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);

    @Query("SELECT COUNT(a) > 0 FROM Allocation a WHERE a.position.id = :positionId AND a.user.id = :userId")
    boolean existsByPositionIdAndUserId(@Param("positionId") Long positionId, @Param("userId") Long userId);

    @Query("""
            SELECT a.user.id, SUM(a.allocationPercentage)
            FROM Allocation a
            WHERE a.position.project.status = :status
              AND a.startDate <= :today
              AND (a.endDate IS NULL OR a.endDate >= :today)
            GROUP BY a.user.id
            """)
    List<Object[]> findActiveAllocationSumsByProjectStatus(
            @Param("today") LocalDate today,
            @Param("status") ProjectStatus status
    );

    @Query("SELECT a.user.id, SUM(a.allocationPercentage) FROM Allocation a GROUP BY a.user.id")
    List<Object[]> findTotalAllocationSumsByUser();

    @Query("""
            SELECT s.id, s.name, s.category, COUNT(DISTINCT a.id)
            FROM Allocation a
            JOIN a.position p
            JOIN p.project pr
            JOIN a.user u
            JOIN u.employeeProfile ep
            JOIN ep.employeeSkills es
            JOIN es.skill s
            WHERE pr.status = :status
              AND u.enabled = true
              AND a.startDate <= :today
              AND (a.endDate IS NULL OR a.endDate >= :today)
            GROUP BY s.id, s.name, s.category
            ORDER BY COUNT(DISTINCT a.id) DESC, s.name ASC
            """)
    List<Object[]> findTopDemandedSkills(
            @Param("today") LocalDate today,
            @Param("status") ProjectStatus status,
            Pageable pageable
    );
}
