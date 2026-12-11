package com.staffforge.allocation.dto;

import com.staffforge.allocation.Allocation;
import com.staffforge.employee.EmployeeProfile;
import com.staffforge.project.Project;
import com.staffforge.project.ProjectPosition;
import com.staffforge.project.ProjectStatus;
import com.staffforge.project.SeniorityLevel;
import com.staffforge.user.User;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class AllocationOverviewDto {

    private Long id;
    private Long employeeId;
    private String employeeName;
    private String employeeEmail;
    private String jobTitle;
    private String department;
    private SeniorityLevel employeeSeniorityLevel;
    private Integer availableCapacityPercentage;
    private Long positionId;
    private String positionTitle;
    private SeniorityLevel positionSeniorityLevel;
    private Long projectId;
    private String projectName;
    private ProjectStatus projectStatus;
    private String projectManagerName;
    private Integer allocationPercentage;
    private LocalDate startDate;
    private LocalDate endDate;
    private LocalDateTime createdAt;

    public AllocationOverviewDto() {}

    public static AllocationOverviewDto fromEntity(Allocation allocation) {
        AllocationOverviewDto dto = new AllocationOverviewDto();
        dto.id = allocation.getId();
        dto.allocationPercentage = allocation.getAllocationPercentage();
        dto.startDate = allocation.getStartDate();
        dto.endDate = allocation.getEndDate();
        dto.createdAt = allocation.getCreatedAt();

        User employee = allocation.getUser();
        if (employee != null) {
            dto.employeeId = employee.getId();
            dto.employeeName = (employee.getFirstName() + " " + employee.getLastName()).trim();
            dto.employeeEmail = employee.getEmail();

            EmployeeProfile profile = employee.getEmployeeProfile();
            if (profile != null) {
                dto.jobTitle = profile.getJobTitle();
                dto.department = profile.getDepartment();
                dto.employeeSeniorityLevel = profile.getSeniorityLevel();
                dto.availableCapacityPercentage = profile.getCapacityPercentage();
            }
        }

        ProjectPosition position = allocation.getPosition();
        if (position != null) {
            dto.positionId = position.getId();
            dto.positionTitle = position.getTitle();
            dto.positionSeniorityLevel = position.getSeniorityLevel();

            Project project = position.getProject();
            if (project != null) {
                dto.projectId = project.getId();
                dto.projectName = project.getName();
                dto.projectStatus = project.getStatus();

                User pm = project.getProjectManager();
                if (pm != null) {
                    dto.projectManagerName = (pm.getFirstName() + " " + pm.getLastName()).trim();
                }
            }
        }

        return dto;
    }

    public Long getId() { return id; }
    public Long getEmployeeId() { return employeeId; }
    public String getEmployeeName() { return employeeName; }
    public String getEmployeeEmail() { return employeeEmail; }
    public String getJobTitle() { return jobTitle; }
    public String getDepartment() { return department; }
    public SeniorityLevel getEmployeeSeniorityLevel() { return employeeSeniorityLevel; }
    public Integer getAvailableCapacityPercentage() { return availableCapacityPercentage; }
    public Long getPositionId() { return positionId; }
    public String getPositionTitle() { return positionTitle; }
    public SeniorityLevel getPositionSeniorityLevel() { return positionSeniorityLevel; }
    public Long getProjectId() { return projectId; }
    public String getProjectName() { return projectName; }
    public ProjectStatus getProjectStatus() { return projectStatus; }
    public String getProjectManagerName() { return projectManagerName; }
    public Integer getAllocationPercentage() { return allocationPercentage; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
