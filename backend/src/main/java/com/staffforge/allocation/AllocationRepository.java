package com.staffforge.allocation;

import com.staffforge.user.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface AllocationRepository extends JpaRepository<Allocation, Long> {
    List<Allocation> findByPositionId(Long positionId);

    @Query("SELECT a FROM Allocation a WHERE a.user.id = :userId")
    List<Allocation> findByUserId(@Param("userId") Long userId);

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
}
