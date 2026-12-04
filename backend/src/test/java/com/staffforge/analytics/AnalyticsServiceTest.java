package com.staffforge.analytics;

import com.staffforge.allocation.AllocationRepository;
import com.staffforge.analytics.dto.AnalyticsSummaryDto;
import com.staffforge.analytics.dto.BenchCountDto;
import com.staffforge.analytics.dto.DemandedSkillDto;
import com.staffforge.analytics.dto.UtilizationRateDto;
import com.staffforge.employee.EmployeeProfile;
import com.staffforge.employee.EmployeeProfileRepository;
import com.staffforge.project.ProjectStatus;
import com.staffforge.project.SeniorityLevel;
import com.staffforge.user.Role;
import com.staffforge.user.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnalyticsServiceTest {

    @Mock
    private EmployeeProfileRepository employeeProfileRepository;

    @Mock
    private AllocationRepository allocationRepository;

    @InjectMocks
    private AnalyticsService analyticsService;

    @Test
    @DisplayName("Should return zeros when there are no enabled employee profiles")
    void shouldHandleEmptyWorkforce() {
        when(employeeProfileRepository.findAllEnabledWithUser()).thenReturn(Collections.emptyList());
        when(allocationRepository.findTopDemandedSkills(any(LocalDate.class), eq(ProjectStatus.ACTIVE), any(Pageable.class)))
                .thenReturn(Collections.emptyList());

        AnalyticsSummaryDto summary = analyticsService.getSummary();

        assertEquals(0.0, summary.utilization().utilizationRate());
        assertEquals(0, summary.utilization().totalEngineers());
        assertEquals(0, summary.bench().benchCount());
        assertEquals(0.0, summary.bench().benchPercentage());
        assertTrue(summary.topDemandedSkills().isEmpty());
    }

    @Test
    @DisplayName("Should compute utilization rate and bench count using reconstructed baseline capacity")
    void shouldComputeUtilizationAndBenchAccurately() {
        User u1 = new User("a@staffforge.com", "pwd", "A", "One", Role.EMPLOYEE);
        u1.setId(1L);
        EmployeeProfile p1 = new EmployeeProfile(u1, "Backend Dev", "Eng", SeniorityLevel.SENIOR, 40, null); // 60% allocated, 40% remaining -> 100% baseline

        User u2 = new User("b@staffforge.com", "pwd", "B", "Two", Role.EMPLOYEE);
        u2.setId(2L);
        EmployeeProfile p2 = new EmployeeProfile(u2, "Frontend Dev", "Eng", SeniorityLevel.MID, 100, null); // 0% allocated (bench) -> 100% baseline

        User u3 = new User("c@staffforge.com", "pwd", "C", "Three", Role.EMPLOYEE);
        u3.setId(3L);
        EmployeeProfile p3 = new EmployeeProfile(u3, "Part-time Dev", "Eng", SeniorityLevel.JUNIOR, 40, null); // 40% allocated, 40% remaining -> 80% baseline

        when(employeeProfileRepository.findAllEnabledWithUser()).thenReturn(List.of(p1, p2, p3));
        when(allocationRepository.findActiveAllocationSumsByProjectStatus(any(LocalDate.class), eq(ProjectStatus.ACTIVE)))
                .thenReturn(List.of(new Object[]{1L, 60L}, new Object[]{3L, 40L}));
        when(allocationRepository.findTotalAllocationSumsByUser())
                .thenReturn(List.of(new Object[]{1L, 60L}, new Object[]{3L, 40L}));

        UtilizationRateDto utilization = analyticsService.getUtilizationRate();
        BenchCountDto bench = analyticsService.getBenchCount();

        // Total active allocated = 100, Total baseline capacity = 100 + 100 + 80 = 280 -> 35.71%
        assertEquals(35.71, utilization.utilizationRate());
        assertEquals(100, utilization.totalAllocatedPercentage());
        assertEquals(280, utilization.totalCapacityPercentage());
        assertEquals(3, utilization.totalEngineers());
        assertEquals(2, utilization.allocatedEngineers());

        assertEquals(1, bench.benchCount());
        assertEquals(3, bench.totalEngineers());
        assertEquals(33.33, bench.benchPercentage());
    }

    @Test
    @DisplayName("Should map top demanded skills from repository rows")
    void shouldReturnTopDemandedSkills() {
        List<Object[]> rows = List.of(
                new Object[]{10L, "Java", "Backend", 5L},
                new Object[]{11L, "Angular", "Frontend", 3L}
        );

        when(allocationRepository.findTopDemandedSkills(any(LocalDate.class), eq(ProjectStatus.ACTIVE), any(Pageable.class)))
                .thenReturn(rows);

        List<DemandedSkillDto> result = analyticsService.getTopDemandedSkills();

        assertEquals(2, result.size());
        assertEquals("Java", result.get(0).skillName());
        assertEquals(5L, result.get(0).demandCount());
        assertEquals("Angular", result.get(1).skillName());
        assertEquals(3L, result.get(1).demandCount());
    }
}
