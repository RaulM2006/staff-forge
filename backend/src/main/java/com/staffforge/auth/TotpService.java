package com.staffforge.auth;

import com.staffforge.user.Role;
import org.jboss.aerogear.security.otp.Totp;
import org.jboss.aerogear.security.otp.api.Base32;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Service
public class TotpService {

    private static final String ISSUER = "StaffForge";
    private static final String SIX_DIGIT_PATTERN = "^\\d{6}$";

    public String generateSecret() {
        return Base32.random();
    }

    public String buildQrCodeUri(String email, String secret) {
        String encodedLabel = URLEncoder.encode(ISSUER + ":" + email, StandardCharsets.UTF_8)
                .replace("+", "%20");
        String encodedIssuer = URLEncoder.encode(ISSUER, StandardCharsets.UTF_8)
                .replace("+", "%20");
        return String.format("otpauth://totp/%s?secret=%s&issuer=%s", encodedLabel, secret, encodedIssuer);
    }

    public boolean verifyCode(String secret, String code) {
        if (secret == null || secret.isBlank() || code == null || !code.matches(SIX_DIGIT_PATTERN)) {
            return false;
        }
        try {
            Totp totp = new Totp(secret);
            return totp.verify(code);
        } catch (Exception ex) {
            return false;
        }
    }

    public boolean isTotpRequiredForRole(Role role) {
        return role == Role.ADMIN || role == Role.PROJECT_MANAGER;
    }
}
