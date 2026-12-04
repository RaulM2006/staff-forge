package com.staffforge.analytics;

import com.staffforge.allocation.AllocationRepository;
import com.staffforge.analytics.dto.AnalyticsSummaryDto;
import com.staffforge.analytics.dto.BenchCountDto;
import com.staffforge.analytics.dto.DemandedSkillDto;
import com.staffforge.analytics.dto.UtilizationRateDto;
import com.staffforge.employee.EmployeeProfile;
import com.staffforge.employee.EmployeeProfileRepository;
import com.staffforge.project.ProjectStatus;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class AnalyticsService {

    private static final int TOP_SKILLS_LIMIT = 5;

    private final EmployeeProfileRepository employeeProfileRepository;
    private final AllocationRepository allocationRepository;

    public AnalyticsService(
            EmployeeProfileRepository employeeProfileRepository,
            AllocationRepository allocationRepository
    ) {
        this.employeeProfileRepository = employeeProfileRepository;
        this.allocationRepository = allocationRepository;
    }

    public UtilizationRateDto getUtilizationRate() {
        return computeWorkforceMetrics(LocalDate.now()).utilization();
    }

    public BenchCountDto getBenchCount() {
        return computeWorkforceMetrics(LocalDate.now()).bench();
    }

    public List<DemandedSkillDto> getTopDemandedSkills() {
        return fetchTopDemandedSkills(LocalDate.now());
    }

    public AnalyticsSummaryDto getSummary() {
        LocalDate today = LocalDate.now();
        WorkforceMetrics metrics = computeWorkforceMetrics(today);
        List<DemandedSkillDto> topSkills = fetchTopDemandedSkills(today);
        return new AnalyticsSummaryDto(metrics.utilization(), metrics.bench(), topSkills);
    }

    private WorkforceMetrics computeWorkforceMetrics(LocalDate today) {
        List<EmployeeProfile> profiles = employeeProfileRepository.findAllEnabledWithUser();
        long totalEngineers = profiles.size();

        if (totalEngineers == 0) {
            return new WorkforceMetrics(
                    new UtilizationRateDto(0.0, 0, 0, 0, 0),
                    new BenchCountDto(0, 0, 0.0)
            );
        }

        Map<Long, Integer> activeAllocatedByUser = toUserSumMap(
                allocationRepository.findActiveAllocationSumsByProjectStatus(today, ProjectStatus.ACTIVE)
        );
        Map<Long, Integer> totalAllocatedByUser = toUserSumMap(
                allocationRepository.findTotalAllocationSumsByUser()
        );

        int totalActiveAllocated = 0;
        int totalBaselineCapacity = 0;
        long allocatedEngineers = 0;
        long benchEngineers = 0;

        for (EmployeeProfile profile : profiles) {
            Long userId = profile.getUser().getId();
            int activeAllocated = activeAllocatedByUser.getOrDefault(userId, 0);
            int allAllocated = totalAllocatedByUser.getOrDefault(userId, 0);
            int remainingCapacity = profile.getCapacityPercentage() != null ? profile.getCapacityPercentage() : 0;
            int baselineCapacity = remainingCapacity + allAllocated;

            totalActiveAllocated += activeAllocated;
            totalBaselineCapacity += baselineCapacity;

            if (activeAllocated > 0) {
                allocatedEngineers++;
            } else {
                benchEngineers++;
            }
        }

        double utilizationRate = totalBaselineCapacity > 0
                ? roundTwoDecimals((totalActiveAllocated * 100.0) / totalBaselineCapacity)
                : 0.0;

        double benchPercentage = roundTwoDecimals((benchEngineers * 100.0) / totalEngineers);

        return new WorkforceMetrics(
                new UtilizationRateDto(
                        utilizationRate,
                        totalActiveAllocated,
                        totalBaselineCapacity,
                        totalEngineers,
                        allocatedEngineers
                ),
                new BenchCountDto(benchEngineers, totalEngineers, benchPercentage)
        );
    }

    private List<DemandedSkillDto> fetchTopDemandedSkills(LocalDate today) {
        List<Object[]> rows = allocationRepository.findTopDemandedSkills(
                today,
                ProjectStatus.ACTIVE,
                PageRequest.of(0, TOP_SKILLS_LIMIT)
        );

        return rows.stream()
                .map(row -> new DemandedSkillDto(
                        ((Number) row[0]).longValue(),
                        (String) row[1],
                        (String) row[2],
                        ((Number) row[3]).longValue()
                ))
                .toList();
    }

    private Map<Long, Integer> toUserSumMap(List<Object[]> rows) {
        Map<Long, Integer> result = new HashMap<>();
        if (rows == null) {
            return result;
        }
        for (Object[] row : rows) {
            Long userId = ((Number) row[0]).longValue();
            int sum = row[1] != null ? ((Number) row[1]).intValue() : 0;
            result.put(userId, sum);
        }
        return result;
    }

    private double roundTwoDecimals(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private record WorkforceMetrics(UtilizationRateDto utilization, BenchCountDto bench) {}
}
