package com.staffforge.auth;

import com.staffforge.auth.dto.AuthResponseDto;
import com.staffforge.auth.dto.LoginRequestDto;
import com.staffforge.auth.dto.RegisterRequestDto;
import com.staffforge.auth.dto.TotpSetupResponseDto;
import com.staffforge.auth.dto.UserResponseDto;
import com.staffforge.auth.exception.EmailAlreadyExistsException;
import com.staffforge.auth.exception.InvalidTotpCodeException;
import com.staffforge.auth.exception.TotpRequiredException;
import com.staffforge.auth.exception.UserNotFoundException;
import com.staffforge.backend.security.jwt.JwtUtils;
import com.staffforge.user.Role;
import com.staffforge.user.User;
import com.staffforge.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtUtils jwtUtils;

    @Mock
    private TotpService totpService;

    @InjectMocks
    private AuthService authService;

    private User sampleUser;

    @BeforeEach
    void setUp() {
        sampleUser = new User("john.doe@example.com", "encoded-pwd", "John", "Doe", Role.EMPLOYEE);
        sampleUser.setId(100L);
    }

    @Nested
    @DisplayName("register Tests")
    class RegisterTests {

        @Test
        @DisplayName("Should successfully register new user with default EMPLOYEE role and return token")
        void shouldRegisterSuccessfullyWithDefaultRole() {
            RegisterRequestDto request = new RegisterRequestDto(
                    "JOHN.DOE@EXAMPLE.COM ",
                    "plain-password",
                    "John",
                    "Doe",
                    null
            );

            when(userRepository.existsByEmail("john.doe@example.com")).thenReturn(false);
            when(passwordEncoder.encode("plain-password")).thenReturn("encoded-pwd");
            when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
                User u = invocation.getArgument(0);
                u.setId(100L);
                return u;
            });
            when(jwtUtils.generateToken("john.doe@example.com", "EMPLOYEE")).thenReturn("mock-jwt-token");

            AuthResponseDto response = authService.register(request);

            assertNotNull(response);
            assertEquals("mock-jwt-token", response.getToken());
            assertEquals("Bearer", response.getType());
            assertNotNull(response.getUser());
            assertEquals(100L, response.getUser().getId());
            assertEquals("john.doe@example.com", response.getUser().getEmail());
            assertEquals("John", response.getUser().getFirstName());
            assertEquals("Doe", response.getUser().getLastName());
            assertEquals(Role.EMPLOYEE, response.getUser().getRole());
            assertTrue(response.getUser().getRoles().contains("ROLE_EMPLOYEE"));

            ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
            verify(userRepository).save(captor.capture());
            assertEquals("john.doe@example.com", captor.getValue().getEmail());
            assertEquals("encoded-pwd", captor.getValue().getPassword());
            assertEquals(Role.EMPLOYEE, captor.getValue().getRole());
        }

        @Test
        @DisplayName("Should successfully register user with specified role (e.g., ADMIN)")
        void shouldRegisterWithSpecifiedRole() {
            RegisterRequestDto request = new RegisterRequestDto(
                    "admin@example.com",
                    "plain-password",
                    "Admin",
                    "Super",
                    Role.ADMIN
            );

            when(userRepository.existsByEmail("admin@example.com")).thenReturn(false);
            when(passwordEncoder.encode("plain-password")).thenReturn("encoded-pwd");
            when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
                User u = invocation.getArgument(0);
                u.setId(200L);
                return u;
            });
            when(jwtUtils.generateToken("admin@example.com", "ADMIN")).thenReturn("admin-token");

            AuthResponseDto response = authService.register(request);

            assertEquals(Role.ADMIN, response.getUser().getRole());
            assertTrue(response.getUser().getRoles().contains("ROLE_ADMIN"));
        }

        @Test
        @DisplayName("Should throw EmailAlreadyExistsException when email is already registered")
        void shouldThrowExceptionWhenEmailExists() {
            RegisterRequestDto request = new RegisterRequestDto(
                    "john.doe@example.com",
                    "plain-password",
                    "John",
                    "Doe",
                    Role.EMPLOYEE
            );

            when(userRepository.existsByEmail("john.doe@example.com")).thenReturn(true);

            assertThrows(EmailAlreadyExistsException.class, () -> authService.register(request));
            verify(userRepository, never()).save(any());
            verify(jwtUtils, never()).generateToken(anyString(), anyString());
        }
    }

    @Nested
    @DisplayName("login Tests")
    class LoginTests {

        @Test
        @DisplayName("Should authenticate and return JWT token and user info on valid credentials")
        void shouldLoginSuccessfully() {
            LoginRequestDto request = new LoginRequestDto("john.doe@example.com", "plain-password");

            when(userRepository.findByEmail("john.doe@example.com")).thenReturn(Optional.of(sampleUser));
            when(jwtUtils.generateToken("john.doe@example.com", "EMPLOYEE")).thenReturn("jwt-token-123");

            AuthResponseDto response = authService.login(request);

            verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
            assertNotNull(response);
            assertEquals("jwt-token-123", response.getToken());
            assertEquals("john.doe@example.com", response.getUser().getEmail());
            assertEquals(Role.EMPLOYEE, response.getUser().getRole());
        }

        @Test
        @DisplayName("Should throw BadCredentialsException when credentials are invalid")
        void shouldThrowWhenBadCredentials() {
            LoginRequestDto request = new LoginRequestDto("john.doe@example.com", "wrong-password");

            doThrow(new BadCredentialsException("Bad credentials"))
                    .when(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));

            assertThrows(BadCredentialsException.class, () -> authService.login(request));
            verify(userRepository, never()).findByEmail(anyString());
            verify(jwtUtils, never()).generateToken(anyString(), anyString());
        }

        @Test
        @DisplayName("Should throw UserNotFoundException if user record missing after authentication")
        void shouldThrowWhenUserMissingInDb() {
            LoginRequestDto request = new LoginRequestDto("unknown@example.com", "password");

            when(userRepository.findByEmail("unknown@example.com")).thenReturn(Optional.empty());

            assertThrows(UserNotFoundException.class, () -> authService.login(request));
        }

        @Test
        @DisplayName("Should throw TotpRequiredException when ADMIN with TOTP enabled logs in without code")
        void shouldRequireTotpForAdminWithTotpEnabled() {
            User admin = new User("admin@example.com", "encoded-pwd", "Alex", "Admin", Role.ADMIN);
            admin.setId(1L);
            admin.setTotpSecret("SECRET123");
            admin.setTotpEnabled(true);

            when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(admin));
            when(totpService.isTotpRequiredForRole(Role.ADMIN)).thenReturn(true);

            LoginRequestDto request = new LoginRequestDto("admin@example.com", "plain-password");

            assertThrows(TotpRequiredException.class, () -> authService.login(request));
            verify(jwtUtils, never()).generateToken(anyString(), anyString());
        }

        @Test
        @DisplayName("Should throw InvalidTotpCodeException when PM with TOTP enabled provides wrong code")
        void shouldRejectInvalidTotpForPm() {
            User pm = new User("pm@example.com", "encoded-pwd", "Maria", "PM", Role.PROJECT_MANAGER);
            pm.setId(2L);
            pm.setTotpSecret("SECRET123");
            pm.setTotpEnabled(true);

            when(userRepository.findByEmail("pm@example.com")).thenReturn(Optional.of(pm));
            when(totpService.isTotpRequiredForRole(Role.PROJECT_MANAGER)).thenReturn(true);
            when(totpService.verifyCode("SECRET123", "999999")).thenReturn(false);

            LoginRequestDto request = new LoginRequestDto("pm@example.com", "plain-password", "999999");

            assertThrows(InvalidTotpCodeException.class, () -> authService.login(request));
            verify(jwtUtils, never()).generateToken(anyString(), anyString());
        }

        @Test
        @DisplayName("Should allow ADMIN with TOTP enabled to log in when valid 6-digit code is provided")
        void shouldLoginAdminWithValidTotp() {
            User admin = new User("admin@example.com", "encoded-pwd", "Alex", "Admin", Role.ADMIN);
            admin.setId(1L);
            admin.setTotpSecret("SECRET123");
            admin.setTotpEnabled(true);

            when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(admin));
            when(totpService.isTotpRequiredForRole(Role.ADMIN)).thenReturn(true);
            when(totpService.verifyCode("SECRET123", "123456")).thenReturn(true);
            when(jwtUtils.generateToken("admin@example.com", "ADMIN")).thenReturn("admin-jwt");

            LoginRequestDto request = new LoginRequestDto("admin@example.com", "plain-password", "123456");
            AuthResponseDto response = authService.login(request);

            assertEquals("admin-jwt", response.getToken());
            assertTrue(response.getUser().isTotpEnabled());
        }
    }

    @Nested
    @DisplayName("TOTP Setup & Confirm Tests")
    class TotpTests {

        @Test
        @DisplayName("Should generate secret and QR URI for ADMIN user")
        void shouldSetupTotpForAdmin() {
            User admin = new User("admin@example.com", "encoded-pwd", "Alex", "Admin", Role.ADMIN);
            admin.setId(1L);

            when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(admin));
            when(totpService.isTotpRequiredForRole(Role.ADMIN)).thenReturn(true);
            when(totpService.generateSecret()).thenReturn("JBSWY3DPEHPK3PXP");
            when(totpService.buildQrCodeUri("admin@example.com", "JBSWY3DPEHPK3PXP"))
                    .thenReturn("otpauth://totp/StaffForge:admin%40example.com?secret=JBSWY3DPEHPK3PXP&issuer=StaffForge");

            TotpSetupResponseDto response = authService.setupTotp("admin@example.com");

            assertEquals("JBSWY3DPEHPK3PXP", response.secret());
            assertTrue(response.qrCodeUri().startsWith("otpauth://totp/"));
            assertEquals("JBSWY3DPEHPK3PXP", admin.getTotpSecret());
            assertFalse(admin.isTotpEnabled());
            verify(userRepository).save(admin);
        }

        @Test
        @DisplayName("Should deny TOTP setup for EMPLOYEE user")
        void shouldDenyTotpSetupForEmployee() {
            when(userRepository.findByEmail("john.doe@example.com")).thenReturn(Optional.of(sampleUser));
            when(totpService.isTotpRequiredForRole(Role.EMPLOYEE)).thenReturn(false);

            assertThrows(AccessDeniedException.class, () -> authService.setupTotp("john.doe@example.com"));
            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("Should enable TOTP when confirmTotp receives valid code")
        void shouldConfirmTotpWithValidCode() {
            User admin = new User("admin@example.com", "encoded-pwd", "Alex", "Admin", Role.ADMIN);
            admin.setId(1L);
            admin.setTotpSecret("JBSWY3DPEHPK3PXP");
            admin.setTotpEnabled(false);

            when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(admin));
            when(totpService.isTotpRequiredForRole(Role.ADMIN)).thenReturn(true);
            when(totpService.verifyCode("JBSWY3DPEHPK3PXP", "123456")).thenReturn(true);
            when(userRepository.save(admin)).thenReturn(admin);

            UserResponseDto dto = authService.confirmTotp("admin@example.com", "123456");

            assertTrue(admin.isTotpEnabled());
            assertTrue(dto.isTotpEnabled());
        }

        @Test
        @DisplayName("Should reject confirmTotp when code is invalid")
        void shouldRejectConfirmTotpWithInvalidCode() {
            User admin = new User("admin@example.com", "encoded-pwd", "Alex", "Admin", Role.ADMIN);
            admin.setId(1L);
            admin.setTotpSecret("JBSWY3DPEHPK3PXP");
            admin.setTotpEnabled(false);

            when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(admin));
            when(totpService.isTotpRequiredForRole(Role.ADMIN)).thenReturn(true);
            when(totpService.verifyCode("JBSWY3DPEHPK3PXP", "000000")).thenReturn(false);

            assertThrows(InvalidTotpCodeException.class, () -> authService.confirmTotp("admin@example.com", "000000"));
            assertFalse(admin.isTotpEnabled());
            verify(userRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("getCurrentUser Tests")
    class GetCurrentUserTests {

        @Test
        @DisplayName("Should return UserResponseDto when user exists")
        void shouldReturnCurrentUser() {
            when(userRepository.findByEmail("john.doe@example.com")).thenReturn(Optional.of(sampleUser));

            UserResponseDto dto = authService.getCurrentUser("john.doe@example.com");

            assertNotNull(dto);
            assertEquals(100L, dto.getId());
            assertEquals("john.doe@example.com", dto.getEmail());
            assertEquals("John", dto.getFirstName());
            assertEquals("Doe", dto.getLastName());
            assertEquals(Role.EMPLOYEE, dto.getRole());
            assertTrue(dto.getRoles().contains("ROLE_EMPLOYEE"));
            assertTrue(dto.isEnabled());
        }

        @Test
        @DisplayName("Should throw UserNotFoundException when user is not found")
        void shouldThrowWhenUserNotFound() {
            when(userRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

            assertThrows(UserNotFoundException.class, () -> authService.getCurrentUser("missing@example.com"));
        }
    }
}
