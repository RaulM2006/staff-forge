package com.staffforge.auth.dto;

public record TotpSetupResponseDto(String secret, String qrCodeUri) {}
