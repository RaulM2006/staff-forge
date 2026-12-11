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
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtils jwtUtils;
    private final TotpService totpService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtUtils jwtUtils,
            TotpService totpService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtUtils = jwtUtils;
        this.totpService = totpService;
    }

    @Transactional
    public AuthResponseDto register(RegisterRequestDto request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new EmailAlreadyExistsException("Email is already registered: " + normalizedEmail);
        }

        Role role = request.getRole() != null ? request.getRole() : Role.EMPLOYEE;
        String encodedPassword = passwordEncoder.encode(request.getPassword());

        User user = new User(
                normalizedEmail,
                encodedPassword,
                request.getFirstName().trim(),
                request.getLastName().trim(),
                role
        );

        User savedUser = userRepository.save(user);
        String token = jwtUtils.generateToken(savedUser.getEmail(), savedUser.getRole().name());

        return new AuthResponseDto(token, UserResponseDto.fromEntity(savedUser));
    }

    public AuthResponseDto login(LoginRequestDto request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.getPassword())
        );

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new UserNotFoundException("User not found with email: " + normalizedEmail));

        if (totpService.isTotpRequiredForRole(user.getRole()) && user.isTotpEnabled()) {
            String totpCode = request.getTotpCode();
            if (totpCode == null || totpCode.isBlank()) {
                throw new TotpRequiredException("A 6-digit TOTP code is required for this account");
            }
            if (!totpService.verifyCode(user.getTotpSecret(), totpCode.trim())) {
                throw new InvalidTotpCodeException("Invalid TOTP code");
            }
        }

        String token = jwtUtils.generateToken(user.getEmail(), user.getRole().name());

        return new AuthResponseDto(token, UserResponseDto.fromEntity(user));
    }

    @Transactional
    public TotpSetupResponseDto setupTotp(String email) {
        String normalizedEmail = email.trim().toLowerCase();

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new UserNotFoundException("User not found with email: " + normalizedEmail));

        if (!totpService.isTotpRequiredForRole(user.getRole())) {
            throw new AccessDeniedException("TOTP setup is only available for Admin and Project Manager accounts");
        }

        String secret = totpService.generateSecret();
        user.setTotpSecret(secret);
        user.setTotpEnabled(false);
        userRepository.save(user);

        String qrCodeUri = totpService.buildQrCodeUri(user.getEmail(), secret);
        return new TotpSetupResponseDto(secret, qrCodeUri);
    }

    @Transactional
    public UserResponseDto confirmTotp(String email, String code) {
        String normalizedEmail = email.trim().toLowerCase();

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new UserNotFoundException("User not found with email: " + normalizedEmail));

        if (!totpService.isTotpRequiredForRole(user.getRole())) {
            throw new AccessDeniedException("TOTP confirmation is only available for Admin and Project Manager accounts");
        }

        if (user.getTotpSecret() == null || user.getTotpSecret().isBlank()) {
            throw new InvalidTotpCodeException("TOTP setup has not been initiated. Call /api/auth/totp/setup first.");
        }

        if (!totpService.verifyCode(user.getTotpSecret(), code != null ? code.trim() : null)) {
            throw new InvalidTotpCodeException("Invalid TOTP code");
        }

        user.setTotpEnabled(true);
        User savedUser = userRepository.save(user);
        return UserResponseDto.fromEntity(savedUser);
    }

    @Transactional(readOnly = true)
    public UserResponseDto getCurrentUser(String email) {
        String normalizedEmail = email.trim().toLowerCase();

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new UserNotFoundException("User not found with email: " + normalizedEmail));

        return UserResponseDto.fromEntity(user);
    }
}
