package com.staffforge.auth;

import com.staffforge.user.Role;
import org.jboss.aerogear.security.otp.Totp;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TotpServiceTest {

    private final TotpService totpService = new TotpService();

    @Test
    @DisplayName("Should generate non-blank Base32 secrets")
    void shouldGenerateSecret() {
        String secret1 = totpService.generateSecret();
        String secret2 = totpService.generateSecret();

        assertNotNull(secret1);
        assertFalse(secret1.isBlank());
        assertNotEquals(secret1, secret2);
    }

    @Test
    @DisplayName("Should build standard otpauth QR code URI with issuer and secret")
    void shouldBuildQrCodeUri() {
        String uri = totpService.buildQrCodeUri("admin@staffforge.com", "JBSWY3DPEHPK3PXP");

        assertTrue(uri.startsWith("otpauth://totp/"));
        assertTrue(uri.contains("secret=JBSWY3DPEHPK3PXP"));
        assertTrue(uri.contains("issuer=StaffForge"));
        assertTrue(uri.contains("admin%40staffforge.com"));
    }

    @Test
    @DisplayName("Should verify a valid 6-digit TOTP code generated from the secret")
    void shouldVerifyValidCode() {
        String secret = totpService.generateSecret();
        String validCode = new Totp(secret).now();

        assertTrue(totpService.verifyCode(secret, validCode));
    }

    @Test
    @DisplayName("Should reject null, blank, non-6-digit, or wrong TOTP codes")
    void shouldRejectInvalidCodes() {
        String secret = totpService.generateSecret();

        assertFalse(totpService.verifyCode(secret, null));
        assertFalse(totpService.verifyCode(secret, ""));
        assertFalse(totpService.verifyCode(secret, "12345"));
        assertFalse(totpService.verifyCode(secret, "abcdef"));
        assertFalse(totpService.verifyCode(null, "123456"));
        assertFalse(totpService.verifyCode("", "123456"));

        String validCode = new Totp(secret).now();
        String wrongCode = validCode.equals("000000") ? "111111" : "000000";
        assertFalse(totpService.verifyCode(secret, wrongCode));
    }

    @Test
    @DisplayName("Should require TOTP only for ADMIN and PROJECT_MANAGER roles")
    void shouldRequireTotpOnlyForAdminAndPm() {
        assertTrue(totpService.isTotpRequiredForRole(Role.ADMIN));
        assertTrue(totpService.isTotpRequiredForRole(Role.PROJECT_MANAGER));
        assertFalse(totpService.isTotpRequiredForRole(Role.EMPLOYEE));
        assertFalse(totpService.isTotpRequiredForRole(Role.HR));
        assertFalse(totpService.isTotpRequiredForRole(Role.RESOURCE_MANAGER));
        assertFalse(totpService.isTotpRequiredForRole(null));
    }
}
