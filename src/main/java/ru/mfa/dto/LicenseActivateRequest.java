package ru.mfa.dto;

import lombok.Data;

@Data
public class LicenseActivateRequest {
    private String activationKey;
    private String deviceMac;
    private String deviceName;
}
