package com.staffforge.allocation;

import com.staffforge.employee.EmployeeProfile;
import com.staffforge.employee.EmployeeProfileRepository;
import com.staffforge.project.SeniorityLevel;
import com.staffforge.user.Role;
import com.staffforge.user.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AllocationAvailabilityServiceTest {

    @Mock
    private AllocationRepository allocationRepository;

    @Mock
    private EmployeeProfileRepository employeeProfileRepository;

    @InjectMocks
    private AllocationAvailabilityService availabilityService;

    private final LocalDate start = LocalDate.of(2026, 1, 1);
    private final LocalDate end = LocalDate.of(2026, 12, 31);

    @Test
    void shouldCalculateRemainingCapacity() {
        EmployeeProfile profile = profile(1L, 100);
        when(employeeProfileRepository.findByUserId(1L)).thenReturn(Optional.of(profile));
        when(allocationRepository.getUtilizedCapacity(1L, start, end)).thenReturn(65);

        assertEquals(65, availabilityService.getUtilizedCapacity(1L, start, end));
        assertEquals(35, availabilityService.getAvailableCapacity(1L, start, end));
        assertTrue(availabilityService.canAllocate(1L, 30, start, end));
        assertFalse(availabilityService.canAllocate(1L, 40, start, end));
    }

    @Test
    void shouldIdentifyEngineerAtFullCapacity() {
        EmployeeProfile profile = profile(1L, 100);
        when(employeeProfileRepository.findByUserId(1L)).thenReturn(Optional.of(profile));
        when(allocationRepository.getUtilizedCapacity(1L, start, end)).thenReturn(100);

        assertTrue(availabilityService.isFullyAllocated(1L, start, end));
        assertFalse(availabilityService.canAllocate(1L, 1, start, end));
    }

    @Test
    void shouldStrictlyFilterOutFullyAllocatedEngineers() {
        EmployeeProfile available = profile(1L, 100);
        EmployeeProfile full = profile(2L, 100);

        when(employeeProfileRepository.findByUserId(1L)).thenReturn(Optional.of(available));
        when(employeeProfileRepository.findByUserId(2L)).thenReturn(Optional.of(full));
        when(allocationRepository.getUtilizedCapacity(1L, start, end)).thenReturn(40);
        when(allocationRepository.getUtilizedCapacity(2L, start, end)).thenReturn(100);

        List<EmployeeProfile> result = availabilityService.filterAvailableEngineers(
                List.of(available, full), start, end);

        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).getUser().getId());
    }

    @Test
    void shouldRejectInvalidAllocationPercentage() {
        assertThrows(IllegalArgumentException.class,
                () -> availabilityService.canAllocate(1L, 101, start, end));
        assertThrows(IllegalArgumentException.class,
                () -> availabilityService.canAllocate(1L, -1, start, end));
    }

    private EmployeeProfile profile(Long userId, int capacity) {
        User user = new User("engineer" + userId + "@staffforge.com", "password",
                "Engineer", "User", Role.EMPLOYEE);
        user.setId(userId);
        EmployeeProfile profile = new EmployeeProfile(
                user, "Engineer", "Engineering", SeniorityLevel.MID, capacity, null);
        return profile;
    }
}
