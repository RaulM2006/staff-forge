package com.staffforge.project;

import com.staffforge.project.dto.EngineerMatchResponseDto;
import com.staffforge.project.dto.ProjectPositionRequestDto;
import com.staffforge.project.dto.ProjectPositionResponseDto;
import com.staffforge.project.dto.ProjectRequestDto;
import com.staffforge.project.dto.ProjectResponseDto;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    private final ProjectService projectService;
    private final MatchService matchService;

    public ProjectController(ProjectService projectService, MatchService matchService) {
        this.projectService = projectService;
        this.matchService = matchService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','PROJECT_MANAGER')")
    public ResponseEntity<ProjectResponseDto> createProject(
            @Valid @RequestBody ProjectRequestDto request,
            @AuthenticationPrincipal UserDetails userDetails) {
        String creatorEmail = userDetails != null ? userDetails.getUsername() : null;
        ProjectResponseDto created = projectService.createProject(request, creatorEmail);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','PROJECT_MANAGER','RESOURCE_MANAGER')")
    public ResponseEntity<List<ProjectResponseDto>> getAllProjects() {
        return ResponseEntity.ok(projectService.getAllProjects());
    }

    @PostMapping("/{id}/positions")
    @PreAuthorize("hasAnyRole('ADMIN','PROJECT_MANAGER')")
    public ResponseEntity<ProjectPositionResponseDto> addPosition(
            @PathVariable Long id,
            @Valid @RequestBody ProjectPositionRequestDto request) {
        ProjectPositionResponseDto created = projectService.addPosition(id, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/positions/{id}/matches")
    @PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER', 'RESOURCE_MANAGER')")
    public ResponseEntity<List<EngineerMatchResponseDto>> getPositionMatches(@PathVariable Long id) {
        return ResponseEntity.ok(matchService.getMatchesForPosition(id));
    }
}
