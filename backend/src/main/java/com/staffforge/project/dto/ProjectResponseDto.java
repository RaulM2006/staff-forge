package com.staffforge.project.dto;

import com.staffforge.project.Project;
import com.staffforge.project.ProjectStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class ProjectResponseDto {

    private Long id;
    private String name;
    private String description;
    private LocalDate startDate;
    private LocalDate endDate;
    private ProjectStatus status;
    private Long projectManagerId;
    private String projectManagerName;
    private LocalDateTime createdAt;
    private List<ProjectPositionResponseDto> positions;

    public ProjectResponseDto() {}

    public ProjectResponseDto(Long id, String name, String description, LocalDate startDate,
                              LocalDate endDate, ProjectStatus status, LocalDateTime createdAt,
                              List<ProjectPositionResponseDto> positions) {
        this(id, name, description, startDate, endDate, status, null, null, createdAt, positions);
    }

    public ProjectResponseDto(Long id, String name, String description, LocalDate startDate,
                              LocalDate endDate, ProjectStatus status, Long projectManagerId,
                              String projectManagerName, LocalDateTime createdAt,
                              List<ProjectPositionResponseDto> positions) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.startDate = startDate;
        this.endDate = endDate;
        this.status = status;
        this.projectManagerId = projectManagerId;
        this.projectManagerName = projectManagerName;
        this.createdAt = createdAt;
        this.positions = positions;
    }

    public static ProjectResponseDto fromEntity(Project project) {
        if (project == null) return null;
        List<ProjectPositionResponseDto> positions = project.getPositions().stream()
                .map(ProjectPositionResponseDto::fromEntity)
                .toList();
        Long pmId = null;
        String pmName = null;
        if (project.getProjectManager() != null) {
            pmId = project.getProjectManager().getId();
            pmName = (project.getProjectManager().getFirstName() + " " + project.getProjectManager().getLastName()).trim();
        }
        return new ProjectResponseDto(
                project.getId(), project.getName(), project.getDescription(),
                project.getStartDate(), project.getEndDate(), project.getStatus(),
                pmId, pmName, project.getCreatedAt(), positions
        );
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public ProjectStatus getStatus() { return status; }
    public void setStatus(ProjectStatus status) { this.status = status; }
    public Long getProjectManagerId() { return projectManagerId; }
    public void setProjectManagerId(Long projectManagerId) { this.projectManagerId = projectManagerId; }
    public String getProjectManagerName() { return projectManagerName; }
    public void setProjectManagerName(String projectManagerName) { this.projectManagerName = projectManagerName; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public List<ProjectPositionResponseDto> getPositions() { return positions; }
    public void setPositions(List<ProjectPositionResponseDto> positions) { this.positions = positions; }
}
