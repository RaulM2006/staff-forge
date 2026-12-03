package com.staffforge.project;

import com.staffforge.project.dto.ProjectPositionRequestDto;
import com.staffforge.project.dto.ProjectPositionResponseDto;
import com.staffforge.project.dto.ProjectRequestDto;
import com.staffforge.project.dto.ProjectResponseDto;
import com.staffforge.project.exception.ProjectNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProjectServiceTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private ProjectPositionRepository positionRepository;

    @InjectMocks
    private ProjectService projectService;

    @Test
    void shouldCreateProject() {
        ProjectRequestDto request = new ProjectRequestDto(
                "  StaffForge  ", "Project description",
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), null);

        when(projectRepository.save(any(Project.class))).thenAnswer(invocation -> {
            Project project = invocation.getArgument(0);
            project.setId(1L);
            return project;
        });

        ProjectResponseDto result = projectService.createProject(request);

        assertEquals(1L, result.getId());
        assertEquals("StaffForge", result.getName());
        assertEquals(ProjectStatus.PLANNED, result.getStatus());
        verify(projectRepository).save(any(Project.class));
    }

    @Test
    void shouldRejectEndDateBeforeStartDate() {
        ProjectRequestDto request = new ProjectRequestDto(
                "StaffForge", "Project description",
                LocalDate.of(2026, 12, 31), LocalDate.of(2026, 1, 1), ProjectStatus.ACTIVE);

        assertThrows(IllegalArgumentException.class, () -> projectService.createProject(request));
        verify(projectRepository, never()).save(any(Project.class));
    }

    @Test
    void shouldReturnAllProjects() {
        Project project = new Project("StaffForge", "Description",
                LocalDate.of(2026, 1, 1), null, ProjectStatus.ACTIVE);
        project.setId(1L);
        when(projectRepository.findAll()).thenReturn(List.of(project));

        List<ProjectResponseDto> result = projectService.getAllProjects();

        assertEquals(1, result.size());
        assertEquals("StaffForge", result.get(0).getName());
    }

    @Test
    void shouldAddPositionToProject() {
        Project project = new Project("StaffForge", "Description",
                LocalDate.of(2026, 1, 1), null, ProjectStatus.ACTIVE);
        project.setId(1L);
        when(projectRepository.findById(1L)).thenReturn(Optional.of(project));
        when(positionRepository.save(any(ProjectPosition.class))).thenAnswer(invocation -> {
            ProjectPosition position = invocation.getArgument(0);
            position.setId(10L);
            return position;
        });

        ProjectPositionResponseDto result = projectService.addPosition(
                1L, new ProjectPositionRequestDto("Backend Developer", "Build APIs", SeniorityLevel.SENIOR));

        assertEquals(10L, result.getId());
        assertEquals("Backend Developer", result.getTitle());
        assertEquals(SeniorityLevel.SENIOR, result.getSeniorityLevel());
    }

    @Test
    void shouldThrowWhenProjectDoesNotExistForPosition() {
        when(projectRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ProjectNotFoundException.class, () -> projectService.addPosition(
                99L, new ProjectPositionRequestDto("Developer", "Build", SeniorityLevel.MID)));
        verify(positionRepository, never()).save(any(ProjectPosition.class));
    }
}
