package com.staffforge.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class LoginRequestDto {

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    private String email;

    @NotBlank(message = "Password is required")
    private String password;

    @Pattern(regexp = "^\\d{6}$", message = "TOTP code must be a 6-digit number")
    private String totpCode;

    public LoginRequestDto() {}

    public LoginRequestDto(String email, String password) {
        this(email, password, null);
    }

    public LoginRequestDto(String email, String password, String totpCode) {
        this.email = email;
        this.password = password;
        this.totpCode = totpCode;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getTotpCode() {
        return totpCode;
    }

    public void setTotpCode(String totpCode) {
        this.totpCode = totpCode;
    }
}
