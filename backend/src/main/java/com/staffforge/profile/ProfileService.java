package com.staffforge.profile;

import com.staffforge.auth.exception.UserNotFoundException;
import com.staffforge.employee.EmployeeProfile;
import com.staffforge.employee.EmployeeProfileRepository;
import com.staffforge.employee.EmployeeSkill;
import com.staffforge.employee.EmployeeSkillRepository;
import com.staffforge.profile.dto.AddSkillRequestDto;
import com.staffforge.profile.dto.EmployeeSkillResponseDto;
import com.staffforge.profile.dto.ProfileResponseDto;
import com.staffforge.profile.dto.ProfileUpdateRequestDto;
import com.staffforge.profile.exception.InvalidFileException;
import com.staffforge.profile.exception.ProfileNotFoundException;
import com.staffforge.profile.exception.ResumeNotFoundException;
import com.staffforge.profile.exception.SkillAlreadyAssociatedException;
import com.staffforge.profile.exception.SkillNotAssociatedException;
import com.staffforge.skill.Skill;
import com.staffforge.skill.SkillRepository;
import com.staffforge.skill.exception.SkillNotFoundException;
import com.staffforge.storage.StorageService;
import com.staffforge.user.User;
import com.staffforge.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;

import java.io.IOException;
import java.util.Comparator;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ProfileService {

    private final UserRepository userRepository;
    private final EmployeeProfileRepository employeeProfileRepository;
    private final EmployeeSkillRepository employeeSkillRepository;
    private final SkillRepository skillRepository;
    private final StorageService storageService;

    public ProfileService(UserRepository userRepository,
                          EmployeeProfileRepository employeeProfileRepository,
                          EmployeeSkillRepository employeeSkillRepository,
                          SkillRepository skillRepository,
                          StorageService storageService) {
        this.userRepository = userRepository;
        this.employeeProfileRepository = employeeProfileRepository;
        this.employeeSkillRepository = employeeSkillRepository;
        this.skillRepository = skillRepository;
        this.storageService = storageService;
    }

    /**
     * Returns the full profile (including skills) of the currently authenticated user.
     *
     * @param email the email extracted from the JWT (SecurityContext subject)
     */
    public ProfileResponseDto getMyProfile(String email) {
        EmployeeProfile profile = findProfileByEmail(email);
        return ProfileResponseDto.fromEntity(profile);
    }

    /**
     * Returns all enabled employee profiles (including their skills), ordered by name.
     */
    public List<ProfileResponseDto> getAllProfiles() {
        return employeeProfileRepository.findAllEnabledWithUserAndSkills().stream()
                .distinct()
                .sorted(Comparator
                        .comparing((EmployeeProfile p) -> p.getUser().getFirstName(),
                                Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))
                        .thenComparing(p -> p.getUser().getLastName(),
                                Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                .map(ProfileResponseDto::fromEntity)
                .toList();
    }

    /**
     * Updates the basic details of the currently authenticated user's profile.
     *
     * @param email the email extracted from the JWT
     * @param dto   the update payload
     */
    @Transactional
    public ProfileResponseDto updateMyProfile(String email, ProfileUpdateRequestDto dto) {
        EmployeeProfile profile = findProfileByEmail(email);

        profile.setJobTitle(dto.getJobTitle());
        profile.setDepartment(dto.getDepartment());
        profile.setSeniorityLevel(dto.getSeniorityLevel());
        profile.setCapacityPercentage(dto.getCapacityPercentage());
        profile.setBio(dto.getBio());

        EmployeeProfile saved = employeeProfileRepository.save(profile);
        return ProfileResponseDto.fromEntity(saved);
    }

    /**
     * Adds a skill (from the global catalog) to the authenticated user's profile.
     *
     * @param email the email extracted from the JWT
     * @param dto   contains skillId, proficiencyLevel, yearsOfExperience
     */
    @Transactional
    public EmployeeSkillResponseDto addSkillToMyProfile(String email, AddSkillRequestDto dto) {
        EmployeeProfile profile = findProfileByEmail(email);

        if (employeeSkillRepository.existsByEmployeeProfileIdAndSkillId(profile.getId(), dto.getSkillId())) {
            throw new SkillAlreadyAssociatedException(
                    "Skill with id " + dto.getSkillId() + " is already associated with your profile.");
        }

        Skill skill = skillRepository.findById(dto.getSkillId())
                .orElseThrow(() -> new SkillNotFoundException("Skill not found with id: " + dto.getSkillId()));

        EmployeeSkill employeeSkill = new EmployeeSkill(
                profile,
                skill,
                dto.getProficiencyLevel(),
                dto.getYearsOfExperience()
        );

        EmployeeSkill savedSkill = employeeSkillRepository.save(employeeSkill);
        profile.getEmployeeSkills().add(savedSkill);

        return EmployeeSkillResponseDto.fromEntity(savedSkill);
    }

    /**
     * Removes a skill from the authenticated user's profile.
     *
     * @param email   the email extracted from the JWT
     * @param skillId the ID of the global Skill to remove
     */
    @Transactional
    public void removeSkillFromMyProfile(String email, Long skillId) {
        EmployeeProfile profile = findProfileByEmail(email);

        EmployeeSkill employeeSkill = employeeSkillRepository
                .findByEmployeeProfileIdAndSkillId(profile.getId(), skillId)
                .orElseThrow(() -> new SkillNotAssociatedException(
                        "Skill with id " + skillId + " is not associated with your profile."));

        profile.getEmployeeSkills().remove(employeeSkill);
        employeeSkillRepository.delete(employeeSkill);
    }

    /**
     * Uploads and streams a PDF resume to object storage and saves the object URL in the profile.
     *
     * @param email the email extracted from the JWT
     * @param file  the uploaded multipart PDF file
     */
    @Transactional
    public ProfileResponseDto uploadResume(String email, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidFileException("Uploaded file cannot be empty.");
        }

        String contentType = file.getContentType();
        String originalFilename = file.getOriginalFilename();
        if ((contentType == null || !contentType.equalsIgnoreCase("application/pdf"))
                && (originalFilename == null || !originalFilename.toLowerCase().endsWith(".pdf"))) {
            throw new InvalidFileException("Only PDF files are supported for resumes.");
        }

        EmployeeProfile profile = findProfileByEmail(email);

        try {
            String objectUrl = storageService.uploadResume(
                    profile.getUser().getId(),
                    file.getInputStream(),
                    file.getSize(),
                    "application/pdf"
            );
            profile.setResumeUrl(objectUrl);
            EmployeeProfile saved = employeeProfileRepository.save(profile);
            return ProfileResponseDto.fromEntity(saved);
        } catch (IOException e) {
            throw new InvalidFileException("Could not read uploaded resume stream: " + e.getMessage());
        }
    }

    /**
     * Retrieves the resume input stream for the currently authenticated employee.
     *
     * @param email the email extracted from the JWT
     */
    public ResponseInputStream<GetObjectResponse> getResume(String email) {
        EmployeeProfile profile = findProfileByEmail(email);
        return getResumeForProfile(profile);
    }

    /**
     * Retrieves the resume input stream for any employee by user ID (used by PM/RM/HR/ADMIN).
     *
     * @param userId the target employee's User ID
     */
    public ResponseInputStream<GetObjectResponse> getResumeByUserId(Long userId) {
        EmployeeProfile profile = employeeProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ProfileNotFoundException(
                        "No employee profile found for user id: " + userId));
        return getResumeForProfile(profile);
    }

    private ResponseInputStream<GetObjectResponse> getResumeForProfile(EmployeeProfile profile) {
        if (profile.getResumeUrl() == null || profile.getResumeUrl().isBlank()) {
            throw new ResumeNotFoundException("No resume has been uploaded for this profile.");
        }

        String objectKey = storageService.extractObjectKey(profile.getResumeUrl(), profile.getUser().getId());
        ResponseInputStream<GetObjectResponse> stream = storageService.getResume(objectKey);

        if (stream == null) {
            throw new ResumeNotFoundException("Resume file not found in storage.");
        }

        return stream;
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private EmployeeProfile findProfileByEmail(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UserNotFoundException("User not found with email: " + email));

        return employeeProfileRepository.findByUser(user)
                .orElseThrow(() -> new ProfileNotFoundException(
                        "No employee profile found for user: " + email
                        + ". Please contact your administrator to create your profile."));
    }
}
