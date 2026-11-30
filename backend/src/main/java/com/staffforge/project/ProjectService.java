package com.staffforge.project;

import com.staffforge.project.dto.ProjectPositionRequestDto;
import com.staffforge.project.dto.ProjectPositionResponseDto;
import com.staffforge.project.dto.ProjectRequestDto;
import com.staffforge.project.dto.ProjectResponseDto;
import com.staffforge.project.exception.ProjectNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final ProjectPositionRepository positionRepository;

    public ProjectService(ProjectRepository projectRepository,
                          ProjectPositionRepository positionRepository) {
        this.projectRepository = projectRepository;
        this.positionRepository = positionRepository;
    }

    public List<ProjectResponseDto> getAllProjects() {
        return projectRepository.findAll().stream()
                .map(ProjectResponseDto::fromEntity)
                .toList();
    }

    @Transactional
    public ProjectResponseDto createProject(ProjectRequestDto request) {
        validateDates(request.getStartDate(), request.getEndDate());

        ProjectStatus status = request.getStatus() != null
                ? request.getStatus()
                : ProjectStatus.PLANNED;

        Project project = new Project(
                request.getName().trim(),
                request.getDescription(),
                request.getStartDate(),
                request.getEndDate(),
                status
        );

        Project saved = projectRepository.save(project);
        return ProjectResponseDto.fromEntity(saved);
    }

    @Transactional
    public ProjectPositionResponseDto addPosition(Long projectId, ProjectPositionRequestDto request) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ProjectNotFoundException(projectId));

        ProjectPosition position = new ProjectPosition(
                project,
                request.getTitle().trim(),
                request.getDescription(),
                request.getSeniorityLevel()
        );

        project.addPosition(position);
        ProjectPosition saved = positionRepository.save(position);
        return ProjectPositionResponseDto.fromEntity(saved);
    }

    private void validateDates(java.time.LocalDate startDate, java.time.LocalDate endDate) {
        if (endDate != null && startDate != null && endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("End date must not be before start date");
        }
    }
}
