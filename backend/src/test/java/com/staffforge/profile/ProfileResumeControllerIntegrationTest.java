package com.staffforge.profile;

import com.staffforge.BackendApplication;
import com.staffforge.backend.security.jwt.JwtAuthenticationFilter;
import com.staffforge.backend.security.jwt.JwtUtils;
import com.staffforge.employee.EmployeeProfile;
import com.staffforge.employee.EmployeeProfileRepository;
import com.staffforge.project.SeniorityLevel;
import com.staffforge.storage.StorageService;
import com.staffforge.user.Role;
import com.staffforge.user.User;
import com.staffforge.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.http.AbortableInputStream;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = BackendApplication.class)
@AutoConfigureMockMvc
@Transactional
class ProfileResumeControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EmployeeProfileRepository employeeProfileRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtils jwtUtils;

    @MockitoBean
    private StorageService storageService;

    private String pmToken;
    private String rmToken;
    private String hrToken;
    private String employeeToken;

    private User engineerWithResume;
    private User engineerWithoutResume;

    @BeforeEach
    void setUp() {
        employeeProfileRepository.deleteAll();
        userRepository.deleteAll();

        User pm = userRepository.save(new User("pm@resume.dev", passwordEncoder.encode("Secret123!"), "Maria", "PM", Role.PROJECT_MANAGER));
        User rm = userRepository.save(new User("rm@resume.dev", passwordEncoder.encode("Secret123!"), "Andrei", "RM", Role.RESOURCE_MANAGER));
        User hr = userRepository.save(new User("hr@resume.dev", passwordEncoder.encode("Secret123!"), "Ioana", "HR", Role.HR));
        User otherEmp = userRepository.save(new User("emp@resume.dev", passwordEncoder.encode("Secret123!"), "Radu", "Emp", Role.EMPLOYEE));

        pmToken = jwtUtils.generateToken(pm.getEmail(), pm.getRole().name());
        rmToken = jwtUtils.generateToken(rm.getEmail(), rm.getRole().name());
        hrToken = jwtUtils.generateToken(hr.getEmail(), hr.getRole().name());
        employeeToken = jwtUtils.generateToken(otherEmp.getEmail(), otherEmp.getRole().name());

        engineerWithResume = userRepository.save(new User("eng1@resume.dev", "pwd", "Elena", "Dev", Role.EMPLOYEE));
        EmployeeProfile profileWithResume = new EmployeeProfile(
                engineerWithResume, "Backend Developer", "Engineering", SeniorityLevel.SENIOR, 100, null
        );
        profileWithResume.setResumeUrl("http://localhost:9000/staffforge-resumes/resumes/" + engineerWithResume.getId() + "/resume.pdf");
        employeeProfileRepository.save(profileWithResume);

        engineerWithoutResume = userRepository.save(new User("eng2@resume.dev", "pwd", "Vlad", "Dev", Role.EMPLOYEE));
        employeeProfileRepository.save(new EmployeeProfile(
                engineerWithoutResume, "Frontend Developer", "Engineering", SeniorityLevel.MID, 100, null
        ));
    }

    @Test
    @DisplayName("Should allow PM, RM, and HR to fetch another engineer's PDF resume")
    void shouldAllowPrivilegedRolesToFetchResumeByUserId() throws Exception {
        byte[] fakePdf = "%PDF-1.4 fake resume content".getBytes(StandardCharsets.UTF_8);
        String key = "resumes/" + engineerWithResume.getId() + "/resume.pdf";
        String url = "http://localhost:9000/staffforge-resumes/" + key;

        when(storageService.extractObjectKey(url, engineerWithResume.getId())).thenReturn(key);
        when(storageService.getResume(key)).thenAnswer(inv -> new ResponseInputStream<>(
                GetObjectResponse.builder().contentType("application/pdf").build(),
                AbortableInputStream.create(new ByteArrayInputStream(fakePdf))
        ));

        for (String token : new String[]{pmToken, rmToken, hrToken}) {
            mockMvc.perform(get("/api/profiles/{userId}/resume", engineerWithResume.getId())
                            .header(JwtAuthenticationFilter.AUTHORIZATION_HEADER, "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                    .andExpect(header().string("Content-Disposition", containsString("inline")))
                    .andExpect(content().bytes(fakePdf));
        }
    }

    @Test
    @DisplayName("Should return 403 Forbidden when EMPLOYEE tries to view another engineer's resume")
    void shouldForbidEmployeeRole() throws Exception {
        mockMvc.perform(get("/api/profiles/{userId}/resume", engineerWithResume.getId())
                        .header(JwtAuthenticationFilter.AUTHORIZATION_HEADER, "Bearer " + employeeToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Should return 401 Unauthorized when unauthenticated")
    void shouldRejectUnauthenticatedRequest() throws Exception {
        mockMvc.perform(get("/api/profiles/{userId}/resume", engineerWithResume.getId()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Should return 404 Not Found when engineer has no uploaded resume")
    void shouldReturnNotFoundWhenResumeMissing() throws Exception {
        mockMvc.perform(get("/api/profiles/{userId}/resume", engineerWithoutResume.getId())
                        .header(JwtAuthenticationFilter.AUTHORIZATION_HEADER, "Bearer " + pmToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @DisplayName("Should return 404 Not Found when user profile does not exist")
    void shouldReturnNotFoundWhenProfileMissing() throws Exception {
        mockMvc.perform(get("/api/profiles/{userId}/resume", 999999L)
                        .header(JwtAuthenticationFilter.AUTHORIZATION_HEADER, "Bearer " + pmToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}