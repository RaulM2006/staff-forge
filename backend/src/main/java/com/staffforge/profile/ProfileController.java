package com.staffforge.profile;

import com.staffforge.profile.dto.AddSkillRequestDto;
import com.staffforge.profile.dto.EmployeeSkillResponseDto;
import com.staffforge.profile.dto.ProfileResponseDto;
import com.staffforge.profile.dto.ProfileUpdateRequestDto;
import jakarta.validation.Valid;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;

import java.util.List;

@RestController
@RequestMapping("/api/profiles")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    /**
     * GET /api/profiles
     * Returns all enabled employee profiles (details + skills) for directory, staffing, and skills matrix views.
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'RESOURCE_MANAGER', 'PROJECT_MANAGER')")
    public ResponseEntity<List<ProfileResponseDto>> getAllProfiles() {
        return ResponseEntity.ok(profileService.getAllProfiles());
    }

    /**
     * GET /api/profiles/me
     * Returns the full profile (details + skills) of the currently authenticated user.
     */
    @GetMapping("/me")
    public ResponseEntity<ProfileResponseDto> getMyProfile(
            @AuthenticationPrincipal UserDetails userDetails) {
        ProfileResponseDto profile = profileService.getMyProfile(userDetails.getUsername());
        return ResponseEntity.ok(profile);
    }

    /**
     * PUT /api/profiles/me
     * Updates the basic details of the currently authenticated user's profile.
     */
    @PutMapping("/me")
    public ResponseEntity<ProfileResponseDto> updateMyProfile(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody ProfileUpdateRequestDto dto) {
        ProfileResponseDto updated = profileService.updateMyProfile(userDetails.getUsername(), dto);
        return ResponseEntity.ok(updated);
    }

    /**
     * POST /api/profiles/me/skills
     * Adds a skill from the global catalog to the authenticated user's profile.
     */
    @PostMapping("/me/skills")
    public ResponseEntity<EmployeeSkillResponseDto> addSkill(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody AddSkillRequestDto dto) {
        EmployeeSkillResponseDto added = profileService.addSkillToMyProfile(userDetails.getUsername(), dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(added);
    }

    /**
     * DELETE /api/profiles/me/skills/{skillId}
     * Removes a skill from the authenticated user's profile.
     *
     * @param skillId the global Skill ID (not the EmployeeSkill join-table ID)
     */
    @DeleteMapping("/me/skills/{skillId}")
    public ResponseEntity<Void> removeSkill(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long skillId) {
        profileService.removeSkillFromMyProfile(userDetails.getUsername(), skillId);
        return ResponseEntity.noContent().build();
    }

    /**
     * POST /api/profiles/me/resume
     * Uploads a PDF resume for the authenticated user and stores its URL.
     */
    @PostMapping(value = "/me/resume", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ProfileResponseDto> uploadResume(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam("file") MultipartFile file) {
        ProfileResponseDto updated = profileService.uploadResume(userDetails.getUsername(), file);
        return ResponseEntity.ok(updated);
    }

    /**
     * GET /api/profiles/me/resume
     * Securely streams the authenticated user's uploaded PDF resume.
     */
    @GetMapping(value = "/me/resume", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<Resource> getMyResume(
            @AuthenticationPrincipal UserDetails userDetails) {
        ResponseInputStream<GetObjectResponse> stream = profileService.getResume(userDetails.getUsername());
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"resume.pdf\"")
                .body(new InputStreamResource(stream));
    }

    /**
     * GET /api/profiles/{userId}/resume
     * Securely streams an engineer's uploaded PDF resume for privileged roles (PM, RM, HR, ADMIN).
     */
    @GetMapping(value = "/{userId}/resume", produces = MediaType.APPLICATION_PDF_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER', 'RESOURCE_MANAGER', 'HR')")
    public ResponseEntity<Resource> getResumeByUserId(@PathVariable Long userId) {
        ResponseInputStream<GetObjectResponse> stream = profileService.getResumeByUserId(userId);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"resume-" + userId + ".pdf\"")
                .body(new InputStreamResource(stream));
    }
}
