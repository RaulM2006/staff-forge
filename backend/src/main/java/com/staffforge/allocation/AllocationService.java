package com.staffforge.allocation;

import com.staffforge.allocation.dto.AllocationOverviewDto;
import com.staffforge.allocation.dto.AllocationResponseDto;
import com.staffforge.allocation.dto.CreateAllocationRequestDto;
import com.staffforge.allocation.dto.MyAllocationResponseDto;
import com.staffforge.allocation.exception.AllocationNotFoundException;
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
import com.staffforge.project.ProjectStatus;
import com.staffforge.user.User;
import com.staffforge.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class AllocationService {

    private final AllocationRepository allocationRepository;
    private final UserRepository userRepository;
    private final EmployeeProfileRepository employeeProfileRepository;
    private final ProjectPositionRepository projectPositionRepository;

    public AllocationService(
            AllocationRepository allocationRepository,
            UserRepository userRepository,
            EmployeeProfileRepository employeeProfileRepository,
            ProjectPositionRepository projectPositionRepository
    ) {
        this.allocationRepository = allocationRepository;
        this.userRepository = userRepository;
        this.employeeProfileRepository = employeeProfileRepository;
        this.projectPositionRepository = projectPositionRepository;
    }

    @Transactional
    public AllocationResponseDto createAllocation(CreateAllocationRequestDto request) {
        LocalDate startDate = request.getStartDate() != null ? request.getStartDate() : LocalDate.now();
        LocalDate endDate = request.getEndDate();

        if (endDate != null && endDate.isBefore(startDate)) {
            throw new InvalidAllocationDateException("End date cannot be before start date");
        }

        User user = userRepository.findById(request.getEmployeeId())
                .orElseThrow(() -> new UserNotFoundException("User not found with id: " + request.getEmployeeId()));

        EmployeeProfile profile = employeeProfileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ProfileNotFoundException("Employee profile not found for user id: " + user.getId()));

        ProjectPosition position = projectPositionRepository.findById(request.getPositionId())
                .orElseThrow(() -> new PositionNotFoundException("Project position not found with id: " + request.getPositionId()));

        if (allocationRepository.existsByPositionIdAndUserId(position.getId(), user.getId())) {
            throw new DuplicateAllocationException(
                    "Employee " + user.getId() + " is already allocated to position " + position.getId()
            );
        }

        int availableCapacity = profile.getCapacityPercentage();
        if (request.getAllocationPercentage() > availableCapacity) {
            throw new InsufficientCapacityException(
                    "Insufficient capacity: requested " + request.getAllocationPercentage()
                            + "%, but employee only has " + availableCapacity + "% available"
            );
        }

        int updatedCapacity = availableCapacity - request.getAllocationPercentage();
        profile.setCapacityPercentage(updatedCapacity);
        employeeProfileRepository.save(profile);

        Allocation allocation = new Allocation(
                position,
                user,
                request.getAllocationPercentage(),
                startDate,
                endDate
        );

        Allocation saved = allocationRepository.save(allocation);
        return AllocationResponseDto.fromEntity(saved, updatedCapacity);
    }

    @Transactional(readOnly = true)
    public List<MyAllocationResponseDto> getMyAllocations(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UserNotFoundException("User not found with email: " + email));

        return allocationRepository.findByUserIdWithProjectAndManager(user.getId())
                .stream()
                .map(MyAllocationResponseDto::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AllocationOverviewDto> getAllAllocations() {
        return allocationRepository.findAllWithDetails()
                .stream()
                .map(AllocationOverviewDto::fromEntity)
                .toList();
    }

    @Transactional
    public void deleteAllocation(Long allocationId) {
        Allocation allocation = allocationRepository.findById(allocationId)
                .orElseThrow(() -> new AllocationNotFoundException(
                        "Allocation not found with id: " + allocationId
                ));

        if (shouldRestoreCapacity(allocation)) {
            employeeProfileRepository.findByUserId(allocation.getUser().getId())
                    .ifPresent(profile -> {
                        int current = profile.getCapacityPercentage() != null ? profile.getCapacityPercentage() : 0;
                        int restored = Math.min(100, current + allocation.getAllocationPercentage());
                        profile.setCapacityPercentage(restored);
                        employeeProfileRepository.save(profile);
                    });
        }

        allocationRepository.delete(allocation);
    }

    private boolean shouldRestoreCapacity(Allocation allocation) {
        Project project = allocation.getPosition() != null ? allocation.getPosition().getProject() : null;
        if (project != null) {
            ProjectStatus status = project.getStatus();
            if (status == ProjectStatus.COMPLETED || status == ProjectStatus.CANCELLED) {
                return false;
            }
        }
        LocalDate endDate = allocation.getEndDate();
        return endDate == null || !endDate.isBefore(LocalDate.now());
    }
}