package com.staffforge.allocation;

import com.staffforge.employee.EmployeeProfile;
import com.staffforge.employee.EmployeeProfileRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

@Service
public class AllocationAvailabilityService {

    private final AllocationRepository allocationRepository;
    private final EmployeeProfileRepository employeeProfileRepository;

    public AllocationAvailabilityService(AllocationRepository allocationRepository,
                                         EmployeeProfileRepository employeeProfileRepository) {
        this.allocationRepository = allocationRepository;
        this.employeeProfileRepository = employeeProfileRepository;
    }

    public int getUtilizedCapacity(Long userId, LocalDate startDate, LocalDate endDate) {
        validateDateRange(startDate, endDate);
        Integer utilized = allocationRepository.getUtilizedCapacity(userId, startDate, endDate);
        return utilized != null ? utilized : 0;
    }

    public int getAvailableCapacity(Long userId, LocalDate startDate, LocalDate endDate) {
        Integer profileCapacity = employeeProfileRepository.findByUserId(userId)
                .map(EmployeeProfile::getCapacityPercentage)
                .orElse(100);
        if (profileCapacity == null) {
            profileCapacity = 100;
        }

        int available = profileCapacity - getUtilizedCapacity(userId, startDate, endDate);
        return Math.max(0, available);
    }

    public boolean isFullyAllocated(Long userId, LocalDate startDate, LocalDate endDate) {
        return getAvailableCapacity(userId, startDate, endDate) == 0;
    }

    public boolean canAllocate(Long userId, int allocationPercentage,
                               LocalDate startDate, LocalDate endDate) {
        if (allocationPercentage < 0 || allocationPercentage > 100) {
            throw new IllegalArgumentException("Allocation percentage must be between 0 and 100");
        }
        return getAvailableCapacity(userId, startDate, endDate) >= allocationPercentage;
    }

    public List<EmployeeProfile> filterAvailableEngineers(List<EmployeeProfile> engineers,
                                                          LocalDate startDate,
                                                          LocalDate endDate) {
        return engineers.stream()
                .filter(engineer -> engineer.getUser() != null)
                .filter(engineer -> !isFullyAllocated(engineer.getUser().getId(), startDate, endDate))
                .toList();
    }

    public List<EmployeeProfile> sortByAvailableCapacity(List<EmployeeProfile> engineers,
                                                         LocalDate startDate,
                                                         LocalDate endDate) {
        return engineers.stream()
                .filter(engineer -> engineer.getUser() != null)
                .filter(engineer -> !isFullyAllocated(engineer.getUser().getId(), startDate, endDate))
                .sorted(Comparator.comparingInt((EmployeeProfile engineer) ->
                                getAvailableCapacity(engineer.getUser().getId(), startDate, endDate))
                        .reversed())
                .toList();
    }

    private void validateDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException("Allocation date range is required");
        }
        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("End date must not be before start date");
        }
    }
}
