package com.staffforge.allocation;

import com.staffforge.allocation.dto.AllocationResponseDto;
import com.staffforge.allocation.dto.CreateAllocationRequestDto;
import com.staffforge.allocation.exception.DuplicateAllocationException;
import com.staffforge.allocation.exception.InsufficientCapacityException;
import com.staffforge.allocation.exception.InvalidAllocationDateException;
import com.staffforge.allocation.exception.PositionNotFoundException;
import com.staffforge.auth.exception.UserNotFoundException;
import com.staffforge.employee.EmployeeProfile;
import com.staffforge.employee.EmployeeProfileRepository;
import com.staffforge.profile.exception.ProfileNotFoundException;
import com.staffforge.project.Project;
import com.staffforge.project.ProjectPosition;
import com.staffforge.project.ProjectPositionRepository;
import com.staffforge.project.SeniorityLevel;
import com.staffforge.user.Role;
import com.staffforge.user.User;
import com.staffforge.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AllocationServiceTest {

    @Mock
    private AllocationRepository allocationRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private EmployeeProfileRepository employeeProfileRepository;

    @Mock
    private ProjectPositionRepository projectPositionRepository;

    @InjectMocks
    private AllocationService allocationService;

    private User employee;
    private EmployeeProfile profile;
    private ProjectPosition position;

    @BeforeEach
    void setUp() {
        employee = new User("emp@staffforge.com", "pwd", "Radu", "Ionescu", Role.EMPLOYEE);
        employee.setId(3L);

        profile = new EmployeeProfile(employee, "Backend Developer", "Engineering", SeniorityLevel.MID, 100, "Bio");
        profile.setId(30L);

        Project project = new Project();
        project.setId(10L);
        project.setName("StaffForge Core");

        position = new ProjectPosition(project, "Backend Developer", "Java APIs", SeniorityLevel.MID);
        position.setId(100L);
    }

    @Test
    @DisplayName("Should create allocation, default startDate to today, and decrement employee capacity")
    void shouldCreateAllocationSuccessfully() {
        CreateAllocationRequestDto request = new CreateAllocationRequestDto(3L, 100L, 50, null, null);

        when(userRepository.findById(3L)).thenReturn(Optional.of(employee));
        when(employeeProfileRepository.findByUserId(3L)).thenReturn(Optional.of(profile));
        when(projectPositionRepository.findById(100L)).thenReturn(Optional.of(position));
        when(allocationRepository.existsByPositionIdAndUserId(100L, 3L)).thenReturn(false);
        when(allocationRepository.save(any(Allocation.class))).thenAnswer(invocation -> {
            Allocation saved = invocation.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        AllocationResponseDto response = allocationService.createAllocation(request);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals(3L, response.getEmployeeId());
        assertEquals(100L, response.getPositionId());
        assertEquals(50, response.getAllocationPercentage());
        assertEquals(50, response.getRemainingCapacityPercentage());
        assertEquals(LocalDate.now(), response.getStartDate());
        assertEquals(50, profile.getCapacityPercentage());

        verify(employeeProfileRepository).save(profile);
        verify(allocationRepository).save(any(Allocation.class));
    }

    @Test
    @DisplayName("Should throw InvalidAllocationDateException when endDate is before startDate")
    void shouldThrowWhenEndDateBeforeStartDate() {
        CreateAllocationRequestDto request = new CreateAllocationRequestDto(
                3L, 100L, 50, LocalDate.of(2026, 6, 10), LocalDate.of(2026, 6, 1)
        );

        assertThrows(InvalidAllocationDateException.class, () -> allocationService.createAllocation(request));
        verifyNoInteractions(userRepository, employeeProfileRepository, projectPositionRepository, allocationRepository);
    }

    @Test
    @DisplayName("Should throw UserNotFoundException when user does not exist")
    void shouldThrowWhenUserNotFound() {
        CreateAllocationRequestDto request = new CreateAllocationRequestDto(999L, 100L, 50, null, null);
        when(userRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> allocationService.createAllocation(request));
    }

    @Test
    @DisplayName("Should throw ProfileNotFoundException when employee profile does not exist")
    void shouldThrowWhenProfileNotFound() {
        CreateAllocationRequestDto request = new CreateAllocationRequestDto(3L, 100L, 50, null, null);
        when(userRepository.findById(3L)).thenReturn(Optional.of(employee));
        when(employeeProfileRepository.findByUserId(3L)).thenReturn(Optional.empty());

        assertThrows(ProfileNotFoundException.class, () -> allocationService.createAllocation(request));
    }

    @Test
    @DisplayName("Should throw PositionNotFoundException when position does not exist")
    void shouldThrowWhenPositionNotFound() {
        CreateAllocationRequestDto request = new CreateAllocationRequestDto(3L, 999L, 50, null, null);
        when(userRepository.findById(3L)).thenReturn(Optional.of(employee));
        when(employeeProfileRepository.findByUserId(3L)).thenReturn(Optional.of(profile));
        when(projectPositionRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(PositionNotFoundException.class, () -> allocationService.createAllocation(request));
    }

    @Test
    @DisplayName("Should throw DuplicateAllocationException when employee is already allocated to position")
    void shouldThrowWhenDuplicateAllocation() {
        CreateAllocationRequestDto request = new CreateAllocationRequestDto(3L, 100L, 50, null, null);
        when(userRepository.findById(3L)).thenReturn(Optional.of(employee));
        when(employeeProfileRepository.findByUserId(3L)).thenReturn(Optional.of(profile));
        when(projectPositionRepository.findById(100L)).thenReturn(Optional.of(position));
        when(allocationRepository.existsByPositionIdAndUserId(100L, 3L)).thenReturn(true);

        assertThrows(DuplicateAllocationException.class, () -> allocationService.createAllocation(request));
        verify(allocationRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw InsufficientCapacityException when allocation exceeds available capacity")
    void shouldThrowWhenInsufficientCapacity() {
        profile.setCapacityPercentage(40);
        CreateAllocationRequestDto request = new CreateAllocationRequestDto(3L, 100L, 50, null, null);

        when(userRepository.findById(3L)).thenReturn(Optional.of(employee));
        when(employeeProfileRepository.findByUserId(3L)).thenReturn(Optional.of(profile));
        when(projectPositionRepository.findById(100L)).thenReturn(Optional.of(position));
        when(allocationRepository.existsByPositionIdAndUserId(100L, 3L)).thenReturn(false);

        assertThrows(InsufficientCapacityException.class, () -> allocationService.createAllocation(request));
        verify(employeeProfileRepository, never()).save(any());
        verify(allocationRepository, never()).save(any());
    }
}