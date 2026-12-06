package com.staffforge.allocation.dto;

import com.staffforge.allocation.Allocation;
import com.staffforge.project.Project;
import com.staffforge.project.ProjectPosition;
import com.staffforge.project.ProjectStatus;
import com.staffforge.project.SeniorityLevel;
import com.staffforge.user.User;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class MyAllocationResponseDto {

    private Long id;
    private Long projectId;
    private String projectName;
    private String projectDescription;
    private ProjectStatus projectStatus;
    private String projectManagerName;
    private String projectManagerEmail;
    private Long positionId;
    private String positionTitle;
    private SeniorityLevel seniorityLevel;
    private Integer allocationPercentage;
    private LocalDate startDate;
    private LocalDate endDate;
    private LocalDateTime createdAt;

    public MyAllocationResponseDto() {}

    public static MyAllocationResponseDto fromEntity(Allocation allocation) {
        MyAllocationResponseDto dto = new MyAllocationResponseDto();
        dto.id = allocation.getId();
        dto.allocationPercentage = allocation.getAllocationPercentage();
        dto.startDate = allocation.getStartDate();
        dto.endDate = allocation.getEndDate();
        dto.createdAt = allocation.getCreatedAt();

        ProjectPosition position = allocation.getPosition();
        if (position != null) {
            dto.positionId = position.getId();
            dto.positionTitle = position.getTitle();
            dto.seniorityLevel = position.getSeniorityLevel();

            Project project = position.getProject();
            if (project != null) {
                dto.projectId = project.getId();
                dto.projectName = project.getName();
                dto.projectDescription = project.getDescription();
                dto.projectStatus = project.getStatus();

                User pm = project.getProjectManager();
                if (pm != null) {
                    dto.projectManagerName = (pm.getFirstName() + " " + pm.getLastName()).trim();
                    dto.projectManagerEmail = pm.getEmail();
                }
            }
        }

        return dto;
    }

    public Long getId() { return id; }
    public Long getProjectId() { return projectId; }
    public String getProjectName() { return projectName; }
    public String getProjectDescription() { return projectDescription; }
    public ProjectStatus getProjectStatus() { return projectStatus; }
    public String getProjectManagerName() { return projectManagerName; }
    public String getProjectManagerEmail() { return projectManagerEmail; }
    public Long getPositionId() { return positionId; }
    public String getPositionTitle() { return positionTitle; }
    public SeniorityLevel getSeniorityLevel() { return seniorityLevel; }
    public Integer getAllocationPercentage() { return allocationPercentage; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
