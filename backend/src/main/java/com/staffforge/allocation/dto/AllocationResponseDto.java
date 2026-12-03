package com.staffforge.allocation.dto;

import com.staffforge.allocation.Allocation;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class AllocationResponseDto {

    private Long id;
    private Long employeeId;
    private String employeeName;
    private Long positionId;
    private String positionTitle;
    private Long projectId;
    private String projectName;
    private Integer allocationPercentage;
    private Integer remainingCapacityPercentage;
    private LocalDate startDate;
    private LocalDate endDate;
    private LocalDateTime createdAt;

    public AllocationResponseDto() {}

    public static AllocationResponseDto fromEntity(Allocation allocation, Integer remainingCapacityPercentage) {
        AllocationResponseDto dto = new AllocationResponseDto();
        dto.id = allocation.getId();
        dto.employeeId = allocation.getUser().getId();
        dto.employeeName = allocation.getUser().getFirstName() + " " + allocation.getUser().getLastName();
        dto.positionId = allocation.getPosition().getId();
        dto.positionTitle = allocation.getPosition().getTitle();

        if (allocation.getPosition().getProject() != null) {
            dto.projectId = allocation.getPosition().getProject().getId();
            dto.projectName = allocation.getPosition().getProject().getName();
        }
        
        dto.allocationPercentage = allocation.getAllocationPercentage();
        dto.remainingCapacityPercentage = remainingCapacityPercentage;
        dto.startDate = allocation.getStartDate();
        dto.endDate = allocation.getEndDate();
        dto.createdAt = allocation.getCreatedAt();
        return dto;
    }

    public Long getId() { return id; }
    public Long getEmployeeId() { return employeeId; }
    public String getEmployeeName() { return employeeName; }
    public Long getPositionId() { return positionId; }
    public String getPositionTitle() { return positionTitle; }
    public Long getProjectId() { return projectId; }
    public String getProjectName() { return projectName; }
    public Integer getAllocationPercentage() { return allocationPercentage; }
    public Integer getRemainingCapacityPercentage() { return remainingCapacityPercentage; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}