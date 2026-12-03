package com.staffforge.project.dto;

import com.staffforge.project.ProjectPosition;
import com.staffforge.project.SeniorityLevel;

import java.time.LocalDateTime;

public class ProjectPositionResponseDto {

    private Long id;
    private String title;
    private String description;
    private SeniorityLevel seniorityLevel;
    private LocalDateTime createdAt;

    public ProjectPositionResponseDto() {}

    public ProjectPositionResponseDto(Long id, String title, String description,
                                      SeniorityLevel seniorityLevel, LocalDateTime createdAt) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.seniorityLevel = seniorityLevel;
        this.createdAt = createdAt;
    }

    public static ProjectPositionResponseDto fromEntity(ProjectPosition position) {
        if (position == null) return null;
        return new ProjectPositionResponseDto(
                position.getId(), position.getTitle(), position.getDescription(),
                position.getSeniorityLevel(), position.getCreatedAt()
        );
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public SeniorityLevel getSeniorityLevel() { return seniorityLevel; }
    public void setSeniorityLevel(SeniorityLevel seniorityLevel) { this.seniorityLevel = seniorityLevel; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
